package dev.mathroda.scanagent.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color.White,
    onPrimary = Color.White,
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    error = Color.Red,
    onError = Color.White
)

/**
 * Dark theme optimized for camera preview.
 * Uses black background and white controls for optimal viewing.
 */
@Composable
internal fun BarcodeScannerTheme(
    darkTheme: Boolean = true, // Always use dark theme for camera
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
