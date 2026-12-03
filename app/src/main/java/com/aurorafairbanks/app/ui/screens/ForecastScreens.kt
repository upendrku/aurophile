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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aurorafairbanks.app.data.Settings
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.domain.HourScore
import com.aurorafairbanks.app.domain.NightForecast
import com.aurorafairbanks.app.domain.ViewingModel
import com.aurorafairbanks.app.ui.UiState
import com.aurorafairbanks.app.ui.components.ChanceRing
import com.aurorafairbanks.app.ui.components.GlassCard
import com.aurorafairbanks.app.ui.components.HourlyBars
import com.aurorafairbanks.app.ui.components.Pill
import com.aurorafairbanks.app.ui.components.SectionLabel
import com.aurorafairbanks.app.ui.components.chanceColor
import com.aurorafairbanks.app.ui.theme.LocalPalette
import kotlin.math.roundToInt

@Composable
fun ForecastScreen(ui: UiState, settings: Settings, padding: PaddingValues, onOpenNight: (NightForecast) -> Unit) {
    val p = LocalPalette.current
    val nights = ui.bundle?.nights.orEmpty()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = padding.calculateTopPadding() + 4.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(
                "Tap a night for the hour-by-hour breakdown. Times are Alaska time.",
                style = MaterialTheme.typography.bodyMedium, color = p.textDim,
            )
        }
        if (nights.isEmpty()) {
            item { Text("No forecast loaded yet. Pull down on Tonight to refresh.", color = p.text) }
        }
        items(nights, key = { it.date.toEpochDay() }) { night ->
            NightCard(night, isTripNight = settings.isTripNight(night.date), onClick = { onOpenNight(night) })
        }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Info, contentDescription = null, tint = p.teal)
                    Spacer(Modifier.width(8.dp))
                    Text("Why only 3 nights?", style = MaterialTheme.typography.titleMedium, color = p.text)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "NOAA's official aurora (Kp) forecast covers 3 days. Anything further out is guesswork, so this app stops there. The third night may run past NOAA's last forecast hour, and is labeled low confidence when it does.",
                    style = MaterialTheme.typography.bodyMedium, color = p.textDim,
                )
            }
        }
    }
}

@Composable
private fun NightCard(night: NightForecast, isTripNight: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    GlassCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChanceRing(night.chance, diameter = 96.dp, stroke = 9.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(Fairbanks.nightLabel(night.date), style = MaterialTheme.typography.titleLarge, color = p.text)
                Text(Fairbanks.day(night.date), style = MaterialTheme.typography.bodyMedium, color = p.textDim)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (night.bestStart != null) "Best ${Fairbanks.window(night.bestStart, night.bestEnd)}" else "No good window",
                    style = MaterialTheme.typography.bodyLarge, color = chanceColor(p, night.chance),
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("Kp ${ViewingModel.formatKp(night.maxKp)}", color = p.green, icon = Icons.Rounded.Bolt)
            Pill(night.avgCloud?.let { "$it%" } ?: "–", color = p.teal, icon = Icons.Rounded.Cloud)
            Pill("${(night.moonIllum * 100).roundToInt()}%", color = p.violet, icon = Icons.Rounded.Bedtime)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(night.confidence.label)
            if (isTripNight) Pill("Trip night", color = p.green)
        }
    }
}

@Composable
fun NightDetailScreen(night: NightForecast, padding: PaddingValues) {
    val p = LocalPalette.current
    val hours = night.darkHours
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = padding.calculateTopPadding() + 4.dp,
            bottom = padding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                SectionLabel(Fairbanks.day(night.date))
                Spacer(Modifier.height(8.dp))
                ChanceRing(night.chance, diameter = 200.dp, stroke = 14.dp, caption = ViewingModel.chanceLabel(night.chance))
                Spacer(Modifier.height(6.dp))
                Text(
                    if (night.bestStart != null) "Best ${Fairbanks.window(night.bestStart, night.bestEnd)} ${Fairbanks.zoneAbbrev(night.bestStart)}" else "No good window",
                    style = MaterialTheme.typography.titleMedium, color = p.text,
                )
                Spacer(Modifier.height(8.dp))
                Pill(night.confidence.label, color = p.teal)
            }
        }
        item {
            GlassCard {
                SectionLabel("Chance by hour")
                Spacer(Modifier.height(14.dp))
                HourlyBars(hours, height = 170.dp)
            }
        }
        item {
            GlassCard {
                Row {
                    HeaderCell("Time", 1.2f)
                    HeaderCell("Chance", 1.1f)
                    HeaderCell("Kp", 0.8f)
                    HeaderCell("Clouds", 1f)
                    HeaderCell("Moon", 0.9f)
                    HeaderCell("Feels", 0.9f)
                }
                Spacer(Modifier.height(6.dp))
                hours.forEachIndexed { i, h ->
                    if (i > 0) HorizontalDivider(color = p.outline)
                    HourRow(h)
                }
                if (hours.isEmpty()) Text("No dark hours this night.", color = p.textDim)
            }
        }
        item {
            GlassCard {
                Text("How the chance is worked out", style = MaterialTheme.typography.titleMedium, color = p.text)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Each hour multiplies five things: how active the aurora is (NOAA's Kp forecast), how clear the sky is (Open-Meteo, with thin high cloud counting for less), how dark it is (sun position), how bright the moon is if it's up, and the time of night (activity peaks around 12:30 AM in Fairbanks). The night's score is its best two-hour stretch.",
                    style = MaterialTheme.typography.bodyMedium, color = p.textDim,
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderCell(text: String, weight: Float) {
    Text(
        text, modifier = Modifier.weight(weight), style = MaterialTheme.typography.labelMedium,
        color = LocalPalette.current.textDim, textAlign = TextAlign.Start, maxLines = 1,
    )
}

@Composable
private fun HourRow(h: HourScore) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(Fairbanks.hour(h.time), Modifier.weight(1.2f), color = p.text, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
        Text("${h.percent}%", Modifier.weight(1.1f), color = chanceColor(p, h.percent), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(ViewingModel.formatKp(h.kp), Modifier.weight(0.8f), color = p.textDim, style = MaterialTheme.typography.bodyMedium)
        Text(h.cloud?.let { "${it.roundToInt()}%" } ?: "–", Modifier.weight(1f), color = p.textDim, style = MaterialTheme.typography.bodyMedium)
        Text(if (h.moonAlt > 0) "Up" else "Down", Modifier.weight(0.9f), color = p.textDim, style = MaterialTheme.typography.bodyMedium)
        Text(h.feelsF?.let { "${it.roundToInt()}°" } ?: "–", Modifier.weight(0.9f), color = p.textDim, style = MaterialTheme.typography.bodyMedium)
    }
}
