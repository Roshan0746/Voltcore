package com.voltcore.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voltcore.app.data.BatterySample
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun LiveGraph(
    samples: List<BatterySample>,
    isCharging: Boolean,
    peakMarkerWatts: Float? = null,
    modifier: Modifier = Modifier
) {
    val lineColor by animateColorAsState(
        targetValue = if (isCharging) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        animationSpec = tween(350),
        label = "graph_line_color"
    )
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    var scrubbedIndex by remember { mutableStateOf<Int?>(null) }

    val activeSample = scrubbedIndex?.let { idx -> samples.getOrNull(idx) }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Live Wattage (W)",
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (activeSample != null) {
                    String.format(Locale.US, "%.2f W • %d mA • %.1f°C", activeSample.powerWatts, activeSample.currentMa, activeSample.tempC)
                } else {
                    "Drag to inspect"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (activeSample != null) lineColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(185.dp)
                .pointerInput(samples.size) {
                    detectTapGestures(
                        onPress = { offset ->
                            if (samples.size >= 2) {
                                val idx = ((offset.x / size.width) * (samples.size - 1))
                                    .roundToInt()
                                    .coerceIn(0, samples.lastIndex)
                                scrubbedIndex = idx
                            }
                            tryAwaitRelease()
                            scrubbedIndex = null
                        }
                    )
                }
                .pointerInput(samples.size) {
                    detectHorizontalDragGestures(
                        onDragEnd = { scrubbedIndex = null },
                        onDragCancel = { scrubbedIndex = null },
                        onHorizontalDrag = { change, _ ->
                            if (samples.size >= 2) {
                                val idx = ((change.position.x / size.width) * (samples.size - 1))
                                    .roundToInt()
                                    .coerceIn(0, samples.lastIndex)
                                scrubbedIndex = idx
                            }
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height
            for (i in 1..3) {
                val y = (h / 4f) * i
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }
            if (samples.size < 2) return@Canvas

            val rawMax = samples.maxOfOrNull { it.powerWatts } ?: 5f
            val maxVal = maxOf(rawMax, peakMarkerWatts ?: 0f, 2f)
            val step = w / (samples.size - 1).coerceAtLeast(1)

            val points = samples.mapIndexed { idx, s ->
                val x = idx * step
                val y = h - ((s.powerWatts / maxVal) * (h * 0.84f)) - 10.dp.toPx()
                Offset(x, y)
            }

            // Smooth cubic bezier path
            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) / 2f
                    cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = 0f,
                    endY = h
                )
            )

            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Dashed Peak W marker line (from current session)
            if (peakMarkerWatts != null && peakMarkerWatts > 0.5f) {
                val py = h - ((peakMarkerWatts / maxVal) * (h * 0.84f)) - 10.dp.toPx()
                drawLine(
                    color = Color(0xFFFFAB40).copy(alpha = 0.75f),
                    start = Offset(0f, py),
                    end = Offset(w, py),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }

            // Live pulsing dot on latest point or scrubbed point
            val targetIdx = scrubbedIndex ?: points.lastIndex
            val pt = points[targetIdx.coerceIn(0, points.lastIndex)]

            if (scrubbedIndex != null) {
                drawLine(
                    color = lineColor.copy(alpha = 0.6f),
                    start = Offset(pt.x, 0f),
                    end = Offset(pt.x, h),
                    strokeWidth = 1.5.dp.toPx()
                )
            }

            drawCircle(
                color = lineColor.copy(alpha = 0.35f),
                radius = 9.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = pt
            )
        }
    }
}
