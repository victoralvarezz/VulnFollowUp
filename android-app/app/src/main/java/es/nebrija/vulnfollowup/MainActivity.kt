package es.nebrija.vulnfollowup

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import es.nebrija.vulnfollowup.ui.screens.DetailScreen
import es.nebrija.vulnfollowup.ui.screens.ListScreen
import es.nebrija.vulnfollowup.ui.screens.LoginScreen
import es.nebrija.vulnfollowup.ui.theme.VulnTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState); enableEdgeToEdge()
        val container = (application as VulnApp).container
        setContent { VulnTheme { App(VmFactory(container)) } }
    }
}

@Composable
fun App(factory: VmFactory) {
    val nav = rememberNavController()
    val auth: AuthViewModel = viewModel(factory = factory)
    val session by auth.session.collectAsStateWithLifecycle()
    val restored by auth.restored.collectAsStateWithLifecycle()
    if (!restored) return                                    // la sesión guardada se está leyendo

    NavHost(nav, startDestination = if (session != null) "list" else "login") {
        composable("login") { LoginScreen(auth) { nav.navigate("list") { popUpTo("login") { inclusive = true } } } }
        composable("list") {
            val s = session
            if (s == null) { LaunchedEffect(Unit) { nav.navigate("login") { popUpTo(0) } } } else
            ListScreen(s, factory, onOpen = { nav.navigate("detail/$it") }, onLogout = { auth.logout(); nav.navigate("login") { popUpTo(0) } })
        }
        composable("detail/{id}") { entry ->
            val s = session ?: return@composable
            DetailScreen(entry.arguments?.getString("id")?.toLongOrNull() ?: return@composable, s, factory) { nav.popBackStack() }
        }
    }
}
