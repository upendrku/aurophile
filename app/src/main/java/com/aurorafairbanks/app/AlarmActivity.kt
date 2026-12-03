package com.aurorafairbanks.app

import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.NotificationManagerCompat
import com.aurorafairbanks.app.notify.Notifier
import com.aurorafairbanks.app.ui.screens.AlarmScreen
import com.aurorafairbanks.app.ui.theme.AuroraTheme

/** Full-screen "go outside now" page for strong aurora. Rings as an alarm for up to a minute. */
class AlarmActivity : ComponentActivity() {
    companion object {
        const val EXTRA_CHANCE = "chance"
        const val EXTRA_TEXT = "text"
        private const val RING_MS = 60_000L
    }

    private var ringtone: Ringtone? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()

        val chance = intent.getIntExtra(EXTRA_CHANCE, 0)
        val text = intent.getStringExtra(EXTRA_TEXT).orEmpty()
        startRinging()

        setContent {
            AuroraTheme(red = false) {
                AlarmScreen(
                    chance = chance,
                    text = text,
                    onOpenApp = {
                        stopRinging()
                        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        finish()
                    },
                    onDismiss = {
                        stopRinging()
                        finish()
                    },
                )
            }
        }
    }

    private fun startRinging() {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        ringtone = RingtoneManager.getRingtone(this, uri)?.apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            isLooping = true
            play()
        }
        handler.postDelayed({ stopRinging() }, RING_MS)
    }

    private fun stopRinging() {
        ringtone?.stop()
        ringtone = null
        NotificationManagerCompat.from(this).cancel(Notifier.ID_STRONG)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopRinging()
        super.onDestroy()
    }
}
