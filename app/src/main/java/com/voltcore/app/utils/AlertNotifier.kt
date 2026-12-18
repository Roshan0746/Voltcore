package com.voltcore.app.utils

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.voltcore.app.MainActivity
import com.voltcore.app.R
import java.util.Locale

class AlertNotifier(private val context: Context) {
    private val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    init {
        val liveCh = NotificationChannel("voltcore_live", "Live Power Status", NotificationManager.IMPORTANCE_LOW)
        liveCh.setShowBadge(false)
        val alertCh = NotificationChannel("voltcore_alerts", "Battery Alerts", NotificationManager.IMPORTANCE_HIGH)
        nm.createNotificationChannel(liveCh)
        nm.createNotificationChannel(alertCh)
    }

    fun buildLiveNotification(
        watts: Float,
        tempC: Float,
        levelPct: Int,
        eta: String,
        isCharging: Boolean
    ): Notification {
        val openPi = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val accent = if (isCharging) Color.parseColor("#F59E0B") else Color.parseColor("#6366F1")
        val customView = RemoteViews(context.packageName, R.layout.notification_voltcore).apply {
            setTextViewText(R.id.notif_watts, String.format(Locale.US, "%.2f W", watts))
            setTextColor(R.id.notif_watts, accent)
            setTextViewText(R.id.notif_temp, String.format(Locale.US, "%.1f°C", tempC))
            setTextViewText(R.id.notif_level, "$levelPct%")
            setTextViewText(R.id.notif_sub, eta)
            setTextViewText(R.id.notif_status_badge, if (isCharging) "Charging" else "In Use")
            setTextColor(R.id.notif_status_badge, accent)
        }

        return NotificationCompat.Builder(context, "voltcore_live")
            .setSmallIcon(R.drawable.ic_stat_voltcore)
            .setColor(accent)
            .setCustomContentView(customView)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setContentIntent(openPi)
            .build()
    }

    fun updateLiveNotification(
        watts: Float,
        tempC: Float,
        levelPct: Int,
        eta: String,
        isCharging: Boolean,
        enabled: Boolean
    ) {
        if (!enabled) return
        val notif = buildLiveNotification(watts, tempC, levelPct, eta, isCharging)
        try {
            nm.notify(LIVE_ID, notif)
        } catch (_: SecurityException) {}
    }

    fun sendAlert(id: Int, title: String, message: String) {
        val openPi = PendingIntent.getActivity(
            context, id, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, "voltcore_alerts")
            .setSmallIcon(R.drawable.ic_stat_voltcore)
            .setColor(Color.parseColor("#F59E0B"))
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        try {
            nm.notify(id, notif)
        } catch (_: SecurityException) {}
    }

    companion object {
        const val LIVE_ID = 1001
        const val LIMIT_ID = 1002
        const val TEMP_ID = 1003
        const val TEST_ID = 1004
    }
}
