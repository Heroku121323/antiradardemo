package com.speedcamera.alert.service

import com.speedcamera.alert.api.OverpassApiService
import com.speedcamera.alert.api.OverpassQueryBuilder
import com.speedcamera.alert.model.OverpassElement
import com.speedcamera.alert.model.SpeedCamera
import com.speedcamera.alert.repository.SpeedCameraRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraDataService @Inject constructor(
    private val overpassApiService: OverpassApiService,
    private val speedCameraRepository: SpeedCameraRepository
) {
    
    suspend fun downloadAndSaveCameraData(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val query = OverpassQueryBuilder.buildRussiaSpeedCameraQuery()
            val response = overpassApiService.getSpeedCameras(query)
            
            if (response.isSuccessful) {
                val overpassResponse = response.body()
                if (overpassResponse != null) {
                    val cameras = convertOverpassElementsToCameras(overpassResponse.elements)
                    speedCameraRepository.deleteAllCameras()
                    speedCameraRepository.insertCameras(cameras)
                    Result.success(cameras.size)
                } else {
                    Result.failure(Exception("Empty response from Overpass API"))
                }
            } else {
                Result.failure(Exception("API request failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun convertOverpassElementsToCameras(elements: List<OverpassElement>): List<SpeedCamera> {
        return elements.mapNotNull { element ->
            val lat = element.lat ?: element.center?.lat
            val lon = element.lon ?: element.center?.lon
            
            if (lat != null && lon != null) {
                SpeedCamera(
                    id = element.id,
                    latitude = lat,
                    longitude = lon,
                    description = element.tags?.get("description") ?: element.tags?.get("name"),
                    speedLimit = element.tags?.get("maxspeed")?.toIntOrNull(),
                    direction = element.tags?.get("direction")
                )
            } else {
                null
            }
        }
    }
}
