package com.adityaverma.liftify.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LiftifyDarkColorScheme = darkColorScheme(
    primary = LiftifyPrimary,
    onPrimary = Color.White,
    primaryContainer = LiftifyPrimaryDark,
    onPrimaryContainer = Color.White,
    secondary = LiftifyInfo,
    onSecondary = Color.White,
    background = LiftifyBackgroundDark,
    onBackground = LiftifyTextPrimaryDark,
    surface = LiftifySurfaceDark,
    onSurface = LiftifyTextPrimaryDark,
    onSurfaceVariant = LiftifyTextSecondaryDark,
    outline = LiftifyOutlineDark,
    error = LiftifyError,
    onError = Color.White
)

private val LiftifyLightColorScheme = lightColorScheme(
    primary = LiftifyPrimary,
    onPrimary = Color.White,
    primaryContainer = LiftifyPrimaryLight,
    onPrimaryContainer = Color.White,
    secondary = LiftifyInfo,
    onSecondary = Color.White,
    background = LiftifyBackgroundLight,
    onBackground = LiftifyTextPrimaryLight,
    surface = LiftifySurfaceLight,
    onSurface = LiftifyTextPrimaryLight,
    onSurfaceVariant = LiftifyTextSecondaryLight,
    outline = LiftifyOutlineLight,
    error = LiftifyError,
    onError = Color.White
)

enum class LiftifyAppearance {
    LIGHT, DARK, SYSTEM
}

object LiftifyDesignSystem {
    val spacing = LiftifySpacing()
    val elevation = LiftifyElevation()
    
    // Semantic accessors
    val success: Color @Composable get() = LiftifySuccess
    val warning: Color @Composable get() = LiftifyWarning
    val info: Color @Composable get() = LiftifyInfo
}

@Composable
fun LiftifyTheme(
    appearance: LiftifyAppearance = LiftifyAppearance.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (appearance) {
        LiftifyAppearance.LIGHT -> false
        LiftifyAppearance.DARK -> true
        LiftifyAppearance.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) LiftifyDarkColorScheme else LiftifyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = LiftifyShapes,
        content = content
    )
}
