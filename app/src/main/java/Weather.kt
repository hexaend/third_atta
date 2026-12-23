package ru.hexaend

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import io.appmetrica.analytics.AppMetrica
import io.appmetrica.analytics.AppMetricaConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

class WeatherApp : Application() {
    var auth: FirebaseAuth? = null
    val analytics = BuildConfig.APP_METRICA_KEY.isNotBlank()
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.FIREBASE_APP_ID.isNotBlank() && BuildConfig.FIREBASE_API_KEY.isNotBlank()
            && BuildConfig.FIREBASE_PROJECT_ID.isNotBlank()) {
            val options = FirebaseOptions.Builder()
                .setApplicationId(BuildConfig.FIREBASE_APP_ID)
                .setApiKey(BuildConfig.FIREBASE_API_KEY)
                .setProjectId(BuildConfig.FIREBASE_PROJECT_ID).build()
            auth = FirebaseAuth.getInstance(FirebaseApp.initializeApp(this, options))
        }
        if (analytics) {
            AppMetrica.activate(this, AppMetricaConfig.newConfigBuilder(BuildConfig.APP_METRICA_KEY).build())
            AppMetrica.enableActivityAutoTracking(this)
        }
    }
}

data class Cities(val results: List<City>?)
data class City(val name: String, val country: String?, val latitude: Double, val longitude: Double)
data class Forecast(val current: Reading)
data class Reading(val temperature_2m: Double, val apparent_temperature: Double,
                   val relative_humidity_2m: Int, val wind_speed_10m: Double)

interface WeatherApi {
    @GET("https://geocoding-api.open-meteo.com/v1/search?language=ru&count=1")
    suspend fun search(@Query("name") name: String): Cities

    @GET("v1/forecast?current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m&wind_speed_unit=ms")
    suspend fun forecast(@Query("latitude") lat: Double, @Query("longitude") lon: Double): Forecast
}

val weatherApi: WeatherApi = Retrofit.Builder()
    .baseUrl("https://api.open-meteo.com/")
    .addConverterFactory(GsonConverterFactory.create()).build().create(WeatherApi::class.java)
