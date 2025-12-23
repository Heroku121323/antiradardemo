package com.speedcamera.alert.di

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.speedcamera.alert.api.OverpassApiService
import com.speedcamera.alert.database.AppDatabase
import com.speedcamera.alert.database.SpeedCameraDao
import com.speedcamera.alert.preferences.SettingsManager
import com.speedcamera.alert.repository.SpeedCameraRepository
import com.speedcamera.alert.service.LocalCameraDataService
import com.speedcamera.alert.service.LocationUpdateService
import com.speedcamera.alert.service.MoscowCameraDataService
import com.speedcamera.alert.service.RegionalCameraDataService
import com.speedcamera.alert.util.NotificationHelper
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    
    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return AppDatabase.getDatabase(context)
    }
    
    @Provides
    fun provideSpeedCameraDao(database: AppDatabase): SpeedCameraDao {
        return database.speedCameraDao()
    }
    
    @Provides
    @Singleton
    fun provideSpeedCameraRepository(speedCameraDao: SpeedCameraDao): SpeedCameraRepository {
        return SpeedCameraRepository(speedCameraDao)
    }
    
    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://overpass-api.de/api/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
    
    @Provides
    fun provideOverpassApiService(retrofit: Retrofit): OverpassApiService {
        return retrofit.create(OverpassApiService::class.java)
    }
    
    @Provides
    @Singleton
    fun provideSettingsManager(@ApplicationContext context: Context): SettingsManager {
        return SettingsManager(context)
    }
    
    @Provides
    @Singleton
    fun provideNotificationHelper(@ApplicationContext context: Context): NotificationHelper {
        return NotificationHelper(context)
    }
    
    @Provides
    @Singleton
    fun provideSharedPreferences(@ApplicationContext context: Context): SharedPreferences {
        // Используем стандартные SharedPreferences, совместимые с PreferenceFragmentCompat
        // Это позволяет настройкам из экрана настроек (в т.ч. dark_theme_enabled)
        // корректно читаться в других частях приложения через Hilt-инъекцию.
        return PreferenceManager.getDefaultSharedPreferences(context)
    }
    
    @Provides
    @Singleton
    fun provideRegionalCameraDataService(
        overpassApiService: OverpassApiService,
        speedCameraRepository: SpeedCameraRepository
    ): RegionalCameraDataService {
        return RegionalCameraDataService(overpassApiService, speedCameraRepository)
    }
    
    @Provides
    @Singleton
    fun provideMoscowCameraDataService(
        overpassApiService: OverpassApiService,
        speedCameraRepository: SpeedCameraRepository
    ): MoscowCameraDataService {
        return MoscowCameraDataService(overpassApiService, speedCameraRepository)
    }
    
    @Provides
    @Singleton
    fun provideLocalCameraDataService(
        overpassApiService: OverpassApiService,
        speedCameraRepository: SpeedCameraRepository
    ): LocalCameraDataService {
        return LocalCameraDataService(overpassApiService, speedCameraRepository)
    }
    
    @Provides
    @Singleton
    fun provideLocationUpdateService(): LocationUpdateService {
        return LocationUpdateService()
    }
}
