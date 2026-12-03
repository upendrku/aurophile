package com.aurorafairbanks.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.LocalDate

private val Context.auroraStore: DataStore<Preferences> by preferencesDataStore(name = "aurora_settings")

data class Settings(
    /** First and last night in Fairbanks (evening dates). */
    val tripStart: LocalDate? = null,
    val tripEnd: LocalDate? = null,
    val alert3Day: Boolean = true,
    val alertDayBefore: Boolean = true,
    val alertEvening: Boolean = true,
    val alertNow: Boolean = true,
    val wakeForStrong: Boolean = true,
    val redMode: Boolean = false,
    val animatedSky: Boolean = true,
) {
    val hasTrip: Boolean get() = tripStart != null && tripEnd != null

    fun isTripNight(d: LocalDate): Boolean {
        val s = tripStart ?: return false
        val e = tripEnd ?: return false
        return !d.isBefore(s) && !d.isAfter(e)
    }
}

enum class Flag { ALERT_3DAY, ALERT_DAY_BEFORE, ALERT_EVENING, ALERT_NOW, WAKE_STRONG, RED_MODE, ANIMATED_SKY }

class SettingsStore(context: Context) {
    private val store = context.applicationContext.auroraStore

    private object Keys {
        val TRIP_START = longPreferencesKey("trip_start")
        val TRIP_END = longPreferencesKey("trip_end")
        val SENT = stringSetPreferencesKey("sent_alerts")
        val LAST_NOW = longPreferencesKey("last_now_alert")
        val LAST_STRONG = longPreferencesKey("last_strong_alert")
        fun flag(f: Flag) = booleanPreferencesKey("flag_${f.name.lowercase()}")
    }

    val flow: Flow<Settings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            val d = Settings()
            Settings(
                tripStart = p[Keys.TRIP_START]?.let { LocalDate.ofEpochDay(it) },
                tripEnd = p[Keys.TRIP_END]?.let { LocalDate.ofEpochDay(it) },
                alert3Day = p[Keys.flag(Flag.ALERT_3DAY)] ?: d.alert3Day,
                alertDayBefore = p[Keys.flag(Flag.ALERT_DAY_BEFORE)] ?: d.alertDayBefore,
                alertEvening = p[Keys.flag(Flag.ALERT_EVENING)] ?: d.alertEvening,
                alertNow = p[Keys.flag(Flag.ALERT_NOW)] ?: d.alertNow,
                wakeForStrong = p[Keys.flag(Flag.WAKE_STRONG)] ?: d.wakeForStrong,
                redMode = p[Keys.flag(Flag.RED_MODE)] ?: d.redMode,
                animatedSky = p[Keys.flag(Flag.ANIMATED_SKY)] ?: d.animatedSky,
            )
        }

    suspend fun current(): Settings = flow.first()

    suspend fun setTrip(start: LocalDate?, end: LocalDate?) {
        store.edit { p ->
            if (start == null || end == null) {
                p.remove(Keys.TRIP_START)
                p.remove(Keys.TRIP_END)
            } else {
                p[Keys.TRIP_START] = minOf(start, end).toEpochDay()
                p[Keys.TRIP_END] = maxOf(start, end).toEpochDay()
            }
        }
    }

    suspend fun setFlag(flag: Flag, value: Boolean) {
        store.edit { it[Keys.flag(flag)] = value }
    }

    /** Records an alert key like "d1|2026-12-04". Returns false if it was already sent. */
    suspend fun markSentIfNew(key: String): Boolean {
        var isNew = false
        store.edit { p ->
            val existing = p[Keys.SENT] ?: emptySet()
            if (key !in existing) {
                isNew = true
                val cutoff = LocalDate.now().minusDays(7)
                val kept = existing.filter { k ->
                    runCatching { LocalDate.parse(k.substringAfter('|')) }.getOrNull()?.isAfter(cutoff) ?: false
                }.toSet()
                p[Keys.SENT] = kept + key
            }
        }
        return isNew
    }

    suspend fun lastNowAlert(): Long = store.data.first()[Keys.LAST_NOW] ?: 0L
    suspend fun lastStrongAlert(): Long = store.data.first()[Keys.LAST_STRONG] ?: 0L
    suspend fun setLastNowAlert(ms: Long) { store.edit { it[Keys.LAST_NOW] = ms } }
    suspend fun setLastStrongAlert(ms: Long) { store.edit { it[Keys.LAST_STRONG] = ms } }
}
