package es.nebrija.vulnfollowup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import es.nebrija.vulnfollowup.domain.Severity
import es.nebrija.vulnfollowup.domain.VulnStatus
import es.nebrija.vulnfollowup.ui.theme.tone

fun Severity.icon(): ImageVector = when (this) {
    Severity.CRITICAL -> Icons.Filled.LocalFireDepartment; Severity.HIGH -> Icons.Filled.Warning
    Severity.MEDIUM -> Icons.Filled.ErrorOutline; Severity.LOW -> Icons.Filled.Info; Severity.NONE -> Icons.Filled.RemoveCircleOutline
}
fun VulnStatus.icon(): ImageVector = when (this) {
    VulnStatus.OPEN -> Icons.Filled.RadioButtonUnchecked; VulnStatus.PENDING -> Icons.Filled.Schedule
    VulnStatus.RESOLVED -> Icons.Filled.CheckCircle; VulnStatus.CLOSED -> Icons.Filled.Lock
}

/** Insignia: color + icono + texto (nunca solo color; WCAG 1.4.1). */
@Composable
fun SeverityBadge(s: Severity, modifier: Modifier = Modifier) {
    val t = s.tone()
    Row(modifier.background(t.bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(s.icon(), null, tint = t.fg, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
        Text(s.label, color = t.fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun StatusBadge(s: VulnStatus) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(s.icon(), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
        Text(s.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun Banner(text: String, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primaryContainer) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CloudOff, null, tint = MaterialTheme.colorScheme.onPrimaryContainer); Spacer(Modifier.width(10.dp))
            Text(text, color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
