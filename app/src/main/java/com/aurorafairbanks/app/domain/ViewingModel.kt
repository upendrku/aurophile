package com.aurorafairbanks.app.domain

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.pow

/**
 * Turns raw inputs into a "real viewing odds" percentage:
 *   chance = aurora activity × time-of-night × clear sky × darkness × moonlight
 *
 * Fairbanks sits under the auroral oval. Per UAF Geophysical Institute forecasts, even
 * low activity (Kp≈2) is visible overhead there, and quiet activity (Kp≈1) low on the
 * northern horizon, so the activity curve starts high.
 */
object ViewingModel {

    // Probability that aurora is out and visible from Fairbanks, by Kp 0..9.
    private val kpTable = doubleArrayOf(0.25, 0.40, 0.65, 0.80, 0.90, 0.96, 0.98, 0.99, 0.99, 0.99)

    fun activityFromKp(kp: Double): Double {
        val k = kp.coerceIn(0.0, 9.0)
        val i = min(floor(k).toInt(), 8)
        val f = k - i
        return kpTable[i] + (kpTable[i + 1] - kpTable[i]) * f
    }

    // NOAA OVATION gives a 0–100 aurora probability per grid cell; ~10+ usually means visible.
    private val ovationCurve = arrayOf(
        0.0 to 0.05, 5.0 to 0.30, 10.0 to 0.50, 20.0 to 0.70, 30.0 to 0.85, 50.0 to 0.97, 100.0 to 0.99,
    )

    fun activityFromOvation(probability: Double): Double {
        val x = probability.coerceIn(0.0, 100.0)
        for (i in 0 until ovationCurve.size - 1) {
            val (x0, y0) = ovationCurve[i]
            val (x1, y1) = ovationCurve[i + 1]
            if (x <= x1) return y0 + (y1 - y0) * (x - x0) / (x1 - x0)
        }
        return ovationCurve.last().second
    }

    /** Aurora tends to peak around local magnetic midnight (~12:30 AM in Fairbanks). */
    fun timeOfNightWeight(localHour: Double): Double {
        var dh = abs(localHour - 0.5) % 24.0
        if (dh > 12) dh = 24 - dh
        return 0.7 + 0.3 * cos(PI * dh / 12.0)
    }

    /** 0 while the sun is above -6° (civil twilight), 1 once below -18° (full night). */
    fun darkness(sunAltDeg: Double): Double = when {
        sunAltDeg >= -6 -> 0.0
        sunAltDeg >= -12 -> (-6 - sunAltDeg) / 6.0 * 0.6
        sunAltDeg >= -18 -> 0.6 + (-12 - sunAltDeg) / 6.0 * 0.4
        else -> 1.0
    }

    /** Thin high cloud blocks less than low/mid cloud, so it counts for half. */
    fun effectiveCloud(total: Double?, low: Double?, mid: Double?, high: Double?): Double? {
        if (total == null && low == null && mid == null) return null
        val t = total ?: maxOf(low ?: 0.0, mid ?: 0.0, high ?: 0.0)
        val layered = maxOf(low ?: t, mid ?: t, (high ?: 0.0) * 0.5)
        return maxOf(layered, t * 0.75).coerceIn(0.0, 100.0)
    }

    /** Unknown cloud counts as a coin flip. */
    fun clearSky(cloudPct: Double?): Double =
        if (cloudPct == null) 0.5 else (1 - cloudPct / 100.0).coerceIn(0.0, 1.0).pow(0.8)

    /** A bright moon washes out faint aurora; strong aurora shrugs it off. */
    fun moonFactor(moonAltDeg: Double, illumination: Double, activity: Double): Double =
        if (moonAltDeg <= 0) 1.0
        else 1 - 0.3 * illumination * min(1.0, moonAltDeg / 30.0) * (1 - 0.5 * activity)

    fun chanceLabel(pct: Int): String = when {
        pct >= 70 -> "Excellent"
        pct >= 50 -> "Good"
        pct >= 30 -> "Fair"
        pct >= 15 -> "Slim"
        else -> "Unlikely"
    }

    fun kpLabel(kp: Double?): String = when {
        kp == null -> "Unknown"
        kp < 1.67 -> "Quiet"
        kp < 2.67 -> "Low"
        kp < 3.67 -> "Moderate"
        kp < 4.67 -> "Active"
        kp < 6.67 -> "High"
        else -> "Severe storm"
    }

    fun cloudLabel(pct: Int?): String = when {
        pct == null -> "Unknown"
        pct < 15 -> "Clear"
        pct < 40 -> "Mostly clear"
        pct < 70 -> "Partly cloudy"
        pct < 90 -> "Mostly cloudy"
        else -> "Overcast"
    }

    fun moonPhaseName(phase: Double): String = when {
        phase < 0.03 || phase > 0.97 -> "New moon"
        phase < 0.22 -> "Waxing crescent"
        phase < 0.28 -> "First quarter"
        phase < 0.47 -> "Waxing gibbous"
        phase < 0.53 -> "Full moon"
        phase < 0.72 -> "Waning gibbous"
        phase < 0.78 -> "Last quarter"
        else -> "Waning crescent"
    }

    fun formatKp(kp: Double?): String = if (kp == null) "–" else String.format(java.util.Locale.US, "%.1f", kp)
}
