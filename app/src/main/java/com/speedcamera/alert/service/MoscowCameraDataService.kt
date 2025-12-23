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
class MoscowCameraDataService @Inject constructor(
    private val overpassApiService: OverpassApiService,
    private val speedCameraRepository: SpeedCameraRepository
) {
    
    suspend fun downloadMoscowCameras(): Result<Int> = withContext(Dispatchers.IO) {
        try {
            var totalCameras = 0
            
            // Разбиваем Москву на более мелкие зоны для детального поиска
            val moscowZones = listOf(
                // Центр Москвы
                MoscowZone("Центр Москвы", 55.7, 37.5, 55.8, 37.7),
                // Север Москвы
                MoscowZone("Север Москвы", 55.8, 37.4, 56.0, 37.8),
                // Юг Москвы
                MoscowZone("Юг Москвы", 55.5, 37.4, 55.7, 37.8),
                // Восток Москвы
                MoscowZone("Восток Москвы", 55.6, 37.7, 55.8, 38.0),
                // Запад Москвы
                MoscowZone("Запад Москвы", 55.6, 37.2, 55.8, 37.5),
                // Московская область - ближние районы
                MoscowZone("МО - ближние районы", 55.0, 36.0, 56.5, 38.5)
            )
            
            for (zone in moscowZones) {
                try {
                    val query = buildDetailedMoscowQuery(zone)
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
                    // Продолжаем загрузку других зон при ошибке
                    continue
                }
            }
            
            Result.success(totalCameras)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun buildDetailedMoscowQuery(zone: MoscowZone): String {
        return """
            [out:json][timeout:45];
            (
              node["highway"="speed_camera"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              node["camera:type"="speed"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              node["camera:type"="traffic"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              node["enforcement"="speed"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              node["enforcement"="traffic"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              node["traffic_sign"="speed_camera"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              node["traffic_sign"="speed_limit"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              way["highway"="speed_camera"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              way["camera:type"="speed"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              way["camera:type"="traffic"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              way["enforcement"="speed"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              way["enforcement"="traffic"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              way["traffic_sign"="speed_camera"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              way["traffic_sign"="speed_limit"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              relation["highway"="speed_camera"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              relation["camera:type"="speed"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              relation["camera:type"="traffic"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              relation["enforcement"="speed"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              relation["enforcement"="traffic"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              relation["traffic_sign"="speed_camera"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
              relation["traffic_sign"="speed_limit"](${zone.minLat},${zone.minLon},${zone.maxLat},${zone.maxLon});
            );
            out center meta;
        """.trimIndent()
    }
    
    private fun convertOverpassElementsToCameras(elements: List<OverpassElement>): List<SpeedCamera> {
        return elements.mapNotNull { element ->
            val lat = element.lat ?: element.center?.lat
            val lon = element.lon ?: element.center?.lon
            
            if (lat != null && lon != null) {
                // Ищем ограничение скорости в различных тегах
                val speedLimit = findSpeedLimit(element.tags)
                
                // Формируем описание камеры
                val description = buildCameraDescription(element.tags, speedLimit)
                
                SpeedCamera(
                    id = element.id,
                    latitude = lat,
                    longitude = lon,
                    description = description,
                    speedLimit = speedLimit,
                    direction = element.tags?.get("direction") ?:
                              element.tags?.get("camera:direction")
                )
            } else {
                null
            }
        }
    }
    
    private fun findSpeedLimit(tags: Map<String, String>?): Int? {
        if (tags == null) return null
        
        // Список тегов, где может быть ограничение скорости
        val speedTags = listOf(
            "maxspeed",
            "camera:zone:maxspeed", 
            "camera:maxspeed",
            "speed_limit",
            "traffic_sign:maxspeed",
            "enforcement:maxspeed",
            "camera:enforcement:maxspeed"
        )
        
        for (tag in speedTags) {
            val value = tags[tag]
            if (value != null) {
                // Парсим числовое значение (убираем "km/h", "км/ч" и т.д.)
                val cleanValue = value.replace(Regex("[^0-9]"), "")
                val speed = cleanValue.toIntOrNull()
                if (speed != null && speed > 0 && speed < 200) { // Разумные пределы
                    return speed
                }
            }
        }
        
        return null
    }
    
    private fun buildCameraDescription(tags: Map<String, String>?, speedLimit: Int?): String {
        if (tags == null) return "Камера контроля скорости"
        
        val parts = mutableListOf<String>()
        
        // Добавляем описание
        val description = tags["description"] ?: tags["name"] ?: tags["camera:ref"]
        if (!description.isNullOrBlank()) {
            parts.add(description)
        }
        
        // Добавляем тип камеры
        val cameraType = tags["camera:type"] ?: tags["enforcement"]
        if (!cameraType.isNullOrBlank()) {
            parts.add("Тип: $cameraType")
        }
        
        // Добавляем оператора
        val operator = tags["camera:operator"]
        if (!operator.isNullOrBlank()) {
            parts.add("Оператор: $operator")
        }
        
        // Если есть ограничение скорости, добавляем его
        if (speedLimit != null) {
            parts.add("Ограничение: $speedLimit км/ч")
        }
        
        return if (parts.isNotEmpty()) {
            parts.joinToString(" • ")
        } else {
            "Камера контроля скорости"
        }
    }
    
    private data class MoscowZone(
        val name: String,
        val minLat: Double,
        val minLon: Double,
        val maxLat: Double,
        val maxLon: Double
    )
}
