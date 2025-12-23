package com.speedcamera.alert.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.speedcamera.alert.R
import com.speedcamera.alert.model.SpeedCamera
import com.speedcamera.alert.model.UserLocation
import com.speedcamera.alert.repository.SpeedCameraRepository
import com.speedcamera.alert.util.DistanceCalculator
import com.speedcamera.alert.util.NotificationHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlertService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val speedCameraRepository: SpeedCameraRepository,
    private val notificationService: NotificationService
) {
    
    private var lastAlertedCameraId: Long? = null
    private val notificationHelper = NotificationHelper(context)
    
    suspend fun checkForNearbyCameras(userLocation: UserLocation) = withContext(Dispatchers.IO) {
        val alertDistance = notificationHelper.alertDistance.toDouble()
        val nearbyCameras = speedCameraRepository.getCamerasWithinDistance(
            userLocation.latitude,
            userLocation.longitude,
            alertDistance
        )
        
        for (camera in nearbyCameras) {
            val distance = DistanceCalculator.calculateDistance(
                userLocation.latitude,
                userLocation.longitude,
                camera.latitude,
                camera.longitude
            )
            
            if (distance <= alertDistance && camera.id != lastAlertedCameraId) {
                showAlert(camera, distance, userLocation)
                lastAlertedCameraId = camera.id
            }
        }
        
        // Reset alert if no cameras nearby
        if (nearbyCameras.isEmpty()) {
            lastAlertedCameraId = null
        }
    }
    
    private fun showAlert(camera: SpeedCamera, distance: Double, userLocation: UserLocation) {
        // 1. Проверяем, включены ли уведомления в настройках
        if (!notificationHelper.areNotificationsEnabled()) return

        // 2. Конвертируем текущую скорость пользователя в км/ч
        val currentSpeedKmh = DistanceCalculator.convertToKmh(userLocation.speed.toDouble())

        // 3. Если у камеры задано ограничение скорости, то срабатываем ТОЛЬКО при превышении
        val speedLimit = camera.speedLimit
        if (speedLimit != null && speedLimit > 0 && currentSpeedKmh <= speedLimit) {
            // Скорость не превышена — не показываем алерт
            return
        }

        // 4. Показываем уведомление
        notificationService.showCameraAlert(camera, distance.toInt(), userLocation)

        // 5. Проигрываем звук и вибрацию через Java‑хелпер
        notificationHelper.playAlertSound()
        notificationHelper.triggerVibration()
    }
    
    fun updateSettings(
        alertDistance: Double,
        isNotificationsEnabled: Boolean,
        isSoundEnabled: Boolean,
        isVibrationEnabled: Boolean
    ) {
        notificationHelper.setAlertDistance(alertDistance.toInt())
        notificationHelper.setNotificationsEnabled(isNotificationsEnabled)
        notificationHelper.setSoundEnabled(isSoundEnabled)
        notificationHelper.setVibrationEnabled(isVibrationEnabled)
    }
}
