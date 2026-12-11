package es.nebrija.vulnfollowup.data

import es.nebrija.vulnfollowup.domain.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Fuentes abstractas: permiten probar la lógica de caché con falsos (ver RequestSavingsTest). */
interface RemoteSource {
    suspend fun page(f: Filters, page: Int, size: Int): DtoPage
    suspend fun one(id: Long): DtoVuln
    suspend fun assets(): List<DtoAsset>
    suspend fun change(id: Long, body: DtoStatusChange): DtoVuln
}
interface LocalSource {
    fun observe(f: Filters): Flow<List<Vulnerability>>
    fun observeOne(id: Long): Flow<Vulnerability?>
    suspend fun getOne(id: Long): Vulnerability?
    fun assets(): Flow<List<Asset>>
    suspend fun upsert(items: List<DtoVuln>, now: Long)
    suspend fun upsertAssets(items: List<DtoAsset>)
    suspend fun clear()
}

sealed interface Refresh {
    data object Skipped : Refresh                                // la caché es reciente: 0 peticiones
    data class Updated(val total: Int) : Refresh
    data class Failed(val offline: Boolean, val message: String) : Refresh
}

/**
 * Patrón "single source of truth": la UI lee siempre de Room; la red solo la actualiza.
 *  - Caducidad (TTL) de 60 s para no repetir peticiones al volver atrás o reabrir pantallas.
 *  - Si el listado completo ya está en caché, los filtros se resuelven en Room, sin red.
 *  - Sin conexión se muestran los últimos datos guardados.
 */
class VulnRepository(
    private val remote: RemoteSource, private val local: LocalSource,
    private val clock: () -> Long = System::currentTimeMillis, private val ttlMs: Long = 60_000, val pageSize: Int = 25,
) {
    private val syncedAt = HashMap<String, Long>()
    private var completeAt: Long = 0          // cuándo se descargó el listado sin filtros completo
    var lastSync: Long = 0; private set

    fun list(f: Filters): Flow<List<Vulnerability>> = local.observe(f)
    fun one(id: Long): Flow<Vulnerability?> = local.observeOne(id)
    fun assets(): Flow<List<Asset>> = local.assets()

    private fun fresh(t: Long?) = t != null && clock() - t < ttlMs

    suspend fun refresh(f: Filters, page: Int = 0, force: Boolean = false): Refresh {
        val key = "$f#$page"
        if (!force && (fresh(syncedAt[key]) || (page == 0 && fresh(completeAt)))) return Refresh.Skipped
        return try {
            val res = remote.page(f, page, pageSize)
            local.upsert(res.items, clock())
            syncedAt[key] = clock(); lastSync = clock()
            if (!f.isActive && res.total <= (page + 1) * pageSize) completeAt = clock()
            Refresh.Updated(res.total)
        } catch (e: java.io.IOException) { Refresh.Failed(true, "Sin conexión. Se muestran los últimos datos guardados.") }
          catch (e: retrofit2.HttpException) { Refresh.Failed(false, if (e.code() == 401) "La sesión ha caducado." else "El servidor respondió con un error (${e.code()}).") }
    }

    suspend fun refreshAssets() { try { if (!fresh(syncedAt["assets"])) { local.upsertAssets(remote.assets()); syncedAt["assets"] = clock() } } catch (_: Exception) { } }

    suspend fun refreshOne(id: Long, force: Boolean = false): Refresh {
        val cached = local.getOne(id)
        if (!force && cached != null && fresh(cached.fetchedAt)) return Refresh.Skipped
        return try { local.upsert(listOf(remote.one(id)), clock()); Refresh.Updated(1) }
        catch (e: java.io.IOException) { Refresh.Failed(true, "Sin conexión. Detalle guardado en el dispositivo.") }
        catch (e: retrofit2.HttpException) { Refresh.Failed(false, "No se pudo actualizar el detalle (${e.code()}).") }
    }

    /** Solo ADMIN/ANALYST (el servidor lo vuelve a comprobar). Escribe en servidor y después en Room. */
    suspend fun changeStatus(id: Long, status: VulnStatus, evidence: String, owner: String?): Result<Unit> = try {
        local.upsert(listOf(remote.change(id, DtoStatusChange(status.name, evidence.trim(), owner))), clock()); Result.success(Unit)
    } catch (e: java.io.IOException) { Result.failure(Exception("Sin conexión: el cambio de estado necesita red. Inténtalo cuando vuelvas a tener conexión.")) }
      catch (e: retrofit2.HttpException) { Result.failure(Exception(when (e.code()) { 403 -> "Tu perfil no permite cambiar el estado."; 422 -> "Cambio no permitido o falta la evidencia."; else -> "Error del servidor (${e.code()})." })) }

    suspend fun clearLocal() { local.clear(); syncedAt.clear(); completeAt = 0 }
}
