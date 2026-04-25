package de.moritz.braintraining.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF115E59),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFFF97316),
    onSecondary = Color(0xFFFFFFFF),
    tertiary = Color(0xFF1D4ED8),
    background = Color(0xFFF8F3EA),
    surface = Color(0xFFFFFBF5),
    onSurface = Color(0xFF1F2937)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    secondary = Color(0xFFFBBF24),
    tertiary = Color(0xFF93C5FD),
    background = Color(0xFF0F172A),
    surface = Color(0xFF162033),
    onSurface = Color(0xFFE5E7EB)
)

@Composable
/**
 * Applies the app-wide Material 3 theme.
 *
 * @param content The UI content rendered inside the selected colour scheme.
 */
fun BrainTrainingTheme(content: @Composable () -> Unit) {
    val colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
