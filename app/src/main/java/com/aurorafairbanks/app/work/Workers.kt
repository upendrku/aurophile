package com.aurorafairbanks.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aurorafairbanks.app.data.ForecastRepository
import com.aurorafairbanks.app.data.Freshness
import com.aurorafairbanks.app.data.Settings
import com.aurorafairbanks.app.data.SettingsStore
import com.aurorafairbanks.app.domain.Astro
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.widget.AuroraWidget
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Refreshes the 3-night forecast, sends forecast alerts and updates the widget. Every 6 h, or hourly near the trip. */
class ForecastWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext).current()
        // Speeds the schedule up as the trip approaches and slows it down afterwards.
        Scheduler.apply(applicationContext, settings)
        val bundle = try {
            ForecastRepository(applicationContext).refresh(
                includeOvation = false,
                maxAge = Freshness(kpMinutes = 30, weatherMinutes = 30),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
        AlertPlanner.forecastAlerts(applicationContext, bundle)
        AuroraWidget.refreshAll(applicationContext)
        return Result.success()
    }
}

/**
 * Every 15 min, only scheduled around the trip. Exits without using the network unless it's
 * a trip night and dark. Kp is re-downloaded every 3 h and clouds hourly; NOAA's large live
 * aurora file is skipped when clouds are too thick for an alert to be possible.
 */
class NowcastWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val store = SettingsStore(applicationContext)
        val s = store.current()
        val now = Fairbanks.now()
        if (!s.alertNow || !s.isTripNight(Fairbanks.nightDateOf(now))) return Result.success()
        if (Astro.sunAltitude(now.toInstant()) > -6.0) return Result.success()
        val bundle = try {
            ForecastRepository(applicationContext).refresh(
                includeOvation = true,
                maxAge = Freshness(kpMinutes = 180, weatherMinutes = 55),
                skipOvationIfCloudAtLeast = Scheduler.OVERCAST_CLOUD,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.success()
        }
        AlertPlanner.nowAlerts(applicationContext, bundle, s, store)
        AuroraWidget.refreshAll(applicationContext)
        return Result.success()
    }
}

object Scheduler {
    private const val FORECAST_WORK = "aurora-forecast"
    private const val NOWCAST_WORK = "aurora-nowcast"
    private const val PREFS = "aurora_scheduler"
    private const val KEY_PERIOD = "forecast_period_hours"

    /**
     * At 80%+ cloud the clear-sky factor stays under 0.3, so the live chance can't reach the
     * 30% alert line whatever the aurora does. No point downloading the live aurora file.
     */
    const val OVERCAST_CLOUD = 80.0

    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    data class Plan(val forecastHours: Long, val liveChecks: Boolean)

    fun plan(s: Settings, today: LocalDate): Plan {
        val start = s.tripStart
        val end = s.tripEnd
        if (start == null || end == null) return Plan(forecastHours = 6, liveChecks = false)
        val nearTrip = !today.isBefore(start.minusDays(3)) && !today.isAfter(end)
        val aroundTrip = !today.isBefore(start.minusDays(1)) && !today.isAfter(end.plusDays(1))
        return Plan(forecastHours = if (nearTrip) 1 else 6, liveChecks = aroundTrip)
    }

    fun apply(ctx: Context, s: Settings) {
        val plan = plan(s, Fairbanks.nightDateOf(Fairbanks.now()))
        val wm = WorkManager.getInstance(ctx)
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val changed = prefs.getLong(KEY_PERIOD, -1L) != plan.forecastHours
        wm.enqueueUniquePeriodicWork(
            FORECAST_WORK,
            // UPDATE swaps the interval; KEEP leaves a healthy schedule alone (and recreates a missing one).
            if (changed) ExistingPeriodicWorkPolicy.UPDATE else ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ForecastWorker>(plan.forecastHours, TimeUnit.HOURS).setConstraints(network).build(),
        )
        if (changed) prefs.edit().putLong(KEY_PERIOD, plan.forecastHours).apply()

        if (plan.liveChecks) {
            wm.enqueueUniquePeriodicWork(
                NOWCAST_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<NowcastWorker>(15, TimeUnit.MINUTES).setConstraints(network).build(),
            )
        } else {
            wm.cancelUniqueWork(NOWCAST_WORK)
        }
    }

    /** Re-runs the forecast check right away, e.g. after trip dates change. */
    fun checkNow(ctx: Context) {
        WorkManager.getInstance(ctx).enqueueUniqueWork(
            "aurora-forecast-now",
            ExistingWorkPolicy.REPLACE,
            OneTimeWorkRequestBuilder<ForecastWorker>().setConstraints(network).build(),
        )
    }
}
