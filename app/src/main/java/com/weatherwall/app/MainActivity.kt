package com.weatherwall.app

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val cityInput = findViewById<TextInputEditText>(R.id.cityInput)
        val applyButton = findViewById<Button>(R.id.applyButton)
        val setWallpaperButton = findViewById<Button>(R.id.setWallpaperButton)
        val statusText = findViewById<TextView>(R.id.statusText)

        val prefs = getSharedPreferences("weatherwall", MODE_PRIVATE)
        cityInput.setText(prefs.getString("city", ""))

        applyButton.setOnClickListener {
            val city = cityInput.text?.toString()?.trim() ?: ""
            prefs.edit().putString("city", city).apply()
            statusText.text = if (city.isEmpty()) "Using device location" else "City set to: $city"
        }

        setWallpaperButton.setOnClickListener {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            intent.putExtra(
                WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                ComponentName(this, WeatherWallpaperService::class.java)
            )
            startActivity(intent)
        }

        statusText.text = "Ready. Set the live wallpaper and it will update with real weather."
    }
}
