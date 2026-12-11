package es.nebrija.vulnfollowup.data

import androidx.room.*
import es.nebrija.vulnfollowup.domain.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "vulnerability", indices = [Index("severity"), Index("status"), Index("score")])
data class VulnEntity(
    @PrimaryKey val id: Long, val cveId: String, val title: String, val description: String, val publishedAt: String,
    val cvssVersion: String, val vector: String, val score: Double, val severity: String, val status: String,
    /** ",1,3," para poder filtrar con LIKE '%,3,%' */ val assetIds: String,
    val owner: String, val dueDate: String, val evidence: String, val fetchedAt: Long,
)

@Entity(tableName = "asset") data class AssetEntity(@PrimaryKey val id: Long, val name: String)

@Dao
interface VulnDao {
    @Query("""SELECT * FROM vulnerability
        WHERE (:severity IS NULL OR severity = :severity) AND (:status IS NULL OR status = :status)
          AND (:asset IS NULL OR assetIds LIKE :asset) AND (:owner = '' OR owner LIKE '%' || :owner || '%')
          AND score >= :min AND score <= :max
        ORDER BY score DESC, id ASC""")
    fun observe(severity: String?, status: String?, asset: String?, owner: String, min: Double, max: Double): Flow<List<VulnEntity>>

    @Query("SELECT * FROM vulnerability WHERE id = :id") fun observeOne(id: Long): Flow<VulnEntity?>
    @Query("SELECT * FROM vulnerability WHERE id = :id") suspend fun getOne(id: Long): VulnEntity?
    @Query("SELECT MIN(fetchedAt) FROM vulnerability") suspend fun oldestFetch(): Long?
    @Upsert suspend fun upsert(items: List<VulnEntity>)
    @Upsert suspend fun upsertOne(item: VulnEntity)
    @Query("SELECT * FROM asset ORDER BY name") fun assets(): Flow<List<AssetEntity>>
    @Upsert suspend fun upsertAssets(items: List<AssetEntity>)
    @Query("DELETE FROM vulnerability") suspend fun clearVulns()
    @Query("DELETE FROM asset") suspend fun clearAssets()
}

@Database(entities = [VulnEntity::class, AssetEntity::class], version = 1, exportSchema = false)
abstract class AppDb : RoomDatabase() { abstract fun dao(): VulnDao }

fun VulnEntity.toDomain() = Vulnerability(
    id, cveId, title, description, publishedAt, cvssVersion, vector, score,
    runCatching { Severity.valueOf(severity) }.getOrDefault(Severity.of(score)),
    runCatching { VulnStatus.valueOf(status) }.getOrDefault(VulnStatus.OPEN),
    assetIds.split(',').mapNotNull { it.toLongOrNull() }, owner, dueDate, evidence, fetchedAt,
)
fun DtoVuln.toEntity(now: Long) = VulnEntity(
    id, cveId, title, description, publishedAt, cvssVersion, vector, score, severity, status,
    assetIds.joinToString(",", ",", ","), owner, dueDate, evidence, now,
)
