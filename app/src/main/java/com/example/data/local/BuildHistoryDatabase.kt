package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.BuildHistoryRecord
import com.example.data.model.BuildMode
import com.example.data.model.BuildVariant
import com.example.data.security.SecretRedactor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "build_history")
data class BuildHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val projectId: String,
    val projectName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val buildMode: String,
    val buildVariant: String,
    val status: String,
    val apkFilePath: String?,
    val apkFileName: String?,
    val apkSizeBytes: Long,
    val errorSummary: String?,
    val primaryErrorFile: String?,
    val primaryErrorLine: Int?,
    val logText: String,
    val durationMs: Long,
    val timestampMillis: Long
)

@Dao
interface BuildHistoryDao {
    @Query("SELECT * FROM build_history ORDER BY timestampMillis DESC")
    fun observeAllBuilds(): Flow<List<BuildHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBuild(entity: BuildHistoryEntity): Long

    @Update
    suspend fun updateBuild(entity: BuildHistoryEntity)

    @Query("DELETE FROM build_history WHERE id = :id")
    suspend fun deleteBuildById(id: Long)

    @Query("DELETE FROM build_history")
    suspend fun clearAll()
}

@Database(entities = [BuildHistoryEntity::class], version = 1, exportSchema = false)
abstract class DroidForgeDatabase : RoomDatabase() {
    abstract fun buildHistoryDao(): BuildHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: DroidForgeDatabase? = null

        fun getInstance(context: Context): DroidForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DroidForgeDatabase::class.java,
                    "droidforge_builds.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class BuildHistoryRepository(private val dao: BuildHistoryDao) {

    val allBuilds: Flow<List<BuildHistoryRecord>> = dao.observeAllBuilds().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun recordBuild(record: BuildHistoryRecord, activeSecrets: List<String> = emptyList()): Long {
        val sanitized = record.copy(
            logText = SecretRedactor.redact(record.logText, activeSecrets),
            errorSummary = record.errorSummary?.let { SecretRedactor.redact(it, activeSecrets) }
        )
        return dao.insertBuild(sanitized.toEntity())
    }

    suspend fun updateBuildApkMeta(
        record: BuildHistoryRecord,
        newApkPath: String,
        newApkName: String
    ) {
        dao.updateBuild(
            record.copy(
                apkFilePath = newApkPath,
                apkFileName = newApkName
            ).toEntity()
        )
    }

    suspend fun deleteBuild(id: Long) = dao.deleteBuildById(id)

    suspend fun clearAll() = dao.clearAll()

    private fun BuildHistoryEntity.toDomain(): BuildHistoryRecord = BuildHistoryRecord(
        id = id,
        projectId = projectId,
        projectName = projectName,
        packageName = packageName,
        versionName = versionName,
        versionCode = versionCode,
        buildMode = runCatching { BuildMode.valueOf(buildMode) }.getOrDefault(BuildMode.LOCAL),
        buildVariant = runCatching { BuildVariant.valueOf(buildVariant) }.getOrDefault(BuildVariant.DEBUG),
        status = status,
        apkFilePath = apkFilePath,
        apkFileName = apkFileName,
        apkSizeBytes = apkSizeBytes,
        errorSummary = errorSummary,
        primaryErrorFile = primaryErrorFile,
        primaryErrorLine = primaryErrorLine,
        logText = logText,
        durationMs = durationMs,
        timestampMillis = timestampMillis
    )

    private fun BuildHistoryRecord.toEntity(): BuildHistoryEntity = BuildHistoryEntity(
        id = id,
        projectId = projectId,
        projectName = projectName,
        packageName = packageName,
        versionName = versionName,
        versionCode = versionCode,
        buildMode = buildMode.name,
        buildVariant = buildVariant.name,
        status = status,
        apkFilePath = apkFilePath,
        apkFileName = apkFileName,
        apkSizeBytes = apkSizeBytes,
        errorSummary = errorSummary,
        primaryErrorFile = primaryErrorFile,
        primaryErrorLine = primaryErrorLine,
        logText = logText,
        durationMs = durationMs,
        timestampMillis = timestampMillis
    )
}
