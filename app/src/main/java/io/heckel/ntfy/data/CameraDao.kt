package io.heckel.ntfy.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CameraDao {

    @Query("SELECT * FROM cameras ORDER BY createdAt ASC")
    fun getAllCameras(): Flow<List<Camera>>

    @Query("SELECT * FROM cameras WHERE id = :id")
    suspend fun getCameraById(id: String): Camera?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCamera(camera: Camera)

    @Update
    suspend fun updateCamera(camera: Camera)

    @Delete
    suspend fun deleteCamera(camera: Camera)

    @Query("DELETE FROM cameras WHERE id = :id")
    suspend fun deleteCameraById(id: String)
}