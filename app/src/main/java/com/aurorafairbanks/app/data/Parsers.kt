package com.aurorafairbanks.app.data

import android.util.JsonReader
import android.util.JsonToken
import com.aurorafairbanks.app.domain.CurrentWeather
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.domain.KpPoint
import com.aurorafairbanks.app.domain.OvationSample
import com.aurorafairbanks.app.domain.WeatherData
import com.aurorafairbanks.app.domain.WeatherHour
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.io.InputStreamReader
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.max

object Parsers {

    /** NOAA time tags are UTC without a zone suffix, e.g. "2026-11-25T00:00:00". */
    private fun parseUtc(tag: String): Instant {
        var s = tag.trim().replace(' ', 'T')
        if (s.endsWith("Z")) s = s.dropLast(1)
        val dot = s.indexOf('.')
        if (dot > 0) s = s.substring(0, dot)
        return LocalDateTime.parse(s).toInstant(ZoneOffset.UTC)
    }

    /**
     * NOAA planetary Kp forecast. Handles the current array-of-objects format (since March 2026)
     * and the older array-of-arrays format with a header row.
     */
    fun parseKp(json: String): List<KpPoint> {
        val arr = JSONArray(json)
        if (arr.length() == 0) return emptyList()
        val out = ArrayList<KpPoint>(arr.length())
        when (val first = arr.get(0)) {
            is JSONObject -> for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val tag = o.optString("time_tag")
                val kp = o.optDouble("kp")
                if (tag.isEmpty() || kp.isNaN()) continue
                out += KpPoint(parseUtc(tag), kp, o.optString("observed", "predicted"))
            }
            is JSONArray -> {
                val header = (0 until first.length()).map { first.optString(it) }
                val iTime = header.indexOf("time_tag")
                val iKp = header.indexOf("kp")
                val iObs = header.indexOf("observed")
                if (iTime < 0 || iKp < 0) return emptyList()
                for (i in 1 until arr.length()) {
                    val row = arr.optJSONArray(i) ?: continue
                    val kp = row.opt(iKp)?.toString()?.toDoubleOrNull() ?: continue
                    out += KpPoint(parseUtc(row.optString(iTime)), kp, if (iObs >= 0) row.optString(iObs) else "predicted")
                }
            }
        }
        return out.sortedBy { it.time }
    }

    private fun JSONArray?.num(i: Int): Double? {
        if (this == null || i >= length() || isNull(i)) return null
        val d = optDouble(i)
        return if (d.isNaN()) null else d
    }

    private fun JSONObject.num(name: String): Double? {
        if (isNull(name)) return null
        val d = optDouble(name)
        return if (d.isNaN()) null else d
    }

    /** Open-Meteo hourly forecast with times in America/Anchorage. */
    fun parseWeather(json: String): WeatherData {
        val root = JSONObject(json)
        val hourly = root.getJSONObject("hourly")
        val times = hourly.getJSONArray("time")
        val cloud = hourly.optJSONArray("cloud_cover")
        val low = hourly.optJSONArray("cloud_cover_low")
        val mid = hourly.optJSONArray("cloud_cover_mid")
        val high = hourly.optJSONArray("cloud_cover_high")
        val temp = hourly.optJSONArray("temperature_2m")
        val feels = hourly.optJSONArray("apparent_temperature")
        val wind = hourly.optJSONArray("wind_speed_10m")
        val hours = (0 until times.length()).map { i ->
            WeatherHour(
                time = LocalDateTime.parse(times.getString(i)).atZone(Fairbanks.ZONE),
                cloud = cloud.num(i), cloudLow = low.num(i), cloudMid = mid.num(i), cloudHigh = high.num(i),
                tempF = temp.num(i), feelsF = feels.num(i), windMph = wind.num(i),
            )
        }
        val current = root.optJSONObject("current")?.let { c ->
            val t = c.optString("time")
            CurrentWeather(
                time = if (t.isNotEmpty()) LocalDateTime.parse(t).atZone(Fairbanks.ZONE) else null,
                cloud = c.num("cloud_cover"), tempF = c.num("temperature_2m"),
                feelsF = c.num("apparent_temperature"), windMph = c.num("wind_speed_10m"),
            )
        }
        return WeatherData(hours, current)
    }

    // Fairbanks in OVATION's 0–360° longitude grid.
    private val FAIRBANKS_LON_360 = (Fairbanks.LON + 360.0) % 360.0

    /**
     * How much an OVATION cell counts for Fairbanks viewing: overhead cells count fully,
     * cells further north (aurora low on the northern horizon) count less.
     */
    private fun cellWeight(lon: Double, lat: Double): Double {
        val lon360 = ((lon % 360.0) + 360.0) % 360.0
        var dLon = abs(lon360 - FAIRBANKS_LON_360)
        if (dLon > 180) dLon = 360 - dLon
        if (dLon > 4.0) return 0.0
        return when {
            lat < 61.0 || lat > 72.0 -> 0.0
            lat < 64.0 -> 1.0 - (64.0 - lat) / 3.0 * 0.5
            lat <= 66.5 -> 1.0
            else -> 1.0 - (lat - 66.5) / 5.5 * 0.55
        }
    }

    /** Streams NOAA's ~900 KB OVATION file, keeping only the cells around Fairbanks. */
    fun parseOvation(input: InputStream): OvationSample {
        JsonReader(InputStreamReader(input, Charsets.UTF_8)).use { r ->
            var observed: Instant? = null
            var forecastFor: Instant? = null
            var best = 0.0
            r.beginObject()
            while (r.hasNext()) {
                when (r.nextName()) {
                    "Observation Time" -> observed = r.nullableString()?.let { runCatching { Instant.parse(it) }.getOrNull() }
                    "Forecast Time" -> forecastFor = r.nullableString()?.let { runCatching { Instant.parse(it) }.getOrNull() }
                    "coordinates" -> {
                        r.beginArray()
                        while (r.hasNext()) {
                            r.beginArray()
                            val lon = r.nextDouble()
                            val lat = r.nextDouble()
                            val aurora = r.nextDouble()
                            while (r.hasNext()) r.skipValue()
                            r.endArray()
                            val w = cellWeight(lon, lat)
                            if (w > 0) best = max(best, aurora * w)
                        }
                        r.endArray()
                    }
                    else -> r.skipValue()
                }
            }
            r.endObject()
            return OvationSample(observed, forecastFor, best)
        }
    }

    private fun JsonReader.nullableString(): String? =
        if (peek() == JsonToken.NULL) { nextNull(); null } else nextString()

    fun ovationToJson(s: OvationSample): String = JSONObject()
        .put("observed", s.observed?.toString() ?: "")
        .put("forecast", s.forecastFor?.toString() ?: "")
        .put("p", s.probability)
        .toString()

    fun ovationFromJson(json: String): OvationSample {
        val o = JSONObject(json)
        fun inst(name: String) = o.optString(name).takeIf { it.isNotEmpty() }?.let { runCatching { Instant.parse(it) }.getOrNull() }
        return OvationSample(inst("observed"), inst("forecast"), o.optDouble("p", 0.0))
    }
}
