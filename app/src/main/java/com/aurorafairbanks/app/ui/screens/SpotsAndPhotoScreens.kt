package com.aurorafairbanks.app.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Terrain
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.domain.NightForecast
import com.aurorafairbanks.app.domain.PhotoAdvisor
import com.aurorafairbanks.app.domain.Spot
import com.aurorafairbanks.app.domain.Spots
import com.aurorafairbanks.app.domain.ViewingModel
import com.aurorafairbanks.app.ui.components.GlassCard
import com.aurorafairbanks.app.ui.components.Pill
import com.aurorafairbanks.app.ui.components.SectionLabel
import com.aurorafairbanks.app.ui.theme.LocalPalette

private fun listPadding(padding: PaddingValues) = PaddingValues(
    start = 16.dp, end = 16.dp,
    top = padding.calculateTopPadding() + 4.dp,
    bottom = padding.calculateBottomPadding() + 24.dp,
)

@Composable
fun SpotsScreen(tonight: NightForecast?, padding: PaddingValues) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = listPadding(padding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (tonight != null) item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = p.green)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "Tonight ${tonight.chance}% · best ${Fairbanks.window(tonight.bestStart, tonight.bestEnd)}",
                            style = MaterialTheme.typography.titleMedium, color = p.text,
                        )
                        Text(
                            "Leave early enough to arrive before the best window.",
                            style = MaterialTheme.typography.bodyMedium, color = p.textDim,
                        )
                    }
                }
            }
        }
        items(Spots.all, key = { it.name }) { spot ->
            SpotCard(spot) {
                val uri = Uri.parse("geo:0,0?q=" + Uri.encode(spot.mapsQuery))
                try {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: ActivityNotFoundException) {
                }
            }
        }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = p.pink)
                    Spacer(Modifier.width(8.dp))
                    Text("Before you drive out", style = MaterialTheme.typography.titleMedium, color = p.text)
                }
                Spacer(Modifier.height(8.dp))
                Spots.safetyTips.forEach { Bullet(it) }
            }
        }
    }
}

@Composable
private fun SpotCard(spot: Spot, onDirections: () -> Unit) {
    val p = LocalPalette.current
    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(spot.name, style = MaterialTheme.typography.titleLarge, color = p.text)
                Text("${spot.distance} · ${spot.drive}", style = MaterialTheme.typography.bodyMedium, color = p.textDim)
            }
            spot.elevation?.let { Pill(it, color = p.violet, icon = Icons.Rounded.Terrain) }
        }
        Spacer(Modifier.height(8.dp))
        Text(spot.about, style = MaterialTheme.typography.bodyMedium, color = p.text)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                spot.tags.forEach { Pill(it) }
            }
        }
        Spacer(Modifier.height(10.dp))
        FilledTonalButton(onClick = onDirections) {
            Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Directions")
        }
    }
}

@Composable
fun Bullet(text: String, color: Color = LocalPalette.current.textDim) {
    Row(Modifier.padding(vertical = 3.dp)) {
        Text("•", color = LocalPalette.current.green, modifier = Modifier.padding(end = 8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

@Composable
fun PhotoScreen(tonight: NightForecast?, padding: PaddingValues) {
    val p = LocalPalette.current
    val advice = PhotoAdvisor.advise(
        kp = tonight?.maxKp,
        moonIllum = tonight?.moonIllum ?: 0.0,
        moonUp = tonight?.moonUpDuringBest ?: false,
        feelsF = tonight?.minFeelsF,
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = listPadding(padding),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            GlassCard {
                SectionLabel(if (tonight != null) "Tonight · Kp ${ViewingModel.formatKp(tonight.maxKp)} · moon ${(tonight.moonIllum * 100).toInt()}%" else "General starting point")
                Spacer(Modifier.height(8.dp))
                Text(advice.headline, style = MaterialTheme.typography.titleMedium, color = p.text)
            }
        }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = p.pink)
                    Spacer(Modifier.width(8.dp))
                    Text("Camera with manual mode", style = MaterialTheme.typography.titleMedium, color = p.text)
                }
                Spacer(Modifier.height(10.dp))
                SettingRow("ISO", advice.iso)
                SettingRow("Aperture", advice.aperture)
                SettingRow("Shutter", advice.shutter)
                SettingRow("White balance", advice.whiteBalance)
                SettingRow("Focus", advice.focus)
            }
        }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = p.green)
                    Spacer(Modifier.width(8.dp))
                    Text("Your Pixel 11 Pro", style = MaterialTheme.typography.titleMedium, color = p.text)
                }
                Spacer(Modifier.height(8.dp))
                advice.pixelTips.forEach { Bullet(it) }
            }
        }
        item {
            GlassCard {
                Text("In the field", style = MaterialTheme.typography.titleMedium, color = p.text)
                Spacer(Modifier.height(8.dp))
                advice.fieldTips.forEach { Bullet(it) }
            }
        }
    }
}

@Composable
private fun SettingRow(label: String, value: String) {
    val p = LocalPalette.current
    Row(Modifier.padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = p.textDim, modifier = Modifier.width(110.dp))
        Text(value, style = MaterialTheme.typography.bodyMedium, color = p.text, modifier = Modifier.weight(1f))
    }
}
