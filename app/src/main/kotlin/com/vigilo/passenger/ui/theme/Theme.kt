package com.vigilo.passenger.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val VigiloDarkColorScheme = darkColorScheme(
    primary = VigiloTealPrimary,
    onPrimary = Color(0xFF041E22),
    primaryContainer = Color(0xFF14373B),
    onPrimaryContainer = Color(0xFFA8E0DF),
    secondary = VigiloMintSecondary,
    onSecondary = Color(0xFF06231E),
    secondaryContainer = Color(0xFF1E3A34),
    onSecondaryContainer = Color(0xFFB4E3D8),
    tertiary = Color(0xFF81C784),
    onTertiary = Color(0xFF003314),
    background = VigiloObsidianBg,
    onBackground = VigiloTextPrimary,
    surface = VigiloSurfaceDark,
    onSurface = VigiloTextPrimary,
    surfaceVariant = VigiloSurfaceVariant,
    onSurfaceVariant = VigiloTextSecondary,
    surfaceContainer = Color(0xFF161E24),
    surfaceContainerHigh = Color(0xFF1D262F),
    surfaceContainerHighest = Color(0xFF26323D),
    error = VigiloSurgeCritical,
    onError = Color.White,
    outline = VigiloCardBorder,
    outlineVariant = Color(0xFF202C36)
)

private val VigiloLightColorScheme = lightColorScheme(
    primary = Color(0xFF2D6A6B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2E8E6),
    onPrimaryContainer = Color(0xFF072021),
    secondary = Color(0xFF3B7265),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3EDE5),
    onSecondaryContainer = Color(0xFF0D2520),
    background = Color(0xFFF6F8F9),
    onBackground = Color(0xFF121B20),
    surface = Color.White,
    onSurface = Color(0xFF121B20),
    surfaceVariant = Color(0xFFE2E7EA),
    onSurfaceVariant = Color(0xFF49545A),
    surfaceContainer = Color(0xFFECEFF1),
    surfaceContainerHigh = Color(0xFFE2E7EA),
    surfaceContainerHighest = Color(0xFFD7DEE2),
    outline = Color(0xFFB0B9BE),
    outlineVariant = Color(0xFFCCD4D9)
)

@Composable
fun VigiloPassengerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true, // Enables dynamic wallpaper colors on Android 12+ (API 31+)
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> VigiloDarkColorScheme
        else -> VigiloLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = colorScheme.background.toArgb()
                window.navigationBarColor = colorScheme.background.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
