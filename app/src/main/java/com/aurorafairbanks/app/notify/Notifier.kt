package com.aurorafairbanks.app.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aurorafairbanks.app.AlarmActivity
import com.aurorafairbanks.app.MainActivity
import com.aurorafairbanks.app.R

object Notifier {
    const val CH_FORECAST = "aurora_forecast"
    const val CH_NOW = "aurora_now"
    const val CH_STRONG = "aurora_strong"
    const val CH_STRONG_DND = "aurora_strong_dnd"

    const val ID_NOW = 7001
    const val ID_STRONG = 7002
    const val ID_TEST = 7003

    private fun nm(ctx: Context): NotificationManager = ctx.getSystemService(NotificationManager::class.java)!!

    fun hasDndAccess(ctx: Context): Boolean = nm(ctx).isNotificationPolicyAccessGranted

    fun canFullScreen(ctx: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) nm(ctx).canUseFullScreenIntent() else true

    fun canNotify(ctx: Context): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permitted && NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    fun ensureChannels(ctx: Context) {
        val nm = nm(ctx)
        nm.createNotificationChannel(
            NotificationChannel(CH_FORECAST, "Aurora forecast alerts", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "3-day, day-before and evening heads-ups for your Fairbanks nights"
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_NOW, "Aurora happening now", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Live alerts when the aurora is likely visible right now"
                enableVibration(true)
            }
        )
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        fun strongChannel(id: String, name: String) = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Wakes you for a strong aurora (70% or higher) during your trip"
            setSound(alarmSound, alarmAttrs)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 400, 600, 400, 600)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        nm.createNotificationChannel(strongChannel(CH_STRONG, "Strong aurora: wake me"))
        // Bypassing Do Not Disturb only sticks if the channel is created after DND access is granted.
        if (nm.isNotificationPolicyAccessGranted) {
            nm.createNotificationChannel(strongChannel(CH_STRONG_DND, "Strong aurora: wake me (through Do Not Disturb)"))
        }
    }

    private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    @SuppressLint("MissingPermission")
    fun post(
        ctx: Context,
        channel: String,
        id: Int,
        title: String,
        text: String,
        fullScreen: PendingIntent? = null,
        category: String? = null,
    ) {
        if (!canNotify(ctx)) return
        val builder = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_stat_aurora)
            .setColor(0xFF3DFFA8.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp(ctx))
            .setAutoCancel(true)
            .setPriority(if (channel == CH_FORECAST) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        category?.let { builder.setCategory(it) }
        fullScreen?.let { builder.setFullScreenIntent(it, true) }
        NotificationManagerCompat.from(ctx).notify(id, builder.build())
    }

    /** Alarm-style alert: rings as an alarm and opens a full-screen page, even on the lock screen. */
    fun strongAlert(ctx: Context, chance: Int, text: String) {
        ensureChannels(ctx)
        val channel = if (hasDndAccess(ctx)) CH_STRONG_DND else CH_STRONG
        val fullScreen = PendingIntent.getActivity(
            ctx, 1,
            Intent(ctx, AlarmActivity::class.java)
                .putExtra(AlarmActivity.EXTRA_CHANCE, chance)
                .putExtra(AlarmActivity.EXTRA_TEXT, text)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        post(
            ctx, channel, ID_STRONG,
            "Strong aurora over Fairbanks: $chance%", text,
            fullScreen = fullScreen, category = NotificationCompat.CATEGORY_ALARM,
        )
    }
}
