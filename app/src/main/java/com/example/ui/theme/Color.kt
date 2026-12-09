package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Palette (Executive Industrial MD Suite)
val LightBg = Color(0xFFEEF2F7)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceSubtle = Color(0xFFF6F8FB)
val LightNavyTopBar = Color(0xFF091E3A)
val LightNavySecondary = Color(0xFF102E56)
val LightPrimaryBlue = Color(0xFF0B5ED7)
val LightPrimaryBlueDark = Color(0xFF0847A6)
val LightCyan = Color(0xFF0096C7)
val LightCyanSoft = Color(0xFFE0F2FE)
val LightBorder = Color(0xFFD8E2EE)
val LightText = Color(0xFF10223B)
val LightMutedText = Color(0xFF5A6E89)

// Dark Palette (Executive Industrial MD Suite)
val DarkBg = Color(0xFF060E1C)
val DarkSurface = Color(0xFF0C1C33)
val DarkSurfaceSubtle = Color(0xFF102544)
val DarkNavyTopBar = Color(0xFF09172B)
val DarkNavySecondary = Color(0xFF122A4D)
val DarkPrimaryBlue = Color(0xFF3B82F6)
val DarkPrimaryBlueDark = Color(0xFF2563EB)
val DarkCyan = Color(0xFF38BDF8)
val DarkCyanSoft = Color(0xFF0C314D)
val DarkBorder = Color(0xFF1D375A)
val DarkText = Color(0xFFEAF2FF)
val DarkMutedText = Color(0xFF97ACC9)

// Semantic Status Accents
val StatusRed = Color(0xFFDC2626)
val StatusRedLightBg = Color(0xFFFEE2E2)
val StatusRedDarkBg = Color(0xFF3B1215)
val StatusRedDarkText = Color(0xFFF87171)

val StatusAmber = Color(0xFFD97706)
val StatusAmberLightBg = Color(0xFFFEF3C7)
val StatusAmberDarkBg = Color(0xFF382807)
val StatusAmberDarkText = Color(0xFFFBBF24)

val StatusGreen = Color(0xFF16A34A)
val StatusGreenLightBg = Color(0xFFDCFCE7)
val StatusGreenDarkBg = Color(0xFF113322)
val StatusGreenDarkText = Color(0xFF4ADE80)

val StatusPurple = Color(0xFF6D28D9)
val StatusPurpleLightBg = Color(0xFFEDE9FE)
val StatusPurpleDarkBg = Color(0xFF2E1065)
val StatusPurpleDarkText = Color(0xFFA78BFA)

// Brand Gradient & Special Accents
val BadgeGradientStart = Color(0xFF0B5ED7)
val BadgeGradientEnd = Color(0xFF00B4D8)
val MdvorLight = Color(0xFF0284C7)
val MdvorDark = Color(0xFF38BDF8)

@Immutable
data class MdSuiteColors(
    val isDark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val navyTopBar: Color,
    val navySecondary: Color,
    val primaryBlue: Color,
    val cyan: Color,
    val cyanSoft: Color,
    val border: Color,
    val text: Color,
    val mutedText: Color,
    val red: Color,
    val redText: Color,
    val redBg: Color,
    val amber: Color,
    val amberText: Color,
    val amberBg: Color,
    val green: Color,
    val greenText: Color,
    val greenBg: Color,
    val purple: Color,
    val purpleText: Color,
    val purpleBg: Color,
    val mdvor: Color
)

val LightMdColors = MdSuiteColors(
    isDark = false,
    bg = LightBg,
    surface = LightSurface,
    surfaceSubtle = LightSurfaceSubtle,
    navyTopBar = LightNavyTopBar,
    navySecondary = LightNavySecondary,
    primaryBlue = LightPrimaryBlue,
    cyan = LightCyan,
    cyanSoft = LightCyanSoft,
    border = LightBorder,
    text = LightText,
    mutedText = LightMutedText,
    red = StatusRed,
    redText = StatusRed,
    redBg = StatusRedLightBg,
    amber = StatusAmber,
    amberText = Color(0xFF92400E),
    amberBg = StatusAmberLightBg,
    green = StatusGreen,
    greenText = Color(0xFF15803D),
    greenBg = StatusGreenLightBg,
    purple = StatusPurple,
    purpleText = StatusPurple,
    purpleBg = StatusPurpleLightBg,
    mdvor = MdvorLight
)

val DarkMdColors = MdSuiteColors(
    isDark = true,
    bg = DarkBg,
    surface = DarkSurface,
    surfaceSubtle = DarkSurfaceSubtle,
    navyTopBar = DarkNavyTopBar,
    navySecondary = DarkNavySecondary,
    primaryBlue = DarkPrimaryBlue,
    cyan = DarkCyan,
    cyanSoft = DarkCyanSoft,
    border = DarkBorder,
    text = DarkText,
    mutedText = DarkMutedText,
    red = StatusRed,
    redText = StatusRedDarkText,
    redBg = StatusRedDarkBg,
    amber = StatusAmber,
    amberText = StatusAmberDarkText,
    amberBg = StatusAmberDarkBg,
    green = StatusGreen,
    greenText = StatusGreenDarkText,
    greenBg = StatusGreenDarkBg,
    purple = StatusPurple,
    purpleText = StatusPurpleDarkText,
    purpleBg = StatusPurpleDarkBg,
    mdvor = MdvorDark
)

val LocalMdColors = staticCompositionLocalOf { LightMdColors }
