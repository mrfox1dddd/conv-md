package pw.shitcode.convmd

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val LightCs = lightColorScheme(
    primary = Color(0xFF0B57D0), onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD), onPrimaryContainer = Color(0xFF041E49),
    surface = Color(0xFFF8FAFD), background = Color(0xFFF8FAFD),
    surfaceContainer = Color(0xFFEDF1F7), surfaceContainerHigh = Color(0xFFE1E7F0),
    outline = Color(0xFF747775), outlineVariant = Color(0xFFC4C7C5),
    onSurface = Color(0xFF1F1F1F), onSurfaceVariant = Color(0xFF444746),
    error = Color(0xFFB3261E), tertiary = Color(0xFF146C2E),
)
val DarkCs = darkColorScheme(
    primary = Color(0xFFA8C7FA), onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0), onPrimaryContainer = Color(0xFFD3E3FD),
    surface = Color(0xFF131314), background = Color(0xFF131314),
    surfaceContainer = Color(0xFF1E1F20), surfaceContainerHigh = Color(0xFF282A2C),
    outline = Color(0xFF8E918F), outlineVariant = Color(0xFF444746),
    onSurface = Color(0xFFE3E3E3), onSurfaceVariant = Color(0xFFC4C7C5),
    error = Color(0xFFF2B8B5), tertiary = Color(0xFF81C995),
)
