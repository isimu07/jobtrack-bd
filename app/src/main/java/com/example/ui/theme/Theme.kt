package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.model.AppLanguage
import com.example.core.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = SlateSecondary,
    onSecondary = SlateOnSecondary,
    secondaryContainer = SlateSecondaryContainer,
    onSecondaryContainer = SlateOnSecondaryContainer,
    tertiary = GoldTertiary,
    onTertiary = GoldOnTertiary,
    tertiaryContainer = GoldTertiaryContainer,
    onTertiaryContainer = GoldOnTertiaryContainer,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusOverdueLight,
    onError = Color.White,
    errorContainer = StatusOverdueBgLight,
    onErrorContainer = StatusOverdueLight
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = EmeraldOnPrimaryDark,
    primaryContainer = EmeraldPrimaryContainerDark,
    onPrimaryContainer = EmeraldOnPrimaryContainerDark,
    secondary = SlateSecondaryDark,
    onSecondary = SlateOnSecondaryDark,
    secondaryContainer = SlateSecondaryContainerDark,
    onSecondaryContainer = SlateOnSecondaryContainerDark,
    tertiary = GoldTertiaryDark,
    onTertiary = GoldOnTertiaryDark,
    tertiaryContainer = GoldTertiaryContainerDark,
    onTertiaryContainer = GoldOnTertiaryContainerDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = StatusOverdueDark,
    onError = Color.Black,
    errorContainer = StatusOverdueBgDark,
    onErrorContainer = StatusOverdueDark
)

@Immutable
data class SemanticColors(
    val completed: Color,
    val completedContainer: Color,
    val upcoming: Color,
    val upcomingContainer: Color,
    val dueSoon: Color,
    val dueSoonContainer: Color,
    val overdue: Color,
    val overdueContainer: Color,
    val neutral: Color,
    val neutralContainer: Color
)

private val LightSemanticColors = SemanticColors(
    completed = StatusCompletedLight,
    completedContainer = StatusCompletedBgLight,
    upcoming = StatusUpcomingLight,
    upcomingContainer = StatusUpcomingBgLight,
    dueSoon = StatusDueSoonLight,
    dueSoonContainer = StatusDueSoonBgLight,
    overdue = StatusOverdueLight,
    overdueContainer = StatusOverdueBgLight,
    neutral = StatusNeutralLight,
    neutralContainer = StatusNeutralBgLight
)

private val DarkSemanticColors = SemanticColors(
    completed = StatusCompletedDark,
    completedContainer = StatusCompletedBgDark,
    upcoming = StatusUpcomingDark,
    upcomingContainer = StatusUpcomingBgDark,
    dueSoon = StatusDueSoonDark,
    dueSoonContainer = StatusDueSoonBgDark,
    overdue = StatusOverdueDark,
    overdueContainer = StatusOverdueBgDark,
    neutral = StatusNeutralDark,
    neutralContainer = StatusNeutralBgDark
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

val JobTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JobTrackTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    language: AppLanguage = AppLanguage.EN,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val semanticColors = if (isDark) DarkSemanticColors else LightSemanticColors
    val typography = buildJobTrackTypography(isBengali = language == AppLanguage.BN)

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = JobTrackShapes,
            content = content
        )
    }
}
