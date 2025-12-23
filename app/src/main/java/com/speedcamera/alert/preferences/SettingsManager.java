package com.speedcamera.alert.preferences;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Manager class for application settings
 * Written in Java as per project requirements
 */
public class SettingsManager {
    
    private static final String PREFS_NAME = "speed_camera_settings";
    private static final String KEY_ALERT_DISTANCE = "alert_distance";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    private static final String KEY_SOUND_ENABLED = "sound_enabled";
    private static final String KEY_VIBRATION_ENABLED = "vibration_enabled";
    private static final String KEY_LAST_CAMERA_UPDATE = "last_camera_update";
    private static final String KEY_CAMERA_COUNT = "camera_count";
    
    // Default values
    private static final int DEFAULT_ALERT_DISTANCE = 500;
    private static final boolean DEFAULT_NOTIFICATIONS_ENABLED = true;
    private static final boolean DEFAULT_SOUND_ENABLED = true;
    private static final boolean DEFAULT_VIBRATION_ENABLED = true;
    private static final long DEFAULT_LAST_UPDATE = 0;
    private static final int DEFAULT_CAMERA_COUNT = 0;
    
    private final SharedPreferences preferences;
    
    public SettingsManager(Context context) {
        this.preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }
    
    // Alert Distance
    public int getAlertDistance() {
        return preferences.getInt(KEY_ALERT_DISTANCE, DEFAULT_ALERT_DISTANCE);
    }
    
    public void setAlertDistance(int distance) {
        preferences.edit().putInt(KEY_ALERT_DISTANCE, distance).apply();
    }
    
    // Notifications
    public boolean areNotificationsEnabled() {
        return preferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, DEFAULT_NOTIFICATIONS_ENABLED);
    }
    
    public void setNotificationsEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }
    
    // Sound
    public boolean isSoundEnabled() {
        return preferences.getBoolean(KEY_SOUND_ENABLED, DEFAULT_SOUND_ENABLED);
    }
    
    public void setSoundEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply();
    }
    
    // Vibration
    public boolean isVibrationEnabled() {
        return preferences.getBoolean(KEY_VIBRATION_ENABLED, DEFAULT_VIBRATION_ENABLED);
    }
    
    public void setVibrationEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply();
    }
    
    // Camera Data
    public long getLastCameraUpdate() {
        return preferences.getLong(KEY_LAST_CAMERA_UPDATE, DEFAULT_LAST_UPDATE);
    }
    
    public void setLastCameraUpdate(long timestamp) {
        preferences.edit().putLong(KEY_LAST_CAMERA_UPDATE, timestamp).apply();
    }
    
    public int getCameraCount() {
        return preferences.getInt(KEY_CAMERA_COUNT, DEFAULT_CAMERA_COUNT);
    }
    
    public void setCameraCount(int count) {
        preferences.edit().putInt(KEY_CAMERA_COUNT, count).apply();
    }
    
    // Utility methods
    public boolean isFirstRun() {
        return getLastCameraUpdate() == DEFAULT_LAST_UPDATE;
    }
    
    public boolean shouldUpdateCameras(long updateIntervalMs) {
        long lastUpdate = getLastCameraUpdate();
        return lastUpdate == 0 || (System.currentTimeMillis() - lastUpdate) > updateIntervalMs;
    }
    
    public void resetToDefaults() {
        preferences.edit()
                .putInt(KEY_ALERT_DISTANCE, DEFAULT_ALERT_DISTANCE)
                .putBoolean(KEY_NOTIFICATIONS_ENABLED, DEFAULT_NOTIFICATIONS_ENABLED)
                .putBoolean(KEY_SOUND_ENABLED, DEFAULT_SOUND_ENABLED)
                .putBoolean(KEY_VIBRATION_ENABLED, DEFAULT_VIBRATION_ENABLED)
                .putLong(KEY_LAST_CAMERA_UPDATE, DEFAULT_LAST_UPDATE)
                .putInt(KEY_CAMERA_COUNT, DEFAULT_CAMERA_COUNT)
                .apply();
    }
    
    public String getFormattedLastUpdate() {
        long lastUpdate = getLastCameraUpdate();
        if (lastUpdate == 0) {
            return "Никогда";
        }
        
        long diff = System.currentTimeMillis() - lastUpdate;
        long minutes = diff / (1000 * 60);
        long hours = minutes / 60;
        long days = hours / 24;
        
        if (days > 0) {
            return days + " дн. назад";
        } else if (hours > 0) {
            return hours + " ч. назад";
        } else if (minutes > 0) {
            return minutes + " мин. назад";
        } else {
            return "Только что";
        }
    }
}
