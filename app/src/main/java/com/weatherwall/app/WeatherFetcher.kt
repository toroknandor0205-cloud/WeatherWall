package com.weatherwall.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object WeatherFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun fetch(lat: Double, lon: Double): WeatherData = withContext(Dispatchers.IO) {
        val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code,is_day,wind_speed_10m,precipitation" +
                "&timezone=auto"

        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@withContext WeatherData()
            val body = response.body?.string() ?: return@withContext WeatherData()
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            WeatherData(
                weatherCode = current.optInt("weather_code", 0),
                temperature = current.optDouble("temperature_2m", 20.0),
                isDay = current.optInt("is_day", 1) == 1,
                windSpeed = current.optDouble("wind_speed_10m", 0.0),
                precipitation = current.optDouble("precipitation", 0.0)
            )
        }
    }

    // Simple city to lat/lon fallback (hardcoded common cities + default)
    fun cityToCoords(city: String): Pair<Double, Double> {
        val c = city.lowercase().trim()
        return when {
            c.contains("new york") || c == "nyc" -> 40.71 to -74.01
            c.contains("london") -> 51.51 to -0.13
            c.contains("tokyo") -> 35.68 to 139.69
            c.contains("paris") -> 48.86 to 2.35
            c.contains("berlin") -> 52.52 to 13.40
            c.contains("washington") || c.contains("dc") -> 38.91 to -77.04
            c.contains("los angeles") || c == "la" -> 34.05 to -118.24
            c.contains("chicago") -> 41.88 to -87.63
            c.contains("sydney") -> -33.87 to 151.21
            c.contains("toronto") -> 43.65 to -79.38
            else -> 40.71 to -74.01 // default NYC
        }
    }
}
