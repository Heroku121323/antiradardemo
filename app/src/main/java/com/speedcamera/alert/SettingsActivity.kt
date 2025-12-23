package com.speedcamera.alert

import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.preference.PreferenceFragmentCompat
import com.speedcamera.alert.databinding.ActivitySettingsBinding
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class SettingsActivity : AppCompatActivity() {
    
    @Inject
    lateinit var sharedPreferences: SharedPreferences
    
    private lateinit var binding: ActivitySettingsBinding
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings)
        
        if (savedInstanceState == null) {
            supportFragmentManager
                .beginTransaction()
                .replace(R.id.settings, SettingsFragment())
                .commit()
        }
    }
    
    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
    
    class SettingsFragment : PreferenceFragmentCompat() {
        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            setPreferencesFromResource(R.xml.preferences, rootKey)
            
            // Обработчик переключения темы
            findPreference<androidx.preference.SwitchPreferenceCompat>("dark_theme_enabled")?.setOnPreferenceChangeListener { preference, newValue ->
                val isDarkTheme = newValue as Boolean
                Log.d("SettingsActivity", "🎨 Theme switch changed: isDarkTheme = $isDarkTheme")
                
                // Принудительно сохраняем настройку
                preference.sharedPreferences?.edit()?.putBoolean("dark_theme_enabled", isDarkTheme)?.apply()
                Log.d("SettingsActivity", "💾 Theme preference saved: $isDarkTheme")
                
                val mode = if (isDarkTheme) {
                    Log.d("SettingsActivity", "🌙 Applying dark theme...")
                    AppCompatDelegate.MODE_NIGHT_YES
                } else {
                    Log.d("SettingsActivity", "☀️ Applying light theme...")
                    AppCompatDelegate.MODE_NIGHT_NO
                }
                
                AppCompatDelegate.setDefaultNightMode(mode)
                Log.d("SettingsActivity", "✅ Theme mode set to: $mode")
                
                // Перезапускаем активность для применения темы
                activity?.recreate()
                
                true
            }
        }
    }
}
