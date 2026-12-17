package com.personallife.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.personallife.app.R

object Spacing {
    val unit = 8.dp
    val gap = 12.dp
    val margin = 16.dp
}

private val light = lightColorScheme(
    primary = Color(0xFF007AFF), secondary = Color(0xFF0065CF),
    background = Color(0xFFF2F2F7), surface = Color.White,
    onBackground = Color(0xFF101014), onSurface = Color(0xFF101014),
    onSurfaceVariant = Color(0xFF64646E), outlineVariant = Color(0xFFE7E7EB),
    surfaceVariant = Color(0xFFE5E5EB), error = Color(0xFFCC3028),
)
private val dark = darkColorScheme(
    primary = Color(0xFF007AFF), secondary = Color(0xFF55ACFF),
    background = Color.Black, surface = Color(0xFF1C1C1E),
    onBackground = Color(0xFFF8F8FB), onSurface = Color(0xFFF8F8FB),
    onSurfaceVariant = Color(0xFFB3B3BD), outlineVariant = Color(0xFF39393C),
    surfaceVariant = Color(0xFF313135), error = Color(0xFFFF7169),
)

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val inter = FontFamily(
    listOf(400, 520, 625, 675, 720).map { weight ->
        Font(
            R.font.inter, FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    },
)

private fun style(size: Int, weight: Int, heading: Boolean = false) = TextStyle(
    fontFamily = inter, fontSize = size.sp, fontWeight = FontWeight(weight),
    lineHeight = (size * if (heading) 1.15f else 1.4f).sp,
    letterSpacing = if (heading) (-0.035).em else (-0.028).em,
)

private val typography = Typography(
    headlineLarge = style(34, 720, true), titleLarge = style(22, 675, true),
    titleMedium = style(17, 625, true), bodyLarge = style(17, 400),
    bodyMedium = style(17, 400), bodySmall = style(13, 400),
    labelSmall = style(11, 520).copy(letterSpacing = (-0.01).em),
)

@Composable
fun LifeTheme(darkMode: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkMode) dark else light,
        typography = typography,
        shapes = Shapes(large = RoundedCornerShape(20.dp)),
        content = content,
    )
}
