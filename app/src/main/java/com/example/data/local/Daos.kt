package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.BuildStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: ProjectEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(projects: List<ProjectEntity>)

    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM projects")
    suspend fun deleteAll()
}

@Dao
interface BuildRunDao {
    @Query("SELECT * FROM build_runs ORDER BY startedAtMillis DESC")
    fun observeAll(): Flow<List<BuildRunEntity>>

    @Query("SELECT * FROM build_runs WHERE projectId = :projectId ORDER BY startedAtMillis DESC")
    fun observeForProject(projectId: String): Flow<List<BuildRunEntity>>

    @Query("SELECT * FROM build_runs WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<BuildRunEntity?>

    @Query("SELECT * FROM build_runs WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BuildRunEntity?

    @Query("SELECT * FROM build_runs WHERE status = :status ORDER BY startedAtMillis DESC")
    suspend fun getByStatus(status: BuildStatus): List<BuildRunEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(run: BuildRunEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(runs: List<BuildRunEntity>)

    @Update
    suspend fun update(run: BuildRunEntity)

    @Query("DELETE FROM build_runs WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM build_runs")
    suspend fun deleteAll()
}

@Dao
interface KeystoreDao {
    @Query("SELECT * FROM keystores ORDER BY isSelected DESC, fileName ASC")
    fun observeAll(): Flow<List<KeystoreEntity>>

    @Query("SELECT * FROM keystores WHERE isSelected = 1 LIMIT 1")
    suspend fun getSelected(): KeystoreEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(keystore: KeystoreEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(keystores: List<KeystoreEntity>)

    @Query("UPDATE keystores SET isSelected = CASE WHEN id = :selectedId THEN 1 ELSE 0 END")
    suspend fun selectKeystore(selectedId: String)

    @Query("DELETE FROM keystores")
    suspend fun deleteAll()
}
