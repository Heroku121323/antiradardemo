package com.speedcamera.alert

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.speedcamera.alert.databinding.ActivityMainBinding
import com.speedcamera.alert.model.SpeedCamera
import com.speedcamera.alert.model.UserLocation
import com.speedcamera.alert.repository.SpeedCameraRepository
import com.speedcamera.alert.service.AlertService
import com.speedcamera.alert.service.CameraDataService
import com.speedcamera.alert.service.LocationService
import com.speedcamera.alert.service.LocalCameraDataService
import com.speedcamera.alert.service.LocationUpdateService
import com.speedcamera.alert.service.MoscowCameraDataService
import com.speedcamera.alert.service.RegionalCameraDataService
import com.speedcamera.alert.util.DistanceCalculator
import com.speedcamera.alert.util.TestDataGenerator
import com.speedcamera.alert.util.CameraDirectionHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity(), OnMapReadyCallback {
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    @Inject
    lateinit var cameraDataService: CameraDataService
    
    @Inject
    lateinit var regionalCameraDataService: RegionalCameraDataService
    
    @Inject
    lateinit var moscowCameraDataService: MoscowCameraDataService
    
    @Inject
    lateinit var localCameraDataService: LocalCameraDataService
    
    @Inject
    lateinit var locationUpdateService: LocationUpdateService
    
    @Inject
    lateinit var sharedPreferences: SharedPreferences
    
    @Inject
    lateinit var locationService: LocationService
    
    @Inject
    lateinit var alertService: AlertService
    
    @Inject
    lateinit var speedCameraRepository: SpeedCameraRepository
    
    private lateinit var binding: ActivityMainBinding
    private lateinit var googleMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    
    private val cameraMarkers = mutableMapOf<Long, Marker>()
    private var userLocationMarker: Marker? = null
    private val directionPolylines = mutableMapOf<Long, Polyline>()
    private val detectionZones = mutableMapOf<Long, com.google.android.gms.maps.model.Polygon>()
    private var isLocationPermissionGranted = false
    private var lastCameraLoadTime = 0L
    private var currentSpeedLimit: Int? = null
    private var lastValidSpeed: Float = 0f
    private val minTimeBetweenLoads = 30000L // 30 секунд между загрузками
    
    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        isLocationPermissionGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (isLocationPermissionGranted) {
            setupMap()
            startLocationTracking()
        } else {
            Toast.makeText(this, getString(R.string.location_permission_required), Toast.LENGTH_LONG).show()
        }
    }
    
    private fun initializeAppTheme() {
        try {
            // Читаем настройку темы и применяем её
            val isDarkTheme = sharedPreferences.getBoolean("dark_theme_enabled", false)
            Log.d(TAG, "🎨 Initializing app theme: isDarkTheme = $isDarkTheme")
            
            val mode = if (isDarkTheme) {
                Log.d(TAG, "🌙 Setting dark theme mode...")
                AppCompatDelegate.MODE_NIGHT_YES
            } else {
                Log.d(TAG, "☀️ Setting light theme mode...")
                AppCompatDelegate.MODE_NIGHT_NO
            }
            
            AppCompatDelegate.setDefaultNightMode(mode)
            Log.d(TAG, "✅ App theme initialized successfully: mode = $mode")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error initializing app theme", e)
        }
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Инициализируем тему приложения после инжекции зависимостей
        initializeAppTheme()
        
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        
        checkLocationPermission()
        setupUI()
        
        // Принудительно применяем тему при запуске
        lifecycleScope.launch {
            kotlinx.coroutines.delay(2000) // Ждем 2 секунды для полной инициализации карты
            setupMapTheme()
        }
    }
    
    private fun checkLocationPermission() {
        when {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED -> {
                isLocationPermissionGranted = true
                setupMap()
                startLocationTracking()
            }
            else -> {
                locationPermissionRequest.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }
    
    private fun setupMap() {
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }
    
    private fun setupUI() {
        // Кнопка настроек
        binding.fabSettings.setOnClickListener {
            val intent = Intent(this, SettingsActivity::class.java)
            startActivity(intent)
        }
        
        // Слушаем изменения настроек темы
        sharedPreferences.registerOnSharedPreferenceChangeListener { _, key ->
            if (key == "dark_theme_enabled") {
                val isDarkTheme = sharedPreferences.getBoolean("dark_theme_enabled", false)
                Log.d(TAG, "🎨 Theme preference changed: isDarkTheme = $isDarkTheme")
                
                // Обновляем тему карты при изменении настройки
                setupMapTheme()
                
                // Показываем уведомление пользователю
                val message = if (isDarkTheme) "Темная тема применена" else "Светлая тема применена"
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                
                // Перезапускаем активность для полного применения темы
                recreate()
            }
        }
        
        // Observe location changes
        lifecycleScope.launch {
            locationService.currentLocation.collect { location ->
                location?.let { 
                    if (::googleMap.isInitialized) {
                        updateUserLocationOnMap(it)
                    }
                    // Проверяем, нужно ли обновить камеры при перемещении
                    locationUpdateService.updateLocation(it.latitude, it.longitude)
                }
            }
        }
        
                // Observe camera update requests
                lifecycleScope.launch {
                    locationUpdateService.shouldUpdateCameras.collect { shouldUpdate ->
                        if (shouldUpdate) {
                            val currentTime = System.currentTimeMillis()
                            if (currentTime - lastCameraLoadTime > minTimeBetweenLoads) {
                                val currentLocation = locationService.getCurrentLocation()
                                if (currentLocation != null) {
                                    Log.d(TAG, "Loading cameras due to location change")
                                    loadLocalCameras(currentLocation.latitude, currentLocation.longitude)
                                    lastCameraLoadTime = currentTime
                                    locationUpdateService.markCamerasUpdated()
                                }
                            } else {
                                Log.d(TAG, "Skipping camera load - too soon since last load")
                                locationUpdateService.markCamerasUpdated()
                            }
                        }
                    }
                }
        
        // При первом запуске загружаем локальные камеры только один раз
        var isFirstLoad = true
        lifecycleScope.launch {
            locationService.currentLocation.collect { location ->
                if (location != null && isFirstLoad) {
                    // Загружаем локальные камеры только если база данных пуста
                    val cameraCount = speedCameraRepository.getCameraCount()
                    if (cameraCount == 0) {
                        Log.d(TAG, "No cameras found, loading local cameras automatically")
                        loadLocalCameras(location.latitude, location.longitude)
                    } else {
                        Log.d(TAG, "Found $cameraCount cameras in database, loading them")
                        loadCameraData()
                    }
                    isFirstLoad = false // Помечаем, что первая загрузка выполнена
                }
            }
        }
    }
    
    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        
        // Enable location layer
        if (isLocationPermissionGranted) {
            googleMap.isMyLocationEnabled = true
            googleMap.uiSettings.isMyLocationButtonEnabled = true

            // При первом открытии приложения сразу приближаемся к последнему известному местоположению
            try {
                fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                    if (location != null) {
                        val latLng = LatLng(location.latitude, location.longitude)
                        googleMap.moveCamera(
                            CameraUpdateFactory.newLatLngZoom(latLng, 15f)
                        )
                    }
                }
            } catch (e: SecurityException) {
                Log.e(TAG, "Location permission missing when trying to move camera", e)
            } catch (e: Exception) {
                Log.e(TAG, "Error moving camera to last known location", e)
            }
        }
        
        // Настраиваем карту для лучшего отображения
        googleMap.uiSettings.isZoomControlsEnabled = true
        googleMap.uiSettings.isCompassEnabled = true
        googleMap.uiSettings.isMapToolbarEnabled = true
        
        // Добавляем обработчик изменения масштаба для фиксированных размеров иконок
        googleMap.setOnCameraMoveListener {
            updateMarkerSizes()
        }
        
        // Применяем тему карты после полной инициализации
        setupMapTheme()
        
        // Принудительно загружаем камеры при инициализации карты
        lifecycleScope.launch {
            kotlinx.coroutines.delay(1000) // Ждем 1 секунду
            loadCameraData()
        }
    }
    
    private fun loadCameraData() {
        lifecycleScope.launch {
            try {
                // Показываем прогресс
                withContext(Dispatchers.Main) {
                    binding.progressIndicator.visibility = View.VISIBLE
                }
                
                // Load cameras from database in background
                val cameraList = withContext(Dispatchers.IO) {
                    val flow = speedCameraRepository.getAllCameras()
                    flow.first()
                }
                
                // Обновляем UI в главном потоке
                withContext(Dispatchers.Main) {
                    // Clear existing markers and polylines
                    clearAllMapElements()
                    
                    // Add new markers in batches to avoid blocking UI
                    addCamerasInBatches(cameraList)
                    
                    if (cameraList.isNotEmpty()) {
                        // Анализируем статистику по ограничениям скорости
                        val camerasWithSpeedLimit = cameraList.count { it.speedLimit != null && it.speedLimit!! > 0 }
                        val camerasWithoutSpeedLimit = cameraList.size - camerasWithSpeedLimit
                        
                        Log.d(TAG, "📊 Camera statistics:")
                        Log.d(TAG, "   Total cameras: ${cameraList.size}")
                        Log.d(TAG, "   With speed limit: $camerasWithSpeedLimit")
                        Log.d(TAG, "   Without speed limit: $camerasWithoutSpeedLimit")
                        Log.d(TAG, "   Percentage with speed limit: ${(camerasWithSpeedLimit * 100.0 / cameraList.size).toInt()}%")
                        
                        Toast.makeText(this@MainActivity, "Отображено ${cameraList.size} камер ($camerasWithSpeedLimit с ограничениями)", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading camera data", e)
                // Обновляем UI в главном потоке
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Ошибка загрузки камер: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                // Скрываем прогресс
                withContext(Dispatchers.Main) {
                    binding.progressIndicator.visibility = View.GONE
                }
            }
        }
    }
    
    
    private fun loadLocalCameras(latitude: Double, longitude: Double) {
        Log.d(TAG, "Starting local camera load for lat: $latitude, lon: $longitude")
        
        lifecycleScope.launch {
            try {
                // Показываем прогресс
                withContext(Dispatchers.Main) {
                    binding.progressIndicator.visibility = View.VISIBLE
                    Toast.makeText(this@MainActivity, "Загрузка камер в радиусе 15 км...", Toast.LENGTH_SHORT).show()
                }
                
                // Загружаем камеры в фоновом потоке
                val result = withContext(Dispatchers.IO) {
                    localCameraDataService.downloadCamerasNearUser(latitude, longitude)
                }
                
                Log.d(TAG, "Download result: ${result.isSuccess}")
                
                // Обновляем UI в главном потоке
                withContext(Dispatchers.Main) {
                    if (result.isSuccess) {
                        val count = result.getOrNull() ?: 0
                        Log.d(TAG, "Successfully loaded $count cameras")
                        Toast.makeText(this@MainActivity, "Загружено $count камер в радиусе 15 км!", Toast.LENGTH_SHORT).show()
                        loadCameraData()
                    } else {
                        val error = result.exceptionOrNull()?.message ?: "Неизвестная ошибка"
                        Log.e(TAG, "Error loading cameras: $error", result.exceptionOrNull())
                        Toast.makeText(this@MainActivity, "Ошибка загрузки: $error", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Exception in loadLocalCameras", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@MainActivity, "Ошибка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            } finally {
                // Скрываем прогресс
                withContext(Dispatchers.Main) {
                    binding.progressIndicator.visibility = View.GONE
                }
            }
        }
    }
    
    private fun startLocationTracking() {
        val intent = Intent(this, com.speedcamera.alert.service.LocationTrackingService::class.java)
        startForegroundService(intent)
    }
    
    private fun updateUserLocationOnMap(location: UserLocation) {
        try {
            if (googleMap == null) {
                Log.w(TAG, "GoogleMap is null, cannot update user location")
                return
            }
            
            val latLng = LatLng(location.latitude, location.longitude)
            
            if (userLocationMarker == null) {
                userLocationMarker = googleMap.addMarker(
                    MarkerOptions()
                        .position(latLng)
                        .title("Ваше местоположение")
                        .icon(createUserIcon())
                )
                
                // При первом определении местоположения приближаемся к пользователю
                googleMap.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(latLng, 15f)
                )
            } else {
                userLocationMarker?.position = latLng
            }
            
            // Всегда двигаем камеру за машиной, чтобы она оставалась в центре экрана
            // (если нужно будет, можно повесить это на настройку)
            googleMap.animateCamera(
                CameraUpdateFactory.newLatLng(latLng)
            )
            
            // Update speed display with smoothing
            updateSpeedDisplay(location)
            
            // Update speed limit display based on nearby cameras
            updateSpeedLimitDisplay(location)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating user location on map", e)
        }
    }
    
    private fun updateSpeedDisplay(location: UserLocation) {
        try {
            // Фильтрация скорости для стабильного отображения
            val currentSpeed = location.speed
            
            // Если скорость меньше 1 м/с (3.6 км/ч), считаем что стоим
            val filteredSpeed = if (currentSpeed < 1.0f) {
                0f
            } else {
                // Сглаживание: берем среднее между текущей и предыдущей скоростью
                if (lastValidSpeed > 0) {
                    (currentSpeed + lastValidSpeed) / 2f
                } else {
                    currentSpeed
                }
            }
            
            lastValidSpeed = filteredSpeed
            
            // Конвертируем в км/ч и обновляем UI
            val speedKmh = DistanceCalculator.convertToKmh(filteredSpeed.toDouble())
            binding.textSpeed.text = getString(R.string.current_speed, speedKmh)
            
        } catch (e: Exception) {
            Log.e(TAG, "Error updating speed display", e)
        }
    }
    
    private fun updateSpeedLimitDisplay(location: UserLocation) {
        try {
            lifecycleScope.launch(Dispatchers.IO) {
                // Ищем ближайшую камеру в радиусе 500 метров
                val nearbyCameras = speedCameraRepository.getCamerasWithinDistance(
                    location.latitude,
                    location.longitude,
                    500.0 // 500 метров
                )
                
                var nearestCamera: SpeedCamera? = null
                var minDistance = Double.MAX_VALUE
                
                // Находим самую близкую камеру
                for (camera in nearbyCameras) {
                    val distance = DistanceCalculator.calculateDistance(
                        location.latitude,
                        location.longitude,
                        camera.latitude,
                        camera.longitude
                    )
                    
                    if (distance < minDistance) {
                        minDistance = distance
                        nearestCamera = camera
                    }
                }
                
                // Обновляем UI в главном потоке
                withContext(Dispatchers.Main) {
                    if (nearestCamera != null && nearestCamera.speedLimit != null && nearestCamera.speedLimit!! > 0) {
                        // Если у ближайшей камеры есть ограничение — обновляем его
                        currentSpeedLimit = nearestCamera.speedLimit
                        binding.textSpeedLimit.text =
                            getString(R.string.speed_limit, currentSpeedLimit)
                    } else {
                        // Если поблизости нет камер с указанным ограничением,
                        // то оставляем последнее известное значение, чтобы
                        // надпись "не определено" не мигала постоянно.
                        if (currentSpeedLimit != null) {
                            binding.textSpeedLimit.text =
                                getString(R.string.speed_limit, currentSpeedLimit)
                        } else {
                            binding.textSpeedLimit.text = "Ограничение: не определено"
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error updating speed limit display", e)
        }
    }
    
    private fun createCameraIcon(speedLimit: Int? = null): BitmapDescriptor {
        return try {
            // Загружаем изображение камеры
            val cameraBitmap = BitmapFactory.decodeResource(resources, R.drawable.kamera)
            
            // Создаем новый bitmap с нужным размером
            val iconSize = 80
            val resizedBitmap = Bitmap.createScaledBitmap(cameraBitmap, iconSize, iconSize, true)
            
            // Если есть ограничение скорости, добавляем текст
            if (speedLimit != null) {
                val bitmapWithText = addSpeedLimitText(resizedBitmap, speedLimit)
                BitmapDescriptorFactory.fromBitmap(bitmapWithText)
            } else {
                BitmapDescriptorFactory.fromBitmap(resizedBitmap)
            }
        } catch (e: Exception) {
            // Если не удалось загрузить кастомную иконку, используем стандартную
            BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
        }
    }
    
    private fun createUserIcon(): BitmapDescriptor {
        return try {
            // Загружаем изображение автомобиля пользователя
            val userBitmap = BitmapFactory.decodeResource(resources, R.drawable.usercar)
            
            // Создаем новый bitmap с фиксированным размером
            val iconSize = 50 // Фиксированный размер для пользователя
            val resizedBitmap = Bitmap.createScaledBitmap(userBitmap, iconSize, iconSize, true)
            
            BitmapDescriptorFactory.fromBitmap(resizedBitmap)
        } catch (e: Exception) {
            // Если не удалось загрузить кастомную иконку, используем стандартную
            BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)
        }
    }
    
    private fun updateMarkerSizes() {
        // Эта функция вызывается при изменении масштаба карты
        // Маркеры уже имеют фиксированный размер благодаря BitmapDescriptorFactory.fromBitmap()
        // Дополнительная логика может быть добавлена здесь при необходимости
        
        // Можно добавить логику для скрытия/показа маркеров при сильном зуме
        val zoomLevel = googleMap.cameraPosition.zoom
        Log.d(TAG, "Map zoom level: $zoomLevel")
        
        // При сильном зуме можно скрыть некоторые элементы для лучшей производительности
        if (zoomLevel < 10) {
            // При малом зуме можно скрыть детали
            Log.d(TAG, "Low zoom level - showing simplified view")
        } else if (zoomLevel > 18) {
            // При большом зуме показываем все детали
            Log.d(TAG, "High zoom level - showing detailed view")
        }
    }
    
    private fun setupMapTheme() {
        try {
            if (!::googleMap.isInitialized) {
                Log.w(TAG, "GoogleMap is not initialized, cannot apply theme")
                return
            }
            
            // Проверяем настройки темы
            val isDarkTheme = sharedPreferences.getBoolean("dark_theme_enabled", false)
            Log.d(TAG, "Current theme setting: dark_theme_enabled = $isDarkTheme")
            
            if (isDarkTheme) {
                // Применяем темную тему карты (стиль как в Яндекс.Картах)
                Log.d(TAG, "Applying dark map theme...")
                val mapStyleOptions = com.google.android.gms.maps.model.MapStyleOptions.loadRawResourceStyle(
                    this,
                    R.raw.map_style_dark
                )
                
                val success = googleMap.setMapStyle(mapStyleOptions)
                if (success) {
                    Log.d(TAG, "✅ Dark map theme applied successfully!")
                    Toast.makeText(this, "Темная тема карты применена", Toast.LENGTH_SHORT).show()
                } else {
                    Log.w(TAG, "❌ Failed to apply dark map theme")
                    Toast.makeText(this, "Ошибка применения темной темы", Toast.LENGTH_SHORT).show()
                }
            } else {
                // Применяем светлую тему карты (стандартная Google Maps)
                Log.d(TAG, "Applying light map theme...")
                googleMap.setMapStyle(null)
                Log.d(TAG, "✅ Light map theme applied successfully!")
                Toast.makeText(this, "Светлая тема карты применена", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error setting map theme", e)
            Toast.makeText(this, "Ошибка настройки темы: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
    
    private fun addSpeedLimitText(bitmap: Bitmap, speedLimit: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        
        // Создаем новый bitmap с дополнительным местом для текста
        val newBitmap = Bitmap.createBitmap(width, height + 30, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(newBitmap)
        
        // Рисуем исходное изображение
        canvas.drawBitmap(bitmap, 0f, 0f, null)
        
        // Настраиваем текст
        val paint = Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = 20f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            setShadowLayer(2f, 1f, 1f, android.graphics.Color.BLACK)
        }
        
        // Рисуем текст с ограничением скорости
        val text = "${speedLimit} км/ч"
        val x = width / 2f
        val y = height + 20f
        
        canvas.drawText(text, x, y, paint)
        
        return newBitmap
    }
    
    
    private fun clearAllMapElements() {
        try {
            // Clear existing markers, polylines and polygons
            cameraMarkers.values.forEach { it.remove() }
            cameraMarkers.clear()
            
            directionPolylines.values.forEach { it.remove() }
            directionPolylines.clear()
            
            detectionZones.values.forEach { it.remove() }
            detectionZones.clear()
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing map elements", e)
        }
    }
    
    private fun addCamerasInBatches(cameraList: List<SpeedCamera>) {
        if (cameraList.isEmpty()) return
        
        val batchSize = 10 // Обрабатываем по 10 камер за раз
        val batches = cameraList.chunked(batchSize)
        
        lifecycleScope.launch {
            batches.forEachIndexed { index, batch ->
                // Добавляем камеры в фоновом потоке
                val processedCameras = withContext(Dispatchers.IO) {
                    batch.map { camera ->
                        try {
                            // Подготавливаем данные для камеры
                            CameraData(
                                camera = camera,
                                latLng = LatLng(camera.latitude, camera.longitude),
                                title = "Камера контроля скорости",
                                snippet = buildCameraSnippet(camera),
                                icon = CameraDirectionHelper.createDirectionalCameraIcon(
                                    this@MainActivity, 
                                    camera.speedLimit, 
                                    camera.direction
                                ),
                                arrowPoints = if (!camera.direction.isNullOrBlank()) {
                                    CameraDirectionHelper.createDirectionArrow(
                                        camera.latitude, 
                                        camera.longitude, 
                                        camera.direction
                                    )
                                } else emptyList(),
                                zonePoints = CameraDirectionHelper.createDetectionZone(
                                    camera.latitude, 
                                    camera.longitude, 
                                    camera.direction,
                                    200.0
                                )
                            )
                        } catch (e: Exception) {
                            Log.e(TAG, "Error preparing camera data for ${camera.id}", e)
                            null
                        }
                    }.filterNotNull()
                }
                
                // Добавляем на карту в главном потоке
                withContext(Dispatchers.Main) {
                    processedCameras.forEach { cameraData ->
                        addCameraToMap(cameraData)
                    }
                }
                
                // Небольшая пауза между батчами для отзывчивости UI
                if (index < batches.size - 1) {
                    delay(50) // 50ms пауза между батчами
                }
            }
        }
    }
    
    private fun buildCameraSnippet(camera: SpeedCamera): String {
        return buildString {
            if (!camera.description.isNullOrBlank()) {
                append(camera.description)
            }
            if (camera.speedLimit != null) {
                if (isNotEmpty()) append("\n")
                append("Ограничение: ${camera.speedLimit} км/ч")
            }
            if (!camera.direction.isNullOrBlank()) {
                if (isNotEmpty()) append("\n")
                append("Направление: ${camera.direction}")
            }
            if (isEmpty()) {
                append("Камера контроля скорости")
            }
        }
    }
    
    private fun addCameraToMap(cameraData: CameraData) {
        try {
            if (googleMap == null) return
            
            // Добавляем маркер
            val marker = googleMap.addMarker(
                MarkerOptions()
                    .position(cameraData.latLng)
                    .title(cameraData.title)
                    .snippet(cameraData.snippet)
                    .icon(cameraData.icon)
            )
            marker?.let { cameraMarkers[cameraData.camera.id] = it }
            
            // Добавляем стрелку направления
            if (cameraData.arrowPoints.size >= 2) {
                val polyline = googleMap.addPolyline(
                    CameraDirectionHelper.createDirectionPolylineOptions()
                        .addAll(cameraData.arrowPoints)
                )
                directionPolylines[cameraData.camera.id] = polyline
            }
            
            // Добавляем зону обнаружения как полигон
            if (cameraData.zonePoints.isNotEmpty()) {
                val polygon = googleMap.addPolygon(
                    com.google.android.gms.maps.model.PolygonOptions()
                        .addAll(cameraData.zonePoints)
                        .fillColor(CameraDirectionHelper.getZoneColor(cameraData.camera.direction))
                        .strokeColor(CameraDirectionHelper.getZoneStrokeColor(cameraData.camera.direction))
                        .strokeWidth(3f)
                )
                // Сохраняем как полигон, а не полилинию
                detectionZones[cameraData.camera.id] = polygon
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error adding camera to map", e)
        }
    }
    
    private fun removeCameraMarker(cameraId: Long) {
        cameraMarkers[cameraId]?.remove()
        cameraMarkers.remove(cameraId)
        
        directionPolylines[cameraId]?.remove()
        directionPolylines.remove(cameraId)
        
        detectionZones[cameraId]?.remove()
        detectionZones.remove(cameraId)
    }
    
    // Data class for prepared camera data
    private data class CameraData(
        val camera: SpeedCamera,
        val latLng: LatLng,
        val title: String,
        val snippet: String,
        val icon: BitmapDescriptor,
        val arrowPoints: List<LatLng>,
        val zonePoints: List<LatLng>
    )
}
