package io.heckel.ntfy.repo

import io.heckel.ntfy.data.Camera
import io.heckel.ntfy.data.CameraDao
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CameraRepository(private val cameraDao: CameraDao) {

    // Observe all cameras as a live stream — collect this in your UI
    fun getAllCameras(): Flow<List<Camera>> = cameraDao.getAllCameras()

    suspend fun getCameraById(id: String): Camera? = cameraDao.getCameraById(id)

    // Creates a new Camera with a fresh UUID and saves it
    suspend fun addCamera(name: String, rtspUrl: String, thumbnailUrl: String? = null): Camera {
        val camera = Camera(
            id = UUID.randomUUID().toString(),
            name = name,
            rtspUrl = rtspUrl,
            thumbnailUrl = thumbnailUrl
        )
        cameraDao.insertCamera(camera)
        return camera
    }

    suspend fun updateCamera(camera: Camera) = cameraDao.updateCamera(camera)

    suspend fun deleteCamera(camera: Camera) = cameraDao.deleteCamera(camera)

    suspend fun deleteCameraById(id: String) = cameraDao.deleteCameraById(id)

    // Add this method to CameraRepository alongside the existing ones
    suspend fun addCameraObject(camera: Camera) = cameraDao.insertCamera(camera)
}