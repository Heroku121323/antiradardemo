package com.speedcamera.alert.service

import com.speedcamera.alert.util.DistanceCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationUpdateService @Inject constructor() {
    
    private val _shouldUpdateCameras = MutableStateFlow(false)
    val shouldUpdateCameras: StateFlow<Boolean> = _shouldUpdateCameras.asStateFlow()
    
    private var lastKnownLatitude: Double? = null
    private var lastKnownLongitude: Double? = null
    
    companion object {
        private const val UPDATE_DISTANCE_THRESHOLD_KM = 15.0 // Обновляем камеры при перемещении на 15+ км
    }
    
    fun updateLocation(latitude: Double, longitude: Double) {
        val shouldUpdate = if (lastKnownLatitude != null && lastKnownLongitude != null) {
            val distance = DistanceCalculator.calculateDistance(
                lastKnownLatitude!!, lastKnownLongitude!!,
                latitude, longitude
            )
            distance >= UPDATE_DISTANCE_THRESHOLD_KM * 1000 // Конвертируем км в метры
        } else {
            true // Первое определение местоположения
        }
        
        if (shouldUpdate) {
            lastKnownLatitude = latitude
            lastKnownLongitude = longitude
            _shouldUpdateCameras.value = true
        }
    }
    
    fun markCamerasUpdated() {
        _shouldUpdateCameras.value = false
    }
}
