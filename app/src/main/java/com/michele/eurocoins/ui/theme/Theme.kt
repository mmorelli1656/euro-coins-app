package com.michele.eurocoins.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Tutti i ruoli che i componenti Material leggono da soli sono definiti: senza, Material mette i suoi
// viola/lavanda (dialog, date picker, divisori, pannelli).
private val LightColors = lightColorScheme(
    primary = VerdigrisLight,
    onPrimary = SurfaceLight,
    primaryContainer = MintLight,
    onPrimaryContainer = OnMintLight,
    secondary = GoldLight,
    onSecondary = SurfaceLight,
    secondaryContainer = MintLight,
    onSecondaryContainer = OnMintLight,
    tertiary = GoldLight,
    background = BackgroundLight,
    onBackground = InkLight,
    surface = SurfaceLight,
    onSurface = InkLight,
    surfaceVariant = BackgroundLight,
    onSurfaceVariant = InkMutedLight,
    surfaceTint = VerdigrisLight,
    surfaceContainerLowest = SurfaceLight,
    surfaceContainerLow = Color(0xFFFAFBF9),
    surfaceContainer = Color(0xFFF0F3EE),
    surfaceContainerHigh = Color(0xFFEAEEE8),
    surfaceContainerHighest = Color(0xFFE4E9E3),
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
)

private val DarkColors = darkColorScheme(
    primary = VerdigrisDark,
    onPrimary = OnVerdigrisDark,
    primaryContainer = MintDark,
    onPrimaryContainer = OnMintDark,
    secondary = GoldDark,
    onSecondary = BackgroundDark,
    secondaryContainer = MintDark,
    onSecondaryContainer = OnMintDark,
    tertiary = GoldDark,
    background = BackgroundDark,
    onBackground = InkDark,
    surface = SurfaceDark,
    onSurface = InkDark,
    surfaceVariant = BackgroundDark,
    onSurfaceVariant = InkMutedDark,
    surfaceTint = VerdigrisDark,
    surfaceContainerLowest = Color(0xFF0A0E0D),
    surfaceContainerLow = Color(0xFF151A18),
    surfaceContainer = SurfaceDark,
    surfaceContainerHigh = Color(0xFF222927),
    surfaceContainerHighest = Color(0xFF2A3230),
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
)

@Composable
fun EuroCoinsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = EuroCoinsTypography,
        content = content,
    )
}
