package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.model.ThemeMode
import kotlinx.coroutines.delay

val NoorShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private data class GoogleDynamicPalette(
    val primaryLight: Color,
    val secondaryLight: Color,
    val tertiaryLight: Color,
    val primaryDark: Color,
    val secondaryDark: Color,
    val tertiaryDark: Color
)

/**
 * Curated Google Material 3 expressive color palettes that glide smoothly and
 * unobtrusively over time, giving the entire interface a living Google-style feel
 * while preserving crisp high-contrast readability on pure white/black surfaces.
 */
private val GoogleAmbientPalettes = listOf(
    // 1. Solid Sapphire Blue & Teal
    GoogleDynamicPalette(
        primaryLight = Color(0xFF1A73E8),
        secondaryLight = Color(0xFF00897B),
        tertiaryLight = Color(0xFF6750A4),
        primaryDark = Color(0xFF8AB4F8),
        secondaryDark = Color(0xFF4DD0E1),
        tertiaryDark = Color(0xFFD0BCFF)
    ),
    // 2. Solid Emerald & Warm Gold
    GoogleDynamicPalette(
        primaryLight = Color(0xFF0F9D58),
        secondaryLight = Color(0xFFC29218),
        tertiaryLight = Color(0xFF00796B),
        primaryDark = Color(0xFF5BB974),
        secondaryDark = Color(0xFFFDD663),
        tertiaryDark = Color(0xFF4DB6AC)
    ),
    // 3. Light Sky Azure & Soft Mint
    GoogleDynamicPalette(
        primaryLight = Color(0xFF039BE5),
        secondaryLight = Color(0xFF26A69A),
        tertiaryLight = Color(0xFF5C6BC0),
        primaryDark = Color(0xFF81D4FA),
        secondaryDark = Color(0xFF80CBC4),
        tertiaryDark = Color(0xFF9FA8DA)
    ),
    // 4. Solid Royal Amethyst & Orchid
    GoogleDynamicPalette(
        primaryLight = Color(0xFF6750A4),
        secondaryLight = Color(0xFF8E24AA),
        tertiaryLight = Color(0xFF1A73E8),
        primaryDark = Color(0xFFD0BCFF),
        secondaryDark = Color(0xFFF2B8B5),
        tertiaryDark = Color(0xFF8AB4F8)
    ),
    // 5. Light Lavender Mist & Rose
    GoogleDynamicPalette(
        primaryLight = Color(0xFF7E57C2),
        secondaryLight = Color(0xFFEC407A),
        tertiaryLight = Color(0xFF29B6F6),
        primaryDark = Color(0xFFB39DDB),
        secondaryDark = Color(0xFFF48FB1),
        tertiaryDark = Color(0xFF81D4FA)
    ),
    // 6. Warm Saffron Gold & Terracotta
    GoogleDynamicPalette(
        primaryLight = Color(0xFFD97706),
        secondaryLight = Color(0xFFC62828),
        tertiaryLight = Color(0xFF0F9D58),
        primaryDark = Color(0xFFFBBF24),
        secondaryDark = Color(0xFFF28B82),
        tertiaryDark = Color(0xFF81C995)
    ),
    // 7. Light Mint Aqua & Sage
    GoogleDynamicPalette(
        primaryLight = Color(0xFF00A88F),
        secondaryLight = Color(0xFF43A047),
        tertiaryLight = Color(0xFF0288D1),
        primaryDark = Color(0xFF64FFDA),
        secondaryDark = Color(0xFFA5D6A7),
        tertiaryDark = Color(0xFF80D8FF)
    ),
    // 8. Deep Ocean Teal & Azure
    GoogleDynamicPalette(
        primaryLight = Color(0xFF00796B),
        secondaryLight = Color(0xFF1976D2),
        tertiaryLight = Color(0xFFD97706),
        primaryDark = Color(0xFF4DB6AC),
        secondaryDark = Color(0xFF81D4FA),
        tertiaryDark = Color(0xFFFDD663)
    ),
    // 9. Solid Sunset Orange & Coral
    GoogleDynamicPalette(
        primaryLight = Color(0xFFE65100),
        secondaryLight = Color(0xFFD81B60),
        tertiaryLight = Color(0xFF00897B),
        primaryDark = Color(0xFFFFAB40),
        secondaryDark = Color(0xFFFF80AB),
        tertiaryDark = Color(0xFF80CBC4)
    ),
    // 10. Light Blossom Rose & Peach
    GoogleDynamicPalette(
        primaryLight = Color(0xFFD81B60),
        secondaryLight = Color(0xFFFB8C00),
        tertiaryLight = Color(0xFF8E24AA),
        primaryDark = Color(0xFFF48FB1),
        secondaryDark = Color(0xFFFFCC80),
        tertiaryDark = Color(0xFFCE93D8)
    ),
    // 11. Solid Cobalt Indigo & Cyan
    GoogleDynamicPalette(
        primaryLight = Color(0xFF283593),
        secondaryLight = Color(0xFF0097A7),
        tertiaryLight = Color(0xFF1E88E5),
        primaryDark = Color(0xFF8C9EFF),
        secondaryDark = Color(0xFF4DD0E1),
        tertiaryDark = Color(0xFF82B1FF)
    ),
    // 12. Solid Ruby Crimson & Amber
    GoogleDynamicPalette(
        primaryLight = Color(0xFFC5221F),
        secondaryLight = Color(0xFFE37400),
        tertiaryLight = Color(0xFF6750A4),
        primaryDark = Color(0xFFF28B82),
        secondaryDark = Color(0xFFFDD663),
        tertiaryDark = Color(0xFFD0BCFF)
    )
)

private fun resolveStaticAccentColors(accentKey: String, isDark: Boolean): Triple<Color, Color, Color> {
    return when (accentKey.lowercase()) {
        // Solid rich jewel colors
        "emerald" -> if (isDark) {
            Triple(Color(0xFF42C899), Color(0xFFE6C166), Color(0xFF81D4FA))
        } else {
            Triple(Color(0xFF005A43), Color(0xFF9A6F0B), Color(0xFF00796B))
        }
        "cobalt" -> if (isDark) {
            Triple(Color(0xFF64B5F6), Color(0xFF4DD0E1), Color(0xFFB388FF))
        } else {
            Triple(Color(0xFF1565C0), Color(0xFF00838F), Color(0xFF5E35B1))
        }
        "teal" -> if (isDark) {
            Triple(Color(0xFF26D0CE), Color(0xFF80CBC4), Color(0xFFFFD54F))
        } else {
            Triple(Color(0xFF00695C), Color(0xFF00897B), Color(0xFFC29218))
        }
        "violet" -> if (isDark) {
            Triple(Color(0xFFB388FF), Color(0xFFF48FB1), Color(0xFF8AB4F8))
        } else {
            Triple(Color(0xFF6A1B9A), Color(0xFF8E24AA), Color(0xFF1A73E8))
        }
        "gold" -> if (isDark) {
            Triple(Color(0xFFE6C166), Color(0xFFF3A952), Color(0xFF8AB4F8))
        } else {
            Triple(Color(0xFFB8860B), Color(0xFF8B5A00), Color(0xFF6750A4))
        }
        "orange" -> if (isDark) {
            Triple(Color(0xFFFFAB40), Color(0xFFFFCC80), Color(0xFFFF8A65))
        } else {
            Triple(Color(0xFFE65100), Color(0xFFF57C00), Color(0xFFC62828))
        }
        "maroon" -> if (isDark) {
            Triple(Color(0xFFE57373), Color(0xFFF3A952), Color(0xFFD0BCFF))
        } else {
            Triple(Color(0xFF7B1113), Color(0xFF9E0B0F), Color(0xFFB8860B))
        }
        // Soft light / luminous pastel colors
        "sky_light" -> if (isDark) {
            Triple(Color(0xFF81D4FA), Color(0xFFB3E5FC), Color(0xFF80CBC4))
        } else {
            Triple(Color(0xFF29B6F6), Color(0xFF039BE5), Color(0xFF26A69A))
        }
        "mint_light" -> if (isDark) {
            Triple(Color(0xFF80CBC4), Color(0xFFA5D6A7), Color(0xFF81D4FA))
        } else {
            Triple(Color(0xFF26C6A0), Color(0xFF43A047), Color(0xFF29B6F6))
        }
        "lavender_light" -> if (isDark) {
            Triple(Color(0xFFD0BCFF), Color(0xFFE1BEE7), Color(0xFF9FA8DA))
        } else {
            Triple(Color(0xFF9575CD), Color(0xFF7E57C2), Color(0xFF5C6BC0))
        }
        "rose_light" -> if (isDark) {
            Triple(Color(0xFFF48FB1), Color(0xFFFFAB91), Color(0xFFD0BCFF))
        } else {
            Triple(Color(0xFFF06292), Color(0xFFEC407A), Color(0xFF9575CD))
        }
        // Default solid crimson
        else -> if (isDark) {
            Triple(Color(0xFFEF5350), Color(0xFFE57373), WarmAmberAccent)
        } else {
            Triple(Color(0xFFC61C1C), Color(0xFF9E0B0F), Color(0xFF8B1A1A))
        }
    }
}

private fun scaleTypography(base: Typography, scale: Float): Typography {
    val s = scale.coerceIn(0.85f, 1.25f)
    if (s == 1.0f) return base
    return Typography(
        displayLarge = base.displayLarge.copy(fontSize = base.displayLarge.fontSize * s),
        displayMedium = base.displayMedium.copy(fontSize = base.displayMedium.fontSize * s),
        displaySmall = base.displaySmall.copy(fontSize = base.displaySmall.fontSize * s),
        headlineLarge = base.headlineLarge.copy(fontSize = base.headlineLarge.fontSize * s),
        headlineMedium = base.headlineMedium.copy(fontSize = base.headlineMedium.fontSize * s),
        headlineSmall = base.headlineSmall.copy(fontSize = base.headlineSmall.fontSize * s),
        titleLarge = base.titleLarge.copy(fontSize = base.titleLarge.fontSize * s),
        titleMedium = base.titleMedium.copy(fontSize = base.titleMedium.fontSize * s),
        titleSmall = base.titleSmall.copy(fontSize = base.titleSmall.fontSize * s),
        bodyLarge = base.bodyLarge.copy(fontSize = base.bodyLarge.fontSize * s),
        bodyMedium = base.bodyMedium.copy(fontSize = base.bodyMedium.fontSize * s),
        bodySmall = base.bodySmall.copy(fontSize = base.bodySmall.fontSize * s),
        labelLarge = base.labelLarge.copy(fontSize = base.labelLarge.fontSize * s),
        labelMedium = base.labelMedium.copy(fontSize = base.labelMedium.fontSize * s),
        labelSmall = base.labelSmall.copy(fontSize = base.labelSmall.fontSize * s)
    )
}

@Composable
fun NoorAlHudaTheme(
    themeMode: ThemeMode = ThemeMode.AUTO,
    isAutoDark: Boolean = false,
    accentColorKey: String = "auto",
    interfaceFontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.AUTO -> isAutoDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val isAutoDynamic = accentColorKey.equals("auto", ignoreCase = true) || accentColorKey.isBlank()
    var paletteIndex by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(isAutoDynamic, lifecycleOwner) {
        if (!isAutoDynamic) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(7_500L)
                paletteIndex = (paletteIndex + 1) % GoogleAmbientPalettes.size
            }
        }
    }

    val targetTriple = remember(accentColorKey, useDarkTheme, paletteIndex, isAutoDynamic) {
        if (isAutoDynamic) {
            val p = GoogleAmbientPalettes[paletteIndex % GoogleAmbientPalettes.size]
            if (useDarkTheme) {
                Triple(p.primaryDark, p.secondaryDark, p.tertiaryDark)
            } else {
                Triple(p.primaryLight, p.secondaryLight, p.tertiaryLight)
            }
        } else {
            resolveStaticAccentColors(accentColorKey, useDarkTheme)
        }
    }

    val colorAnimSpec = tween<Color>(durationMillis = 1800, easing = FastOutSlowInEasing)
    val primaryAccent by animateColorAsState(
        targetValue = targetTriple.first,
        animationSpec = colorAnimSpec,
        label = "google_dynamic_primary"
    )
    val secondaryAccent by animateColorAsState(
        targetValue = targetTriple.second,
        animationSpec = colorAnimSpec,
        label = "google_dynamic_secondary"
    )
    val tertiaryAccent by animateColorAsState(
        targetValue = targetTriple.third,
        animationSpec = colorAnimSpec,
        label = "google_dynamic_tertiary"
    )

    val colorScheme = remember(useDarkTheme, primaryAccent, secondaryAccent, tertiaryAccent) {
        if (useDarkTheme) {
            darkColorScheme(
                primary = primaryAccent,
                onPrimary = Color(0xFF000000),
                primaryContainer = primaryAccent.copy(alpha = 0.22f),
                onPrimaryContainer = Color(0xFFF3F6FF),
                secondary = secondaryAccent,
                onSecondary = Color(0xFF000000),
                secondaryContainer = secondaryAccent.copy(alpha = 0.20f),
                onSecondaryContainer = Color(0xFFFCEFD2),
                tertiary = tertiaryAccent,
                onTertiary = Color(0xFF000000),
                background = Color(0xFF000000),
                onBackground = Color(0xFFFFFFFF),
                surface = Color(0xFF000000),
                onSurface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xFF000000),
                onSurfaceVariant = Color(0xFFC2C2C2),
                surfaceDim = Color(0xFF000000),
                surfaceBright = Color(0xFF0A0A0A),
                surfaceContainerLowest = Color(0xFF000000),
                surfaceContainerLow = Color(0xFF000000),
                surfaceContainer = Color(0xFF000000),
                surfaceContainerHigh = Color(0xFF000000),
                surfaceContainerHighest = Color(0xFF0A0A0A),
                outline = Color(0xFF262626),
                outlineVariant = Color(0xFF1A1A1A),
                scrim = Color(0xFF000000),
                error = CrimsonSoft
            )
        } else {
            lightColorScheme(
                primary = primaryAccent,
                onPrimary = if (primaryAccent.luminance() > 0.52f) Color(0xFF0E1116) else Color.White,
                primaryContainer = primaryAccent.copy(alpha = 0.14f),
                onPrimaryContainer = Color(0xFF1B1B1F),
                secondary = secondaryAccent,
                onSecondary = if (secondaryAccent.luminance() > 0.52f) Color(0xFF0E1116) else Color.White,
                secondaryContainer = secondaryAccent.copy(alpha = 0.14f),
                onSecondaryContainer = Color(0xFF1F1B16),
                tertiary = tertiaryAccent,
                onTertiary = if (tertiaryAccent.luminance() > 0.52f) Color(0xFF0E1116) else Color.White,
                background = Color(0xFFFFFFFF),
                onBackground = Color(0xFF111111),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF111111),
                surfaceVariant = Color(0xFFF7F7F7),
                onSurfaceVariant = Color(0xFF555555),
                surfaceContainerHigh = Color(0xFFF2F2F2),
                surfaceContainerHighest = Color(0xFFEEEEEE),
                outline = Color(0xFFE0E0E0),
                outlineVariant = Color(0xFFEAEAEA),
                error = Color(0xFFB3261E)
            )
        }
    }

    val scaledTypography = remember(interfaceFontScale) {
        scaleTypography(Typography, interfaceFontScale)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(useDarkTheme, view) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.decorView.setBackgroundColor(
                    if (useDarkTheme) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                )
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDarkTheme
                controller.isAppearanceLightNavigationBars = !useDarkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = scaledTypography,
        shapes = NoorShapes,
        content = content
    )
}
