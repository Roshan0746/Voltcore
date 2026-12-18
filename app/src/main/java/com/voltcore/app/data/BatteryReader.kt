package com.voltcore.app.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import kotlin.math.abs

class BatteryReader(private val context: Context) {

    private val recentCurrentMa = ArrayDeque<Int>()

    fun read(manualCapacityMah: Int = 0): BatteryTelemetry {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val rawCurrentUa = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val currentMa = if (abs(rawCurrentUa) > 20_000) rawCurrentUa / 1000 else rawCurrentUa
        val voltageMv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0
        val tempC = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)?.ifBlank { "Li-ion" } ?: "Li-ion"

        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val healthCode = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN

        val healthText = when (healthCode) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Warm"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Weak"
            else -> "Normal"
        }

        val thermalLabel = when {
            tempC < 30f -> "Cool"
            tempC < 38f -> "Normal"
            tempC < 41f -> "Warm"
            else -> "Hot"
        }

        val absMa = abs(currentMa)
        val powerW = (absMa * voltageMv) / 1_000_000f

        val chargerType = when {
            !isCharging -> "On Battery"
            plugged == BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            plugged == BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            powerW >= 24f -> "Super Fast"
            powerW >= 14f -> "Fast Charge"
            else -> "AC Charger"
        }

        val cycleCount = intent?.getIntExtra("android.os.extra.CYCLE_COUNT", -1)?.takeIf { it >= 0 }

        // Auto-detect full capacity via CHARGE_COUNTER (µAh) if manual override is not set
        val (effectiveCap, capSource) = resolveCapacity(bm, pct, manualCapacityMah)

        // Moving average current for smoother ETA & %/h
        if (absMa > 0) {
            recentCurrentMa.addLast(absMa)
            if (recentCurrentMa.size > 15) recentCurrentMa.removeFirst()
        }
        val smoothMa = if (recentCurrentMa.isNotEmpty()) {
            recentCurrentMa.average().toInt().coerceAtLeast(1)
        } else {
            absMa
        }

        val ratePctHr = if (effectiveCap > 0 && smoothMa > 0) {
            (smoothMa.toFloat() / effectiveCap.toFloat()) * 100f
        } else 0f

        val etaText = estimateEta(pct, isCharging, smoothMa, effectiveCap)

        return BatteryTelemetry(
            levelPercent = pct,
            isCharging = isCharging,
            powerWatts = powerW,
            currentMa = absMa,
            voltageMv = voltageMv,
            tempC = tempC,
            thermalLabel = thermalLabel,
            statusText = if (isCharging) "Charging" else "In Use",
            chargerType = chargerType,
            healthText = healthText,
            technology = tech,
            chargeCycles = cycleCount,
            effectiveCapacityMah = effectiveCap,
            capacitySource = capSource,
            ratePctPerHour = ratePctHr,
            etaText = etaText
        )
    }

    private fun resolveCapacity(bm: BatteryManager, pct: Int, manualMah: Int): Pair<Int, String> {
        if (manualMah in 2000..10000) {
            return manualMah to "Custom"
        }
        val chargeCounterUah = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        if (chargeCounterUah > 0 && pct in 5..100) {
            val remainingMah = chargeCounterUah / 1000f
            val detected = ((remainingMah / pct) * 100f).toInt()
            if (detected in 2000..9000) {
                return detected to "Auto"
            }
        }
        return 5000 to "Default"
    }

    private fun estimateEta(pct: Int, isCharging: Boolean, smoothMa: Int, capacityMah: Int): String {
        if (smoothMa < 40) return if (isCharging) "Almost full" else "Standby"
        val cap = capacityMah.coerceAtLeast(2500).toFloat()
        return if (isCharging) {
            if (pct >= 100) return "Fully Charged"
            val remainingMah = cap * ((100 - pct) / 100f)
            val mins = ((remainingMah / smoothMa) * 60f).toInt().coerceAtLeast(1)
            if (mins >= 60) "Full in ~${mins / 60}h ${mins % 60}m" else "Full in ~$mins min"
        } else {
            val remainingMah = cap * (pct / 100f)
            val mins = ((remainingMah / smoothMa) * 60f).toInt().coerceAtLeast(1)
            if (mins >= 60) "~${mins / 60}h ${mins % 60}m left" else "~$mins min left"
        }
    }
}
