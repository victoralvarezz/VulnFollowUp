package es.nebrija.vulnfollowup.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import es.nebrija.vulnfollowup.AuthViewModel

@Composable
fun LoginScreen(vm: AuthViewModel, onLogged: () -> Unit) {
    var user by rememberSaveable { mutableStateOf("") }
    var pass by rememberSaveable { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }
    var tried by remember { mutableStateOf(false) }
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    LaunchedEffect(session) { if (session != null) onLogged() }

    val userErr = if (tried && user.isBlank()) "Escribe tu usuario." else null
    val passErr = when { tried && pass.isEmpty() -> "Escribe tu contraseña."; tried && pass.length < 8 -> "Debe tener al menos 8 caracteres."; else -> null }
    fun submit() { tried = true; if (userErr == null && user.isNotBlank() && pass.length >= 8) vm.login(user, pass) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.Center) {
            Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
            Spacer(Modifier.height(12.dp))
            Text("VulnFollowUp", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.semantics { heading() })
            Text("Consulta y seguimiento de vulnerabilidades", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(28.dp))
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 12.dp).semantics { liveRegion = LiveRegionMode.Assertive }) }
            OutlinedTextField(user, { user = it.trim() }, label = { Text("Usuario") }, singleLine = true, isError = userErr != null,
                supportingText = { userErr?.let { Text(it) } }, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next, keyboardType = KeyboardType.Text, autoCorrectEnabled = false))
            OutlinedTextField(pass, { pass = it }, label = { Text("Contraseña") }, singleLine = true, isError = passErr != null,
                supportingText = { passErr?.let { Text(it) } }, modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                trailingIcon = { IconButton({ show = !show }) { Icon(if (show) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = if (show) "Ocultar contraseña" else "Mostrar contraseña") } })
            Spacer(Modifier.height(16.dp))
            Button(::submit, enabled = !loading, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                if (loading) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary) else Text("Entrar")
            }
            Spacer(Modifier.height(20.dp))
            Text("Cuentas de prueba: analyst / Analyst#2026 · viewer / Viewer#2026. Solo datos sintéticos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
