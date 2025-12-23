package com.speedcamera.alert.service

import com.speedcamera.alert.model.UserLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationService @Inject constructor() {
    
    private val _currentLocation = MutableStateFlow<UserLocation?>(null)
    val currentLocation: StateFlow<UserLocation?> = _currentLocation.asStateFlow()
    
    fun updateUserLocation(location: UserLocation) {
        _currentLocation.value = location
    }
    
    fun getCurrentLocation(): UserLocation? = _currentLocation.value
}
