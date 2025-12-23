package com.speedcamera.alert.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.VibrationEffect;
import android.os.Vibrator;

/**
 * Helper class for managing notifications and alerts
 * Written in Java as per project requirements
 */
public class NotificationHelper {
    
    private static final String PREFS_NAME = "speed_camera_prefs";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    private static final String KEY_SOUND_ENABLED = "sound_enabled";
    private static final String KEY_VIBRATION_ENABLED = "vibration_enabled";
    private static final String KEY_ALERT_DISTANCE = "alert_distance";
    
    private final Context context;
    private final SharedPreferences preferences;
    private final ToneGenerator toneGenerator;
    private final Vibrator vibrator;
    
    public NotificationHelper(Context context) {
        this.context = context;
        this.preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
        this.vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }
    
    /**
     * Check if notifications are enabled
     * @return true if notifications are enabled
     */
    public boolean areNotificationsEnabled() {
        return preferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }
    
    /**
     * Check if sound alerts are enabled
     * @return true if sound is enabled
     */
    public boolean isSoundEnabled() {
        return preferences.getBoolean(KEY_SOUND_ENABLED, true);
    }
    
    /**
     * Check if vibration is enabled
     * @return true if vibration is enabled
     */
    public boolean isVibrationEnabled() {
        return preferences.getBoolean(KEY_VIBRATION_ENABLED, true);
    }
    
    /**
     * Get alert distance in meters
     * @return Alert distance in meters
     */
    public int getAlertDistance() {
        return preferences.getInt(KEY_ALERT_DISTANCE, 500);
    }
    
    /**
     * Set notifications enabled state
     * @param enabled true to enable notifications
     */
    public void setNotificationsEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }
    
    /**
     * Set sound enabled state
     * @param enabled true to enable sound
     */
    public void setSoundEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply();
    }
    
    /**
     * Set vibration enabled state
     * @param enabled true to enable vibration
     */
    public void setVibrationEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_VIBRATION_ENABLED, enabled).apply();
    }
    
    /**
     * Set alert distance
     * @param distanceMeters Distance in meters
     */
    public void setAlertDistance(int distanceMeters) {
        preferences.edit().putInt(KEY_ALERT_DISTANCE, distanceMeters).apply();
    }
    
    /**
     * Play alert sound if enabled
     */
    public void playAlertSound() {
        if (isSoundEnabled()) {
            try {
                toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 200);
            } catch (Exception e) {
                // Handle sound error silently
            }
        }
    }
    
    /**
     * Trigger vibration if enabled
     */
    public void triggerVibration() {
        if (isVibrationEnabled() && vibrator != null) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    VibrationEffect vibrationEffect = VibrationEffect.createOneShot(500, VibrationEffect.DEFAULT_AMPLITUDE);
                    vibrator.vibrate(vibrationEffect);
                } else {
                    vibrator.vibrate(500);
                }
            } catch (Exception e) {
                // Handle vibration error silently
            }
        }
    }
    
    /**
     * Check if all required permissions are granted
     * @return true if all permissions are granted
     */
    public boolean hasRequiredPermissions() {
        return android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.M ||
               (context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == 
                android.content.pm.PackageManager.PERMISSION_GRANTED);
    }
}
