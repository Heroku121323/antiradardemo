package com.speedcamera.alert.database

import androidx.room.*
import com.speedcamera.alert.model.SpeedCamera
import kotlinx.coroutines.flow.Flow

@Dao
interface SpeedCameraDao {
    @Query("SELECT * FROM speed_cameras")
    fun getAllCameras(): Flow<List<SpeedCamera>>
    
    @Query("SELECT * FROM speed_cameras WHERE latitude BETWEEN :minLat AND :maxLat AND longitude BETWEEN :minLon AND :maxLon")
    suspend fun getCamerasInBounds(minLat: Double, maxLat: Double, minLon: Double, maxLon: Double): List<SpeedCamera>
    
    @Query("SELECT * FROM speed_cameras ORDER BY (latitude - :lat) * (latitude - :lat) + (longitude - :lon) * (longitude - :lon) LIMIT 1")
    suspend fun getNearestCamera(lat: Double, lon: Double): SpeedCamera?
    
    @Query("SELECT * FROM speed_cameras WHERE (latitude - :lat) * (latitude - :lat) + (longitude - :lon) * (longitude - :lon) <= :maxDistanceSquared ORDER BY (latitude - :lat) * (latitude - :lat) + (longitude - :lon) * (longitude - :lon)")
    suspend fun getCamerasWithinDistance(lat: Double, lon: Double, maxDistanceSquared: Double): List<SpeedCamera>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCamera(camera: SpeedCamera)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCameras(cameras: List<SpeedCamera>)
    
    @Delete
    suspend fun deleteCamera(camera: SpeedCamera)
    
    @Query("DELETE FROM speed_cameras")
    suspend fun deleteAllCameras()
    
    @Query("SELECT COUNT(*) FROM speed_cameras")
    suspend fun getCameraCount(): Int
}
