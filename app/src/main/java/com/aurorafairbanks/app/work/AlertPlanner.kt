package com.aurorafairbanks.app.work

import android.content.Context
import com.aurorafairbanks.app.data.Settings
import com.aurorafairbanks.app.data.SettingsStore
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.domain.ForecastBundle
import com.aurorafairbanks.app.domain.NightForecast
import com.aurorafairbanks.app.domain.ViewingModel
import com.aurorafairbanks.app.notify.Notifier
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** Decides which alerts to send. Every alert is sent at most once per night and type. */
object AlertPlanner {
    private const val NOW_COOLDOWN_MS = 2 * 60 * 60 * 1000L
    private const val STRONG_COOLDOWN_MS = 3 * 60 * 60 * 1000L

    suspend fun forecastAlerts(ctx: Context, bundle: ForecastBundle, now: ZonedDateTime = Fairbanks.now()) {
        val store = SettingsStore(ctx)
        val s = store.current()
        if (!s.hasTrip) return
        // Forecast heads-ups aren't urgent: hold them during the phone's own night (10 PM–8 AM local).
        val phoneHour = LocalTime.now().hour
        if (phoneHour < 8 || phoneHour >= 22) return

        val akHour = now.withZoneSameInstant(Fairbanks.ZONE).hour
        val today = Fairbanks.nightDateOf(now)
        for (n in bundle.nights) {
            if (!s.isTripNight(n.date) || n.chance < Fairbanks.ALERT_THRESHOLD) continue
            val lead = ChronoUnit.DAYS.between(today, n.date).toInt()
            val type = when (lead) {
                2 -> if (s.alert3Day) "d3" else null
                1 -> if (s.alertDayBefore && akHour >= 12) "d1" else null
                0 -> if (s.alertEvening && eveningDue(now, n)) "d0" else null
                else -> null
            } ?: continue
            if (!store.markSentIfNew("$type|${n.date}")) continue
            Notifier.post(
                ctx, Notifier.CH_FORECAST,
                id = (n.date.toEpochDay() % 100_000).toInt() * 10 + lead,
                title = title(type, n),
                text = body(type, n),
            )
        }
    }

    /** Evening alert: from 2 h before it gets dark (or 3 h before the best window), until the window ends. */
    private fun eveningDue(now: ZonedDateTime, n: NightForecast): Boolean {
        if (now.withZoneSameInstant(Fairbanks.ZONE).hour < 12) return false
        val triggers = listOfNotNull(n.darkStart?.minusHours(2), n.bestStart?.minusHours(3))
        val due = triggers.minOrNull() ?: return false
        val until = n.bestEnd ?: n.darkEnd ?: return false
        return !now.isBefore(due) && now.isBefore(until)
    }

    private fun title(type: String, n: NightForecast): String = when (type) {
        "d3" -> "Aurora outlook: ${Fairbanks.weekday(n.date)} night ${n.chance}%"
        "d1" -> "Tomorrow night: ${n.chance}% aurora chance"
        else -> "Tonight: ${n.chance}% aurora chance"
    }

    private fun body(type: String, n: NightForecast): String {
        val parts = mutableListOf("${ViewingModel.chanceLabel(n.chance)} viewing odds in Fairbanks")
        if (n.bestStart != null) parts += "best ${Fairbanks.window(n.bestStart, n.bestEnd)} ${Fairbanks.zoneAbbrev(n.bestStart)}"
        parts += "Kp up to ${ViewingModel.formatKp(n.maxKp)}"
        n.avgCloud?.let { parts += "clouds ~$it%" }
        n.minFeelsF?.let { parts += "feels like $it°F" }
        var text = parts.joinToString(" · ")
        if (type == "d3") text += ". Early forecast, so check again tomorrow."
        return text
    }

    suspend fun nowAlerts(ctx: Context, bundle: ForecastBundle, s: Settings, store: SettingsStore) {
        val nc = bundle.nowcast ?: return
        if (!nc.isDark || nc.chance < Fairbanks.ALERT_THRESHOLD) return
        val nowMs = System.currentTimeMillis()
        val cloud = nc.cloud?.roundToInt()
        val text = buildString {
            append("Live viewing chance ${nc.chance}% in Fairbanks")
            if (cloud != null) append(", clouds ~$cloud%")
            append(". Head outside and look north and overhead.")
            nc.feelsF?.let { append(" Feels like ${it.roundToInt()}°F.") }
        }
        if (nc.chance >= Fairbanks.STRONG_THRESHOLD && s.wakeForStrong) {
            if (nowMs - store.lastStrongAlert() > STRONG_COOLDOWN_MS) {
                store.setLastStrongAlert(nowMs)
                store.setLastNowAlert(nowMs)
                Notifier.strongAlert(ctx, nc.chance, text)
            }
            return
        }
        if (nowMs - store.lastNowAlert() > NOW_COOLDOWN_MS) {
            store.setLastNowAlert(nowMs)
            Notifier.post(ctx, Notifier.CH_NOW, Notifier.ID_NOW, "Aurora likely visible now: ${nc.chance}%", text)
        }
    }
}
