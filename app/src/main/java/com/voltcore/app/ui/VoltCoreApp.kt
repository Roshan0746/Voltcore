package com.voltcore.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltcore.app.data.*
import com.voltcore.app.ui.components.*
import com.voltcore.app.ui.theme.ElectricIndigo
import com.voltcore.app.ui.theme.WarmCitrus
import com.voltcore.app.utils.AlertNotifier
import kotlinx.coroutines.delay
import java.util.Locale

private val CHARGER_TAGS = listOf("33W PD", "65W Fast", "18W Brick", "PowerBank", "USB-C", "Car")

@Composable
fun VoltCoreApp(
    sessionStore: SessionStore,
    settings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    notifier: AlertNotifier
) {
    val haptic = LocalHapticFeedback.current
    var showSplash by remember { mutableStateOf(true) }
    var splashScaleTarget by remember { mutableFloatStateOf(0.8f) }
    val splashScale by animateFloatAsState(
        targetValue = splashScaleTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "splash_scale"
    )

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedRangeSec by remember { mutableIntStateOf(60) }
    val telemetry by TelemetryRepository.telemetry.collectAsState()
    val history by TelemetryRepository.history.collectAsState()
    val currentSession by TelemetryRepository.currentSession.collectAsState()
    val sessionsVersion by TelemetryRepository.sessionsVersion.collectAsState()

    val sessions = remember { mutableStateListOf<ChargeSession>() }
    LaunchedEffect(sessionsVersion) {
        sessions.clear()
        sessions.addAll(sessionStore.loadSessions())
    }

    var inAppToast by remember { mutableStateOf<String?>(null) }

    // Peak Record Shockwave animatable (pulses Citrus border on new Max W / Max mA)
    val shockwave = remember { Animatable(0f) }
    var lastRecordedPeakW by remember { mutableFloatStateOf(0f) }
    var lastRecordedPeakMa by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentSession.maxWatts, currentSession.maxCurrentMa, currentSession.active) {
        if (currentSession.active) {
            if (currentSession.maxWatts > lastRecordedPeakW + 0.05f || currentSession.maxCurrentMa > lastRecordedPeakMa + 15) {
                lastRecordedPeakW = currentSession.maxWatts
                lastRecordedPeakMa = currentSession.maxCurrentMa
                shockwave.snapTo(1f)
                shockwave.animateTo(0f, animationSpec = tween(700))
            }
        } else {
            lastRecordedPeakW = 0f
            lastRecordedPeakMa = 0
        }
    }

    LaunchedEffect(Unit) {
        splashScaleTarget = 1.06f
        delay(500)
        showSplash = false
    }

    LaunchedEffect(inAppToast) {
        if (inAppToast != null) {
            delay(2600)
            inAppToast = null
        }
    }

    if (showSplash) {
        OpposingGlowBackground(darkTheme = settings.darkTheme) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.scale(splashScale)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = "VoltCore",
                        tint = ElectricIndigo,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "VoltCore",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "v0.0.8",
                        fontSize = 12.sp,
                        color = WarmCitrus,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        return
    }

    val accentColor by animateColorAsState(
        targetValue = if (telemetry.isCharging) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        animationSpec = tween(400),
        label = "accent_color"
    )

    OpposingGlowBackground(darkTheme = settings.darkTheme) {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                ElasticBottomBar(
                    selectedTab = selectedTab,
                    darkTheme = settings.darkTheme,
                    onSelectTab = { selectedTab = it }
                )
            }
        ) { pad ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(pad)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(10.dp))

                // Clean Header (minimal unboxed icon)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "VoltCore",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${telemetry.statusText} • ${telemetry.etaText}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = accentColor
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdateSettings(settings.copy(darkTheme = !settings.darkTheme))
                        }
                    ) {
                        Icon(
                            imageVector = if (settings.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle Theme",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                // In-app slide-down toast
                AnimatedVisibility(
                    visible = inAppToast != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = accentColor.copy(alpha = 0.16f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = inAppToast ?: "",
                                color = MaterialTheme.colorScheme.onBackground,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // High-temp live warning banner
                AnimatedVisibility(
                    visible = settings.heatAlertEnabled && telemetry.tempC >= settings.heatLimitC,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0x33FF5252)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFFF5252))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = String.format(Locale.US, "High Temp Alert: %.1f°C (Limit %d°C)", telemetry.tempC, settings.heatLimitC),
                                color = Color(0xFFFF8A80),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // TAB 0: LIVE
                AnimatedVisibility(visible = selectedTab == 0, enter = fadeIn(), exit = fadeOut()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp)
                    ) {
                        StaggeredReveal(index = 0, key = selectedTab) {
                            KineticGauge(
                                powerWatts = telemetry.powerWatts,
                                currentMa = telemetry.currentMa,
                                voltageMv = telemetry.voltageMv,
                                isCharging = telemetry.isCharging
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // Liquid Battery Card + Thermal Shimmer Card
                        StaggeredReveal(index = 1, key = selectedTab) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                LiquidBatteryCard(
                                    levelPercent = telemetry.levelPercent,
                                    isCharging = telemetry.isCharging,
                                    darkTheme = settings.darkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                                ThermalCard(
                                    tempC = telemetry.tempC,
                                    label = telemetry.thermalLabel,
                                    darkTheme = settings.darkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Power Telemetry Strip (W | mA | V)
                        StaggeredReveal(index = 2, key = selectedTab) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opposingEdgeBorder(darkTheme = settings.darkTheme)
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 14.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    MiniStat("Power", String.format(Locale.US, "%.2f W", telemetry.powerWatts), accentColor)
                                    MiniStat("Current", "${telemetry.currentMa} mA", MaterialTheme.colorScheme.onSurface)
                                    MiniStat("Voltage", String.format(Locale.US, "%.2f V", telemetry.voltageMv / 1000f), MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Charge Limit Target Bar
                        val limitPct = settings.chargeLimitPct
                        val pctToLimit = (limitPct - telemetry.levelPercent).coerceAtLeast(0)
                        val progressToLimit = (telemetry.levelPercent.toFloat() / limitPct.toFloat()).coerceIn(0f, 1f)
                        StaggeredReveal(index = 3, key = selectedTab) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opposingEdgeBorder(darkTheme = settings.darkTheme)
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Charge Limit Target", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = if (telemetry.levelPercent >= limitPct) "Reached ($limitPct%)" else "$pctToLimit% to $limitPct%",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { progressToLimit },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                        color = accentColor,
                                        trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Charger + Health
                        StaggeredReveal(index = 4, key = selectedTab) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard("Charger", telemetry.chargerType, settings.darkTheme, Modifier.weight(1f))
                                MetricCard("Health", telemetry.healthText, settings.darkTheme, Modifier.weight(1f))
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Smart ETA Card
                        StaggeredReveal(index = 5, key = selectedTab) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opposingEdgeBorder(darkTheme = settings.darkTheme)
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Smart ETA", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = telemetry.etaText,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${telemetry.effectiveCapacityMah} mAh",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = accentColor
                                        )
                                        Text(
                                            text = "${telemetry.capacitySource} capacity",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        // Current Charging Session Peak Card with Peak Record Shockwave
                        if (currentSession.active) {
                            val durMin = ((System.currentTimeMillis() - currentSession.startTimeMs) / 60000L).toInt()
                            Spacer(Modifier.height(10.dp))
                            StaggeredReveal(index = 6, key = selectedTab) {
                                val boost = shockwave.value
                                Card(
                                    shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .opposingEdgeBorder(
                                            darkTheme = settings.darkTheme,
                                            cornerRadius = 20.dp,
                                            width = (1.2f + boost * 1.8f).dp,
                                            highlightBoost = boost
                                        )
                                ) {
                                    Column(Modifier.padding(14.dp)) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Current Charging Session",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = WarmCitrus
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(WarmCitrus.copy(alpha = 0.16f))
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (currentSession.offScreenSamples > 0) "Off-screen: ${currentSession.offScreenSamples}" else "Recording",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = WarmCitrus
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            MiniStat("Max Watt", String.format(Locale.US, "%.2f W", currentSession.maxWatts), WarmCitrus)
                                            MiniStat("Max Amp", "${currentSession.maxCurrentMa} mA", ElectricIndigo)
                                            MiniStat("Avg Watt", String.format(Locale.US, "%.2f W", currentSession.avgWatts), MaterialTheme.colorScheme.onSurface)
                                            MiniStat("Time", "${durMin}m", MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: GRAPH
                AnimatedVisibility(visible = selectedTab == 1, enter = fadeIn(), exit = fadeOut()) {
                    val rangeSamples = remember(history.size, selectedRangeSec) {
                        history.takeLast(selectedRangeSec)
                    }
                    val avgW = if (rangeSamples.isNotEmpty()) rangeSamples.map { it.powerWatts }.average().toFloat() else 0f
                    val minW = rangeSamples.minOfOrNull { it.powerWatts } ?: 0f
                    val maxW = rangeSamples.maxOfOrNull { it.powerWatts } ?: 0f
                    val avgMa = if (rangeSamples.isNotEmpty()) rangeSamples.map { it.currentMa }.average().toInt() else 0

                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp)
                    ) {
                        StaggeredReveal(index = 0, key = selectedTab) {
                            val ranges = listOf(60 to "1m", 300 to "5m", 900 to "15m", 3600 to "1h")
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ranges.forEach { (sec, label) ->
                                    val selected = selectedRangeSec == sec
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .tactilePress { selectedRangeSec = sec }
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (selected) accentColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface)
                                            .border(
                                                width = 1.dp,
                                                color = if (selected) accentColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        StaggeredReveal(index = 1, key = selectedTab) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opposingEdgeBorder(darkTheme = settings.darkTheme, cornerRadius = 22.dp)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    LiveGraph(
                                        samples = rangeSamples,
                                        isCharging = telemetry.isCharging,
                                        peakMarkerWatts = if (currentSession.active) currentSession.maxWatts else null
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        StaggeredReveal(index = 2, key = selectedTab) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard("Avg", String.format(Locale.US, "%.2f W", avgW), settings.darkTheme, Modifier.weight(1f))
                                MetricCard("Min", String.format(Locale.US, "%.2f W", minW), settings.darkTheme, Modifier.weight(1f))
                                MetricCard("Max", String.format(Locale.US, "%.2f W", maxW), settings.darkTheme, Modifier.weight(1f))
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        StaggeredReveal(index = 3, key = selectedTab) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                MetricCard(
                                    label = if (telemetry.isCharging) "Charge Rate" else "Drain Rate",
                                    value = String.format(Locale.US, "%.1f%%/h", telemetry.ratePctPerHour),
                                    darkTheme = settings.darkTheme,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricCard("Avg Current", "$avgMa mA", settings.darkTheme, Modifier.weight(1f))
                            }
                        }
                    }
                }

                // TAB 2: HISTORY
                AnimatedVisibility(visible = selectedTab == 2, enter = fadeIn(), exit = fadeOut()) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        item {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Charging Sessions (${sessions.size})",
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (sessions.isNotEmpty()) {
                                    TextButton(onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        sessions.clear()
                                        sessionStore.clear()
                                        inAppToast = "Charging history cleared"
                                    }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Clear", fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        if (sessions.isEmpty()) {
                            item {
                                StaggeredReveal(index = 0, key = selectedTab) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .opposingEdgeBorder(darkTheme = settings.darkTheme)
                                    ) {
                                        Column(Modifier.padding(18.dp)) {
                                            Text(
                                                text = "No completed charging sessions yet",
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Plug in and unplug your charger to log Peak W, Max mA, and tag your adapter or cable.",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            itemsIndexed(sessions, key = { _, it -> it.id }) { idx, s ->
                                StaggeredReveal(index = idx.coerceAtMost(6), key = selectedTab) {
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                        shape = RoundedCornerShape(20.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .opposingEdgeBorder(darkTheme = settings.darkTheme)
                                    ) {
                                        Column(Modifier.padding(14.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(s.chargerType, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                                    if (s.tag != "Untagged") {
                                                        Spacer(Modifier.width(8.dp))
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .background(ElectricIndigo.copy(alpha = 0.18f))
                                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(s.tag, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = ElectricIndigo)
                                                        }
                                                    }
                                                }
                                                Text("${s.startPct}% → ${s.endPct}%", color = WarmCitrus, fontWeight = FontWeight.Bold)
                                            }
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = String.format(Locale.US, "Peak %.2f W • Max %d mA • Avg %.2f W • %d min", s.peakWatts, s.maxCurrentMa, s.avgWatts, s.durationMin),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(s.timestampText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

                                            Spacer(Modifier.height(10.dp))

                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                CHARGER_TAGS.forEach { tag ->
                                                    val isSelected = s.tag == tag
                                                    Box(
                                                        modifier = Modifier
                                                            .tactilePress {
                                                                val pos = sessions.indexOfFirst { it.id == s.id }
                                                                if (pos >= 0) {
                                                                    sessions[pos] = s.copy(tag = if (isSelected) "Untagged" else tag)
                                                                    sessionStore.saveSessions(sessions)
                                                                }
                                                            }
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(
                                                                if (isSelected) WarmCitrus.copy(alpha = 0.22f)
                                                                else MaterialTheme.colorScheme.surfaceVariant
                                                            )
                                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = tag,
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = if (isSelected) WarmCitrus else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 3: ALERTS & SETTINGS
                AnimatedVisibility(visible = selectedTab == 3, enter = fadeIn(), exit = fadeOut()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 16.dp)
                    ) {
                        StaggeredReveal(index = 0, key = selectedTab) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opposingEdgeBorder(darkTheme = settings.darkTheme)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Charge Limit Alarm", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                            Text("Notify at ${settings.chargeLimitPct}%", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = settings.alarmEnabled,
                                            onCheckedChange = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onUpdateSettings(settings.copy(alarmEnabled = it))
                                            }
                                        )
                                    }
                                    Slider(
                                        value = settings.chargeLimitPct.toFloat(),
                                        onValueChange = { onUpdateSettings(settings.copy(chargeLimitPct = it.toInt())) },
                                        valueRange = 60f..100f,
                                        enabled = settings.alarmEnabled
                                    )
                                }
                            }
                        }

                        StaggeredReveal(index = 1, key = selectedTab) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opposingEdgeBorder(darkTheme = settings.darkTheme)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("High Temp Warning", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                            Text("Alert above ${settings.heatLimitC}°C", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = settings.heatAlertEnabled,
                                            onCheckedChange = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onUpdateSettings(settings.copy(heatAlertEnabled = it))
                                            }
                                        )
                                    }
                                    Slider(
                                        value = settings.heatLimitC.toFloat(),
                                        onValueChange = { onUpdateSettings(settings.copy(heatLimitC = it.toInt())) },
                                        valueRange = 36f..48f,
                                        enabled = settings.heatAlertEnabled
                                    )
                                }
                            }
                        }

                        StaggeredReveal(index = 2, key = selectedTab) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opposingEdgeBorder(darkTheme = settings.darkTheme)
                            ) {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text("Live Notification Pill", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                        Text("Wattage, Temp & ETA in shade", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(
                                        checked = settings.liveNotifEnabled,
                                        onCheckedChange = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateSettings(settings.copy(liveNotifEnabled = it))
                                        }
                                    )
                                }
                            }
                        }

                        StaggeredReveal(index = 3, key = selectedTab) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opposingEdgeBorder(darkTheme = settings.darkTheme)
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Battery Capacity", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                text = if (settings.manualCapacityMah == 0) "Auto (${telemetry.effectiveCapacityMah} mAh)" else "Manual (${settings.manualCapacityMah} mAh)",
                                                fontSize = 12.sp,
                                                color = accentColor
                                            )
                                        }
                                        if (settings.manualCapacityMah != 0) {
                                            TextButton(onClick = { onUpdateSettings(settings.copy(manualCapacityMah = 0)) }) {
                                                Text("Reset Auto", fontSize = 12.sp)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedIconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val base = if (settings.manualCapacityMah == 0) telemetry.effectiveCapacityMah else settings.manualCapacityMah
                                                onUpdateSettings(settings.copy(manualCapacityMah = (base - 100).coerceIn(2500, 8000)))
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                                        }
                                        Text(
                                            text = "${if (settings.manualCapacityMah == 0) telemetry.effectiveCapacityMah else settings.manualCapacityMah} mAh",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        OutlinedIconButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val base = if (settings.manualCapacityMah == 0) telemetry.effectiveCapacityMah else settings.manualCapacityMah
                                                onUpdateSettings(settings.copy(manualCapacityMah = (base + 100).coerceIn(2500, 8000)))
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Add, contentDescription = "Increase")
                                        }
                                    }
                                }
                            }
                        }

                        StaggeredReveal(index = 4, key = selectedTab) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    notifier.sendAlert(
                                        AlertNotifier.TEST_ID,
                                        "VoltCore Test Alert",
                                        String.format(Locale.US, "Live: %.2f W • %.1f°C • Alerts working!", telemetry.powerWatts, telemetry.tempC)
                                    )
                                    inAppToast = "Test alert sent to notification shade!"
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Send Test Alert", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThermalCard(tempC: Float, label: String, darkTheme: Boolean, modifier: Modifier = Modifier) {
    val badgeColor = when (label) {
        "Cool" -> ElectricIndigo
        "Normal" -> Color(0xFF10B981)
        "Warm" -> WarmCitrus
        else -> Color(0xFFFF5252)
    }
    val ratio = ((tempC - 20f) / 30f).coerceIn(0.08f, 1f)
    val isWarmOrHot = tempC >= 38f

    val infinite = rememberInfiniteTransition(label = "heat_shimmer")
    val shimmerX by infinite.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    Card(
        modifier = modifier
            .height(94.dp)
            .opposingEdgeBorder(darkTheme = darkTheme, cornerRadius = 20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Temp", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = badgeColor)
                }
            }
            Text(
                text = String.format(Locale.US, "%.1f°C", tempC),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (isWarmOrHot) {
                                Brush.linearGradient(
                                    colors = listOf(badgeColor, Color.White.copy(alpha = 0.75f), badgeColor),
                                    start = Offset(shimmerX * 300f - 60f, 0f),
                                    end = Offset(shimmerX * 300f + 60f, 0f)
                                )
                            } else {
                                Brush.horizontalGradient(listOf(ElectricIndigo, badgeColor))
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(3.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

@Composable
private fun MetricCard(label: String, value: String, darkTheme: Boolean, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.opposingEdgeBorder(darkTheme = darkTheme, cornerRadius = 20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
