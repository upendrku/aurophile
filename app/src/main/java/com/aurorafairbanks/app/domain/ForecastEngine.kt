package com.aurorafairbanks.app.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Builds the 3-night forecast and the live "right now" estimate from raw data. */
object ForecastEngine {
    private val KP_BLOCK: Duration = Duration.ofHours(3)

    /** Kp in effect at [t], and whether [t] is past NOAA's last forecast block (value carried forward). */
    fun kpAt(points: List<KpPoint>, t: Instant): Pair<Double, Boolean>? {
        if (points.isEmpty()) return null
        var chosen = points.first()
        for (p in points) {
            if (!p.time.isAfter(t)) chosen = p else break
        }
        val extended = !t.isBefore(points.last().time.plus(KP_BLOCK))
        return chosen.kp to extended
    }

    fun buildNights(firstNight: LocalDate, kp: List<KpPoint>, weather: WeatherData?, count: Int = 3): List<NightForecast> =
        (0 until count).map { buildNight(firstNight.plusDays(it.toLong()), it, kp, weather) }

    fun scoreHour(t: ZonedDateTime, kp: List<KpPoint>, w: WeatherHour?): HourScore {
        val mid = t.toInstant().plusSeconds(1800)
        val kpv = kpAt(kp, mid)
        val activity = kpv?.let { ViewingModel.activityFromKp(it.first) } ?: 0.5
        val sunAlt = Astro.sunAltitude(mid)
        val dark = ViewingModel.darkness(sunAlt)
        val moonAlt = Astro.moonAltitude(mid)
        val moonIllum = Astro.moonPhase(mid).fraction
        val moonF = ViewingModel.moonFactor(moonAlt, moonIllum, activity)
        val cloud = w?.let { ViewingModel.effectiveCloud(it.cloud, it.cloudLow, it.cloudMid, it.cloudHigh) }
        val clear = ViewingModel.clearSky(cloud)
        val local = t.withZoneSameInstant(Fairbanks.ZONE)
        val timeWeight = ViewingModel.timeOfNightWeight(local.hour + 0.5)
        val chance = (activity * timeWeight * clear * dark * moonF).coerceIn(0.0, 1.0)
        return HourScore(
            time = t, kp = kpv?.first, kpExtended = kpv?.second ?: false, activity = activity,
            cloud = cloud, clear = clear, sunAlt = sunAlt, dark = dark,
            moonAlt = moonAlt, moonIllum = moonIllum, moonFactor = moonF, timeWeight = timeWeight,
            chance = chance, tempF = w?.tempF, feelsF = w?.feelsF, windMph = w?.windMph,
        )
    }

    fun buildNight(date: LocalDate, lead: Int, kp: List<KpPoint>, weather: WeatherData?): NightForecast {
        val zone = Fairbanks.ZONE
        val start = date.atTime(12, 0).atZone(zone)
        val wx: Map<Instant, WeatherHour> = weather?.hours?.associateBy { it.time.toInstant() } ?: emptyMap()
        val hours = (0 until 24).map { i ->
            val t = start.plusHours(i.toLong())
            scoreHour(t, kp, wx[t.toInstant()])
        }
        val darkHours = hours.filter { it.dark > 0.0 }

        // Night chance = best 2-hour stretch, so one lucky hour doesn't oversell the night.
        var peakAvg = 0.0
        for (i in 0 until hours.size - 1) {
            val avg = (hours[i].chance + hours[i + 1].chance) / 2
            if (avg > peakAvg) peakAvg = avg
        }
        val peak = hours.maxByOrNull { it.chance }
        var bestStart: ZonedDateTime? = null
        var bestEnd: ZonedDateTime? = null
        if (peak != null && peak.chance >= 0.05) {
            val idx = hours.indexOf(peak)
            val cut = peak.chance * 0.85
            var l = idx
            while (l > 0 && hours[l - 1].chance >= cut) l--
            var r = idx
            while (r < hours.size - 1 && hours[r + 1].chance >= cut) r++
            if (l == r) {
                if (r < hours.size - 1 && hours[r + 1].dark > 0) r++ else if (l > 0 && hours[l - 1].dark > 0) l--
            }
            bestStart = hours[l].time
            bestEnd = hours[r].time.plusHours(1)
        }

        val maxKp = darkHours.mapNotNull { it.kp }.maxOrNull()
        val clouds = darkHours.mapNotNull { it.cloud }
        val avgCloud = if (clouds.isEmpty()) null else clouds.average().roundToInt()
        val minFeels = darkHours.mapNotNull { it.feelsF }.minOrNull()?.roundToInt()

        // Nautical darkness window (sun below -12°), scanned in 5-minute steps.
        var darkStart: ZonedDateTime? = null
        var darkEnd: ZonedDateTime? = null
        var step = start
        val end = start.plusHours(24)
        while (step.isBefore(end)) {
            if (Astro.sunAltitude(step.toInstant()) < -12.0) {
                if (darkStart == null) darkStart = step
                darkEnd = step.plusMinutes(5)
            }
            step = step.plusMinutes(5)
        }

        val moon = Astro.moonPhase(date.plusDays(1).atStartOfDay(zone).toInstant())
        val bs = bestStart
        val be = bestEnd
        val windowHours = if (bs != null && be != null) hours.filter { !it.time.isBefore(bs) && it.time.isBefore(be) } else emptyList()
        val moonUp = windowHours.any { it.moonAlt > 0 }
        val extended = if (windowHours.isNotEmpty()) windowHours.any { it.kpExtended } else darkHours.any { it.kpExtended }
        val confidence = when {
            lead <= 0 -> Confidence.HIGH
            extended -> Confidence.LOW
            else -> Confidence.MEDIUM
        }

        return NightForecast(
            date = date, lead = lead, hours = hours, chance = (peakAvg * 100).roundToInt(), peakHour = peak?.takeIf { it.chance > 0 },
            bestStart = bestStart, bestEnd = bestEnd, maxKp = maxKp, avgCloud = avgCloud, minFeelsF = minFeels,
            darkStart = darkStart, darkEnd = darkEnd, moonIllum = moon.fraction,
            moonPhaseName = ViewingModel.moonPhaseName(moon.phase), moonUpDuringBest = moonUp,
            confidence = confidence, kpExtended = extended,
        )
    }

    fun buildNowcast(now: ZonedDateTime, ovation: OvationSample?, kp: List<KpPoint>, weather: WeatherData?): Nowcast {
        val inst = now.toInstant()
        val sunAlt = Astro.sunAltitude(inst)
        val dark = ViewingModel.darkness(sunAlt)
        val kpNow = kpAt(kp, inst)?.first
        val fresh = ovation?.takeIf { o ->
            val obs = o.observed
            obs != null && Duration.between(obs, inst).abs() < Duration.ofHours(2)
        }
        val local = now.withZoneSameInstant(Fairbanks.ZONE)
        val activity: Double
        val source: String
        when {
            fresh != null -> {
                activity = ViewingModel.activityFromOvation(fresh.probability)
                source = "NOAA OVATION live model (next 30–90 min)"
            }
            kpNow != null -> {
                activity = ViewingModel.activityFromKp(kpNow) * ViewingModel.timeOfNightWeight(local.hour + local.minute / 60.0)
                source = "NOAA Kp forecast"
            }
            else -> {
                activity = 0.5
                source = "No live data"
            }
        }
        val hourStart = local.truncatedTo(ChronoUnit.HOURS).toInstant()
        val wHour = weather?.hours?.firstOrNull { it.time.toInstant() == hourStart }
        val cloud = weather?.current?.cloud
            ?: wHour?.let { ViewingModel.effectiveCloud(it.cloud, it.cloudLow, it.cloudMid, it.cloudHigh) }
        val clear = ViewingModel.clearSky(cloud)
        val moonAlt = Astro.moonAltitude(inst)
        val illum = Astro.moonPhase(inst).fraction
        val moonF = ViewingModel.moonFactor(moonAlt, illum, activity)
        val chance = (activity * clear * dark * moonF).coerceIn(0.0, 1.0)
        return Nowcast(
            time = now, chance = (chance * 100).roundToInt(), activity = activity,
            ovationProbability = fresh?.probability, source = source, cloud = cloud,
            sunAlt = sunAlt, isDark = dark > 0.0, moonIllum = illum, moonAlt = moonAlt, kp = kpNow,
            tempF = weather?.current?.tempF ?: wHour?.tempF, feelsF = weather?.current?.feelsF ?: wHour?.feelsF,
        )
    }
}
