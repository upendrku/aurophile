package com.aurorafairbanks.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aurorafairbanks.app.data.Settings
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.domain.ForecastBundle
import com.aurorafairbanks.app.domain.NightForecast
import com.aurorafairbanks.app.domain.Nowcast
import com.aurorafairbanks.app.domain.PhotoAdvisor
import com.aurorafairbanks.app.domain.ViewingModel
import com.aurorafairbanks.app.ui.UiState
import com.aurorafairbanks.app.ui.components.ChanceRing
import com.aurorafairbanks.app.ui.components.FactorTile
import com.aurorafairbanks.app.ui.components.GlassCard
import com.aurorafairbanks.app.ui.components.HourlyBars
import com.aurorafairbanks.app.ui.components.Pill
import com.aurorafairbanks.app.ui.components.SectionLabel
import com.aurorafairbanks.app.ui.components.chanceColor
import com.aurorafairbanks.app.ui.theme.LocalPalette
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TonightScreen(
    ui: UiState,
    settings: Settings,
    padding: PaddingValues,
    onRefresh: () -> Unit,
    onOpenNight: (NightForecast) -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = ui.refreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize().padding(top = padding.calculateTopPadding()),
    ) {
        val bundle = ui.bundle
        val night = bundle?.tonight
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = padding.calculateBottomPadding() + 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (bundle == null || night == null) {
                item { EmptyState(ui, onRefresh) }
                return@LazyColumn
            }
            item { TripBanner(settings, onOpenSettings) }
            item { Hero(night) }
            bundle.nowcast?.takeIf { it.isDark }?.let { nc -> item { NowCard(nc) } }
            item { FactorGrid(night) }
            item {
                GlassCard(onClick = { onOpenNight(night) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("Tonight hour by hour", Modifier.weight(1f))
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Details", tint = LocalPalette.current.textDim)
                    }
                    Spacer(Modifier.height(14.dp))
                    HourlyBars(night.darkHours)
                }
            }
            item { PhotoTeaser(night, onOpenPhoto) }
            item { Footer(bundle, ui.message) }
        }
    }
}

@Composable
private fun EmptyState(ui: UiState, onRefresh: () -> Unit) {
    val p = LocalPalette.current
    Column(
        Modifier.fillMaxWidth().padding(top = 120.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (ui.loading || ui.refreshing) {
            CircularProgressIndicator(color = p.green)
            Spacer(Modifier.height(16.dp))
            Text("Reading the sky over Fairbanks…", color = p.textDim)
        } else {
            Text(ui.message ?: "No forecast yet.", color = p.text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRefresh) { Text("Try again") }
        }
    }
}

@Composable
fun TripBanner(settings: Settings, onOpenSettings: () -> Unit) {
    val p = LocalPalette.current
    val today = Fairbanks.nightDateOf(Fairbanks.now())
    val (text, color) = tripStatus(settings, today, p.textDim, p.green, p.teal)
    GlassCard(onClick = onOpenSettings) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.FlightTakeoff, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = p.text, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.textDim)
        }
    }
}

private fun <C> tripStatus(s: Settings, today: LocalDate, dim: C, live: C, soon: C): Pair<String, C> {
    val start = s.tripStart
    val end = s.tripEnd
    if (start == null || end == null) return "Set your trip dates to turn on aurora alerts" to dim
    val nights = ChronoUnit.DAYS.between(start, end).toInt() + 1
    return when {
        today.isBefore(start) -> {
            val days = ChronoUnit.DAYS.between(today, start)
            val alertsNote = if (days <= 2) "Alerts are on" else "Alerts start 3 days before"
            "Trip starts in $days day${if (days == 1L) "" else "s"} (${Fairbanks.day(start)}). $alertsNote." to soon
        }
        today.isAfter(end) -> "Your trip has ended. Set new dates for alerts." to dim
        else -> "Night ${ChronoUnit.DAYS.between(start, today) + 1} of $nights in Fairbanks. Alerts are on." to live
    }
}

@Composable
private fun Hero(night: NightForecast) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        SectionLabel(Fairbanks.day(night.date))
        Spacer(Modifier.height(10.dp))
        ChanceRing(night.chance, diameter = 236.dp, caption = "viewing chance")
        Spacer(Modifier.height(6.dp))
        Text("${ViewingModel.chanceLabel(night.chance)} night", style = MaterialTheme.typography.headlineMedium, color = p.text)
        Spacer(Modifier.height(4.dp))
        val best = night.bestStart
        Text(
            if (best != null) "Best ${Fairbanks.window(best, night.bestEnd)} ${Fairbanks.zoneAbbrev(best)}" else "Not dark or clear enough for a best window",
            style = MaterialTheme.typography.bodyLarge, color = p.textDim,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(night.confidence.label, color = p.teal)
            if (night.kpExtended) Pill("Beyond NOAA's 3-day range", color = p.violet)
        }
    }
}

@Composable
private fun NowCard(nc: Nowcast) {
    val p = LocalPalette.current
    val c = chanceColor(p, nc.chance)
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Pill("Right now", color = c, icon = Icons.Rounded.AutoAwesome)
            Spacer(Modifier.weight(1f))
            Text(Fairbanks.time(nc.time), style = MaterialTheme.typography.labelMedium, color = p.textDim)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text("${nc.chance}%", style = MaterialTheme.typography.displayLarge, color = c)
            Spacer(Modifier.width(12.dp))
            Text(
                if (nc.chance >= Fairbanks.ALERT_THRESHOLD) "Worth stepping outside" else "Quiet for now",
                style = MaterialTheme.typography.titleMedium, color = p.text, modifier = Modifier.padding(bottom = 12.dp),
            )
        }
        val bits = buildList {
            nc.cloud?.let { add("Clouds ${it.roundToInt()}%") }
            nc.ovationProbability?.let { add("OVATION ${it.roundToInt()}") }
            nc.kp?.let { add("Kp ${ViewingModel.formatKp(it)}") }
            add("Moon ${(nc.moonIllum * 100).roundToInt()}%${if (nc.moonAlt > 0) " up" else " down"}")
        }
        Text(bits.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = p.textDim)
        Text("Source: ${nc.source}", style = MaterialTheme.typography.bodySmall, color = p.textDim)
    }
}

@Composable
private fun FactorGrid(night: NightForecast) {
    val p = LocalPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FactorTile(
                Icons.Rounded.Bolt, "Aurora activity", "Kp ${ViewingModel.formatKp(night.maxKp)}",
                "${ViewingModel.kpLabel(night.maxKp)} at its peak", Modifier.weight(1f), accent = p.green,
            )
            FactorTile(
                Icons.Rounded.Cloud, "Clouds after dark", night.avgCloud?.let { "$it%" } ?: "–",
                ViewingModel.cloudLabel(night.avgCloud), Modifier.weight(1f), accent = p.teal,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FactorTile(
                Icons.Rounded.DarkMode, "Dark from", night.darkStart?.let { Fairbanks.time(it) } ?: "No full dark",
                night.darkEnd?.let { "until ${Fairbanks.time(it)}" } ?: "Twilight all night", Modifier.weight(1f), accent = p.violet,
            )
            FactorTile(
                Icons.Rounded.Bedtime, "Moon", "${(night.moonIllum * 100).roundToInt()}%",
                "${night.moonPhaseName}, ${if (night.moonUpDuringBest) "up" else "down"} at best time", Modifier.weight(1f), accent = p.violet,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FactorTile(
                Icons.Rounded.Thermostat, "Feels like", night.minFeelsF?.let { "$it°F" } ?: "–",
                "Coldest dark hour", Modifier.weight(1f), accent = p.teal,
            )
            val peak = night.peakHour
            FactorTile(
                Icons.Rounded.Schedule, "Peak hour", peak?.let { Fairbanks.hour(it.time) } ?: "–",
                peak?.let { "${it.percent}% chance that hour" } ?: "No peak tonight", Modifier.weight(1f), accent = p.green,
            )
        }
    }
}

@Composable
private fun PhotoTeaser(night: NightForecast, onOpenPhoto: () -> Unit) {
    val p = LocalPalette.current
    val advice = PhotoAdvisor.advise(night.maxKp, night.moonIllum, night.moonUpDuringBest, night.minFeelsF)
    GlassCard(onClick = onOpenPhoto) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = p.pink)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Camera settings for tonight", style = MaterialTheme.typography.titleMedium, color = p.text)
                Text("${advice.iso} · ${advice.shutter} · ${advice.whiteBalance}", style = MaterialTheme.typography.bodyMedium, color = p.textDim)
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = p.textDim)
        }
    }
}

@Composable
fun Footer(bundle: ForecastBundle, message: String?) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp)) {
        if (message != null) {
            Text(message, style = MaterialTheme.typography.bodySmall, color = p.pink)
            Spacer(Modifier.height(6.dp))
        }
        val updated = bundle.updatedAt?.let { Fairbanks.time(ZonedDateTime.ofInstant(it, Fairbanks.ZONE)) + " " + Fairbanks.zoneAbbrev() }
        Text(
            "Updated ${updated ?: "–"}. The viewing chance combines aurora activity (NOAA SWPC), cloud cover (Open-Meteo), darkness and moonlight. Pull down to refresh.",
            style = MaterialTheme.typography.bodySmall, color = p.textDim,
        )
    }
}
