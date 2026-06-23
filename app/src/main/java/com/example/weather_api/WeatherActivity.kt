package com.example.weather_api

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// 1. Weather Data Interface with Dynamic Queries
interface WeatherApiService {
    @GET("v1/forecast?current_weather=true")
    fun getWeatherData(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double
    ): Call<WeatherResponse>
}

// 2. Geocoding Data Interface to look up city names
interface GeocodingApiService {
    @GET("v1/search?count=1&language=en&format=json")
    fun getLocationCoordinates(
        @Query("name") cityName: String
    ): Call<GeocodingResponse>
}

// Geocoding Response mapping models
data class GeocodingResponse(
    @SerializedName("results") val results: List<GeoLocation>?
)
data class GeoLocation(
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double
)

class WeatherActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_weather)

        val etCity = findViewById<TextInputEditText>(R.id.etCity)
        val btnFetchWeather = findViewById<Button>(R.id.btnFetchWeather)
        val tvTemperature = findViewById<TextView>(R.id.tvTemperature)
        val tvWindSpeed = findViewById<TextView>(R.id.tvWindSpeed)

        // Initialize Clients
        val weatherRetrofit = Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val weatherApi = weatherRetrofit.create(WeatherApiService::class.java)

        val geoRetrofit = Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
        val geoApi = geoRetrofit.create(GeocodingApiService::class.java)

        btnFetchWeather.setOnClickListener {
            val city = etCity.text.toString().trim()

            if (city.isEmpty()) {
                Toast.makeText(this, "Please enter a location name", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Searching for $city...", Toast.LENGTH_SHORT).show()

                // Step A: Find the Latitude and Longitude of the City
                geoApi.getLocationCoordinates(city).enqueue(object : Callback<GeocodingResponse> {
                    override fun onResponse(call: Call<GeocodingResponse>, response: Response<GeocodingResponse>) {
                        val locationList = response.body()?.results
                        if (response.isSuccessful && !locationList.isNullOfEmpty()) {
                            val matchedLocation = locationList!![0]
                            val lat = matchedLocation.latitude
                            val lon = matchedLocation.longitude

                            // Step B: Use those dynamic coordinates to get real weather metrics
                            fetchLiveWeather(weatherApi, lat, lon, tvTemperature, tvWindSpeed)
                        } else {
                            Toast.makeText(this@WeatherActivity, "City not found!", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: Call<GeocodingResponse>, t: Throwable) {
                        Toast.makeText(this@WeatherActivity, "Lookup Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
            }
        }
    }

    private fun fetchLiveWeather(
        api: WeatherApiService,
        lat: Double,
        lon: Double,
        tvTemp: TextView,
        tvWind: TextView
    ) {
        api.getWeatherData(lat, lon).enqueue(object : Callback<WeatherResponse> {
            override fun onResponse(call: Call<WeatherResponse>, response: Response<WeatherResponse>) {
                if (response.isSuccessful && response.body() != null) {
                    val weatherData = response.body()?.currentWeather
                    if (weatherData != null) {
                        tvTemp.text = "${weatherData.temperature}°C"
                        tvWind.text = "Wind Speed: ${weatherData.windspeed} km/h"
                    }
                }
            }

            override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {
                Toast.makeText(this@WeatherActivity, "Weather Request Failed", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // Helper extension function
    private fun <T> List<T>?.isNullOfEmpty(): Boolean {
        return this == null || this.isEmpty()
    }
}