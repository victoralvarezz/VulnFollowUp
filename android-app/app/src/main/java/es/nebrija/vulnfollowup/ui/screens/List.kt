package es.nebrija.vulnfollowup.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import es.nebrija.vulnfollowup.ListViewModel
import es.nebrija.vulnfollowup.VmFactory
import es.nebrija.vulnfollowup.domain.*
import es.nebrija.vulnfollowup.ui.theme.tone
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(session: Session, factory: VmFactory, onOpen: (Long) -> Unit, onLogout: () -> Unit) {
    val vm: ListViewModel = viewModel(factory = factory)
    val items by vm.items.collectAsStateWithLifecycle()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val filters by vm.filters.collectAsStateWithLifecycle()
    val assets by vm.assets.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(title = { Column { Text("Vulnerabilidades", fontWeight = FontWeight.Bold); Text("${session.name} · ${session.role.name}", style = MaterialTheme.typography.bodySmall) } },
                actions = {
                    IconButton({ sheet = true }) { BadgedBox({ if (filters.isActive) Badge() }) { Icon(Icons.Filled.FilterList, contentDescription = if (filters.isActive) "Filtros (activos)" else "Filtros") } }
                    IconButton(onLogout) { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión") }
                })
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            if (ui.offline) Banner(buildString { append("Sin conexión. Mostrando datos guardados"); if (ui.lastSync > 0) append(" (" + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(ui.lastSync)) + ")"); append(".") })
            else ui.message?.let { Banner(it) }
            PullToRefreshBox(isRefreshing = ui.loading, onRefresh = { vm.refresh(force = true) }, modifier = Modifier.weight(1f)) {
                when {
                    items.isEmpty() && ui.loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
                    items.isEmpty() -> Empty(filters.isActive) { vm.setFilters(Filters()) }
                    else -> LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { Text("${items.size} ${if (items.size == 1) "vulnerabilidad" else "vulnerabilidades"}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
                        items(items, key = { it.id }) { VulnCard(it) { onOpen(it.id) } }
                        if (ui.total > items.size && !filters.isActive) item { OutlinedButton({ vm.loadMore() }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Cargar más") } }
                    }
                }
            }
        }
    }
    if (sheet) FilterSheet(filters, assets, { sheet = false }) { vm.setFilters(it); sheet = false }
}

@Composable
private fun Empty(filtered: Boolean, onClear: () -> Unit) = Column(Modifier.fillMaxSize().padding(32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
    Text(if (filtered) "Ninguna vulnerabilidad cumple los filtros." else "Todavía no hay vulnerabilidades guardadas.", style = MaterialTheme.typography.titleMedium)
    Text(if (filtered) "Amplía el rango o quita algún filtro." else "Tira hacia abajo para actualizar cuando tengas conexión.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (filtered) { Spacer(Modifier.height(16.dp)); Button(onClear) { Text("Quitar filtros") } }
}

@Composable
fun VulnCard(v: Vulnerability, onClick: () -> Unit) {
    val t = v.severity.tone()
    val desc = "${v.cveId}, ${v.title}. Severidad ${v.severity.label}, puntuación ${v.score}. Estado ${v.status.label}."
    Card(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClickLabel = "Abrir detalle", onClick = onClick).semantics(mergeDescendants = true) { contentDescription = desc },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), elevation = CardDefaults.cardElevation(1.dp)) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.width(6.dp).fillMaxHeight().background(t.solid))
            Column(Modifier.padding(14.dp).weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(v.cveId, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    Text("%.1f".format(v.score), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text(v.title, style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    SeverityBadge(v.severity); StatusBadge(v.status)
                }
                Text("Responsable: ${v.owner} · Objetivo: ${v.dueDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FilterSheet(current: Filters, assets: List<Asset>, onDismiss: () -> Unit, onApply: (Filters) -> Unit) {
    var sev by remember { mutableStateOf(current.severity) }; var st by remember { mutableStateOf(current.status) }
    var asset by remember { mutableStateOf(current.assetId) }; var owner by remember { mutableStateOf(current.owner) }
    var min by remember { mutableStateOf(current.minScore?.toString() ?: "") }; var max by remember { mutableStateOf(current.maxScore?.toString() ?: "") }
    val minV = min.replace(',', '.').toDoubleOrNull(); val maxV = max.replace(',', '.').toDoubleOrNull()
    val rangeErr = when {
        (min.isNotBlank() && (minV == null || minV !in 0.0..10.0)) || (max.isNotBlank() && (maxV == null || maxV !in 0.0..10.0)) -> "La puntuación va de 0 a 10."
        minV != null && maxV != null && minV > maxV -> "El mínimo no puede ser mayor que el máximo."
        else -> null
    }
    ModalBottomSheet(onDismiss) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Filtros", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text("Severidad", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Severity.entries.reversed().forEach { s -> FilterChip(sev == s, { sev = if (sev == s) null else s }, { Text(s.label) }) } }
            Text("Estado", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { VulnStatus.entries.forEach { s -> FilterChip(st == s, { st = if (st == s) null else s }, { Text(s.label) }) } }
            if (assets.isNotEmpty()) {
                Text("Activo", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { assets.forEach { a -> FilterChip(asset == a.id, { asset = if (asset == a.id) null else a.id }, { Text(a.name) }) } }
            }
            OutlinedTextField(owner, { owner = it }, label = { Text("Responsable") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(min, { min = it }, label = { Text("Mín. (0–10)") }, singleLine = true, isError = rangeErr != null, modifier = Modifier.weight(1f))
                OutlinedTextField(max, { max = it }, label = { Text("Máx. (0–10)") }, singleLine = true, isError = rangeErr != null, modifier = Modifier.weight(1f))
            }
            rangeErr?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }) }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton({ onApply(Filters()) }, Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Limpiar") }
                Button({ onApply(Filters(sev, st, asset, owner, minV, maxV)) }, Modifier.weight(1f).heightIn(min = 48.dp), enabled = rangeErr == null) { Text("Aplicar") }
            }
        }
    }
}
