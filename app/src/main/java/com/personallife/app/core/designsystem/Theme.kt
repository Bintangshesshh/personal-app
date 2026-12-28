package com.personallife.app.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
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
import com.personallife.app.core.ui.Tab
import com.personallife.app.core.data.you.MaterialMode

object Spacing {
    val half = 4.dp
    val unit = 8.dp
    val gap = 12.dp
    val margin = 16.dp
    val touch = 48.dp
    val circle = 44.dp
    val action = 48.dp
    val section = 20.dp
    val hero = 28.dp
    val card = 20.dp
    val navigationHeight = 66.dp
    val navigationInset = 14.dp
    val navigationPadding = 6.dp
    val icon = 24.dp
    val iconSmall = 20.dp
    val ring = 108.dp
    val checkbox = 22.dp
}

object Motion {
    const val controlMillis = 220
    const val ringMillis = 740
    const val navigationMillis = 285
    val standard = CubicBezierEasing(.2f, .75f, .3f, 1f)
}

/** Palette values from Design Tokens in the final V3 prototype. */
data class SectionPalette(
    val accent: Color,
    val lightTint: Color,
    val darkTint: Color,
    val lightInk: Color,
    val darkInk: Color,
    val action: Color,
    val onAction: Color,
) {
    fun tint(dark: Boolean) = if (dark) darkTint else lightTint
    fun ink(dark: Boolean) = if (dark) darkInk else lightInk
}

fun sectionPalette(tab: Tab): SectionPalette = when (tab) {
    Tab.HOME -> SectionPalette(
        Color(0xFF2F6BFF), Color(0xFFE0EDFF), Color(0xFF132D59),
        Color(0xFF1749AC), Color(0xFFACC9FF), Color(0xFF235BDD), Color.White,
    )
    Tab.JOURNAL -> SectionPalette(
        Color(0xFFF2A60D), Color(0xFFFFF0CA), Color(0xFF422F0C),
        Color(0xFF764300), Color(0xFFFFD681), Color(0xFFF2A60D), Color(0xFF362200),
    )
    Tab.TASK -> SectionPalette(
        Color(0xFF6B5CF0), Color(0xFFECE8FF), Color(0xFF302953),
        Color(0xFF4835AD), Color(0xFFCEC5FF), Color(0xFF5E4BD9), Color.White,
    )
    Tab.FITNESS -> SectionPalette(
        Color(0xFF22B573), Color(0xFFDDF6E9), Color(0xFF113C30),
        Color(0xFF00623E), Color(0xFF90E8C0), Color(0xFF087549), Color.White,
    )
    Tab.YOU -> SectionPalette(
        Color(0xFF0EA5B7), Color(0xFFDDF5F7), Color(0xFF10393F),
        Color(0xFF025F69), Color(0xFF8FE7F0), Color(0xFF04717B), Color.White,
    )
}

data class LifeColors(
    val steps: Color,
    val success: Color,
    val check: Color,
    val calories: Color = Color(0xFFFF7A2F),
    val academic: Color = Color(0xFF2F6BFF),
    val coding: Color = Color(0xFF6B5CF0),
    val reading: Color = Color(0xFFDC8704),
    val workout: Color = Color(0xFF119E65),
    val navigation: Color = Color(0xFF26262E),
    val navigationText: Color = Color(0xFFF5F5F7),
    val warning: Color = Color(0xFF855000),
)

private val dayColors = LifeColors(Color(0xFF22B573), Color(0xFF00623C), Color(0xFF8B8990))
private val nightColors = LifeColors(
    Color(0xFF22B573), Color(0xFF7CE1B1), Color(0xFF9D9DA5), warning = Color(0xFFFFD181),
    academic = Color(0xFF7CA7FF), coding = Color(0xFFA799FF), reading = Color(0xFFFFC14B), workout = Color(0xFF48D895),
)
private val localColors = staticCompositionLocalOf { dayColors }
private val localPalette = staticCompositionLocalOf { sectionPalette(Tab.HOME) }
val lifePalette: SectionPalette @Composable get() = localPalette.current
private val localDarkMode = staticCompositionLocalOf { false }
private val localMaterialMode = staticCompositionLocalOf { MaterialMode.TINTED }
val lifeColors: LifeColors @Composable get() = localColors.current
val lifeDarkMode: Boolean @Composable get() = localDarkMode.current
val lifeMaterialMode: MaterialMode @Composable get() = localMaterialMode.current

private fun scheme(dark: Boolean, tab: Tab): androidx.compose.material3.ColorScheme {
    val palette = sectionPalette(tab)
    val base = if (dark) darkColorScheme(
        background = Color(0xFF0C0C10), surface = Color(0xFF1A1A20),
        onBackground = Color(0xFFF5F5F7), onSurface = Color(0xFFF5F5F7),
        onSurfaceVariant = Color(0xFFB6B6C0), outlineVariant = Color(0xFF37373E),
        surfaceVariant = Color(0xFF292930), outline = Color(0xFF9D9DA5),
        error = Color(0xFFFF9184), onError = Color(0xFF29100E),
    ) else lightColorScheme(
        background = Color(0xFFF7F5F2), surface = Color.White,
        onBackground = Color(0xFF1C1C1E), onSurface = Color(0xFF1C1C1E),
        onSurfaceVariant = Color(0xFF5B5B62), outlineVariant = Color(0xFFE6E4E1),
        surfaceVariant = Color(0xFFE9E7E5), outline = Color(0xFF8B8990),
        error = Color(0xFFBB3025), onError = Color.White,
    )
    return base.copy(
        primary = palette.ink(dark), onPrimary = if (dark) palette.darkTint else Color.White,
        primaryContainer = palette.tint(dark), onPrimaryContainer = palette.ink(dark),
        secondary = palette.ink(dark), onSecondary = if (dark) palette.darkTint else Color.White,
        secondaryContainer = palette.tint(dark), onSecondaryContainer = palette.ink(dark),
        tertiary = palette.ink(dark), onTertiary = if (dark) palette.darkTint else Color.White,
        tertiaryContainer = palette.tint(dark), onTertiaryContainer = palette.ink(dark),
        surfaceTint = Color.Transparent,
    )
}

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private val inter = FontFamily(
    listOf(400, 500, 600, 700).map { weight ->
        Font(R.font.inter, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
    },
)

private fun style(size: Int, line: Int, weight: Int, spacing: Double = 0.0) = TextStyle(
    fontFamily = inter, fontSize = size.sp, fontWeight = FontWeight(weight),
    lineHeight = line.sp, letterSpacing = spacing.em, fontFeatureSettings = "tnum",
)

private val typography = Typography(
    headlineLarge = style(34, 41, 700, -.035),
    headlineMedium = style(22, 28, 600, -.015),
    titleLarge = style(20, 26, 600, -.022),
    headlineSmall = style(20, 26, 600, -.012),
    titleMedium = style(17, 22, 600),
    titleSmall = style(15, 20, 600),
    bodyLarge = style(17, 22, 400),
    bodyMedium = style(15, 20, 400),
    bodySmall = style(13, 18, 500, .01),
    labelLarge = style(17, 22, 600, .01),
    labelMedium = style(13, 18, 500, .01),
    labelSmall = style(12, 16, 500, -.01),
    displaySmall = style(22, 28, 700),
)

@Composable
fun LifeTheme(
    darkMode: Boolean = isSystemInDarkTheme(),
    tab: Tab = Tab.HOME,
    materialMode: MaterialMode = MaterialMode.TINTED,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        localColors provides if (darkMode) nightColors else dayColors,
        localDarkMode provides darkMode,
        localMaterialMode provides materialMode,
        localPalette provides sectionPalette(tab),
    ) {
        MaterialTheme(
            colorScheme = scheme(darkMode, tab), typography = typography,
            shapes = Shapes(
                extraSmall = RoundedCornerShape(16.dp),
                small = RoundedCornerShape(Spacing.gap),
                medium = RoundedCornerShape(Spacing.margin),
                large = RoundedCornerShape(Spacing.card),
                extraLarge = RoundedCornerShape(Spacing.hero),
            ),
            content = content,
        )
    }
}
