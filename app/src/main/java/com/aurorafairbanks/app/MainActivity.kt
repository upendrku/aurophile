package com.aurorafairbanks.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aurorafairbanks.app.notify.Notifier
import com.aurorafairbanks.app.ui.AppRoot
import com.aurorafairbanks.app.ui.AuroraViewModel
import com.aurorafairbanks.app.ui.theme.AuroraTheme

class MainActivity : ComponentActivity() {
    private val vm: AuroraViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val settings by vm.settings.collectAsStateWithLifecycle()
            // Night-vision mode also dims the screen right down.
            LaunchedEffect(settings.redMode) {
                window.attributes = window.attributes.apply {
                    screenBrightness = if (settings.redMode) 0.05f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
            AuroraTheme(red = settings.redMode) {
                AppRoot(vm)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        Notifier.ensureChannels(this)
        vm.refreshIfStale()
    }
}
