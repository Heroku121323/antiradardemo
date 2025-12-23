package com.speedcamera.alert.model

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val speed: Float, // in m/s
    val bearing: Float, // in degrees
    val accuracy: Float,
    val timestamp: Long = System.currentTimeMillis()
) {
    fun getSpeedKmh(): Int = (speed * 3.6).toInt()
}
