import es.nebrija.vulnfollowup.SavingsScenario
import kotlinx.coroutines.runBlocking

fun main() = runBlocking {
    val a = SavingsScenario.withoutCache(); val b = SavingsScenario.withCache()
    println("| Escenario | Peticiones | Elementos transferidos | Datos sin conexión |")
    println("|---|---:|---:|---|")
    for (r in listOf(a, b)) println("| ${r.name} | ${r.requests} | ${r.items} | ${if (r.offlineShowsData) "Sí" else "No"} |")
    val saved = 100.0 * (a.requests - b.requests) / a.requests
    println("\nAhorro de peticiones: %.0f %% (%d → %d)".format(saved, a.requests, b.requests))
    println("Ahorro de elementos transferidos: %.0f %% (%d → %d)".format(100.0 * (a.items - b.items) / a.items, a.items, b.items))
}
