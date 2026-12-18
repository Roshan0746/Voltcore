package com.voltcore.app.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import com.voltcore.app.data.BatteryReader
import com.voltcore.app.data.ChargeSession
import com.voltcore.app.data.CurrentSessionSnapshot
import com.voltcore.app.data.SessionStore
import com.voltcore.app.data.SettingsStore
import com.voltcore.app.data.TelemetryRepository
import com.voltcore.app.utils.AlertNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PowerMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var reader: BatteryReader
    private lateinit var settingsStore: SettingsStore
    private lateinit var sessionStore: SessionStore
    private lateinit var notifier: AlertNotifier
    private lateinit var powerManager: PowerManager

    private var alarmTriggered = false
    private var heatTriggered = false

    private var sessionActive = false
    private var sessStartMs = 0L
    private var sessStartPct = 0
    private var sessMaxW = 0f
    private var sessMaxMa = 0
    private var sessSumW = 0f
    private var sessCount = 0
    private var sessOffScreenCount = 0
    private var sessType = "Charger"

    override fun onCreate() {
        super.onCreate()
        reader = BatteryReader(applicationContext)
        settingsStore = SettingsStore(applicationContext)
        sessionStore = SessionStore(applicationContext)
        notifier = AlertNotifier(applicationContext)
        powerManager = getSystemService(POWER_SERVICE) as PowerManager

        val initial = reader.read(settingsStore.load().manualCapacityMah)
        val notif = notifier.buildLiveNotification(
            watts = initial.powerWatts,
            tempC = initial.tempC,
            levelPct = initial.levelPercent,
            eta = initial.etaText,
            isCharging = initial.isCharging
        )
        startForeground(AlertNotifier.LIVE_ID, notif)

        scope.launch {
            while (isActive) {
                tick()
                val screenOn = powerManager.isInteractive
                // Slightly lighter polling when screen is off while still catching peaks reliably
                delay(if (screenOn) 1000L else 2500L)
            }
        }
    }

    private fun tick() {
        val s = settingsStore.load()
        val data = reader.read(s.manualCapacityMah)
        val screenOn = powerManager.isInteractive

        TelemetryRepository.publishTelemetry(data, screenOn)

        // Update persistent foreground notification
        val subLine = if (sessionActive && data.isCharging) {
            String.format(Locale.US, "Max %.1f W • %d mA • %s", sessMaxW, sessMaxMa, data.etaText)
        } else {
            data.etaText
        }
        notifier.updateLiveNotification(
            watts = data.powerWatts,
            tempC = data.tempC,
            levelPct = data.levelPercent,
            eta = subLine,
            isCharging = data.isCharging,
            enabled = s.liveNotifEnabled
        )

        // Charge limit alarm
        if (s.alarmEnabled && data.isCharging && data.levelPercent >= s.chargeLimitPct) {
            if (!alarmTriggered) {
                alarmTriggered = true
                notifier.sendAlert(
                    AlertNotifier.LIMIT_ID,
                    "Charge Limit Reached (${data.levelPercent}%)",
                    "Unplug charger to protect battery health."
                )
            }
        } else if (!data.isCharging || data.levelPercent < s.chargeLimitPct - 2) {
            alarmTriggered = false
        }

        // High temp alert
        if (s.heatAlertEnabled && data.tempC >= s.heatLimitC) {
            if (!heatTriggered) {
                heatTriggered = true
                notifier.sendAlert(
                    AlertNotifier.TEMP_ID,
                    String.format(Locale.US, "High Battery Temp (%.1f°C)", data.tempC),
                    "Pause heavy usage or unplug to cool down."
                )
            }
        } else if (data.tempC < s.heatLimitC - 1.5f) {
            heatTriggered = false
        }

        // Current charging session peak tracker (runs even when screen is off)
        if (data.isCharging && !sessionActive) {
            sessionActive = true
            sessStartMs = System.currentTimeMillis()
            sessStartPct = data.levelPercent
            sessMaxW = data.powerWatts
            sessMaxMa = data.currentMa
            sessSumW = data.powerWatts
            sessCount = 1
            sessOffScreenCount = if (screenOn) 0 else 1
            sessType = data.chargerType
        } else if (data.isCharging && sessionActive) {
            if (data.powerWatts > sessMaxW) sessMaxW = data.powerWatts
            if (data.currentMa > sessMaxMa) sessMaxMa = data.currentMa
            sessSumW += data.powerWatts
            sessCount += 1
            if (!screenOn) sessOffScreenCount += 1
            sessType = data.chargerType
        } else if (!data.isCharging && sessionActive) {
            sessionActive = false
            val durMin = ((System.currentTimeMillis() - sessStartMs) / 60000L).toInt().coerceAtLeast(1)
            val ts = SimpleDateFormat("dd MMM, hh:mm a", Locale.US).format(Date())
            val existing = sessionStore.loadSessions().toMutableList()
            val entry = ChargeSession(
                id = System.currentTimeMillis(),
                timestampText = ts,
                chargerType = sessType,
                tag = "Untagged",
                startPct = sessStartPct,
                endPct = data.levelPercent,
                peakWatts = sessMaxW,
                maxCurrentMa = sessMaxMa,
                avgWatts = if (sessCount > 0) sessSumW / sessCount else 0f,
                durationMin = durMin,
                offScreenSamples = sessOffScreenCount
            )
            existing.add(0, entry)
            sessionStore.saveSessions(existing.take(25))
            TelemetryRepository.notifySessionsUpdated()
        }

        TelemetryRepository.publishSession(
            if (sessionActive) {
                CurrentSessionSnapshot(
                    active = true,
                    startTimeMs = sessStartMs,
                    startPct = sessStartPct,
                    currentPct = data.levelPercent,
                    maxWatts = sessMaxW,
                    maxCurrentMa = sessMaxMa,
                    avgWatts = if (sessCount > 0) sessSumW / sessCount else 0f,
                    sampleCount = sessCount,
                    offScreenSamples = sessOffScreenCount,
                    chargerType = sessType
                )
            } else {
                CurrentSessionSnapshot(active = false)
            }
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
