package com.personallife.app.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.platform.LocalConfiguration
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
    val margin @Composable get() = if (LocalConfiguration.current.screenWidthDp <= 370) gap else 16.dp
    val touch = 48.dp
}

object Motion {
    const val controlMillis = 220
    const val ringMillis = 680
    val standard = CubicBezierEasing(.28f, 0f, .22f, 1f)
}

data class LifeColors(
    val steps: Color,
    val success: Color,
    val check: Color,
    val calories: Color = Color(0xFFFF7625),
)

private val dayColors = LifeColors(Color(0xFF26C663), Color(0xFF107D42), Color(0xFFB7B7C0))
private val nightColors = LifeColors(Color(0xFF30D46C), Color(0xFF52D982), Color(0xFF767680))
private val localColors = staticCompositionLocalOf { dayColors }
val lifeColors: LifeColors @Composable get() = localColors.current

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
    listOf(400, 520, 530, 620, 625, 630, 675, 720).map { weight ->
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
    titleMedium = style(17, 630, true), bodyLarge = style(17, 400),
    bodyMedium = style(17, 400),
    bodySmall = style(13, 400).copy(letterSpacing = (-0.012).em, lineHeight = 17.68.sp),
    labelMedium = style(14, 530).copy(letterSpacing = (-0.025).em),
    displaySmall = style(23, 720).copy(letterSpacing = (-0.055).em, lineHeight = 26.sp),
    labelSmall = style(11, 520).copy(letterSpacing = (-0.01).em),
)

@Composable
fun LifeTheme(darkMode: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(localColors provides if (darkMode) nightColors else dayColors) {
        MaterialTheme(
            colorScheme = if (darkMode) dark else light,
            typography = typography,
            shapes = Shapes(
                small = RoundedCornerShape(10.dp),
                medium = RoundedCornerShape(12.dp),
                large = RoundedCornerShape(20.dp),
                extraLarge = RoundedCornerShape(26.dp),
            ),
            content = content,
        )
    }
}
