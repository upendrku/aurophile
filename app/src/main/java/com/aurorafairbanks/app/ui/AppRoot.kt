package com.aurorafairbanks.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurorafairbanks.app.domain.Fairbanks
import com.aurorafairbanks.app.ui.screens.ForecastScreen
import com.aurorafairbanks.app.ui.screens.NightDetailScreen
import com.aurorafairbanks.app.ui.screens.PhotoScreen
import com.aurorafairbanks.app.ui.screens.SettingsScreen
import com.aurorafairbanks.app.ui.screens.SpotsScreen
import com.aurorafairbanks.app.ui.screens.TonightScreen
import com.aurorafairbanks.app.ui.components.AuroraSky
import com.aurorafairbanks.app.ui.theme.LocalPalette
import kotlinx.coroutines.delay

enum class Tab(val label: String, val title: String, val icon: ImageVector) {
    TONIGHT("Tonight", "Aurora Chaser", Icons.Rounded.NightsStay),
    FORECAST("3 Nights", "Next 3 nights", Icons.Rounded.CalendarMonth),
    SPOTS("Spots", "Viewing spots", Icons.Rounded.Place),
    PHOTO("Photo", "Photo helper", Icons.Rounded.PhotoCamera),
    SETTINGS("Settings", "Trip & alerts", Icons.Rounded.Settings),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot(vm: AuroraViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val p = LocalPalette.current

    var tab by rememberSaveable { mutableStateOf(Tab.TONIGHT) }
    var detailEpochDay by rememberSaveable { mutableStateOf<Long?>(null) }
    val detailNight = detailEpochDay?.let { d -> ui.bundle?.nights?.firstOrNull { it.date.toEpochDay() == d } }

    BackHandler(enabled = detailNight != null) { detailEpochDay = null }
    BackHandler(enabled = detailNight == null && tab != Tab.TONIGHT) { tab = Tab.TONIGHT }

    // Live Alaska clock in the top bar, so times are never ambiguous when you're traveling.
    val clock by produceState(initialValue = Fairbanks.now()) {
        while (true) {
            value = Fairbanks.now()
            delay(30_000)
        }
    }
    LaunchedEffect(tab) { if (tab != Tab.FORECAST) detailEpochDay = null }

    Box(Modifier.fillMaxSize().background(p.bg)) {
        AuroraSky(Modifier.fillMaxSize(), intensity = if (tab == Tab.TONIGHT) 1f else 0.6f, animated = settings.animatedSky)
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = p.text,
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                detailNight?.let { Fairbanks.nightLabel(it.date) } ?: tab.title,
                                style = MaterialTheme.typography.titleLarge, color = p.text,
                            )
                            Text(
                                "Fairbanks · ${Fairbanks.time(clock)} ${Fairbanks.zoneAbbrev(clock)}",
                                style = MaterialTheme.typography.labelMedium, color = p.textDim,
                            )
                        }
                    },
                    navigationIcon = {
                        if (detailNight != null) {
                            IconButton(onClick = { detailEpochDay = null }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = p.text)
                            }
                        }
                    },
                    actions = {
                        if (tab == Tab.TONIGHT || tab == Tab.FORECAST) {
                            IconButton(onClick = { vm.refresh() }) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = p.textDim)
                            }
                        }
                        IconButton(onClick = { vm.setFlag(com.aurorafairbanks.app.data.Flag.RED_MODE, !settings.redMode) }) {
                            Icon(
                                Icons.Rounded.Visibility,
                                contentDescription = if (settings.redMode) "Turn off night vision" else "Turn on night vision",
                                tint = if (settings.redMode) p.green else p.textDim,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = p.bg.copy(alpha = 0.9f),
                    ),
                )
            },
            bottomBar = {
                NavigationBar(containerColor = p.bg.copy(alpha = 0.88f), contentColor = p.text) {
                    Tab.entries.forEach { t ->
                        NavigationBarItem(
                            selected = tab == t,
                            onClick = { tab = t; detailEpochDay = null },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(t.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = p.bg,
                                selectedTextColor = p.text,
                                indicatorColor = p.green,
                                unselectedIconColor = p.textDim,
                                unselectedTextColor = p.textDim,
                            ),
                        )
                    }
                }
            },
        ) { scaffoldPadding ->
            val screenKey = detailNight?.let { "night-${it.date}" } ?: tab.name
            // Every screen starts below the see-through title bar and is clipped there,
            // so scrolling content never slides under the title.
            val padding = PaddingValues(bottom = scaffoldPadding.calculateBottomPadding())
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(top = scaffoldPadding.calculateTopPadding())
                    .clipToBounds(),
            ) {
            Crossfade(targetState = screenKey, animationSpec = tween(220), label = "screen") { key ->
                val night = ui.bundle?.nights?.firstOrNull { "night-${it.date}" == key }
                when {
                    night != null -> NightDetailScreen(night, padding)
                    key == Tab.TONIGHT.name -> TonightScreen(
                        ui = ui, settings = settings, padding = padding,
                        onRefresh = vm::refresh,
                        onOpenNight = { n -> tab = Tab.FORECAST; detailEpochDay = n.date.toEpochDay() },
                        onOpenPhoto = { tab = Tab.PHOTO },
                        onOpenSettings = { tab = Tab.SETTINGS },
                    )
                    key == Tab.FORECAST.name -> ForecastScreen(ui, settings, padding) { n -> detailEpochDay = n.date.toEpochDay() }
                    key == Tab.SPOTS.name -> SpotsScreen(ui.bundle?.tonight, padding)
                    key == Tab.PHOTO.name -> PhotoScreen(ui.bundle?.tonight, padding)
                    else -> SettingsScreen(settings, padding, onSetTrip = vm::setTrip, onFlag = vm::setFlag)
                }
            }
            }
        }
    }
}
