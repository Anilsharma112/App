package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DynamicComicDarkColorScheme = darkColorScheme(
    primary = NeonViolet,
    secondary = NeonCyan,
    tertiary = CoralHotPink,
    background = SlateDark,
    surface = SurfaceSlate,
    onPrimary = OnPrimaryDark,
    onSecondary = OnSecondaryDark,
    onTertiary = OnPrimaryDark,
    onBackground = OnPrimaryDark,
    onSurface = OnPrimaryDark,
    outline = BorderSlate
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = DynamicComicDarkColorScheme,
        typography = Typography,
        content = content
    )
}
