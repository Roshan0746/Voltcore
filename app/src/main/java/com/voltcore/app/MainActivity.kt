package com.voltcore.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.voltcore.app.data.SessionStore
import com.voltcore.app.data.SettingsStore
import com.voltcore.app.service.PowerMonitorService
import com.voltcore.app.ui.VoltCoreApp
import com.voltcore.app.ui.theme.VoltCoreTheme
import com.voltcore.app.utils.AlertNotifier

class MainActivity : ComponentActivity() {
    private val notifPermLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // Start foreground monitoring service so screen-off charging peaks are recorded
        val serviceIntent = Intent(this, PowerMonitorService::class.java)
        ContextCompat.startForegroundService(this, serviceIntent)

        display?.supportedModes?.maxByOrNull { it.refreshRate }?.let { mode ->
            val attrs = window.attributes
            attrs.preferredDisplayModeId = mode.modeId
            window.attributes = attrs
        }

        val sessionStore = SessionStore(applicationContext)
        val settingsStore = SettingsStore(applicationContext)
        val notifier = AlertNotifier(applicationContext)

        setContent {
            var settings by remember { mutableStateOf(settingsStore.load()) }

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !settings.darkTheme
                controller.isAppearanceLightNavigationBars = !settings.darkTheme
                val barColor = if (settings.darkTheme) Color.BLACK else Color.parseColor("#F5F6FA")
                @Suppress("DEPRECATION")
                window.statusBarColor = barColor
                @Suppress("DEPRECATION")
                window.navigationBarColor = barColor
            }

            VoltCoreTheme(darkTheme = settings.darkTheme) {
                VoltCoreApp(
                    sessionStore = sessionStore,
                    settings = settings,
                    onUpdateSettings = { updated ->
                        settings = updated
                        settingsStore.save(updated)
                    },
                    notifier = notifier
                )
            }
        }
    }
}
