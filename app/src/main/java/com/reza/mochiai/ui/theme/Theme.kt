package com.reza.mochiai.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val LightColors: ColorScheme = lightColorScheme(
    primary = CreamPrimary,
    onPrimary = CreamOnPrimary,
    primaryContainer = CreamPrimaryContainer,
    onPrimaryContainer = CreamOnPrimaryContainer,
    secondary = CreamSecondary,
    onSecondary = CreamOnSecondary,
    secondaryContainer = CreamSecondaryContainer,
    onSecondaryContainer = CreamOnSecondaryContainer,
    tertiary = CreamTertiary,
    onTertiary = CreamOnTertiary,
    tertiaryContainer = CreamTertiaryContainer,
    onTertiaryContainer = CreamOnTertiaryContainer,
    background = CreamBackground,
    onBackground = CreamOnBackground,
    surface = CreamSurface,
    onSurface = CreamOnSurface,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = CreamOnSurfaceVariant,
    surfaceDim = CreamSurfaceDim,
    surfaceBright = CreamSurfaceBright,
    surfaceContainerLowest = CreamSurfaceLowest,
    surfaceContainerLow = CreamSurfaceLow,
    surfaceContainer = CreamSurfaceContainer,
    surfaceContainerHigh = CreamSurfaceHigh,
    surfaceContainerHighest = CreamSurfaceHighest,
    inverseSurface = CreamInverseSurface,
    inverseOnSurface = CreamInverseOnSurface,
    inversePrimary = CreamInversePrimary,
    outline = CreamOutline,
    outlineVariant = CreamOutlineVariant,
    error = CreamError,
    onError = CreamOnError,
    errorContainer = CreamErrorContainer,
    onErrorContainer = CreamOnErrorContainer,
)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = EspressoPrimary,
    onPrimary = EspressoOnPrimary,
    primaryContainer = EspressoPrimaryContainer,
    onPrimaryContainer = EspressoOnPrimaryContainer,
    secondary = EspressoSecondary,
    onSecondary = EspressoOnSecondary,
    secondaryContainer = EspressoSecondaryContainer,
    onSecondaryContainer = EspressoOnSecondaryContainer,
    tertiary = EspressoTertiary,
    onTertiary = EspressoOnTertiary,
    tertiaryContainer = EspressoTertiaryContainer,
    onTertiaryContainer = EspressoOnTertiaryContainer,
    background = EspressoBackground,
    onBackground = EspressoOnBackground,
    surface = EspressoSurface,
    onSurface = EspressoOnSurface,
    surfaceVariant = EspressoSurfaceVariant,
    onSurfaceVariant = EspressoOnSurfaceVariant,
    surfaceDim = EspressoSurfaceDim,
    surfaceBright = EspressoSurfaceBright,
    surfaceContainerLowest = EspressoSurfaceLowest,
    surfaceContainerLow = EspressoSurfaceLow,
    surfaceContainer = EspressoSurfaceContainer,
    surfaceContainerHigh = EspressoSurfaceHigh,
    surfaceContainerHighest = EspressoSurfaceHighest,
    inverseSurface = EspressoInverseSurface,
    inverseOnSurface = EspressoInverseOnSurface,
    inversePrimary = EspressoInversePrimary,
    outline = EspressoOutline,
    outlineVariant = EspressoOutlineVariant,
    error = EspressoError,
    onError = EspressoOnError,
    errorContainer = EspressoErrorContainer,
    onErrorContainer = EspressoOnErrorContainer,
)

// Type scale from the Stitch designs
private val MochiTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = MulishFamily, fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = (-0.5).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = MulishFamily, fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.25).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = MulishFamily, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = MulishFamily, fontWeight = FontWeight.Bold,
        fontSize = 16.sp, lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InstrumentSansFamily, fontWeight = FontWeight.Normal,
        fontSize = 16.sp, lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InstrumentSansFamily, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InstrumentSansFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = InstrumentSansFamily, fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.2.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = SplineSansMonoFamily, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 20.sp,
    ),
)

private val MochiShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun MochiAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            @Suppress("DEPRECATION")
            window.statusBarColor = colorScheme.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = colorScheme.surfaceContainerLow.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = MochiTypography,
        shapes = MochiShapes,
        content = content,
    )
}
