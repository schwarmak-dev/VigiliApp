package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode(val id: String, val displayName: String, val subtitle: String) {
    OBSIDIANA_OLED(
        id = "obsidiana_oled",
        displayName = "Obsidiana OLED",
        subtitle = "Negro puro estilo X e Instagram con acentos limpios"
    ),
    NOCTURNAL_MYSTIC(
        id = "nocturnal_mystic",
        displayName = "Nocturno Místico",
        subtitle = "Obsidiana profunda, violeta amatista y acentos dorados"
    ),
    ORGANIC_DARK(
        id = "organic_dark",
        displayName = "Oscuro Orgánico",
        subtitle = "Carbón cálido, musgo profundo y bronce mate"
    ),
    OLD_ROSE(
        id = "old_rose",
        displayName = "Rosa Viejo · Cuarzo",
        subtitle = "Ciruela cálida, palo de rosa y malva empolvado"
    ),
    PARCHMENT(
        id = "parchment",
        displayName = "Pergamino",
        subtitle = "Papel crema mate y tinta sepia para lectura diurna"
    );

    companion object {
        fun fromId(id: String?): AppThemeMode =
            entries.firstOrNull { it.id == id } ?: OBSIDIANA_OLED
    }
}

@Immutable
data class VigiliaPalette(
    val bg: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSecondary: Color,
    val accentMuted: Color,
    val danger: Color,
    val isDark: Boolean
)

val LocalVigiliaPalette = staticCompositionLocalOf {
    VigiliaPalette(
        bg = OledBg,
        surface = OledSurface,
        surfaceElevated = OledSurfaceElevated,
        border = OledBorder,
        textPrimary = OledTextPrimary,
        textSecondary = OledTextSecondary,
        accent = OledAccent,
        onAccent = OledOnAccent,
        accentSecondary = OledAccentSecondary,
        accentMuted = OledAccentMuted,
        danger = OledDanger,
        isDark = true
    )
}

private val VigiliaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

fun paletteFor(mode: AppThemeMode): VigiliaPalette = when (mode) {
    AppThemeMode.OBSIDIANA_OLED -> VigiliaPalette(
        bg = OledBg,
        surface = OledSurface,
        surfaceElevated = OledSurfaceElevated,
        border = OledBorder,
        textPrimary = OledTextPrimary,
        textSecondary = OledTextSecondary,
        accent = OledAccent,
        onAccent = OledOnAccent,
        accentSecondary = OledAccentSecondary,
        accentMuted = OledAccentMuted,
        danger = OledDanger,
        isDark = true
    )
    AppThemeMode.NOCTURNAL_MYSTIC -> VigiliaPalette(
        bg = NocturnalBg,
        surface = NocturnalSurface,
        surfaceElevated = NocturnalSurfaceElevated,
        border = NocturnalBorder,
        textPrimary = NocturnalTextPrimary,
        textSecondary = NocturnalTextSecondary,
        accent = NocturnalAccent,
        onAccent = NocturnalOnAccent,
        accentSecondary = NocturnalAccentSecondary,
        accentMuted = NocturnalAccentMuted,
        danger = NocturnalDanger,
        isDark = true
    )
    AppThemeMode.ORGANIC_DARK -> VigiliaPalette(
        bg = OrganicBg,
        surface = OrganicSurface,
        surfaceElevated = OrganicSurfaceElevated,
        border = OrganicBorder,
        textPrimary = OrganicTextPrimary,
        textSecondary = OrganicTextSecondary,
        accent = OrganicAccent,
        onAccent = OrganicOnAccent,
        accentSecondary = OrganicAccentSecondary,
        accentMuted = OrganicAccentMuted,
        danger = OrganicDanger,
        isDark = true
    )
    AppThemeMode.OLD_ROSE -> VigiliaPalette(
        bg = RoseBg,
        surface = RoseSurface,
        surfaceElevated = RoseSurfaceElevated,
        border = RoseBorder,
        textPrimary = RoseTextPrimary,
        textSecondary = RoseTextSecondary,
        accent = RoseAccent,
        onAccent = RoseOnAccent,
        accentSecondary = RoseAccentSecondary,
        accentMuted = RoseAccentMuted,
        danger = RoseDanger,
        isDark = true
    )
    AppThemeMode.PARCHMENT -> VigiliaPalette(
        bg = ParchmentBg,
        surface = ParchmentSurface,
        surfaceElevated = ParchmentSurfaceElevated,
        border = ParchmentBorder,
        textPrimary = ParchmentTextPrimary,
        textSecondary = ParchmentTextSecondary,
        accent = ParchmentAccent,
        onAccent = ParchmentOnAccent,
        accentSecondary = ParchmentAccentSecondary,
        accentMuted = ParchmentAccentMuted,
        danger = ParchmentDanger,
        isDark = false
    )
}

@Composable
fun VigiliaTheme(
    themeMode: AppThemeMode = AppThemeMode.OBSIDIANA_OLED,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(themeMode)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentMuted,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accentSecondary,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.surfaceElevated,
            onSecondaryContainer = palette.textPrimary,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = palette.onAccent
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentMuted,
            onPrimaryContainer = palette.textPrimary,
            secondary = palette.accentSecondary,
            onSecondary = palette.onAccent,
            secondaryContainer = palette.surfaceElevated,
            onSecondaryContainer = palette.textPrimary,
            background = palette.bg,
            onBackground = palette.textPrimary,
            surface = palette.surface,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.border,
            error = palette.danger,
            onError = palette.onAccent
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !palette.isDark
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !palette.isDark
            }
        }
    }

    CompositionLocalProvider(LocalVigiliaPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = VigiliaShapes,
            content = content
        )
    }
}
