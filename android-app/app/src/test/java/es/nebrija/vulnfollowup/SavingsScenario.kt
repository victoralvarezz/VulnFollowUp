package es.nebrija.vulnfollowup

import es.nebrija.vulnfollowup.data.*
import es.nebrija.vulnfollowup.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * Escenario reproducible de medición (Sostenibilidad): "sesión típica de consulta" ejecutada contra el
 * VulnRepository REAL con una fuente remota falsa que cuenta peticiones y elementos transferidos.
 * Compara con una versión sin caché (cada pantalla pide a la red siempre).
 */
object SavingsScenario {
    class FakeRemote(val data: List<DtoVuln>) : RemoteSource {
        var requests = 0; var items = 0; var offline = false; var failedAttempts = 0
        private fun net() { requests++; if (offline) { failedAttempts++; throw IOException("offline") } }
        private fun matches(f: Filters, v: DtoVuln) = (f.severity == null || v.severity == f.severity.name) && (f.status == null || v.status == f.status.name) &&
            (f.assetId == null || f.assetId in v.assetIds) && (f.owner.isBlank() || v.owner.contains(f.owner)) &&
            v.score >= (f.minScore ?: 0.0) && v.score <= (f.maxScore ?: 10.0)
        override suspend fun page(f: Filters, page: Int, size: Int): DtoPage {
            net(); val all = data.filter { matches(f, it) }.sortedByDescending { it.score }
            val slice = all.drop(page * size).take(size); items += slice.size; return DtoPage(slice, all.size, page, size)
        }
        override suspend fun one(id: Long): DtoVuln { net(); items++; return data.first { it.id == id } }
        override suspend fun assets(): List<DtoAsset> { net(); items += 6; return (1L..6L).map { DtoAsset(it, "Activo $it") } }
        override suspend fun change(id: Long, body: DtoStatusChange): DtoVuln { net(); items++; return data.first { it.id == id }.copy(status = body.status, evidence = body.evidence) }
    }

    /** Sustituto en memoria de Room (mismos filtros que la consulta SQL del DAO). */
    class MemLocal : LocalSource {
        private val store = MutableStateFlow<Map<Long, Vulnerability>>(emptyMap())
        private val assets = MutableStateFlow<List<Asset>>(emptyList())
        override fun observe(f: Filters): Flow<List<Vulnerability>> = store.map { m -> m.values.filter {
            (f.severity == null || it.severity == f.severity) && (f.status == null || it.status == f.status) && (f.assetId == null || f.assetId in it.assetIds) &&
                (f.owner.isBlank() || it.owner.contains(f.owner)) && it.score >= (f.minScore ?: 0.0) && it.score <= (f.maxScore ?: 10.0) }.sortedByDescending { it.score } }
        override fun observeOne(id: Long) = store.map { it[id] }
        override suspend fun getOne(id: Long) = store.value[id]
        override fun assets(): Flow<List<Asset>> = assets
        override suspend fun upsert(items: List<DtoVuln>, now: Long) { store.value = store.value + items.associate { d ->
            d.id to Vulnerability(d.id, d.cveId, d.title, d.description, d.publishedAt, d.cvssVersion, d.vector, d.score, Severity.valueOf(d.severity),
                VulnStatus.valueOf(d.status), d.assetIds, d.owner, d.dueDate, d.evidence, now) } }
        override suspend fun upsertAssets(items: List<DtoAsset>) { assets.value = items.map { Asset(it.id, it.name) } }
        override suspend fun clear() { store.value = emptyMap(); assets.value = emptyList() }
    }

    data class Result(val name: String, val requests: Int, val items: Int, val offlineShowsData: Boolean)

    fun dataset(): List<DtoVuln> {
        val scores = listOf(9.8, 10.0, 8.1, 7.5, 6.1, 8.1, 7.8, 5.4, 7.5, 7.2, 6.3, 3.5, 9.8, 3.5, 4.3, 5.0, 7.1, 4.7, 5.3, 9.9, 4.2, 3.3, 4.7, 7.5, 9.3, 8.7)
        val st = listOf("OPEN", "PENDING", "RESOLVED", "CLOSED")
        return scores.mapIndexed { i, s -> DtoVuln(i + 1L, "VFU-%04d".format(i + 1), "Vuln $i", "d", "2026-01-01", "3.1", "CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H", s,
            Severity.of(s).name, st[i % 4], listOf(1L + i % 6), if (i % 2 == 0) "ana.ruiz" else "luis.vega", "2026-12-31") }
    }

    /** Sesión: lista -> ver más -> 3 detalles con vuelta -> 2 filtros -> cambio de estado -> pull-to-refresh -> reabrir app -> abrir sin conexión. */
    suspend fun withCache(): Result {
        val remote = FakeRemote(dataset()); val local = MemLocal()
        var repo = VulnRepository(remote, local)
        suspend fun listShown(f: Filters = Filters()) { repo.refreshAssets(); repo.refresh(f) }
        listShown(); repo.refresh(Filters(), page = 1)
        for (id in listOf(1L, 2L, 3L)) { repo.refreshOne(id); listShown() }
        listShown(Filters(severity = Severity.CRITICAL)); listShown(Filters(status = VulnStatus.OPEN)); listShown()
        repo.changeStatus(2L, VulnStatus.RESOLVED, "Parche aplicado y verificado", null)
        repo.refresh(Filters(), force = true)
        repo = VulnRepository(remote, local)                         // proceso nuevo: caché en memoria vacía, Room conserva los datos
        listShown(); repo.refresh(Filters(), page = 1)
        val total = remote.requests to remote.items
        remote.offline = true; repo = VulnRepository(remote, local); listShown()
        val shown = local.observe(Filters()).let { var n = 0; runCatching { it.collectFirst { l -> n = l.size } }; n } > 0
        return Result("Con caché Room (app)", total.first, total.second, shown)
    }

    /** Sin caché: cada vez que se muestra una pantalla se pide a la red y no se guarda nada. */
    suspend fun withoutCache(): Result {
        val remote = FakeRemote(dataset())
        suspend fun listShown(f: Filters = Filters()) { remote.assets(); remote.page(f, 0, 25) }
        listShown(); remote.page(Filters(), 1, 25)
        for (id in listOf(1L, 2L, 3L)) { remote.one(id); listShown() }
        listShown(Filters(severity = Severity.CRITICAL)); listShown(Filters(status = VulnStatus.OPEN)); listShown()
        remote.change(2L, DtoStatusChange("RESOLVED", "Parche aplicado y verificado"))
        remote.page(Filters(), 0, 25)                                  // pull-to-refresh
        listShown(); remote.page(Filters(), 1, 25)                     // reabrir la app
        val total = remote.requests to remote.items
        return Result("Sin caché (línea base)", total.first, total.second, false)
    }
}

private suspend fun <T> Flow<T>.collectFirst(block: (T) -> Unit) { var done = false; collect { if (!done) { block(it); done = true; throw StopFlow() } } }
private class StopFlow : RuntimeException()
