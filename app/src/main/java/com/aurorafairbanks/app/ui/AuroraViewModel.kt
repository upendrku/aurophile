package com.aurorafairbanks.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aurorafairbanks.app.data.Flag
import com.aurorafairbanks.app.data.ForecastRepository
import com.aurorafairbanks.app.data.Freshness
import com.aurorafairbanks.app.data.Settings
import com.aurorafairbanks.app.data.SettingsStore
import com.aurorafairbanks.app.domain.Astro
import com.aurorafairbanks.app.domain.ForecastBundle
import com.aurorafairbanks.app.widget.AuroraWidget
import com.aurorafairbanks.app.work.Scheduler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

data class UiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val bundle: ForecastBundle? = null,
    val message: String? = null,
)

class AuroraViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = ForecastRepository(app)
    private val store = SettingsStore(app)

    private val _ui = MutableStateFlow(UiState())
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    val settings: StateFlow<Settings> = store.flow.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())

    private var lastRefreshMs = 0L

    init {
        viewModelScope.launch {
            val cached = withContext(Dispatchers.IO) { repo.loadCached() }
            if (cached.nights.isNotEmpty()) _ui.update { it.copy(bundle = cached, loading = false) }
            refresh(force = false)
        }
    }

    /**
     * [force] = true (pull-to-refresh, refresh button) downloads everything. Otherwise recent data
     * is reused. The large live aurora file is only fetched when it's dark in Fairbanks.
     */
    fun refresh(force: Boolean = true) {
        if (_ui.value.refreshing) return
        viewModelScope.launch {
            _ui.update { it.copy(refreshing = true) }
            try {
                val dark = Astro.sunAltitude(Instant.now()) < -6.0
                val b = repo.refresh(
                    includeOvation = dark,
                    maxAge = if (force) Freshness.FORCE else Freshness(kpMinutes = 30, weatherMinutes = 30, ovationMinutes = 10),
                )
                lastRefreshMs = System.currentTimeMillis()
                _ui.update {
                    it.copy(
                        bundle = b, loading = false, refreshing = false,
                        message = if (b.errors.isEmpty()) null else "Couldn't update ${b.errors.joinToString()}. Showing the latest saved data.",
                    )
                }
                AuroraWidget.refreshAll(getApplication())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.update {
                    it.copy(
                        loading = false, refreshing = false,
                        message = if (it.bundle == null) "No connection, and no saved forecast yet. Pull down to try again."
                        else "You're offline. Showing the last saved forecast.",
                    )
                }
            }
        }
    }

    /** Re-fetch when the app comes back to the foreground after 10+ minutes. */
    fun refreshIfStale() {
        if (System.currentTimeMillis() - lastRefreshMs > 10 * 60 * 1000L) refresh(force = false)
    }

    fun setTrip(start: LocalDate?, end: LocalDate?) {
        viewModelScope.launch {
            store.setTrip(start, end)
            Scheduler.apply(getApplication(), store.current())
            Scheduler.checkNow(getApplication())
        }
    }

    fun setFlag(flag: Flag, value: Boolean) {
        viewModelScope.launch { store.setFlag(flag, value) }
    }
}
