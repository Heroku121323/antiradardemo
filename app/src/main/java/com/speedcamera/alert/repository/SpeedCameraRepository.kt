package com.speedcamera.alert.repository

import com.speedcamera.alert.database.SpeedCameraDao
import com.speedcamera.alert.model.SpeedCamera
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SpeedCameraRepository @Inject constructor(
    private val speedCameraDao: SpeedCameraDao
) {
    fun getAllCameras(): Flow<List<SpeedCamera>> = speedCameraDao.getAllCameras()
    
    suspend fun getCamerasInBounds(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<SpeedCamera> {
        return speedCameraDao.getCamerasInBounds(minLat, maxLat, minLon, maxLon)
    }
    
    suspend fun getNearestCamera(lat: Double, lon: Double): SpeedCamera? {
        return speedCameraDao.getNearestCamera(lat, lon)
    }
    
    suspend fun getCamerasWithinDistance(lat: Double, lon: Double, maxDistanceMeters: Double): List<SpeedCamera> {
        // Convert meters to approximate degrees (rough approximation)
        val maxDistanceSquared = (maxDistanceMeters / 111000.0) * (maxDistanceMeters / 111000.0)
        return speedCameraDao.getCamerasWithinDistance(lat, lon, maxDistanceSquared)
    }
    
    suspend fun insertCamera(camera: SpeedCamera) {
        speedCameraDao.insertCamera(camera)
    }
    
    suspend fun insertCameras(cameras: List<SpeedCamera>) {
        speedCameraDao.insertCameras(cameras)
    }
    
    suspend fun deleteAllCameras() {
        speedCameraDao.deleteAllCameras()
    }
    
    suspend fun getCameraCount(): Int {
        return speedCameraDao.getCameraCount()
    }
}
