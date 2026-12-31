package com.alinawazcode.kunmit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Daymark {
    val background = Color(0xFFFFF0E7)
    val ink = Color(0xFF4E1935)
    val muted = Color(0xFF795765)
    val coral = Color(0xFFCB6248)
    val blush = Color(0xFFF8DDD5)
    val line = Color(0xFFEAC7C4)
    val logoInk = Color(0xFF18231F)
    val logoBlue = Color(0xFF2867C8)
}

private val colors = lightColorScheme(
    primary = Daymark.ink,
    onPrimary = Daymark.background,
    secondary = Daymark.coral,
    onSecondary = Color.White,
    background = Daymark.background,
    onBackground = Daymark.ink,
    surface = Daymark.background,
    onSurface = Daymark.ink,
    surfaceVariant = Daymark.blush,
    onSurfaceVariant = Daymark.ink,
    outline = Daymark.line,
)

private val type = Typography(
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 32.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 27.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 23.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
)

@Composable
fun KunmitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = type, content = content)
}
