package com.example.weather_api

import com.google.gson.annotations.SerializedName

data class WeatherResponse(
    @SerializedName("current_weather")
    val currentWeather: CurrentWeather?
)

data class CurrentWeather(
    @SerializedName("temperature")
    val temperature: Double,

    @SerializedName("windspeed")
    val windspeed: Double
)