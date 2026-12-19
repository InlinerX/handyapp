package de.myhub.app.ui.weather

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private val Context.weatherStore: DataStore<Preferences> by preferencesDataStore(name = "myhub_weather")

data class City(val name: String, val region: String, val lat: Double, val lon: Double)
data class DayForecast(val date: String, val code: Int, val max: Double, val min: Double)
data class WeatherData(val temp: Double, val code: Int, val wind: Double, val humidity: Int, val days: List<DayForecast>)

sealed interface WeatherState {
    data object Idle : WeatherState
    data object Loading : WeatherState
    data class Ok(val city: City, val data: WeatherData) : WeatherState
    data class Error(val message: String) : WeatherState
}

private fun httpGet(url: String): String {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.connectTimeout = 10_000
    conn.readTimeout = 10_000
    try {
        return conn.inputStream.bufferedReader().use { it.readText() }
    } finally {
        conn.disconnect()
    }
}

class WeatherViewModel(app: Application) : AndroidViewModel(app) {
    private val store = app.weatherStore
    private val nameKey = stringPreferencesKey("city_name")
    private val regionKey = stringPreferencesKey("city_region")
    private val latKey = stringPreferencesKey("city_lat")
    private val lonKey = stringPreferencesKey("city_lon")

    val state = MutableStateFlow<WeatherState>(WeatherState.Idle)
    val results = MutableStateFlow<List<City>>(emptyList())

    init {
        viewModelScope.launch {
            val p = store.data.first()
            val name = p[nameKey]
            val lat = p[latKey]?.toDoubleOrNull()
            val lon = p[lonKey]?.toDoubleOrNull()
            if (name != null && lat != null && lon != null) load(City(name, p[regionKey].orEmpty(), lat, lon))
        }
    }

    fun search(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            try {
                results.value = withContext(Dispatchers.IO) {
                    val url = "https://geocoding-api.open-meteo.com/v1/search?name=" +
                        URLEncoder.encode(query.trim(), "UTF-8") + "&count=5&language=de&format=json"
                    val arr = JSONObject(httpGet(url)).optJSONArray("results")
                    buildList {
                        if (arr != null) for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            add(City(o.getString("name"), o.optString("admin1", o.optString("country", "")), o.getDouble("latitude"), o.getDouble("longitude")))
                        }
                    }
                }
                if (results.value.isEmpty()) state.value = WeatherState.Error("Keine Stadt gefunden.")
            } catch (e: Exception) {
                state.value = WeatherState.Error("Keine Internetverbindung oder Dienst nicht erreichbar.")
            }
        }
    }

    fun select(city: City) {
        results.value = emptyList()
        viewModelScope.launch {
            store.edit {
                it[nameKey] = city.name; it[regionKey] = city.region
                it[latKey] = city.lat.toString(); it[lonKey] = city.lon.toString()
            }
        }
        load(city)
    }

    fun refresh() {
        (state.value as? WeatherState.Ok)?.let { load(it.city) }
    }

    private fun load(city: City) {
        viewModelScope.launch {
            state.value = WeatherState.Loading
            try {
                val data = withContext(Dispatchers.IO) {
                    val url = "https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}" +
                        "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
                        "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=5"
                    val json = JSONObject(httpGet(url))
                    val cur = json.getJSONObject("current")
                    val daily = json.getJSONObject("daily")
                    val times = daily.getJSONArray("time")
                    val codes = daily.getJSONArray("weather_code")
                    val max = daily.getJSONArray("temperature_2m_max")
                    val min = daily.getJSONArray("temperature_2m_min")
                    WeatherData(
                        temp = cur.getDouble("temperature_2m"),
                        code = cur.getInt("weather_code"),
                        wind = cur.getDouble("wind_speed_10m"),
                        humidity = cur.getInt("relative_humidity_2m"),
                        days = (0 until times.length()).map {
                            DayForecast(times.getString(it), codes.getInt(it), max.getDouble(it), min.getDouble(it))
                        },
                    )
                }
                state.value = WeatherState.Ok(city, data)
            } catch (e: Exception) {
                state.value = WeatherState.Error("Wetterdaten konnten nicht geladen werden. Internet prüfen.")
            }
        }
    }
}

fun weatherText(code: Int): String = when (code) {
    0 -> "☀️ Klar"
    1, 2 -> "⛅ Heiter bis wolkig"
    3 -> "☁️ Bedeckt"
    45, 48 -> "🌫️ Nebel"
    in 51..57 -> "🌦️ Nieselregen"
    in 61..67 -> "🌧️ Regen"
    in 71..77 -> "❄️ Schnee"
    in 80..82 -> "🌦️ Schauer"
    85, 86 -> "🌨️ Schneeschauer"
    in 95..99 -> "⛈️ Gewitter"
    else -> "🌡️ Unbekannt"
}
