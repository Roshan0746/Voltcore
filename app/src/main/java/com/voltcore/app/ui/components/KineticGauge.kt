package com.voltcore.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltcore.app.ui.theme.ElectricIndigo
import com.voltcore.app.ui.theme.WarmCitrus
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KineticGauge(
    powerWatts: Float,
    currentMa: Int,
    voltageMv: Int,
    isCharging: Boolean,
    modifier: Modifier = Modifier
) {
    val maxWatts = if (isCharging) 65f else 15f
    val targetSweep = (powerWatts / maxWatts).coerceIn(0.04f, 1f) * 260f
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "kinetic_watt_sweep"
    )

    val activeColor by animateColorAsState(
        targetValue = if (isCharging) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        animationSpec = tween(400),
        label = "gauge_color"
    )
    val trackColor = MaterialTheme.colorScheme.outline

    val infinite = rememberInfiniteTransition(label = "gauge_motion")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.10f,
        targetValue = 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    // Charge Flow Particles progress (speed scales with live Wattage)
    val flowDurationMs = if (isCharging) {
        (2400 - (powerWatts.coerceIn(5f, 65f) * 24f)).toInt().coerceIn(750, 2200)
    } else 2600

    val particleFlow by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(flowDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "charge_flow_particles"
    )

    Box(modifier = modifier.size(246.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(246.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val pad = 18.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
            val radius = arcSize.width / 2f
            val strokePx = 15.dp.toPx()

            // Ambient radial glow behind gauge
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(activeColor.copy(alpha = pulseAlpha), Color.Transparent),
                    center = center,
                    radius = radius * 1.05f
                ),
                radius = radius * 1.05f,
                center = center
            )

            // Etched radial ticks along inner rim
            val tickCount = 32
            for (i in 0..tickCount) {
                val deg = 140f + (260f * i / tickCount)
                val rad = deg * (PI / 180.0)
                val isMajor = i % 4 == 0
                val innerR = radius - strokePx * 0.85f - (if (isMajor) 9.dp.toPx() else 5.dp.toPx())
                val outerR = radius - strokePx * 0.85f
                val start = Offset(
                    x = center.x + (innerR * cos(rad)).toFloat(),
                    y = center.y + (innerR * sin(rad)).toFloat()
                )
                val end = Offset(
                    x = center.x + (outerR * cos(rad)).toFloat(),
                    y = center.y + (outerR * sin(rad)).toFloat()
                )
                val lit = (deg - 140f) <= animatedSweep
                drawLine(
                    color = if (lit) activeColor.copy(alpha = 0.78f) else trackColor.copy(alpha = 0.45f),
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Track arc
            drawArc(
                color = trackColor.copy(alpha = 0.65f),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Soft outer halo on active arc
            drawArc(
                color = activeColor.copy(alpha = 0.22f),
                startAngle = 140f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokePx + 8.dp.toPx(), cap = StrokeCap.Round)
            )

            // Dual-tone Indigo <-> Citrus gradient arc
            val arcColors = if (isCharging) {
                listOf(ElectricIndigo, WarmCitrus, WarmCitrus)
            } else {
                listOf(WarmCitrus.copy(alpha = 0.65f), ElectricIndigo, ElectricIndigo)
            }
            drawArc(
                brush = Brush.linearGradient(
                    colors = arcColors,
                    start = Offset(0f, size.height),
                    end = Offset(size.width, 0f)
                ),
                startAngle = 140f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = Offset(pad, pad),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Charge Flow Particles traveling along the active arc when charging
            if (isCharging && animatedSweep > 18f) {
                val particleCount = 5
                for (p in 0 until particleCount) {
                    val phase = (particleFlow + p.toFloat() / particleCount) % 1f
                    val pDeg = 140f + animatedSweep * phase
                    val pRad = pDeg * (PI / 180.0)
                    val px = center.x + (radius * cos(pRad)).toFloat()
                    val py = center.y + (radius * sin(pRad)).toFloat()
                    val fade = sin(phase * PI).toFloat().coerceIn(0f, 1f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f * fade),
                        radius = (2.2f + 1.4f * fade).dp.toPx(),
                        center = Offset(px, py)
                    )
                }
            }

            // Glowing tip indicator at end of sweep
            val tipRad = (140f + animatedSweep) * (PI / 180.0)
            val tipCenter = Offset(
                x = center.x + (radius * cos(tipRad)).toFloat(),
                y = center.y + (radius * sin(tipRad)).toFloat()
            )
            drawCircle(
                color = activeColor.copy(alpha = 0.45f),
                radius = 10.dp.toPx(),
                center = tipCenter
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = tipCenter
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isCharging) "CHARGING POWER" else "POWER USE",
                fontSize = 10.sp,
                color = activeColor,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(2.dp))
            RollingNumberText(
                text = String.format(Locale.US, "%.2f", powerWatts),
                fontSize = 44.sp,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Watts (W)",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = activeColor
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = String.format(Locale.US, "%d mA • %.2f V", currentMa, voltageMv / 1000f),
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
