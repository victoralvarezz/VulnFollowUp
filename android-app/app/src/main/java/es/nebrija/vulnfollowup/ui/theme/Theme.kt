package es.nebrija.vulnfollowup.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import es.nebrija.vulnfollowup.domain.Severity
import es.nebrija.vulnfollowup.domain.VulnStatus

// Mismos tokens que el cliente web (docs/di/guia-de-estilo). Contrastes ≥ 4,5:1 verificados.
private val Light = lightColorScheme(
    primary = Color(0xFF0A6A78), onPrimary = Color.White, primaryContainer = Color(0xFFDDF1F4), onPrimaryContainer = Color(0xFF0F1B2D),
    background = Color(0xFFF4F6F9), onBackground = Color(0xFF0F1B2D), surface = Color.White, onSurface = Color(0xFF0F1B2D),
    surfaceVariant = Color(0xFFEEF2F6), onSurfaceVariant = Color(0xFF475467), outline = Color(0xFF6B7A8D), error = Color(0xFFB42318),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF5CC8D7), onPrimary = Color(0xFF06232A), primaryContainer = Color(0xFF12353C), onPrimaryContainer = Color(0xFFE8EEF5),
    background = Color(0xFF0E1621), onBackground = Color(0xFFE8EEF5), surface = Color(0xFF16202D), onSurface = Color(0xFFE8EEF5),
    surfaceVariant = Color(0xFF1D2938), onSurfaceVariant = Color(0xFFA9B6C6), outline = Color(0xFF7F8FA4), error = Color(0xFFFFB4AB),
)

@Composable fun VulnTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)

data class Tone(val fg: Color, val bg: Color, val solid: Color)

@Composable fun Severity.tone(): Tone {
    val d = isSystemInDarkTheme()
    return when (this) {
        Severity.CRITICAL -> if (d) Tone(Color(0xFFFFB4AB), Color(0xFF4A1511), Color(0xFFFF8A7A)) else Tone(Color(0xFF9F1C13), Color(0xFFFDE7E4), Color(0xFFC0392B))
        Severity.HIGH -> if (d) Tone(Color(0xFFFFC48A), Color(0xFF4A2406), Color(0xFFFFA64D)) else Tone(Color(0xFF9A3F06), Color(0xFFFDEBD3), Color(0xFFD9730D))
        Severity.MEDIUM -> if (d) Tone(Color(0xFFF5D77A), Color(0xFF3F3000), Color(0xFFF2C94C)) else Tone(Color(0xFF6E5200), Color(0xFFFFF1C2), Color(0xFFC79A00))
        Severity.LOW -> if (d) Tone(Color(0xFF8FE3B3), Color(0xFF0B3A22), Color(0xFF5BD393)) else Tone(Color(0xFF0B5B36), Color(0xFFD5F5E3), Color(0xFF2E9E67))
        Severity.NONE -> if (d) Tone(Color(0xFFC3CEDB), Color(0xFF2A3545), Color(0xFF8A97A8)) else Tone(Color(0xFF3F4A5A), Color(0xFFE6EAF0), Color(0xFF8A97A8))
    }
}
