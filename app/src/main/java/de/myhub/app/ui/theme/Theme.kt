package de.myhub.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val label: String) {
    SYSTEM("System"), DARK("Dunkel"), LIGHT("Hell")
}

data class AccentOption(val name: String, val color: Color)

val AccentOptions = listOf(
    AccentOption("Violett", Color(0xFF8B7CFF)),
    AccentOption("Blau", Color(0xFF4DA3FF)),
    AccentOption("Grün", Color(0xFF3DDC97)),
    AccentOption("Orange", Color(0xFFFF9F43)),
    AccentOption("Pink", Color(0xFFFF6FAE)),
    AccentOption("Rot", Color(0xFFFF5C5C)),
)

private val MyHubShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun MyHubTheme(
    themeMode: ThemeMode,
    accentIndex: Int,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val accent = AccentOptions.getOrElse(accentIndex) { AccentOptions.first() }.color
    val onAccent = if (accent.luminance() > 0.5f) Color.Black else Color.White

    val colors = if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = Color.White,
            secondary = accent,
            background = Color(0xFF0B0B0F),
            onBackground = Color(0xFFECECF1),
            surface = Color(0xFF0B0B0F),
            onSurface = Color(0xFFECECF1),
            surfaceVariant = Color(0xFF1A1A22),
            onSurfaceVariant = Color(0xFFA9A9B8),
            surfaceContainer = Color(0xFF15151B),
            surfaceContainerHigh = Color(0xFF1C1C24),
            outline = Color(0xFF3A3A46),
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = Color(0xFF111116),
            secondary = accent,
            background = Color(0xFFF6F6FA),
            onBackground = Color(0xFF111116),
            surface = Color(0xFFF6F6FA),
            onSurface = Color(0xFF111116),
            surfaceVariant = Color(0xFFE8E8F0),
            onSurfaceVariant = Color(0xFF5A5A6A),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceContainerHigh = Color(0xFFF0F0F6),
            outline = Color(0xFFC4C4D0),
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    MaterialTheme(colorScheme = colors, shapes = MyHubShapes, content = content)
}
