package com.voltcore.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object TelemetryRepository {
    private val _telemetry = MutableStateFlow(BatteryTelemetry())
    val telemetry: StateFlow<BatteryTelemetry> = _telemetry.asStateFlow()

    private val _history = MutableStateFlow<List<BatterySample>>(emptyList())
    val history: StateFlow<List<BatterySample>> = _history.asStateFlow()

    private val _currentSession = MutableStateFlow(CurrentSessionSnapshot())
    val currentSession: StateFlow<CurrentSessionSnapshot> = _currentSession.asStateFlow()

    private val _sessionsVersion = MutableStateFlow(0)
    val sessionsVersion: StateFlow<Int> = _sessionsVersion.asStateFlow()

    private val buffer = ArrayDeque<BatterySample>()

    fun publishTelemetry(data: BatteryTelemetry, screenOn: Boolean) {
        _telemetry.value = data
        val sample = BatterySample(
            timestampMs = System.currentTimeMillis(),
            powerWatts = data.powerWatts,
            currentMa = data.currentMa,
            voltageMv = data.voltageMv,
            tempC = data.tempC,
            isCharging = data.isCharging,
            screenOn = screenOn
        )
        synchronized(buffer) {
            buffer.addLast(sample)
            if (buffer.size > 3600) buffer.removeFirst()
            _history.value = buffer.toList()
        }
    }

    fun publishSession(snapshot: CurrentSessionSnapshot) {
        _currentSession.value = snapshot
    }

    fun notifySessionsUpdated() {
        _sessionsVersion.value = _sessionsVersion.value + 1
    }
}
