package com.aurorafairbanks.app.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.roundToInt

data class KpPoint(val time: Instant, val kp: Double, val kind: String)

data class WeatherHour(
    val time: ZonedDateTime,
    val cloud: Double?,
    val cloudLow: Double?,
    val cloudMid: Double?,
    val cloudHigh: Double?,
    val tempF: Double?,
    val feelsF: Double?,
    val windMph: Double?,
)

data class CurrentWeather(
    val time: ZonedDateTime?,
    val cloud: Double?,
    val tempF: Double?,
    val feelsF: Double?,
    val windMph: Double?,
)

data class WeatherData(val hours: List<WeatherHour>, val current: CurrentWeather?)

/** Best (distance-weighted) OVATION probability near Fairbanks. */
data class OvationSample(val observed: Instant?, val forecastFor: Instant?, val probability: Double)

enum class Confidence(val label: String) {
    HIGH("High confidence"),
    MEDIUM("Medium confidence"),
    LOW("Low confidence"),
}

data class HourScore(
    val time: ZonedDateTime,
    val kp: Double?,
    val kpExtended: Boolean,
    val activity: Double,
    val cloud: Double?,
    val clear: Double,
    val sunAlt: Double,
    val dark: Double,
    val moonAlt: Double,
    val moonIllum: Double,
    val moonFactor: Double,
    val timeWeight: Double,
    val chance: Double,
    val tempF: Double?,
    val feelsF: Double?,
    val windMph: Double?,
) {
    val percent: Int get() = (chance * 100).roundToInt()
}

data class NightForecast(
    val date: LocalDate,
    val lead: Int,
    val hours: List<HourScore>,
    val chance: Int,
    val peakHour: HourScore?,
    val bestStart: ZonedDateTime?,
    val bestEnd: ZonedDateTime?,
    val maxKp: Double?,
    val avgCloud: Int?,
    val minFeelsF: Int?,
    val darkStart: ZonedDateTime?,
    val darkEnd: ZonedDateTime?,
    val moonIllum: Double,
    val moonPhaseName: String,
    val moonUpDuringBest: Boolean,
    val confidence: Confidence,
    val kpExtended: Boolean,
) {
    val darkHours: List<HourScore> get() = hours.filter { it.dark > 0.0 }
}

data class Nowcast(
    val time: ZonedDateTime,
    val chance: Int,
    val activity: Double,
    val ovationProbability: Double?,
    val source: String,
    val cloud: Double?,
    val sunAlt: Double,
    val isDark: Boolean,
    val moonIllum: Double,
    val moonAlt: Double,
    val kp: Double?,
    val tempF: Double?,
    val feelsF: Double?,
)

data class ForecastBundle(
    val nights: List<NightForecast>,
    val nowcast: Nowcast?,
    val updatedAt: Instant?,
    val errors: List<String> = emptyList(),
) {
    val tonight: NightForecast? get() = nights.firstOrNull()
}
