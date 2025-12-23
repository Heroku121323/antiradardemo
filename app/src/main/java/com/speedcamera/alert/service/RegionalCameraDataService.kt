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
class RegionalCameraDataService @Inject constructor(
    private val overpassApiService: OverpassApiService,
    private val speedCameraRepository: SpeedCameraRepository
) {
    
    suspend fun downloadCamerasByRegions(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            var totalCameras = 0
            
            // Список регионов России с их границами
            val regions = listOf(
                Region("Москва и область", 55.0, 36.0, 56.5, 38.5),
                Region("Санкт-Петербург и область", 59.0, 29.0, 61.0, 31.0),
                Region("Центральный регион", 50.0, 30.0, 60.0, 45.0),
                Region("Южный регион", 43.0, 35.0, 50.0, 50.0),
                Region("Приволжский регион", 50.0, 45.0, 60.0, 60.0),
                Region("Уральский регион", 50.0, 55.0, 70.0, 80.0),
                Region("Сибирский регион", 50.0, 80.0, 75.0, 120.0),
                Region("Дальневосточный регион", 50.0, 120.0, 75.0, 170.0)
            )
            
            for (region in regions) {
                try {
                    val query = OverpassQueryBuilder.buildBoundingBoxQuery(
                        region.minLat, region.minLon, region.maxLat, region.maxLon
                    )
                    
                    val response = overpassApiService.getSpeedCameras(query)
                    
                    if (response.isSuccessful) {
                        val overpassResponse = response.body()
                        if (overpassResponse != null) {
                            val cameras = convertOverpassElementsToCameras(overpassResponse.elements)
                            speedCameraRepository.insertCameras(cameras)
                            totalCameras += cameras.size
                        }
                    }
                } catch (e: Exception) {
                    // Продолжаем загрузку других регионов при ошибке
                    continue
                }
            }
            
            Result.success(totalCameras)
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
    
    private data class Region(
        val name: String,
        val minLat: Double,
        val minLon: Double,
        val maxLat: Double,
        val maxLon: Double
    )
}
