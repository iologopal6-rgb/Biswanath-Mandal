package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val ArenaDarkColorScheme = darkColorScheme(
    primary = ArenaOrange,
    onPrimary = Color.White,
    primaryContainer = ArenaOrangeContainer,
    onPrimaryContainer = ArenaTextPrimary,
    secondary = ArenaEmerald,
    onSecondary = ArenaObsidian,
    secondaryContainer = ArenaEmeraldSurface,
    onSecondaryContainer = ArenaEmeraldText,
    tertiary = ArenaOrangeDeep,
    onTertiary = Color.White,
    background = ArenaObsidian,
    onBackground = ArenaTextPrimary,
    surface = ArenaSlate,
    onSurface = ArenaTextPrimary,
    surfaceVariant = ArenaCard,
    onSurfaceVariant = ArenaTextSecondary,
    surfaceContainerLowest = ArenaObsidian,
    surfaceContainerLow = ArenaSlate,
    surfaceContainer = ArenaCard,
    surfaceContainerHigh = ArenaCardElevated,
    surfaceContainerHighest = ArenaControlSurface,
    outline = ArenaBorder,
    outlineVariant = ArenaBorder,
    error = ArenaDanger,
    onError = Color.White,
    errorContainer = ArenaDangerContainer,
    onErrorContainer = Color(0xFFFCA5A5)
)

private val ArenaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun FFArenaTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
            }
        }
    }

    MaterialTheme(
        colorScheme = ArenaDarkColorScheme,
        typography = ArenaTypography,
        shapes = ArenaShapes,
        content = content
    )
}
