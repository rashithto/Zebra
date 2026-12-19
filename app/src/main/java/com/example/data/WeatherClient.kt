package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** Free Open-Meteo weather client with feels-like, humidity, wind, and 5-day forecast (no API key). */
class WeatherClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    suspend fun fetchWeather(city: String, lat: Double, lon: Double): WeatherState =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://api.open-meteo.com/v1/forecast" +
                    "?latitude=$lat&longitude=$lon" +
                    "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                    "&forecast_days=5&timezone=auto"
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body?.string() ?: error("Empty response")
                    val json = JSONObject(body)
                    val current = json.getJSONObject("current")
                    val temp = current.getDouble("temperature_2m").roundToInt()
                    val feelsLike = current.optDouble("apparent_temperature", temp.toDouble()).roundToInt()
                    val humidity = current.optInt("relative_humidity_2m", 0)
                    val wind = current.optDouble("wind_speed_10m", 0.0).roundToInt()
                    val code = current.getInt("weather_code")
                    val daily = json.getJSONObject("daily")
                    val times = daily.optJSONArray("time")
                    val codes = daily.optJSONArray("weather_code")
                    val highs = daily.getJSONArray("temperature_2m_max")
                    val lows = daily.getJSONArray("temperature_2m_min")
                    val high = highs.getDouble(0).roundToInt()
                    val low = lows.getDouble(0).roundToInt()

                    val inFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    val outFmt = SimpleDateFormat("EEE", Locale.getDefault())
                    val forecast = buildList {
                        val len = minOf(5, highs.length(), lows.length())
                        for (i in 0 until len) {
                            val rawDay = times?.optString(i).orEmpty()
                            val label = if (i == 0) "NOW" else runCatching {
                                inFmt.parse(rawDay)?.let { outFmt.format(it).uppercase() } ?: "D$i"
                            }.getOrDefault("D$i")
                            add(
                                ForecastDay(
                                    dayLabel = label,
                                    code = codes?.optInt(i, code) ?: code,
                                    highC = highs.getDouble(i).roundToInt(),
                                    lowC = lows.getDouble(i).roundToInt()
                                )
                            )
                        }
                    }

                    WeatherState(
                        city = city,
                        tempC = temp,
                        feelsLikeC = feelsLike,
                        humidityPct = humidity,
                        windKph = wind,
                        conditionCode = code,
                        conditionLabel = codeToLabel(code),
                        highC = high,
                        lowC = low,
                        forecast = forecast,
                        isLoading = false,
                        error = null
                    )
                }
            }.getOrElse { ex ->
                WeatherState(
                    city = city,
                    tempC = null,
                    conditionLabel = "Unavailable",
                    isLoading = false,
                    error = ex.message
                )
            }
        }

    suspend fun resolveCity(query: String): Triple<String, Double, Double>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = URLEncoder.encode(query.trim(), "UTF-8")
                val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1"
                val request = Request.Builder().url(url).build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string() ?: return@use null
                    val json = JSONObject(body)
                    val results = json.optJSONArray("results") ?: return@use null
                    if (results.length() == 0) return@use null
                    val first = results.getJSONObject(0)
                    Triple(
                        first.getString("name"),
                        first.getDouble("latitude"),
                        first.getDouble("longitude")
                    )
                }
            }.getOrNull()
        }

    private fun codeToLabel(code: Int): String = when (code) {
        0 -> "Clear"
        1, 2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        51, 53, 55, 56, 57 -> "Drizzle"
        61, 63, 65, 66, 67 -> "Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Showers"
        85, 86 -> "Snow showers"
        95, 96, 99 -> "Storm"
        else -> "Cloudy"
    }
}
