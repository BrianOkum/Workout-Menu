package com.workoutbuilder.app.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.workoutbuilder.app.R

/** App colors, matching the mockup. */
object C {
    val Bg = Color(0xFF121418)
    val Surface = Color(0xFF1C1F25)
    val Surface2 = Color(0xFF22262D)
    val Sheet = Color(0xFF1A1D22)
    val Row = Color(0xFF20242A)
    val RowDrag = Color(0xFF2C3139)
    val Panel = Color(0xFF181B20)
    val Nav = Color(0xFF16181D)
    val Border = Color(0xFF2A2E36)
    val Border2 = Color(0xFF3A3F48)
    val ButtonBorder = Color(0xFF343943)
    val Handle = Color(0xFF4A505B)
    val Track = Color(0xFF262A31)
    val Text = Color(0xFFF1F2F4)
    val Text2 = Color(0xFFC9CDD4)
    val Muted = Color(0xFFA0A6B1)
    val Muted2 = Color(0xFF8C929D)
    val Danger = Color(0xFFFF6B6B)
}

val OpenSans = FontFamily(
    Font(R.font.open_sans_regular, FontWeight.Normal),
    Font(R.font.open_sans_semibold, FontWeight.SemiBold),
    Font(R.font.open_sans_bold, FontWeight.Bold),
)

private fun TextStyle.os() = copy(fontFamily = OpenSans)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    val b = Typography()
    val typography = Typography(
        displayLarge = b.displayLarge.os(), displayMedium = b.displayMedium.os(), displaySmall = b.displaySmall.os(),
        headlineLarge = b.headlineLarge.os(), headlineMedium = b.headlineMedium.os(), headlineSmall = b.headlineSmall.os(),
        titleLarge = b.titleLarge.os(), titleMedium = b.titleMedium.os(), titleSmall = b.titleSmall.os(),
        bodyLarge = b.bodyLarge.os(), bodyMedium = b.bodyMedium.os(), bodySmall = b.bodySmall.os(),
        labelLarge = b.labelLarge.os(), labelMedium = b.labelMedium.os(), labelSmall = b.labelSmall.os(),
    )
    val colors = darkColorScheme(
        primary = C.Text,
        onPrimary = C.Bg,
        background = C.Bg,
        onBackground = C.Text,
        surface = C.Surface,
        onSurface = C.Text,
        surfaceContainerHigh = C.Surface,
        onSurfaceVariant = C.Muted,
    )
    MaterialTheme(colorScheme = colors, typography = typography) {
        CompositionLocalProvider(LocalContentColor provides C.Text, content = content)
    }
}
