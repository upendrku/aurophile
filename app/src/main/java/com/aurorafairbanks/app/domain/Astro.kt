package com.aurorafairbanks.app.domain

import java.time.Instant
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * Low-precision sun and moon positions (accurate to a fraction of a degree), which is
 * plenty for deciding how dark the sky is and whether the moon is up.
 */
object Astro {
    private const val RAD = PI / 180.0
    private const val DAY_MS = 86_400_000.0
    private const val J1970 = 2440588.0
    private const val J2000 = 2451545.0
    private const val OBLIQUITY = RAD * 23.4397

    private data class Equatorial(val ra: Double, val dec: Double, val distKm: Double = 0.0)

    private fun daysSinceJ2000(t: Instant): Double = t.toEpochMilli() / DAY_MS - 0.5 + J1970 - J2000

    private fun rightAscension(l: Double, b: Double): Double =
        atan2(sin(l) * cos(OBLIQUITY) - tan(b) * sin(OBLIQUITY), cos(l))

    private fun declination(l: Double, b: Double): Double =
        asin(sin(b) * cos(OBLIQUITY) + cos(b) * sin(OBLIQUITY) * sin(l))

    private fun altitude(hourAngle: Double, phi: Double, dec: Double): Double =
        asin(sin(phi) * sin(dec) + cos(phi) * cos(dec) * cos(hourAngle))

    private fun siderealTime(d: Double, lw: Double): Double = RAD * (280.16 + 360.9856235 * d) - lw

    private fun sunCoords(d: Double): Equatorial {
        val m = RAD * (357.5291 + 0.98560028 * d)
        val center = RAD * (1.9148 * sin(m) + 0.02 * sin(2 * m) + 0.0003 * sin(3 * m))
        val eclipticLon = m + center + RAD * 102.9372 + PI
        return Equatorial(rightAscension(eclipticLon, 0.0), declination(eclipticLon, 0.0))
    }

    private fun moonCoords(d: Double): Equatorial {
        val meanLon = RAD * (218.316 + 13.176396 * d)
        val meanAnomaly = RAD * (134.963 + 13.064993 * d)
        val meanDistance = RAD * (93.272 + 13.229350 * d)
        val lon = meanLon + RAD * 6.289 * sin(meanAnomaly)
        val lat = RAD * 5.128 * sin(meanDistance)
        val dist = 385001 - 20905 * cos(meanAnomaly)
        return Equatorial(rightAscension(lon, lat), declination(lon, lat), dist)
    }

    /** Sun altitude above the horizon in degrees. */
    fun sunAltitude(t: Instant, lat: Double = Fairbanks.LAT, lon: Double = Fairbanks.LON): Double {
        val d = daysSinceJ2000(t)
        val c = sunCoords(d)
        val h = siderealTime(d, RAD * -lon) - c.ra
        return altitude(h, RAD * lat, c.dec) / RAD
    }

    /** Moon altitude above the horizon in degrees. */
    fun moonAltitude(t: Instant, lat: Double = Fairbanks.LAT, lon: Double = Fairbanks.LON): Double {
        val d = daysSinceJ2000(t)
        val c = moonCoords(d)
        val h = siderealTime(d, RAD * -lon) - c.ra
        return altitude(h, RAD * lat, c.dec) / RAD
    }

    /** [fraction] is the lit share of the disc (0..1); [phase] runs 0 new → 0.5 full → 1 new. */
    data class MoonPhase(val fraction: Double, val phase: Double)

    fun moonPhase(t: Instant): MoonPhase {
        val d = daysSinceJ2000(t)
        val s = sunCoords(d)
        val m = moonCoords(d)
        val sunDistKm = 149_598_000.0
        val elongation = acos(
            (sin(s.dec) * sin(m.dec) + cos(s.dec) * cos(m.dec) * cos(s.ra - m.ra)).coerceIn(-1.0, 1.0)
        )
        val inc = atan2(sunDistKm * sin(elongation), m.distKm - sunDistKm * cos(elongation))
        val angle = atan2(
            cos(s.dec) * sin(s.ra - m.ra),
            sin(s.dec) * cos(m.dec) - cos(s.dec) * sin(m.dec) * cos(s.ra - m.ra)
        )
        val fraction = (1 + cos(inc)) / 2
        val phase = 0.5 + 0.5 * inc * (if (angle < 0) -1.0 else 1.0) / PI
        return MoonPhase(fraction, phase)
    }
}
