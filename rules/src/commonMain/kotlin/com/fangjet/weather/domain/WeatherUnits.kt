package com.fangjet.weather.domain

/**
 * The units a reading or forecast is in. OpenWeather's query value and the locale fallback are
 * JVM extensions in the Android app's weather-api module.
 */
enum class WeatherUnits {
    METRIC,
    IMPERIAL,
    ;

    /** Converts a temperature in these units to Celsius. */
    fun toCelsius(value: Double): Double =
        when (this) {
            METRIC -> value
            IMPERIAL -> (value - 32.0) * 5.0 / 9.0
        }

    /** Converts a Celsius temperature to these units. */
    fun fromCelsius(celsius: Double): Double =
        when (this) {
            METRIC -> celsius
            IMPERIAL -> celsius * 9.0 / 5.0 + 32.0
        }
}
