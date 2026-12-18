package com.voltcore.app.data

import android.content.Context

data class AppSettings(
    val darkTheme: Boolean = true,
    val alarmEnabled: Boolean = true,
    val chargeLimitPct: Int = 80,
    val heatAlertEnabled: Boolean = true,
    val heatLimitC: Int = 41,
    val liveNotifEnabled: Boolean = true,
    val manualCapacityMah: Int = 0 // 0 = Auto detect
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("voltcore_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        darkTheme = prefs.getBoolean("dark_theme", true),
        alarmEnabled = prefs.getBoolean("alarm_enabled", true),
        chargeLimitPct = prefs.getInt("charge_limit_pct", 80).coerceIn(60, 100),
        heatAlertEnabled = prefs.getBoolean("heat_alert_enabled", true),
        heatLimitC = prefs.getInt("heat_limit_c", 41).coerceIn(36, 48),
        liveNotifEnabled = prefs.getBoolean("live_notif_enabled", true),
        manualCapacityMah = prefs.getInt("manual_capacity_mah", 0)
    )

    fun save(s: AppSettings) {
        prefs.edit()
            .putBoolean("dark_theme", s.darkTheme)
            .putBoolean("alarm_enabled", s.alarmEnabled)
            .putInt("charge_limit_pct", s.chargeLimitPct)
            .putBoolean("heat_alert_enabled", s.heatAlertEnabled)
            .putInt("heat_limit_c", s.heatLimitC)
            .putBoolean("live_notif_enabled", s.liveNotifEnabled)
            .putInt("manual_capacity_mah", s.manualCapacityMah)
            .apply()
    }
}
