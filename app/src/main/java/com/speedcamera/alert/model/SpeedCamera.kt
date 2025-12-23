package com.speedcamera.alert.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "speed_cameras")
data class SpeedCamera(
    @PrimaryKey
    val id: Long,
    val latitude: Double,
    val longitude: Double,
    val description: String? = null,
    val speedLimit: Int? = null,
    val direction: String? = null,
    val lastUpdated: Long = System.currentTimeMillis()
)
