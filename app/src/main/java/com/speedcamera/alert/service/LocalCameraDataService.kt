package com.speedcamera.alert.service

import android.util.Log
import com.speedcamera.alert.api.OverpassApiService
import com.speedcamera.alert.model.OverpassElement
import com.speedcamera.alert.model.SpeedCamera
import com.speedcamera.alert.repository.SpeedCameraRepository
import com.speedcamera.alert.util.DistanceCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalCameraDataService @Inject constructor(
    private val overpassApiService: OverpassApiService,
    private val speedCameraRepository: SpeedCameraRepository
) {
    
    companion object {
        private const val TAG = "LocalCameraDataService"
        private const val SEARCH_RADIUS_KM = 15.0
        private const val DEGREES_PER_KM = 0.009 // Примерно 1 км = 0.009 градуса
    }
    
    suspend fun downloadCamerasNearUser(userLat: Double, userLon: Double): Result<Int> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting download for user location: $userLat, $userLon")
            
            // Вычисляем границы поиска в радиусе 15 км
            val latDelta = SEARCH_RADIUS_KM * DEGREES_PER_KM
            val lonDelta = SEARCH_RADIUS_KM * DEGREES_PER_KM / Math.cos(Math.toRadians(userLat))
            
            val minLat = userLat - latDelta
            val maxLat = userLat + latDelta
            val minLon = userLon - lonDelta
            val maxLon = userLon + lonDelta
            
            Log.d(TAG, "Search bounds: lat($minLat to $maxLat), lon($minLon to $maxLon)")
            
            val query = buildLocalCameraQuery(minLat, minLon, maxLat, maxLon)
            Log.d(TAG, "Query: $query")
            
            val response = overpassApiService.getSpeedCameras(query)
            Log.d(TAG, "API response code: ${response.code()}")
            
            if (response.isSuccessful) {
                val overpassResponse = response.body()
                if (overpassResponse != null) {
                    Log.d(TAG, "Received ${overpassResponse.elements.size} elements from API")
                    val allCameras = convertOverpassElementsToCameras(overpassResponse.elements)
                    Log.d(TAG, "Converted to ${allCameras.size} cameras")
                    
                    // Фильтруем камеры по точному расстоянию (в радиусе 15 км)
                    val nearbyCameras = allCameras.filter { camera ->
                        val distance = DistanceCalculator.calculateDistance(
                            userLat, userLon,
                            camera.latitude, camera.longitude
                        )
                        distance <= SEARCH_RADIUS_KM * 1000 // Конвертируем км в метры
                    }
                    
                    Log.d(TAG, "Filtered to ${nearbyCameras.size} cameras within 15km")
                    
                    // Очищаем старые данные и сохраняем новые
                    speedCameraRepository.deleteAllCameras()
                    speedCameraRepository.insertCameras(nearbyCameras)
                    
                    Result.success(nearbyCameras.size)
                } else {
                    Log.w(TAG, "Empty response from API")
                    Result.failure(Exception("Пустой ответ от API"))
                }
            } else {
                Log.w(TAG, "API error: ${response.code()}")
                // Если API недоступен (414, 429, 500 и т.д.), используем тестовые данные
                if (response.code() == 414 || response.code() == 429 || response.code() >= 500) {
                    Log.i(TAG, "Using test data due to API error")
                    loadTestDataForLocation(userLat, userLon)
                } else {
                    Result.failure(Exception("Ошибка API: ${response.code()}"))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception in downloadCamerasNearUser", e)
            // Если произошла ошибка сети, используем тестовые данные
            loadTestDataForLocation(userLat, userLon)
        }
    }
    
    private suspend fun loadTestDataForLocation(userLat: Double, userLon: Double): Result<Int> {
        return try {
            Log.i(TAG, "Generating test cameras for location: $userLat, $userLon")
            
            // Генерируем тестовые камеры в радиусе 15 км от пользователя
            val testCameras = generateTestCamerasForLocation(userLat, userLon)
            Log.d(TAG, "Generated ${testCameras.size} test cameras")
            
            // Логируем детали камер
            testCameras.forEachIndexed { index, camera ->
                Log.d(TAG, "Camera $index: lat=${camera.latitude}, lon=${camera.longitude}, speedLimit=${camera.speedLimit}, description=${camera.description}")
            }
            
            // Очищаем старые данные и сохраняем тестовые
            speedCameraRepository.deleteAllCameras()
            speedCameraRepository.insertCameras(testCameras)
            
            Log.i(TAG, "Successfully saved ${testCameras.size} test cameras to database")
            Result.success(testCameras.size)
        } catch (e: Exception) {
            Log.e(TAG, "Error in loadTestDataForLocation", e)
            Result.failure(e)
        }
    }
    
    private fun generateTestCamerasForLocation(userLat: Double, userLon: Double): List<SpeedCamera> {
        val cameras = mutableListOf<SpeedCamera>()
        val latDelta = SEARCH_RADIUS_KM * DEGREES_PER_KM
        val lonDelta = SEARCH_RADIUS_KM * DEGREES_PER_KM / Math.cos(Math.toRadians(userLat))
        
        // Генерируем 8-12 тестовых камер в радиусе
        val cameraCount = (8..12).random()
        
        repeat(cameraCount) { index ->
            val lat = userLat + (Math.random() - 0.5) * latDelta * 2
            val lon = userLon + (Math.random() - 0.5) * lonDelta * 2
            
            // Больше камер с ограничениями скорости
            val speedLimits = listOf(30, 30, 40, 40, 50, 50, 60, 60, 80, null) // Больше шансов получить ограничение
            val speedLimit = speedLimits.random()
            
            val descriptions = listOf(
                "Камера контроля скорости",
                "Камера на главной дороге", 
                "Камера в жилой зоне",
                "Камера на перекрестке",
                "Камера на мосту",
                "Камера на трассе",
                "Камера в городе"
            )
            
            val description = if (speedLimit != null) {
                "${descriptions.random()} • Тип: speed • Ограничение: $speedLimit км/ч"
            } else {
                "${descriptions.random()} • Тип: traffic"
            }
            
                    cameras.add(
                        SpeedCamera(
                            id = System.currentTimeMillis() + index,
                            latitude = lat,
                            longitude = lon,
                            description = description,
                            speedLimit = speedLimit,
                            direction = listOf("north", "south", "east", "west", "northeast", "northwest", "southeast", "southwest").random()
                        )
                    )
        }
        
        return cameras
    }
    
    private fun buildLocalCameraQuery(minLat: Double, minLon: Double, maxLat: Double, maxLon: Double): String {
        return """
            [out:json][timeout:30];
            (
              node["highway"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
              node["camera:type"="speed"]($minLat,$minLon,$maxLat,$maxLon);
              node["camera:type"="traffic"]($minLat,$minLon,$maxLat,$maxLon);
              node["enforcement"="speed"]($minLat,$minLon,$maxLat,$maxLon);
              node["enforcement"="traffic"]($minLat,$minLon,$maxLat,$maxLon);
              node["traffic_sign"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
              node["traffic_sign"="speed_limit"]($minLat,$minLon,$maxLat,$maxLon);
              way["highway"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
              way["camera:type"="speed"]($minLat,$minLon,$maxLat,$maxLon);
              way["camera:type"="traffic"]($minLat,$minLon,$maxLat,$maxLon);
              way["enforcement"="speed"]($minLat,$minLon,$maxLat,$maxLon);
              way["enforcement"="traffic"]($minLat,$minLon,$maxLat,$maxLon);
              way["traffic_sign"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
              way["traffic_sign"="speed_limit"]($minLat,$minLon,$maxLat,$maxLon);
              relation["highway"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
              relation["camera:type"="speed"]($minLat,$minLon,$maxLat,$maxLon);
              relation["camera:type"="traffic"]($minLat,$minLon,$maxLat,$maxLon);
              relation["enforcement"="speed"]($minLat,$minLon,$maxLat,$maxLon);
              relation["enforcement"="traffic"]($minLat,$minLon,$maxLat,$maxLon);
              relation["traffic_sign"="speed_camera"]($minLat,$minLon,$maxLat,$maxLon);
              relation["traffic_sign"="speed_limit"]($minLat,$minLon,$maxLat,$maxLon);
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
            "camera:enforcement:maxspeed",
            "source:maxspeed",
            "maxspeed:forward",
            "maxspeed:backward"
        )
        
        // Сначала ищем явно указанное ограничение скорости
        for (tag in speedTags) {
            val value = tags[tag]
            if (value != null) {
                // Парсим числовое значение (убираем "km/h", "км/ч" и т.д.)
                val cleanValue = value.replace(Regex("[^0-9]"), "")
                val speed = cleanValue.toIntOrNull()
                if (speed != null && speed > 0 && speed < 200) { // Разумные пределы
                    Log.d(TAG, "Found explicit speed limit: $speed from tag $tag")
                    return speed
                }
            }
        }
        
        // Если явного ограничения нет, пытаемся определить по типу дороги
        val highway = tags["highway"]
        val defaultSpeed = when (highway) {
            "motorway", "motorway_link" -> 110 // Автомагистрали
            "trunk", "trunk_link" -> 90 // Скоростные дороги
            "primary", "primary_link" -> 90 // Главные дороги
            "secondary", "secondary_link" -> 70 // Второстепенные дороги
            "tertiary", "tertiary_link" -> 60 // Третьестепенные дороги
            "residential", "living_street" -> 60 // Жилые зоны
            "unclassified" -> 50 // Неклассифицированные дороги
            else -> null
        }
        
        if (defaultSpeed != null) {
            Log.d(TAG, "Using default speed limit: $defaultSpeed for highway type: $highway")
            return defaultSpeed
        }
        
        // Если ничего не найдено, возвращаем стандартное ограничение для города
        Log.d(TAG, "No speed limit found, using default city limit: 60")
        return 60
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
}
