package com.weatherwall.app

data class WeatherData(
    val weatherCode: Int = 0,
    val temperature: Double = 20.0,
    val isDay: Boolean = true,
    val windSpeed: Double = 0.0,
    val precipitation: Double = 0.0
) {
    val condition: Condition
        get() = when {
            weatherCode in 71..77 || weatherCode in 85..86 -> Condition.SNOW
            weatherCode in 51..67 || weatherCode in 80..82 || weatherCode in 95..99 -> Condition.RAIN
            weatherCode in 1..3 || weatherCode in 45..48 -> Condition.CLOUDY
            else -> Condition.CLEAR
        }

    enum class Condition { CLEAR, CLOUDY, RAIN, SNOW }
}
