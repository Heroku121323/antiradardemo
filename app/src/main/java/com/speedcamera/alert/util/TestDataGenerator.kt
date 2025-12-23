package com.speedcamera.alert.util

import com.speedcamera.alert.model.SpeedCamera

object TestDataGenerator {
    
    fun generateTestCameras(): List<SpeedCamera> {
        return listOf(
            // Камеры в Москве с детальными описаниями
            SpeedCamera(
                id = 1,
                latitude = 55.7558,
                longitude = 37.6176,
                description = "Тверская улица • Тип: speed • Ограничение: 60 км/ч",
                speedLimit = 60
            ),
            SpeedCamera(
                id = 2,
                latitude = 55.7522,
                longitude = 37.6156,
                description = "Красная площадь • Тип: traffic • Ограничение: 40 км/ч",
                speedLimit = 40
            ),
            SpeedCamera(
                id = 3,
                latitude = 55.7580,
                longitude = 37.6200,
                description = "Арбат • Тип: speed • Ограничение: 50 км/ч",
                speedLimit = 50
            ),
            SpeedCamera(
                id = 4,
                latitude = 55.7500,
                longitude = 37.6100,
                description = "Садовое кольцо • Тип: speed • Ограничение: 60 км/ч",
                speedLimit = 60
            ),
            SpeedCamera(
                id = 5,
                latitude = 55.7600,
                longitude = 37.6300,
                description = "Ленинский проспект • Тип: speed • Ограничение: 80 км/ч",
                speedLimit = 80
            ),
            // Камеры в Санкт-Петербурге
            SpeedCamera(
                id = 6,
                latitude = 59.9311,
                longitude = 30.3609,
                description = "Невский проспект • Тип: speed • Ограничение: 60 км/ч",
                speedLimit = 60
            ),
            SpeedCamera(
                id = 7,
                latitude = 59.9343,
                longitude = 30.3351,
                description = "Дворцовая площадь • Тип: traffic • Ограничение: 40 км/ч",
                speedLimit = 40
            ),
            // Камеры в Казани
            SpeedCamera(
                id = 8,
                latitude = 55.8304,
                longitude = 49.0661,
                description = "Улица Баумана • Тип: speed • Ограничение: 50 км/ч",
                speedLimit = 50
            ),
            SpeedCamera(
                id = 9,
                latitude = 55.7961,
                longitude = 49.1064,
                description = "Проспект Победы • Тип: speed • Ограничение: 60 км/ч",
                speedLimit = 60
            ),
            // Камеры в Екатеринбурге
            SpeedCamera(
                id = 10,
                latitude = 56.8431,
                longitude = 60.6454,
                description = "Проспект Ленина • Тип: speed • Ограничение: 60 км/ч",
                speedLimit = 60
            ),
            // Камеры без ограничений скорости для тестирования
            SpeedCamera(
                id = 11,
                latitude = 55.7500,
                longitude = 37.6200,
                description = "Камера контроля скорости",
                speedLimit = null
            ),
            SpeedCamera(
                id = 12,
                latitude = 55.7600,
                longitude = 37.6300,
                description = "Камера контроля скорости",
                speedLimit = null
            )
        )
    }
}
