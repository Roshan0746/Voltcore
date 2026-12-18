package com.voltcore.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.voltcore.app.MainActivity
import com.voltcore.app.R
import com.voltcore.app.data.BatteryReader
import com.voltcore.app.data.SettingsStore
import java.util.Locale

class VoltCoreWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) {
            updateWidget(context, appWidgetManager, id)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, VoltCoreWidgetProvider::class.java))
            for (id in ids) {
                updateWidget(context, manager, id)
            }
        }
    }

    private fun updateWidget(context: Context, manager: AppWidgetManager, id: Int) {
        val settings = SettingsStore(context).load()
        val data = BatteryReader(context).read(settings.manualCapacityMah)
        val accent = if (data.isCharging) Color.parseColor("#F59E0B") else Color.parseColor("#6366F1")

        val views = RemoteViews(context.packageName, R.layout.widget_voltcore)
        views.setTextViewText(R.id.widget_status, data.statusText)
        views.setTextColor(R.id.widget_status, accent)
        views.setTextViewText(R.id.widget_power, String.format(Locale.US, "%.2f W", data.powerWatts))
        views.setTextColor(R.id.widget_power, accent)
        views.setTextViewText(R.id.widget_sub, String.format(Locale.US, "%d mA • %.2f V", data.currentMa, data.voltageMv / 1000f))
        views.setTextViewText(R.id.widget_level, "${data.levelPercent}%")
        views.setProgressBar(R.id.widget_progress, 100, data.levelPercent, false)
        views.setTextViewText(R.id.widget_temp_chip, String.format(Locale.US, "%.1f°C • %s", data.tempC, data.thermalLabel))
        views.setTextViewText(R.id.widget_eta_chip, data.etaText)

        val refreshIntent = Intent(context, VoltCoreWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPi = PendingIntent.getBroadcast(
            context,
            0,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)

        val openPi = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openPi)

        manager.updateAppWidget(id, views)
    }

    companion object {
        const val ACTION_REFRESH = "com.voltcore.app.ACTION_REFRESH_WIDGET"
    }
}
