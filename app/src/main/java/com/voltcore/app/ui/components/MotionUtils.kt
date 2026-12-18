package com.voltcore.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.voltcore.app.ui.theme.ElectricIndigo
import com.voltcore.app.ui.theme.ElectricIndigoLight
import com.voltcore.app.ui.theme.WarmCitrus
import com.voltcore.app.ui.theme.WarmCitrusLight
import kotlinx.coroutines.delay

@Composable
fun OpposingGlowBackground(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val topLeftColor = if (darkTheme) ElectricIndigo.copy(alpha = 0.22f) else ElectricIndigoLight.copy(alpha = 0.16f)
    val bottomRightColor = if (darkTheme) WarmCitrus.copy(alpha = 0.18f) else WarmCitrusLight.copy(alpha = 0.17f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Top-Left Electric Indigo ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(topLeftColor, Color.Transparent),
                    center = Offset(w * 0.08f, h * 0.06f),
                    radius = w * 0.92f
                ),
                radius = w * 0.92f,
                center = Offset(w * 0.08f, h * 0.06f)
            )
            // Bottom-Right Warm Citrus opposing ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(bottomRightColor, Color.Transparent),
                    center = Offset(w * 0.94f, h * 0.88f),
                    radius = w * 0.95f
                ),
                radius = w * 0.95f,
                center = Offset(w * 0.94f, h * 0.88f)
            )
        }
        content()
    }
}

fun Modifier.opposingEdgeBorder(
    darkTheme: Boolean,
    cornerRadius: Dp = 20.dp,
    width: Dp = 1.dp,
    highlightBoost: Float = 0f
): Modifier {
    val indigoAlpha = (if (darkTheme) 0.42f else 0.28f) + (highlightBoost * 0.35f)
    val citrusAlpha = (if (darkTheme) 0.42f else 0.28f) + (highlightBoost * 0.45f)
    val brush = Brush.linearGradient(
        colors = listOf(
            ElectricIndigo.copy(alpha = indigoAlpha.coerceAtMost(0.95f)),
            Color.Transparent,
            WarmCitrus.copy(alpha = citrusAlpha.coerceAtMost(0.95f))
        )
    )
    return this.border(width = width, brush = brush, shape = RoundedCornerShape(cornerRadius))
}

fun Modifier.tactilePress(
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactile_scale"
    )
    val base = this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
    if (onClick != null) {
        base.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else {
        base
    }
}

@Composable
fun StaggeredReveal(
    index: Int,
    key: Any = Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val alpha = remember(key) { Animatable(0f) }
    val offsetY = remember(key) { Animatable(24f) }

    LaunchedEffect(key) {
        delay(index * 35L)
        alpha.animateTo(1f, animationSpec = tween(220))
    }
    LaunchedEffect(key) {
        delay(index * 35L)
        offsetY.animateTo(
            0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha.value
            this.translationY = offsetY.value
        }
    ) {
        content()
    }
}
