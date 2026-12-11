package es.nebrija.vulnfollowup.domain

enum class Role { ADMIN, ANALYST, VIEWER;
    val canWrite get() = this == ADMIN || this == ANALYST }

enum class Severity(val label: String, val reading: String) {
    NONE("Ninguna", "No supone riesgo técnico."),
    LOW("Baja", "Riesgo limitado; se planifica su corrección."),
    MEDIUM("Media", "Debe corregirse en un plazo razonable."),
    HIGH("Alta", "Requiere atención prioritaria."),
    CRITICAL("Crítica", "Requiere actuación inmediata.");

    companion object {
        /** Tabla 2 del enunciado. */
        fun of(score: Double) = when {
            score == 0.0 -> NONE
            score < 4.0 -> LOW
            score < 7.0 -> MEDIUM
            score < 9.0 -> HIGH
            else -> CRITICAL
        }
    }
}

enum class VulnStatus(val label: String) {
    OPEN("Abierta"), PENDING("Pendiente de remediación"), RESOLVED("Resuelta"), CLOSED("Cerrada");

    /** Transiciones válidas del ciclo de remediación (el servidor las vuelve a comprobar). */
    val next: List<VulnStatus> get() = when (this) {
        OPEN -> listOf(PENDING, CLOSED)
        PENDING -> listOf(RESOLVED, CLOSED)
        RESOLVED -> listOf(CLOSED, PENDING)
        CLOSED -> emptyList()
    }
    val needsEvidence get() = this == RESOLVED || this == CLOSED
}

data class Vulnerability(
    val id: Long, val cveId: String, val title: String, val description: String, val publishedAt: String,
    val cvssVersion: String, val vector: String, val score: Double, val severity: Severity,
    val status: VulnStatus, val assetIds: List<Long>, val owner: String, val dueDate: String, val evidence: String,
    val fetchedAt: Long = 0,
)

data class Asset(val id: Long, val name: String)

data class Filters(
    val severity: Severity? = null, val status: VulnStatus? = null, val assetId: Long? = null,
    val owner: String = "", val minScore: Double? = null, val maxScore: Double? = null,
) {
    val isActive get() = this != Filters()
}

data class Session(val token: String, val username: String, val name: String, val role: Role)

/** Coherencia versión–vector–severidad (apartado 3 del enunciado): se usa para avisar si el servidor devolviera datos incoherentes. */
object Cvss {
    fun vectorMatchesVersion(version: String, vector: String) = vector.startsWith("CVSS:$version/")
    fun isCoherent(v: Vulnerability) = vectorMatchesVersion(v.cvssVersion, v.vector) && Severity.of(v.score) == v.severity
}
