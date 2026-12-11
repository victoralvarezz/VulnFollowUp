package es.nebrija.vulnfollowup.data

import kotlinx.coroutines.flow.map
import es.nebrija.vulnfollowup.domain.*

class RetrofitRemote(private val api: VulnApi) : RemoteSource {
    override suspend fun page(f: Filters, page: Int, size: Int) = api.vulnerabilities(
        f.severity?.name, f.status?.name, f.assetId, f.owner.trim().ifEmpty { null }, f.minScore, f.maxScore, page, size)
    override suspend fun one(id: Long) = api.vulnerability(id)
    override suspend fun assets() = api.assets()
    override suspend fun change(id: Long, body: DtoStatusChange) = api.changeStatus(id, body)
}

class RoomLocal(private val dao: VulnDao) : LocalSource {
    override fun observe(f: Filters) = dao.observe(
        f.severity?.name, f.status?.name, f.assetId?.let { "%,$it,%" }, f.owner.trim(), f.minScore ?: 0.0, f.maxScore ?: 10.0,
    ).map { l -> l.map { it.toDomain() } }
    override fun observeOne(id: Long) = dao.observeOne(id).map { it?.toDomain() }
    override suspend fun getOne(id: Long) = dao.getOne(id)?.toDomain()
    override fun assets() = dao.assets().map { l -> l.map { Asset(it.id, it.name) } }
    override suspend fun upsert(items: List<DtoVuln>, now: Long) = dao.upsert(items.map { it.toEntity(now) })
    override suspend fun upsertAssets(items: List<DtoAsset>) = dao.upsertAssets(items.map { AssetEntity(it.id, it.name) })
    override suspend fun clear() { dao.clearVulns(); dao.clearAssets() }
}
