package com.speedcamera.alert.util

import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Polyline
import com.google.android.gms.maps.model.PolylineOptions
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Matrix
import android.graphics.Color
import kotlin.math.*

object CameraDirectionHelper {
    
    // Конвертируем текстовое направление в градусы
    fun directionToDegrees(direction: String?): Float {
        return when (direction?.lowercase()) {
            "north", "n", "север" -> 0f
            "northeast", "ne", "северо-восток" -> 45f
            "east", "e", "восток" -> 90f
            "southeast", "se", "юго-восток" -> 135f
            "south", "s", "юг" -> 180f
            "southwest", "sw", "юго-запад" -> 225f
            "west", "w", "запад" -> 270f
            "northwest", "nw", "северо-запад" -> 315f
            else -> {
                // Пытаемся извлечь числовое значение
                val numericDirection = direction?.replace(Regex("[^0-9]"), "")?.toFloatOrNull()
                numericDirection ?: 0f
            }
        }
    }
    
    // Создаем иконку камеры с направлением (фиксированного размера)
    fun createDirectionalCameraIcon(context: android.content.Context, speedLimit: Int? = null, direction: String? = null): BitmapDescriptor {
        return try {
            // Загружаем изображение камеры
            val cameraBitmap = BitmapFactory.decodeResource(
                context.resources,
                com.speedcamera.alert.R.drawable.kamera
            )
            
            // Создаем новый bitmap с фиксированным размером
            val iconSize = 60 // Уменьшили размер для лучшей видимости
            val resizedBitmap = Bitmap.createScaledBitmap(cameraBitmap, iconSize, iconSize, true)
            
            // Поворачиваем иконку в соответствии с направлением
            val rotatedBitmap = if (direction != null) {
                rotateBitmap(resizedBitmap, directionToDegrees(direction))
            } else {
                resizedBitmap
            }
            
            // Если есть ограничение скорости, добавляем текст
            if (speedLimit != null) {
                val bitmapWithText = addSpeedLimitText(rotatedBitmap, speedLimit)
                BitmapDescriptorFactory.fromBitmap(bitmapWithText)
            } else {
                BitmapDescriptorFactory.fromBitmap(rotatedBitmap)
            }
        } catch (e: Exception) {
            // Если не удалось загрузить кастомную иконку, используем стандартную
            BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
        }
    }
    
    // Поворачиваем bitmap на указанный угол
    private fun rotateBitmap(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix()
        matrix.postRotate(degrees)
        
        return Bitmap.createBitmap(
            bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true
        )
    }
    
    // Добавляем текст с ограничением скорости
    private fun addSpeedLimitText(bitmap: Bitmap, speedLimit: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        
        // Создаем новый bitmap с дополнительным местом для текста
        val newBitmap = Bitmap.createBitmap(width, height + 25, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(newBitmap)
        
        // Рисуем исходное изображение
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        
        // Настраиваем текст (пропорциональный размеру иконки)
        val textSize = (width * 0.25f).coerceAtLeast(12f).coerceAtMost(18f) // 25% от ширины иконки
        val paint = Paint().apply {
            color = Color.WHITE
            this.textSize = textSize
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            setShadowLayer(2f, 1f, 1f, Color.BLACK)
        }
        
        // Рисуем текст с ограничением скорости
        val text = "${speedLimit} км/ч"
        val x = width / 2f
        val y = height + 18f
        
        canvas.drawText(text, x, y, paint)
        
        return newBitmap
    }
    
    // Создаем стрелку направления для камеры
    fun createDirectionArrow(
        cameraLat: Double, 
        cameraLon: Double, 
        direction: String?, 
        arrowLength: Double = 0.001 // Примерно 100 метров
    ): List<LatLng> {
        if (direction == null) return emptyList()
        
        val degrees = directionToDegrees(direction)
        val radians = Math.toRadians(degrees.toDouble())
        
        // Вычисляем конечную точку стрелки
        val deltaLat = arrowLength * cos(radians)
        val deltaLon = arrowLength * sin(radians) / cos(Math.toRadians(cameraLat))
        
        val endLat = cameraLat + deltaLat
        val endLon = cameraLon + deltaLon
        
        return listOf(
            LatLng(cameraLat, cameraLon),
            LatLng(endLat, endLon)
        )
    }
    
    // Создаем опции для полилинии направления
    fun createDirectionPolylineOptions(): PolylineOptions {
        return PolylineOptions()
            .color(Color.RED)
            .width(8f)
            .pattern(listOf(com.google.android.gms.maps.model.Dash(20f), com.google.android.gms.maps.model.Gap(10f)))
    }
    
    // Создаем зону обнаружения камеры (веерообразная трапеция)
    fun createDetectionZone(
        cameraLat: Double, 
        cameraLon: Double, 
        direction: String?,
        radiusMeters: Double = 200.0
    ): List<LatLng> {
        if (direction.isNullOrBlank()) {
            // Если нет направления, создаем круг
            return createCircularZone(cameraLat, cameraLon, radiusMeters)
        }
        
        val points = mutableListOf<LatLng>()
        val radiusDegrees = radiusMeters / 111000.0 // Примерно 1 градус = 111 км
        val fanAngle = 45.0 // Угол веера в градусах
        val centerAngle = directionToDegrees(direction)
        
        // Создаем веерообразную зону
        val startAngle = centerAngle - fanAngle / 2
        val endAngle = centerAngle + fanAngle / 2
        val stepAngle = 2.0 // Шаг в градусах
        
        // Добавляем центр камеры как первую точку
        points.add(LatLng(cameraLat, cameraLon))
        
        // Создаем внешнюю дугу (дальняя граница)
        var angle = startAngle
        while (angle <= endAngle) {
            val radians = Math.toRadians(angle)
            val lat = cameraLat + radiusDegrees * cos(radians)
            val lon = cameraLon + radiusDegrees * sin(radians) / cos(Math.toRadians(cameraLat))
            points.add(LatLng(lat, lon))
            angle += stepAngle
        }
        
        // Создаем внутреннюю дугу (ближняя граница) в обратном порядке
        angle = endAngle
        while (angle >= startAngle) {
            val radians = Math.toRadians(angle)
            val innerRadius = radiusDegrees * 0.3 // 30% от внешнего радиуса
            val lat = cameraLat + innerRadius * cos(radians)
            val lon = cameraLon + innerRadius * sin(radians) / cos(Math.toRadians(cameraLat))
            points.add(LatLng(lat, lon))
            angle -= stepAngle
        }
        
        // Замыкаем полигон, добавляя центр камеры в конец
        points.add(LatLng(cameraLat, cameraLon))
        
        return points
    }
    
    // Получаем цвет зоны в зависимости от направления
    fun getZoneColor(direction: String?): Int {
        return when (direction?.lowercase()) {
            "north", "n", "север" -> Color.argb(80, 0, 255, 0) // Зеленый
            "south", "s", "юг" -> Color.argb(80, 255, 0, 0) // Красный
            "east", "e", "восток" -> Color.argb(80, 0, 0, 255) // Синий
            "west", "w", "запад" -> Color.argb(80, 255, 255, 0) // Желтый
            "northeast", "ne", "северо-восток" -> Color.argb(80, 0, 255, 255) // Голубой
            "northwest", "nw", "северо-запад" -> Color.argb(80, 255, 0, 255) // Пурпурный
            "southeast", "se", "юго-восток" -> Color.argb(80, 255, 165, 0) // Оранжевый
            "southwest", "sw", "юго-запад" -> Color.argb(80, 128, 0, 128) // Фиолетовый
            else -> Color.argb(80, 255, 255, 0) // Желтый по умолчанию
        }
    }
    
    // Получаем цвет границы зоны
    fun getZoneStrokeColor(direction: String?): Int {
        return when (direction?.lowercase()) {
            "north", "n", "север" -> Color.argb(200, 0, 200, 0) // Темно-зеленый
            "south", "s", "юг" -> Color.argb(200, 200, 0, 0) // Темно-красный
            "east", "e", "восток" -> Color.argb(200, 0, 0, 200) // Темно-синий
            "west", "w", "запад" -> Color.argb(200, 200, 200, 0) // Темно-желтый
            "northeast", "ne", "северо-восток" -> Color.argb(200, 0, 200, 200) // Темно-голубой
            "northwest", "nw", "северо-запад" -> Color.argb(200, 200, 0, 200) // Темно-пурпурный
            "southeast", "se", "юго-восток" -> Color.argb(200, 200, 100, 0) // Темно-оранжевый
            "southwest", "sw", "юго-запад" -> Color.argb(200, 100, 0, 100) // Темно-фиолетовый
            else -> Color.argb(200, 200, 200, 0) // Темно-желтый по умолчанию
        }
    }
    
    // Создаем круговую зону (для камер без направления)
    private fun createCircularZone(
        cameraLat: Double, 
        cameraLon: Double, 
        radiusMeters: Double
    ): List<LatLng> {
        val points = mutableListOf<LatLng>()
        val radiusDegrees = radiusMeters / 111000.0
        
        for (i in 0..360 step 10) {
            val radians = Math.toRadians(i.toDouble())
            val lat = cameraLat + radiusDegrees * cos(radians)
            val lon = cameraLon + radiusDegrees * sin(radians) / cos(Math.toRadians(cameraLat))
            points.add(LatLng(lat, lon))
        }
        
        return points
    }
}
