package com.voltcore.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val ElectricIndigo = Color(0xFF6366F1)
val ElectricIndigoLight = Color(0xFF4F46E5)
val WarmCitrus = Color(0xFFF59E0B)
val WarmCitrusLight = Color(0xFFD97706)
val CitrusGlow = Color(0xFFFB923C)

private val AmoledIndigoCitrusScheme = darkColorScheme(
    primary = ElectricIndigo,
    secondary = WarmCitrus,
    tertiary = CitrusGlow,
    error = Color(0xFFFF5252),
    background = Color(0xFF000000),
    surface = Color(0xFF0B0D14),
    surfaceVariant = Color(0xFF141824),
    onPrimary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    onSurface = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1F2638)
)

private val VividLightIndigoCitrusScheme = lightColorScheme(
    primary = ElectricIndigoLight,
    secondary = WarmCitrusLight,
    tertiary = Color(0xFFEA580C),
    error = Color(0xFFDC2626),
    background = Color(0xFFF5F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFECEFF6),
    onPrimary = Color(0xFFFFFFFF),
    onSecondary = Color(0xFFFFFFFF),
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFD6DCE8)
)

private val InterLikeTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 44.sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.5).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun VoltCoreTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) AmoledIndigoCitrusScheme else VividLightIndigoCitrusScheme,
        typography = InterLikeTypography,
        content = content
    )
}
