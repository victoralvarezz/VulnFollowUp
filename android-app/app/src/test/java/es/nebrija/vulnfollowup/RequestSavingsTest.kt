package es.nebrija.vulnfollowup

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RequestSavingsTest {
    @Test fun cacheReducesRequestsAndShowsDataOffline() = runTest {
        val base = SavingsScenario.withoutCache(); val cached = SavingsScenario.withCache()
        println("${base.name}: ${base.requests} peticiones, ${base.items} elementos")
        println("${cached.name}: ${cached.requests} peticiones, ${cached.items} elementos")
        assertTrue("La caché debe reducir las peticiones", cached.requests < base.requests)
        assertTrue("Sin conexión deben verse los últimos datos guardados", cached.offlineShowsData)
    }
}
