package com.aurorafairbanks.app.data

import android.content.Context
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.domain.ForecastBundle
import com.aurorafairbanks.app.domain.ForecastEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.Instant
import java.time.ZonedDateTime

/** How old (in minutes) each cached source may be before it's downloaded again. 0 = always download. */
data class Freshness(val kpMinutes: Long = 0, val weatherMinutes: Long = 0, val ovationMinutes: Long = 0) {
    companion object {
        val FORCE = Freshness()
    }
}

/**
 * Fetches NOAA space-weather data and Open-Meteo cloud forecasts, caches the raw responses,
 * and turns them into a [ForecastBundle]. Everything works from cache when offline.
 */
class ForecastRepository(context: Context) {
    private val ctx = context.applicationContext

    companion object {
        const val KP_URL = "https://services.swpc.noaa.gov/products/noaa-planetary-k-index-forecast.json"
        const val OVATION_URL = "https://services.swpc.noaa.gov/json/ovation_aurora_latest.json"
        val WEATHER_URL: String = "https://api.open-meteo.com/v1/forecast" +
            "?latitude=${Fairbanks.LAT}&longitude=${Fairbanks.LON}" +
            "&hourly=cloud_cover,cloud_cover_low,cloud_cover_mid,cloud_cover_high,temperature_2m,apparent_temperature,wind_speed_10m" +
            "&current=cloud_cover,temperature_2m,apparent_temperature,wind_speed_10m" +
            "&temperature_unit=fahrenheit&wind_speed_unit=mph" +
            "&timezone=America%2FAnchorage&past_days=1&forecast_days=4"

        private const val KP_FILE = "kp.json"
        private const val WEATHER_FILE = "weather.json"
        private const val OVATION_FILE = "ovation.json"
        private const val UPDATED_FILE = "updated.txt"
    }

    private fun file(name: String) = File(ctx.filesDir, name)

    private fun read(name: String): String? = file(name).takeIf { it.exists() }?.let { runCatching { it.readText() }.getOrNull() }

    private fun writeAtomic(name: String, text: String) {
        val tmp = File(ctx.filesDir, "$name.tmp")
        tmp.writeText(text)
        if (!tmp.renameTo(file(name))) {
            file(name).writeText(text)
            tmp.delete()
        }
    }

    private suspend fun attempt(label: String, errors: MutableList<String>, block: suspend () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            errors += label
        }
    }

    private fun isFresh(name: String, maxAgeMinutes: Long): Boolean {
        if (maxAgeMinutes <= 0) return false
        val f = file(name)
        return f.exists() && System.currentTimeMillis() - f.lastModified() < maxAgeMinutes * 60_000L
    }

    /**
     * Downloads whatever is older than [maxAge] (everything, by default). The large live aurora
     * file is skipped when [skipOvationIfCloudAtLeast] is set and current cloud is at least that.
     * Throws only if nothing at all is available, even from cache.
     */
    suspend fun refresh(
        includeOvation: Boolean = true,
        maxAge: Freshness = Freshness.FORCE,
        skipOvationIfCloudAtLeast: Double? = null,
    ): ForecastBundle = withContext(Dispatchers.IO) {
        val errors = mutableListOf<String>()
        var fetchedForecast = false
        if (!isFresh(KP_FILE, maxAge.kpMinutes)) attempt("space weather", errors) {
            val body = Http.get(KP_URL)
            check(Parsers.parseKp(body).isNotEmpty()) { "empty Kp" }
            writeAtomic(KP_FILE, body)
            fetchedForecast = true
        }
        if (!isFresh(WEATHER_FILE, maxAge.weatherMinutes)) attempt("weather", errors) {
            val body = Http.get(WEATHER_URL)
            Parsers.parseWeather(body)
            writeAtomic(WEATHER_FILE, body)
            fetchedForecast = true
        }
        if (includeOvation && !isFresh(OVATION_FILE, maxAge.ovationMinutes)) {
            val cloudNow = if (skipOvationIfCloudAtLeast != null) loadCached().nowcast?.cloud else null
            val overcast = skipOvationIfCloudAtLeast != null && cloudNow != null && cloudNow >= skipOvationIfCloudAtLeast
            if (!overcast) attempt("live aurora", errors) {
                val sample = Http.stream(OVATION_URL) { Parsers.parseOvation(it) }
                writeAtomic(OVATION_FILE, Parsers.ovationToJson(sample))
            }
        }
        if (fetchedForecast) writeAtomic(UPDATED_FILE, System.currentTimeMillis().toString())
        val bundle = loadCached()
        if (bundle.nights.isEmpty()) throw IOException("No forecast data yet")
        bundle.copy(errors = errors)
    }

    /** Builds the forecast from whatever is cached, without touching the network. */
    fun loadCached(now: ZonedDateTime = Fairbanks.now()): ForecastBundle {
        val kp = read(KP_FILE)?.let { runCatching { Parsers.parseKp(it) }.getOrNull() } ?: emptyList()
        val weather = read(WEATHER_FILE)?.let { runCatching { Parsers.parseWeather(it) }.getOrNull() }
        val ovation = read(OVATION_FILE)?.let { runCatching { Parsers.ovationFromJson(it) }.getOrNull() }
        val hasData = kp.isNotEmpty() || weather != null
        val nights = if (hasData) ForecastEngine.buildNights(Fairbanks.nightDateOf(now), kp, weather) else emptyList()
        val nowcast = if (hasData || ovation != null) ForecastEngine.buildNowcast(now, ovation, kp, weather) else null
        val updated = read(UPDATED_FILE)?.trim()?.toLongOrNull()?.let { Instant.ofEpochMilli(it) }
        return ForecastBundle(nights, nowcast, updated)
    }
}
