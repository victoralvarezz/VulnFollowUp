package es.nebrija.vulnfollowup.data

import kotlinx.serialization.Serializable

@Serializable data class DtoLogin(val username: String, val password: String)
@Serializable data class DtoUser(val username: String, val name: String, val role: String)
@Serializable data class DtoSession(val token: String, val user: DtoUser)
@Serializable data class DtoAsset(val id: Long, val name: String)
@Serializable data class DtoVuln(
    val id: Long, val cveId: String, val title: String, val description: String = "", val publishedAt: String = "",
    val cvssVersion: String, val vector: String, val score: Double, val severity: String, val status: String,
    val assetIds: List<Long> = emptyList(), val owner: String = "", val dueDate: String = "", val evidence: String = "",
)
@Serializable data class DtoPage(val items: List<DtoVuln>, val total: Int, val page: Int, val size: Int)
@Serializable data class DtoStatusChange(val status: String, val evidence: String, val owner: String? = null)
