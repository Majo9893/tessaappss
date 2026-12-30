package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.LauncherThemePreset

@Immutable
data class HudPalette(
    val bgDeep: Color,
    val bgGradientEnd: Color,
    val panelBg: Color,
    val panelBorder: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentGlow: Color,
    val gridLine: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val isDark: Boolean
)

val LocalHudPalette = staticCompositionLocalOf {
    HudPalette(
        bgDeep = NavyBgDeep,
        bgGradientEnd = NavyBgSurface,
        panelBg = NavyPanel,
        panelBorder = NavyPanelBorder,
        accent = NavyPrimary,
        accentSecondary = NavySecondary,
        accentGlow = NavyPrimary.copy(alpha = 0.25f),
        gridLine = NavyPrimary.copy(alpha = 0.08f),
        textPrimary = NavyOnDark,
        textMuted = NavyMuted,
        isDark = true
    )
}

private val HudShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun OctaHudTheme(
    preset: LauncherThemePreset = LauncherThemePreset.DEEP_NAVY,
    isDark: Boolean = true,
    content: @Composable () -> Unit
) {
    val hudPalette = if (!isDark) {
        val accent = when (preset) {
            LauncherThemePreset.DEEP_NAVY -> NavyDayPrimary
            LauncherThemePreset.HOLO_CYAN -> Color(0xFF007A99)
            LauncherThemePreset.AMBER_NIGHT -> Color(0xFFB55D00)
            LauncherThemePreset.SKODA_EMERALD -> Color(0xFF0B7D42)
        }
        val secondary = when (preset) {
            LauncherThemePreset.DEEP_NAVY -> NavyDaySecondary
            LauncherThemePreset.HOLO_CYAN -> Color(0xFF00557A)
            LauncherThemePreset.AMBER_NIGHT -> Color(0xFF8C4100)
            LauncherThemePreset.SKODA_EMERALD -> Color(0xFF065A30)
        }
        HudPalette(
            bgDeep = NavyDayBg,
            bgGradientEnd = NavyDaySurface,
            panelBg = NavyDayPanel,
            panelBorder = accent.copy(alpha = 0.28f),
            accent = accent,
            accentSecondary = secondary,
            accentGlow = accent.copy(alpha = 0.14f),
            gridLine = accent.copy(alpha = 0.08f),
            textPrimary = NavyDayText,
            textMuted = NavyDayMuted,
            isDark = false
        )
    } else {
        when (preset) {
            LauncherThemePreset.DEEP_NAVY -> HudPalette(
                bgDeep = NavyBgDeep,
                bgGradientEnd = NavyBgSurface,
                panelBg = NavyPanel,
                panelBorder = NavyPanelBorder,
                accent = NavyPrimary,
                accentSecondary = NavySecondary,
                accentGlow = NavyPrimary.copy(alpha = 0.26f),
                gridLine = NavyPrimary.copy(alpha = 0.09f),
                textPrimary = NavyOnDark,
                textMuted = NavyMuted,
                isDark = true
            )
            LauncherThemePreset.HOLO_CYAN -> HudPalette(
                bgDeep = HoloBgDeep,
                bgGradientEnd = HoloBgSurface,
                panelBg = HoloPanel,
                panelBorder = HoloBorder,
                accent = HoloPrimary,
                accentSecondary = HoloSecondary,
                accentGlow = HoloPrimary.copy(alpha = 0.28f),
                gridLine = HoloPrimary.copy(alpha = 0.11f),
                textPrimary = Color(0xFFE7FBFF),
                textMuted = Color(0xFF72ABB8),
                isDark = true
            )
            LauncherThemePreset.AMBER_NIGHT -> HudPalette(
                bgDeep = AmberBgDeep,
                bgGradientEnd = AmberBgSurface,
                panelBg = AmberPanel,
                panelBorder = AmberBorder,
                accent = AmberPrimary,
                accentSecondary = AmberSecondary,
                accentGlow = AmberPrimary.copy(alpha = 0.24f),
                gridLine = AmberPrimary.copy(alpha = 0.08f),
                textPrimary = Color(0xFFFFF3E0),
                textMuted = Color(0xFFC29B72),
                isDark = true
            )
            LauncherThemePreset.SKODA_EMERALD -> HudPalette(
                bgDeep = EmeraldBgDeep,
                bgGradientEnd = EmeraldBgSurface,
                panelBg = EmeraldPanel,
                panelBorder = EmeraldBorder,
                accent = EmeraldPrimary,
                accentSecondary = EmeraldSecondary,
                accentGlow = EmeraldPrimary.copy(alpha = 0.24f),
                gridLine = EmeraldPrimary.copy(alpha = 0.09f),
                textPrimary = Color(0xFFE8FFF2),
                textMuted = Color(0xFF76B293),
                isDark = true
            )
        }
    }

    val colorScheme = if (hudPalette.isDark) {
        darkColorScheme(
            primary = hudPalette.accent,
            onPrimary = Color(0xFF001A28),
            secondary = hudPalette.accentSecondary,
            onSecondary = Color.White,
            background = hudPalette.bgDeep,
            onBackground = hudPalette.textPrimary,
            surface = hudPalette.bgGradientEnd,
            onSurface = hudPalette.textPrimary,
            surfaceVariant = hudPalette.panelBg,
            onSurfaceVariant = hudPalette.textMuted,
            outline = hudPalette.panelBorder,
            error = StatusAlert
        )
    } else {
        lightColorScheme(
            primary = hudPalette.accent,
            onPrimary = Color.White,
            secondary = hudPalette.accentSecondary,
            onSecondary = Color.White,
            background = hudPalette.bgDeep,
            onBackground = hudPalette.textPrimary,
            surface = hudPalette.bgGradientEnd,
            onSurface = hudPalette.textPrimary,
            surfaceVariant = hudPalette.panelBg,
            onSurfaceVariant = hudPalette.textMuted,
            outline = hudPalette.panelBorder,
            error = StatusAlert
        )
    }

    CompositionLocalProvider(LocalHudPalette provides hudPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = OctaHudTypography,
            shapes = HudShapes,
            content = content
        )
    }
}
