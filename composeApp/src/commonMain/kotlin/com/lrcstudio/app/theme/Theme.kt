package com.lrcstudio.app.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

val LocalSnapSurface = staticCompositionLocalOf { Color.Unspecified }

private val baseLightColorScheme = lightColorScheme(
    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    outline = md_theme_light_outline,
    outlineVariant = md_theme_light_outlineVariant,
)

private val baseDarkColorScheme = darkColorScheme(
    primary = md_theme_dark_primary,
    onPrimary = md_theme_dark_onPrimary,
    primaryContainer = md_theme_dark_primaryContainer,
    onPrimaryContainer = md_theme_dark_onPrimaryContainer,
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    error = md_theme_dark_error,
    background = md_theme_dark_background,
    onBackground = md_theme_dark_onBackground,
    surface = md_theme_dark_surface,
    onSurface = md_theme_dark_onSurface,
    surfaceVariant = md_theme_dark_surfaceVariant,
    onSurfaceVariant = md_theme_dark_onSurfaceVariant,
    outline = md_theme_dark_outline,
    outlineVariant = md_theme_dark_outlineVariant,
)

private fun customAccentScheme(seed: Color, isDark: Boolean): ColorScheme {
    val base = if (isDark) baseDarkColorScheme else baseLightColorScheme
    val s = generateAccentScheme(seed, isDark)
    val bg = s.background
    val sv = s.surfaceVariant

    return base.copy(
        primary = s.primary,
        onPrimary = s.onPrimary,
        primaryContainer = s.primaryContainer,
        onPrimaryContainer = s.onPrimaryContainer,
        secondary = s.secondary,
        onSecondary = s.onSecondary,
        secondaryContainer = s.secondaryContainer,
        onSecondaryContainer = s.onSecondaryContainer,
        tertiary = s.tertiary,
        onTertiary = s.onTertiary,
        tertiaryContainer = s.tertiaryContainer,
        onTertiaryContainer = s.onTertiaryContainer,
        background = bg,
        onBackground = s.onBackground,
        surface = bg,
        onSurface = s.onSurface,
        surfaceVariant = sv,
        onSurfaceVariant = s.onSurfaceVariant,
        outline = s.outline,
        outlineVariant = s.outlineVariant,
        surfaceTint = s.primary,
        surfaceContainerLow = lerp(bg, sv, if (isDark) 0.17f else 0.25f),
        surfaceContainer = lerp(bg, sv, if (isDark) 0.25f else 0.5f),
        surfaceContainerHigh = lerp(bg, sv, if (isDark) 0.46f else 0.75f),
        surfaceContainerHighest = if (isDark) lerp(bg, sv, 0.67f) else sv,
        surfaceBright = if (isDark) lerp(bg, sv, 0.75f) else bg,
        surfaceDim = if (isDark) bg else lerp(bg, sv, 0.85f),
    )
}

@Composable
fun LRCStudioTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: AccentPreset = AccentPreset.Purple,
    customAccent: Color? = null,
    content: @Composable () -> Unit
) {
    val originalScheme = if (customAccent != null) {
        customAccentScheme(customAccent, darkTheme)
    } else if (darkTheme) {
        val bg = accent.darkBackground
        val sv = accent.darkSurfaceVariant
        baseDarkColorScheme.copy(
            primary = accent.darkPrimary,
            onPrimary = accent.darkOnPrimary,
            primaryContainer = accent.darkPrimaryContainer,
            onPrimaryContainer = accent.darkOnPrimaryContainer,
            background = bg,
            onBackground = accent.darkOnBackground,
            surface = bg,
            onSurface = accent.darkOnBackground,
            surfaceVariant = sv,
            onSurfaceVariant = accent.darkOnSurfaceVariant,
            tertiaryContainer = accent.darkTertiaryContainer,
            onTertiaryContainer = accent.darkOnTertiaryContainer,
            outline = accent.darkOutline,
            outlineVariant = accent.darkOutlineVariant,
            surfaceTint = accent.darkPrimary,
            surfaceContainerLow = lerp(bg, sv, 0.17f),
            surfaceContainer = lerp(bg, sv, 0.25f),
            surfaceContainerHigh = lerp(bg, sv, 0.46f),
            surfaceContainerHighest = lerp(bg, sv, 0.67f),
            surfaceBright = lerp(bg, sv, 0.75f),
            surfaceDim = bg,
        )
    } else {
        val bg = accent.lightBackground
        val sv = accent.lightSurfaceVariant
        baseLightColorScheme.copy(
            primary = accent.lightPrimary,
            onPrimary = accent.lightOnPrimary,
            primaryContainer = accent.lightPrimaryContainer,
            onPrimaryContainer = accent.lightOnPrimaryContainer,
            background = bg,
            onBackground = accent.lightOnBackground,
            surface = bg,
            onSurface = accent.lightOnBackground,
            surfaceVariant = sv,
            onSurfaceVariant = accent.lightOnSurfaceVariant,
            tertiaryContainer = accent.lightTertiaryContainer,
            onTertiaryContainer = accent.lightOnTertiaryContainer,
            outline = accent.lightOutline,
            outlineVariant = accent.lightOutlineVariant,
            surfaceTint = accent.lightPrimary,
            surfaceContainerLow = lerp(bg, sv, 0.25f),
            surfaceContainer = lerp(bg, sv, 0.5f),
            surfaceContainerHigh = lerp(bg, sv, 0.75f),
            surfaceContainerHighest = sv,
            surfaceBright = bg,
            surfaceDim = lerp(bg, sv, 0.85f),
        )
    }
val targetScheme = if (darkTheme) {
    val isBeyondDefault =
        accent == AccentPreset.Purple && customAccent == null

    originalScheme.copy(
        primary = if (isBeyondDefault)
            Color(0xFF8B5CF6)
        else originalScheme.primary,

        onPrimary = if (isBeyondDefault)
            Color(0xFF08080C)
        else originalScheme.onPrimary,

        primaryContainer = if (isBeyondDefault)
            Color(0xFF382268)
        else originalScheme.primaryContainer,

        onPrimaryContainer = if (isBeyondDefault)
            Color(0xFFFFFFFF)
        else originalScheme.onPrimaryContainer,

        secondary = if (isBeyondDefault)
            Color(0xFF06B6D4)
        else originalScheme.secondary,

        onSecondary = if (isBeyondDefault)
            Color(0xFF08080C)
        else originalScheme.onSecondary,

        tertiary = if (isBeyondDefault)
            Color(0xFF22D3EE)
        else originalScheme.tertiary,

        onTertiary = if (isBeyondDefault)
            Color(0xFF08080C)
        else originalScheme.onTertiary,

        background = Color(0xFF08080C),
        onBackground = Color(0xFFFFFFFF),

        surface = Color(0xFF08080C),
        onSurface = Color(0xFFFFFFFF),

        surfaceVariant = Color(0xFF15151F),
        onSurfaceVariant = Color(0xFFA1A1AA),

        surfaceContainerLow = Color(0xFF101018),
        surfaceContainer = Color(0xFF15151F),
        surfaceContainerHigh = Color(0xFF1C1C2A),
        surfaceContainerHighest = Color(0xFF252536),

        surfaceBright = Color(0xFF252536),
        surfaceDim = Color(0xFF08080C),

        outline = Color(0xFF71717A),
        outlineVariant = Color(0xFF2D2D3D),

        surfaceTint = Color.Transparent
    )
} else {
    originalScheme
}
    val normalSpec = tween<Color>(durationMillis = 200)
    val snapSpec = tween<Color>(durationMillis = 0)
    val bg by animateColorAsState(targetScheme.background, normalSpec, label = "bg")
    val onBg by animateColorAsState(targetScheme.onBackground, snapSpec, label = "onBg")
    val primary by animateColorAsState(targetScheme.primary, snapSpec, label = "primary")
    val onPrimary by animateColorAsState(targetScheme.onPrimary, snapSpec, label = "onPrimary")
    val primaryContainer by animateColorAsState(targetScheme.primaryContainer, normalSpec, label = "primaryContainer")
    val onPrimaryContainer by animateColorAsState(targetScheme.onPrimaryContainer, snapSpec, label = "onPrimaryContainer")
    val surface by animateColorAsState(targetScheme.surface, normalSpec, label = "surface")
    val snapSurface by animateColorAsState(targetScheme.surface, snapSpec, label = "snapSurface")
    val onSurface by animateColorAsState(targetScheme.onSurface, snapSpec, label = "onSurface")
    val surfaceVariant by animateColorAsState(targetScheme.surfaceVariant, normalSpec, label = "surfaceVariant")
    val onSurfaceVariant by animateColorAsState(targetScheme.onSurfaceVariant, snapSpec, label = "onSurfaceVariant")
    val surfaceTint by animateColorAsState(targetScheme.surfaceTint, normalSpec, label = "surfaceTint")
    val tertiaryContainer by animateColorAsState(targetScheme.tertiaryContainer, normalSpec, label = "tertiaryContainer")
    val onTertiaryContainer by animateColorAsState(targetScheme.onTertiaryContainer, snapSpec, label = "onTertiaryContainer")
    val outline by animateColorAsState(targetScheme.outline, snapSpec, label = "outline")
    val outlineVariant by animateColorAsState(targetScheme.outlineVariant, snapSpec, label = "outlineVariant")

    CompositionLocalProvider(LocalSnapSurface provides snapSurface) {
        MaterialTheme(
            colorScheme = targetScheme.copy(
                primary = primary,
                onPrimary = onPrimary,
                primaryContainer = primaryContainer,
                onPrimaryContainer = onPrimaryContainer,
                background = bg,
                onBackground = onBg,
                surface = surface,
                onSurface = onSurface,
                surfaceVariant = surfaceVariant,
                onSurfaceVariant = onSurfaceVariant,
                tertiaryContainer = tertiaryContainer,
                onTertiaryContainer = onTertiaryContainer,
                outline = outline,
                outlineVariant = outlineVariant,
                surfaceTint = surfaceTint,
            ),
            typography = AppTypography,
            content = content
        )
    }
}
