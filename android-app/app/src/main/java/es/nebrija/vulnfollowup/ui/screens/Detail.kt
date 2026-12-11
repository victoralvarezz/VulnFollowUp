package es.nebrija.vulnfollowup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.semantics.Role as SemRole
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import es.nebrija.vulnfollowup.DetailViewModel
import es.nebrija.vulnfollowup.VmFactory
import es.nebrija.vulnfollowup.domain.*
import es.nebrija.vulnfollowup.ui.theme.tone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(id: Long, session: Session, factory: VmFactory, onBack: () -> Unit) {
    val vm: DetailViewModel = viewModel(factory = factory)
    LaunchedEffect(id) { vm.open(id) }
    val v by vm.vuln.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf(false) }

    Scaffold(topBar = { TopAppBar(title = { Text(v?.cveId ?: "Detalle") }, navigationIcon = { IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al listado") } }) },
        bottomBar = {
            val cur = v
            if (cur != null && session.role.canWrite && cur.status.next.isNotEmpty())
                Surface(shadowElevation = 8.dp) { Button({ dialog = true }, Modifier.fillMaxWidth().padding(16.dp).heightIn(min = 52.dp)) { Text("Cambiar estado") } }
        }) { pad ->
        val cur = v
        if (cur == null) { Box(Modifier.padding(pad).fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }; return@Scaffold }
        Column(Modifier.padding(pad).verticalScroll(rememberScrollState())) {
            if (ui.offline) Banner("Sin conexión. Detalle guardado en el dispositivo.")
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(cur.title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                CvssCard(cur)
                Section("Gestión") {
                    Field("Estado") { StatusBadge(cur.status) }
                    Field("Responsable") { Text(cur.owner) }
                    Field("Fecha objetivo") { Text(cur.dueDate) }
                    Field("Evidencia") { Text(cur.evidence.ifBlank { "Sin evidencia registrada todavía." }) }
                }
                Section("Descripción") { Text(cur.description) }
                Section("Activos afectados") {
                    val names = assets.filter { it.id in cur.assetIds }.map { it.name }
                    Text(if (names.isEmpty()) "Sin activos asociados." else names.joinToString("\n") { "• $it" })
                }
                Text("Publicada el ${cur.publishedAt}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    val cur = v
    if (dialog && cur != null) StatusDialog(cur, ui.saving, ui.error, { dialog = false; vm.clearError() }) { s, e, o -> vm.changeStatus(s, e, o) { dialog = false } }
}

@Composable
private fun CvssCard(v: Vulnerability) {
    val t = v.severity.tone()
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Valoración CVSS Base", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = "Puntuación ${v.score} sobre 10. Severidad ${v.severity.label}. ${v.severity.reading}" }) {
                Text("%.1f".format(v.score), fontSize = 52.sp, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { SeverityBadge(v.severity); Text(v.severity.reading, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Box(Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surfaceVariant).clearAndSetSemantics { }) {
                Box(Modifier.fillMaxWidth((v.score / 10.0).toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(t.solid))
            }
            Field("Versión") { Text("CVSS v${v.cvssVersion}") }
            Text("Vector", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(v.vector, fontFamily = FontFamily.Monospace, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)).padding(10.dp))
            if (!Cvss.isCoherent(v)) Text("Aviso: la versión, el vector o la severidad no son coherentes entre sí.", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) = Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() }); content() }
}
@Composable private fun Field(label: String, content: @Composable () -> Unit) = Column {
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant); content()
}

@Composable
private fun StatusDialog(v: Vulnerability, saving: Boolean, error: String?, onDismiss: () -> Unit, onSave: (VulnStatus, String, String?) -> Unit) {
    var sel by remember { mutableStateOf<VulnStatus?>(null) }
    var evidence by remember { mutableStateOf(v.evidence) }
    var tried by remember { mutableStateOf(false) }
    val needs = sel?.needsEvidence == true
    val evErr = if (tried && needs && evidence.trim().length < 10) "Para resolver o cerrar hace falta una evidencia breve (mín. 10 caracteres)." else null
    AlertDialog(onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Cambiar estado") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("${v.cveId} · ahora: ${v.status.label}", style = MaterialTheme.typography.bodySmall)
                Column(Modifier.selectableGroup()) {
                    v.status.next.forEach { s ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).selectable(sel == s, role = SemRole.RadioButton, onClick = { sel = s }), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(sel == s, null); Spacer(Modifier.width(12.dp)); Text(s.label)
                        }
                    }
                }
                OutlinedTextField(evidence, { evidence = it.take(500) }, label = { Text("Evidencia" + if (needs) "" else " (opcional)") }, isError = evErr != null,
                    supportingText = { Text(evErr ?: "${evidence.length}/500") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
            }
        },
        confirmButton = { Button({ tried = true; val s = sel; if (s != null && (!s.needsEvidence || evidence.trim().length >= 10)) onSave(s, evidence, null) }, enabled = !saving && sel != null) { Text(if (saving) "Guardando…" else "Guardar") } },
        dismissButton = { TextButton(onDismiss, enabled = !saving) { Text("Cancelar") } })
}
