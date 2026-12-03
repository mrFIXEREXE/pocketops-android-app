package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PocketOpsDarkColorScheme = darkColorScheme(
    primary = PocketAccentPurple,
    onPrimary = Color.White,
    primaryContainer = PocketAccentPurpleSoft,
    onPrimaryContainer = PocketAccentPurpleLight,
    secondary = PocketSuccessGreen,
    onSecondary = Color(0xFF062118),
    secondaryContainer = PocketSuccessGreenSoft,
    onSecondaryContainer = PocketSuccessGreen,
    tertiary = PocketWarningAmber,
    onTertiary = Color(0xFF281900),
    tertiaryContainer = PocketWarningAmberSoft,
    onTertiaryContainer = PocketWarningAmber,
    error = PocketErrorCoral,
    onError = Color.White,
    errorContainer = PocketErrorCoralSoft,
    onErrorContainer = PocketErrorCoral,
    background = PocketBgDark,
    onBackground = PocketTextPrimaryDark,
    surface = PocketCardDark,
    onSurface = PocketTextPrimaryDark,
    surfaceVariant = PocketSurfaceElevatedDark,
    onSurfaceVariant = PocketTextSecondaryDark,
    surfaceContainerLowest = PocketBgDark,
    surfaceContainerLow = PocketCardDark,
    surfaceContainer = PocketCardDark,
    surfaceContainerHigh = PocketSurfaceElevatedDark,
    surfaceContainerHighest = Color(0xFF263856),
    outline = PocketOutlineDark,
    outlineVariant = Color(0xFF1F2D45)
)

private val PocketOpsLightColorScheme = lightColorScheme(
    primary = PocketPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = PocketPrimaryContainerLight,
    onPrimaryContainer = PocketPrimaryLight,
    secondary = PocketSuccessLight,
    onSecondary = Color.White,
    secondaryContainer = PocketSuccessContainerLight,
    onSecondaryContainer = PocketSuccessLight,
    tertiary = PocketWarningAmber,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFF0D4),
    onTertiaryContainer = Color(0xFF8C5A00),
    error = Color(0xFFD93B4E),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E8),
    onErrorContainer = Color(0xFF9C1F2F),
    background = PocketBgLight,
    onBackground = PocketTextPrimaryLight,
    surface = PocketCardLight,
    onSurface = PocketTextPrimaryLight,
    surfaceVariant = PocketSurfaceElevatedLight,
    onSurfaceVariant = PocketTextSecondaryLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PocketCardLight,
    surfaceContainer = PocketCardLight,
    surfaceContainerHigh = PocketSurfaceElevatedLight,
    surfaceContainerHighest = Color(0xFFE0E8F4),
    outline = PocketOutlineLight,
    outlineVariant = Color(0xFFE4ECF6)
)

val PocketOpsShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Immutable
data class PocketOpsSemanticColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val cardBorder: Color
)

val LocalPocketOpsColors = staticCompositionLocalOf {
    PocketOpsSemanticColors(
        success = PocketSuccessGreen,
        successContainer = PocketSuccessGreenSoft,
        warning = PocketWarningAmber,
        warningContainer = PocketWarningAmberSoft,
        cardBorder = PocketOutlineDark
    )
}

enum class AppThemeMode { DARK, LIGHT, SYSTEM }

@Composable
fun PocketOpsTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colorScheme = if (useDark) PocketOpsDarkColorScheme else PocketOpsLightColorScheme
    val semanticColors = if (useDark) {
        PocketOpsSemanticColors(
            success = PocketSuccessGreen,
            successContainer = PocketSuccessGreenSoft,
            warning = PocketWarningAmber,
            warningContainer = PocketWarningAmberSoft,
            cardBorder = PocketOutlineDark
        )
    } else {
        PocketOpsSemanticColors(
            success = PocketSuccessLight,
            successContainer = PocketSuccessContainerLight,
            warning = Color(0xFFD98200),
            warningContainer = Color(0xFFFFF0D4),
            cardBorder = PocketOutlineLight
        )
    }

    androidx.compose.runtime.CompositionLocalProvider(
        LocalPocketOpsColors provides semanticColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = pocketOpsTypography(isArabic = isArabic),
            shapes = PocketOpsShapes,
            content = content
        )
    }
}
