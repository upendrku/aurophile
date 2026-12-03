package com.aurorafairbanks.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.aurorafairbanks.app.data.Flag
import com.aurorafairbanks.app.data.Settings
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.notify.Notifier
import com.aurorafairbanks.app.ui.components.GlassCard
import com.aurorafairbanks.app.ui.components.SectionLabel
import com.aurorafairbanks.app.ui.theme.LocalPalette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: Settings,
    padding: PaddingValues,
    onSetTrip: (LocalDate?, LocalDate?) -> Unit,
    onFlag: (Flag, Boolean) -> Unit,
) {
    val p = LocalPalette.current
    val ctx = LocalContext.current
    var showPicker by rememberSaveable { mutableStateOf(false) }
    // Bumped on resume so permission rows re-check after visiting system settings.
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { resumeTick++ }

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
            GlassCard {
                SectionLabel("Your Fairbanks trip")
                Spacer(Modifier.height(8.dp))
                val start = settings.tripStart
                val end = settings.tripEnd
                if (start != null && end != null) {
                    val nights = ChronoUnit.DAYS.between(start, end) + 1
                    Text("${Fairbanks.day(start)} – ${Fairbanks.day(end)}", style = MaterialTheme.typography.titleLarge, color = p.text)
                    Text("$nights night${if (nights == 1L) "" else "s"}. Alerts cover these nights and start 3 days before.", style = MaterialTheme.typography.bodyMedium, color = p.textDim)
                } else {
                    Text("No trip dates yet", style = MaterialTheme.typography.titleLarge, color = p.text)
                    Text("Pick your first and last night in Fairbanks to turn on alerts.", style = MaterialTheme.typography.bodyMedium, color = p.textDim)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { showPicker = true }) {
                        Icon(Icons.Rounded.Event, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (start == null) "Set trip dates" else "Change dates")
                    }
                    if (start != null) OutlinedButton(onClick = { onSetTrip(null, null) }) { Text("Clear") }
                }
            }
        }
        item {
            GlassCard {
                SectionLabel("Alerts")
                Spacer(Modifier.height(4.dp))
                Text(
                    "You'll be alerted for any night at ${Fairbanks.ALERT_THRESHOLD}% or higher.",
                    style = MaterialTheme.typography.bodyMedium, color = p.textDim,
                )
                ToggleRow("3 days ahead", "As soon as a trip night shows up in NOAA's 3-day forecast", settings.alert3Day) { onFlag(Flag.ALERT_3DAY, it) }
                ToggleRow("Day before", "After midday, Alaska time, with tomorrow night's clouds", settings.alertDayBefore) { onFlag(Flag.ALERT_DAY_BEFORE, it) }
                ToggleRow("Evening of", "A couple of hours before dark, with the latest cloud check", settings.alertEvening) { onFlag(Flag.ALERT_EVENING, it) }
                ToggleRow("Happening now", "Live check every 15 minutes while it's dark on trip nights", settings.alertNow) { onFlag(Flag.ALERT_NOW, it) }
                HorizontalDivider(color = p.outline, modifier = Modifier.padding(vertical = 6.dp))
                ToggleRow(
                    "Wake me for strong aurora",
                    "At ${Fairbanks.STRONG_THRESHOLD}%+ right now, rings like an alarm and opens full screen",
                    settings.wakeForStrong,
                ) { onFlag(Flag.WAKE_STRONG, it) }
                Text(
                    "Day-ahead alerts wait until 8 AM if they'd arrive overnight on your phone.",
                    style = MaterialTheme.typography.bodySmall, color = p.textDim,
                )
            }
        }
        item {
            // Read resumeTick so this block recomposes after returning from system settings.
            val tick = resumeTick
            GlassCard {
                SectionLabel("Permissions for reliable alerts")
                Spacer(Modifier.height(6.dp))
                key(tick) {
                    PermissionRow(
                        "Notifications", Notifier.canNotify(ctx),
                        "Needed for every alert.",
                    ) { ctx.openSafely(Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName)) }
                    PermissionRow(
                        "Full-screen alerts", Notifier.canFullScreen(ctx),
                        "Lets a strong aurora alert light up the lock screen.",
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                            ctx.openSafely(Intent(AndroidSettings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:${ctx.packageName}")))
                        }
                    }
                    PermissionRow(
                        "Ring through Do Not Disturb", Notifier.hasDndAccess(ctx),
                        "Only used for strong aurora. Find Aurophile in the list and allow it.",
                    ) { ctx.openSafely(Intent(AndroidSettings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                    PermissionRow(
                        "Unrestricted battery", isIgnoringBatteryOptimizations(ctx),
                        "Keeps the 15-minute live checks running overnight. Set Aurophile to Unrestricted.",
                    ) { ctx.openSafely(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                }
            }
        }
        item {
            GlassCard {
                SectionLabel("Display")
                ToggleRow(
                    "Red night-vision mode",
                    "Red on black and a dimmed screen, so your eyes stay adjusted outdoors",
                    settings.redMode,
                ) { onFlag(Flag.RED_MODE, it) }
                ToggleRow(
                    "Animated sky",
                    "Moving aurora background. Turn off to save battery. Always still in night-vision mode",
                    settings.animatedSky,
                ) { onFlag(Flag.ANIMATED_SKY, it) }
            }
        }
        item {
            GlassCard {
                SectionLabel("Test your alerts")
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = {
                        Notifier.post(
                            ctx, Notifier.CH_FORECAST, Notifier.ID_TEST,
                            "Test: Tonight 64% aurora chance",
                            "This is what a forecast alert looks like.",
                        )
                    }) { Text("Forecast alert") }
                    OutlinedButton(onClick = {
                        Notifier.strongAlert(ctx, 82, "Test alarm. Strong aurora alerts look and sound like this.")
                    }) { Text("Strong alarm") }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "With the screen on, Android shows the strong alarm as a banner. Lock your phone first to see the full-screen version.",
                    style = MaterialTheme.typography.bodySmall, color = p.textDim,
                )
            }
        }
        item {
            GlassCard {
                SectionLabel("About the data")
                Spacer(Modifier.height(6.dp))
                Text(
                    "Aurora activity: NOAA Space Weather Prediction Center (3-day Kp forecast and OVATION live model). Clouds and temperature: weather data by Open-Meteo.com, licensed under CC BY 4.0. Sun and moon positions are calculated on your phone. All times are Alaska time.",
                    style = MaterialTheme.typography.bodyMedium, color = p.textDim,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "Aurophile has no account, no ads and no tracking. Your trip dates and settings stay on this phone.",
                    style = MaterialTheme.typography.bodyMedium, color = p.textDim,
                )
                Row {
                    TextButton(onClick = { ctx.openSafely(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_URL))) }) { Text("Privacy policy") }
                    TextButton(onClick = { ctx.openSafely(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL))) }) { Text("Source code") }
                }
            }
        }
    }

    if (showPicker) {
        val state = rememberDateRangePickerState(
            initialSelectedStartDateMillis = settings.tripStart?.toPickerMillis(),
            initialSelectedEndDateMillis = settings.tripEnd?.toPickerMillis(),
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(
                    enabled = state.selectedStartDateMillis != null,
                    onClick = {
                        val s = state.selectedStartDateMillis?.toLocalDate()
                        val e = state.selectedEndDateMillis?.toLocalDate() ?: s
                        if (s != null && e != null) onSetTrip(s, e)
                        showPicker = false
                    },
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Cancel") } },
        ) {
            DateRangePicker(
                state = state,
                modifier = Modifier.weight(1f),
                title = { Text("First and last night in Fairbanks", modifier = Modifier.padding(start = 24.dp, top = 16.dp)) },
            )
        }
    }
}

private const val PRIVACY_URL = "https://github.com/upendrku/aurophile/blob/main/PRIVACY.md"
private const val SOURCE_URL = "https://github.com/upendrku/aurophile"

private fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
private fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

private fun isIgnoringBatteryOptimizations(ctx: Context): Boolean =
    ctx.getSystemService(PowerManager::class.java)!!.isIgnoringBatteryOptimizations(ctx.packageName)

private fun Context.openSafely(intent: Intent) {
    try {
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        startActivity(
            Intent(AndroidSettings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = p.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.textDim)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = p.bg,
                checkedTrackColor = p.green,
                uncheckedThumbColor = p.textDim,
                uncheckedTrackColor = p.surfaceHigh,
                uncheckedBorderColor = p.outline,
            ),
        )
    }
}

@Composable
private fun PermissionRow(title: String, granted: Boolean, why: String, onFix: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = if (granted) "Allowed" else "Not allowed",
            tint = if (granted) p.green else p.pink,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = p.text)
            Text(why, style = MaterialTheme.typography.bodySmall, color = p.textDim)
        }
        if (!granted) TextButton(onClick = onFix) { Text("Allow") }
    }
}
