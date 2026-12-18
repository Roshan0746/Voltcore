package com.voltcore.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun LiquidBatteryCard(
    levelPercent: Int,
    isCharging: Boolean,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val waveColor by animateColorAsState(
        targetValue = if (isCharging) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        animationSpec = tween(400),
        label = "wave_color"
    )
    val infinite = rememberInfiniteTransition(label = "liquid_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isCharging) 1600 else 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Card(
        modifier = modifier
            .height(94.dp)
            .opposingEdgeBorder(darkTheme = darkTheme, cornerRadius = 20.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val fillRatio = (levelPercent / 100f).coerceIn(0.08f, 0.96f)
                val baseY = h * (1f - fillRatio * 0.72f)
                val amp = if (isCharging) 6.dp.toPx() else 3.5.dp.toPx()

                val path = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, baseY)
                    val steps = 32
                    for (i in 0..steps) {
                        val x = w * i / steps
                        val y = baseY + sin((i.toFloat() / steps) * 2f * PI.toFloat() + phase) * amp
                        lineTo(x, y)
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(path = path, color = waveColor.copy(alpha = 0.18f))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Battery",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RollingNumberText(
                    text = "$levelPercent%",
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
