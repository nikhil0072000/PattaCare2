package com.pattacare.app.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The only table: one row per FHIR resource. `json` is the source of truth; other columns are derived indexes. */
@Entity(
    tableName = "resource",
    primaryKeys = ["type", "id"],
    indices = [
        Index(value = ["type", "patientId"]),
        Index(value = ["type", "code"]),
        Index(value = ["type", "searchKey"]),
        Index(value = ["type", "dateMillis"]),
    ],
)
data class ResourceEntity(
    val type: String,
    val id: String,
    val json: String,
    val patientId: String?,
    val code: String?,
    val status: String?,
    val dateMillis: Long?,
    val searchKey: String?,
    val lastUpdated: Long,
)

data class TypeCount(val type: String, val count: Int)

@Dao
interface ResourceDao {
    @Upsert
    suspend fun upsert(entity: ResourceEntity)

    @Upsert
    suspend fun upsertAll(entities: List<ResourceEntity>)

    @Query("SELECT * FROM resource WHERE type = :type AND id = :id")
    suspend fun get(type: String, id: String): ResourceEntity?

    @Query("SELECT * FROM resource WHERE type = :type")
    suspend fun byType(type: String): List<ResourceEntity>

    @Query("SELECT * FROM resource WHERE type = :type AND patientId = :patientId")
    suspend fun byPatient(type: String, patientId: String): List<ResourceEntity>

    @Query("SELECT * FROM resource WHERE type = :type AND searchKey = :key")
    suspend fun bySearchKey(type: String, key: String): List<ResourceEntity>

    @Query("SELECT * FROM resource WHERE type = :type AND code = :code")
    suspend fun byCode(type: String, code: String): List<ResourceEntity>

    @Query("SELECT type, COUNT(*) AS count FROM resource GROUP BY type")
    suspend fun counts(): List<TypeCount>

    @Query("SELECT COUNT(*) FROM resource WHERE type = :type")
    suspend fun count(type: String): Int

    @Query("DELETE FROM resource WHERE type = :type AND id = :id")
    suspend fun delete(type: String, id: String)

    /** Emits whenever anything in the table changes (Room re-runs the query on every write). */
    @Query("SELECT COUNT(*) + IFNULL(MAX(lastUpdated), 0) FROM resource")
    fun observeVersion(): Flow<Long>
}

@Database(entities = [ResourceEntity::class], version = 1, exportSchema = false)
abstract class PattaDatabase : RoomDatabase() {
    abstract fun resourceDao(): ResourceDao

    companion object {
        fun build(context: Context): PattaDatabase =
            Room.databaseBuilder(context, PattaDatabase::class.java, "pattacare.db").build()

        fun inMemory(context: Context): PattaDatabase =
            Room.inMemoryDatabaseBuilder(context, PattaDatabase::class.java).allowMainThreadQueries().build()
    }
}
