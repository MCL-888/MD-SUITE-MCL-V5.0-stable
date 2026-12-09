package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MdLightColorScheme = lightColorScheme(
    primary = LightPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = LightCyanSoft,
    onPrimaryContainer = LightPrimaryBlueDark,
    secondary = LightCyan,
    onSecondary = Color.White,
    secondaryContainer = LightCyanSoft,
    onSecondaryContainer = LightText,
    tertiary = StatusPurple,
    onTertiary = Color.White,
    tertiaryContainer = StatusPurpleLightBg,
    onTertiaryContainer = StatusPurple,
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightSurfaceSubtle,
    onSurfaceVariant = LightMutedText,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = StatusRed,
    onError = Color.White,
    errorContainer = StatusRedLightBg,
    onErrorContainer = StatusRed
)

private val MdDarkColorScheme = darkColorScheme(
    primary = DarkPrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = DarkCyanSoft,
    onPrimaryContainer = DarkCyan,
    secondary = DarkCyan,
    onSecondary = DarkNavyTopBar,
    secondaryContainer = DarkCyanSoft,
    onSecondaryContainer = DarkText,
    tertiary = StatusPurpleDarkText,
    onTertiary = Color.White,
    tertiaryContainer = StatusPurpleDarkBg,
    onTertiaryContainer = StatusPurpleDarkText,
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkSurfaceSubtle,
    onSurfaceVariant = DarkMutedText,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = StatusRedDarkText,
    onError = Color.White,
    errorContainer = StatusRedDarkBg,
    onErrorContainer = StatusRedDarkText
)

val MdSuiteShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(15.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

object MdSuiteTheme {
    val colors: MdSuiteColors
        @Composable
        @ReadOnlyComposable
        get() = LocalMdColors.current
}

@Composable
fun MdSuiteTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) MdDarkColorScheme else MdLightColorScheme
    val mdColors = if (darkTheme) DarkMdColors else LightMdColors

    CompositionLocalProvider(LocalMdColors provides mdColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MdSuiteTypography,
            shapes = MdSuiteShapes,
            content = content
        )
    }
}
