package com.voltcore.app.data

data class BatterySample(
    val timestampMs: Long,
    val powerWatts: Float,
    val currentMa: Int,
    val voltageMv: Int,
    val tempC: Float,
    val isCharging: Boolean,
    val screenOn: Boolean = true
)

data class CurrentSessionSnapshot(
    val active: Boolean = false,
    val startTimeMs: Long = 0L,
    val startPct: Int = 0,
    val currentPct: Int = 0,
    val maxWatts: Float = 0f,
    val maxCurrentMa: Int = 0,
    val avgWatts: Float = 0f,
    val sampleCount: Int = 0,
    val offScreenSamples: Int = 0,
    val chargerType: String = "Charger"
)

data class ChargeSession(
    val id: Long,
    val timestampText: String,
    val chargerType: String,
    val tag: String,
    val startPct: Int,
    val endPct: Int,
    val peakWatts: Float,
    val maxCurrentMa: Int = 0,
    val avgWatts: Float,
    val durationMin: Int,
    val offScreenSamples: Int = 0
)

data class BatteryTelemetry(
    val levelPercent: Int = 0,
    val isCharging: Boolean = false,
    val powerWatts: Float = 0f,
    val currentMa: Int = 0,
    val voltageMv: Int = 0,
    val tempC: Float = 0f,
    val thermalLabel: String = "Normal",
    val statusText: String = "In Use",
    val chargerType: String = "On Battery",
    val healthText: String = "Good",
    val technology: String = "Li-ion",
    val chargeCycles: Int? = null,
    val effectiveCapacityMah: Int = 5000,
    val capacitySource: String = "Estimated",
    val ratePctPerHour: Float = 0f,
    val etaText: String = "Calculating..."
)
