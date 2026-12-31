package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class MonBetExtendedColors(
    val headerContainer: Color,
    val onHeader: Color,
    val accentLime: Color,
    val onAccentLime: Color,
    val cardBorder: Color,
    val oddBgUnselected: Color,
    val oddBorderUnselected: Color,
    val oddTextUnselected: Color,
    val oddBgSelected: Color,
    val oddTextSelected: Color,
    val noticeBg: Color,
    val noticeBorder: Color,
    val noticeText: Color,
    val heroGradientStart: Color,
    val heroGradientEnd: Color,
    val filterBarBg: Color,
    val chipUnselectedBg: Color
)

private val LightExtendedColors = MonBetExtendedColors(
    headerContainer = ForestGreen,
    onHeader = PureWhite,
    accentLime = ElectricLime,
    onAccentLime = ForestGreen,
    cardBorder = CardBorder,
    oddBgUnselected = OddBgUnselected,
    oddBorderUnselected = OddBorderUnselected,
    oddTextUnselected = OddTextUnselected,
    oddBgSelected = OddBgSelected,
    oddTextSelected = OddTextSelected,
    noticeBg = NoticeBg,
    noticeBorder = NoticeBorder,
    noticeText = NoticeText,
    heroGradientStart = ForestGreen,
    heroGradientEnd = ForestGreenBright,
    filterBarBg = PureWhite,
    chipUnselectedBg = SoftSurface
)

private val DarkExtendedColors = MonBetExtendedColors(
    headerContainer = ForestGreen,
    onHeader = PureWhite,
    accentLime = ElectricLime,
    onAccentLime = ForestGreen,
    cardBorder = DarkBorder,
    oddBgUnselected = DarkOddBg,
    oddBorderUnselected = DarkOddBorder,
    oddTextUnselected = DarkOddText,
    oddBgSelected = ElectricLime,
    oddTextSelected = ForestGreen,
    noticeBg = DarkNoticeBg,
    noticeBorder = DarkNoticeBorder,
    noticeText = DarkNoticeText,
    heroGradientStart = Color(0xFF0A2418),
    heroGradientEnd = Color(0xFF1F5D3B),
    filterBarBg = DarkSurface,
    chipUnselectedBg = DarkSurfaceHigh
)

val LocalMonBetColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = PureWhite,
    primaryContainer = ElectricLime,
    onPrimaryContainer = ForestGreen,
    secondary = ForestGreenBright,
    onSecondary = PureWhite,
    secondaryContainer = OddBgUnselected,
    onSecondaryContainer = OddTextUnselected,
    tertiary = ElectricLimeDark,
    onTertiary = ForestGreen,
    background = SageBackground,
    onBackground = DeepText,
    surface = PureWhite,
    onSurface = DeepText,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = MutedText,
    outline = CardBorder,
    outlineVariant = OddBorderUnselected,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight
)

private val DarkColorScheme = darkColorScheme(
    primary = ElectricLime,
    onPrimary = ForestGreen,
    primaryContainer = ForestGreenBright,
    onPrimaryContainer = PureWhite,
    secondary = ForestGreenBright,
    onSecondary = PureWhite,
    secondaryContainer = DarkOddBg,
    onSecondaryContainer = DarkOddText,
    tertiary = ElectricLime,
    onTertiary = ForestGreen,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceHigh,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkBorder,
    outlineVariant = DarkOddBorder
)

val MonBetShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MonBetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                // Header is always deep forest green, so keep status bar icons light
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalMonBetColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MonBetTypography,
            shapes = MonBetShapes,
            content = content
        )
    }
}

object MonBetThemeDefaults {
    val colors: MonBetExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMonBetColors.current
}
