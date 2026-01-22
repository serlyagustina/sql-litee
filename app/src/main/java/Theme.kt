package com.example.sqlite.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Purple80,
    onPrimary = PurpleGrey80,
    secondary = Teal80,
    background = White100,
    surface = Blue500,
    onSecondary = White100,
    onBackground = Color.Black,
    onSurface = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Purple40,
    onPrimary = PurpleGrey40,
    secondary = Teal40,
    background = Black100,
    surface = Green500,
    onSecondary = White100,
    onBackground = Color.White,
    onSurface = Color.Black
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
