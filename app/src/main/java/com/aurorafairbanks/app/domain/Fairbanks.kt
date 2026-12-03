package com.aurorafairbanks.app.domain

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/** Location constants and Alaska-time formatting. All times in the app are shown in Fairbanks time. */
object Fairbanks {
    const val LAT = 64.8378
    const val LON = -147.7164
    val ZONE: ZoneId = ZoneId.of("America/Anchorage")

    /** Any night at or above this viewing chance triggers an alert. */
    const val ALERT_THRESHOLD = 30

    /** "Happening now" alerts at or above this ring through Do Not Disturb. */
    const val STRONG_THRESHOLD = 70

    fun now(): ZonedDateTime = ZonedDateTime.now(ZONE)

    /** The evening date a moment belongs to: anything before noon is part of the previous evening's night. */
    fun nightDateOf(t: ZonedDateTime): LocalDate {
        val local = t.withZoneSameInstant(ZONE)
        return if (local.hour < 12) local.toLocalDate().minusDays(1) else local.toLocalDate()
    }

    private val hourFmt = DateTimeFormatter.ofPattern("h a", Locale.US)
    private val shortHourFmt = DateTimeFormatter.ofPattern("ha", Locale.US)
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val dayFmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    private val weekdayFmt = DateTimeFormatter.ofPattern("EEEE", Locale.US)
    private val zoneFmt = DateTimeFormatter.ofPattern("zzz", Locale.US)

    fun hour(t: ZonedDateTime): String = t.withZoneSameInstant(ZONE).format(hourFmt)
    fun shortHour(t: ZonedDateTime): String =
        t.withZoneSameInstant(ZONE).format(shortHourFmt).lowercase(Locale.US).dropLast(1)

    fun time(t: ZonedDateTime): String = t.withZoneSameInstant(ZONE).format(timeFmt)
    fun day(d: LocalDate): String = d.format(dayFmt)
    fun weekday(d: LocalDate): String = d.format(weekdayFmt)
    fun zoneAbbrev(t: ZonedDateTime = now()): String = t.withZoneSameInstant(ZONE).format(zoneFmt)

    fun window(start: ZonedDateTime?, end: ZonedDateTime?): String =
        if (start == null || end == null) "—" else "${hour(start)} – ${hour(end)}"

    fun nightLabel(d: LocalDate, today: LocalDate = nightDateOf(now())): String =
        when (ChronoUnit.DAYS.between(today, d)) {
            0L -> "Tonight"
            1L -> "Tomorrow night"
            else -> "${weekday(d)} night"
        }
}
