package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AmoreDarkColorScheme = darkColorScheme(
    primary = CrimsonRose,
    onPrimary = IvoryText,
    primaryContainer = Color(0xFF4F1327),
    onPrimaryContainer = BlushPink,
    secondary = BlushPink,
    onSecondary = Color(0xFF3E0E20),
    secondaryContainer = VelvetElevated,
    onSecondaryContainer = BlushPink,
    tertiary = RoseGold,
    onTertiary = Color(0xFF2E1E06),
    tertiaryContainer = Color(0xFF3C2810),
    onTertiaryContainer = RoseGoldSoft,
    background = VelvetNight,
    onBackground = IvoryText,
    surface = VelvetSurface,
    onSurface = IvoryText,
    surfaceVariant = VelvetCard,
    onSurfaceVariant = MauveMuted,
    outline = RoseOutline,
    outlineVariant = Color(0xFF361B27)
)

private val AmoreLightColorScheme = lightColorScheme(
    primary = CrimsonDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E3),
    onPrimaryContainer = Color(0xFF4A0A20),
    secondary = Color(0xFF8E3B57),
    onSecondary = Color.White,
    secondaryContainer = RoseMist,
    onSecondaryContainer = PlumInk,
    tertiary = Color(0xFF8C5D23),
    onTertiary = Color.White,
    background = RoseCream,
    onBackground = PlumInk,
    surface = Color.White,
    onSurface = PlumInk,
    surfaceVariant = RoseMist,
    onSurfaceVariant = MauveInk,
    outline = Color(0xFFE0BEC9)
)

val AmoreShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun AmoreTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    // Commit to the signature luxury Velvet Midnight Romance palette by default
    val colorScheme = if (darkTheme) AmoreDarkColorScheme else AmoreLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AmoreTypography,
        shapes = AmoreShapes,
        content = content
    )
}
