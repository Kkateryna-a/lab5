package com.example.barometer

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import java.util.LinkedList

data class WeatherForecast(
    val label: String,
    val description: String,
    val trend: String,
    val iconRes: Int
)

data class PressurePoint(
    val pressure: Float,
    val timestamp: Long
)

class BarometerViewModel : ViewModel() {

    private val maxHistorySize = 60

    private val pressureBuffer = LinkedList<PressurePoint>()

    private val _currentPressure = MutableLiveData<Float>()
    val currentPressure: LiveData<Float> = _currentPressure

    private val _forecast = MutableLiveData<WeatherForecast>()
    val forecast: LiveData<WeatherForecast> = _forecast

    private val _pressureHistory = MutableLiveData<List<PressurePoint>>()
    val pressureHistory: LiveData<List<PressurePoint>> = _pressureHistory

    private var lastUpdateTime = 0L

    fun onNewPressureReading(pressure: Float) {
        val now = System.currentTimeMillis()

        _currentPressure.value = pressure

        pressureBuffer.addLast(
            PressurePoint(
                pressure = pressure,
                timestamp = now
            )
        )

        if (pressureBuffer.size > maxHistorySize) {
            pressureBuffer.removeFirst()
        }

        _pressureHistory.value = pressureBuffer.toList()

        updateForecast()
    }

    private fun updateForecast() {
        val history = pressureBuffer.toList()
        val current = _currentPressure.value ?: return

        val result = if (history.size < 3) {
            forecastByAbsolutePressure(current)
        } else {
            val trend = calculateTrend(history)
            forecastByTrend(current, trend)
        }

        _forecast.value = result
    }

    private fun forecastByAbsolutePressure(pressure: Float): WeatherForecast {
        return when {
            pressure >= 1020 -> WeatherForecast(
                label = "Ясно ☀️",
                description = "Антициклон. Очікується сонячна погода.",
                trend = "→ Стабільний",
                iconRes = R.drawable.ic_sunny
            )

            pressure in 1009f..1019f -> WeatherForecast(
                label = "Мінлива ⛅",
                description = "Тиск в нормі. Погода мінлива.",
                trend = "→ Стабільний",
                iconRes = R.drawable.ic_cloudy
            )

            pressure in 995f..1008f -> WeatherForecast(
                label = "Хмарно 🌧️",
                description = "Знижений тиск. Можливі опади.",
                trend = "→ Стабільний",
                iconRes = R.drawable.ic_rainy
            )

            else -> WeatherForecast(
                label = "Шторм ⛈️",
                description = "Дуже низький тиск. Імовірний шторм.",
                trend = "→ Стабільний",
                iconRes = R.drawable.ic_storm
            )
        }
    }

    private fun calculateTrend(history: List<PressurePoint>): Float {
        if (history.size < 2) return 0f

        val oldest = history.first()
        val newest = history.last()

        val pressureDiff = newest.pressure - oldest.pressure
        val timeDiffHours =
            (newest.timestamp - oldest.timestamp) / 3_600_000f

        return if (timeDiffHours > 0) pressureDiff / timeDiffHours else 0f
    }

    private fun forecastByTrend(current: Float, trend: Float): WeatherForecast {

        val trendText = when {
            trend > 1.5f -> "↑ Зростає швидко (+${"%.1f".format(trend)} гПа/год)"
            trend > 0.5f -> "↗ Зростає повільно (+${"%.1f".format(trend)} гПа/год)"
            trend < -1.5f -> "↓ Падає швидко (${ "%.1f".format(trend) } гПа/год)"
            trend < -0.5f -> "↘ Падає повільно (${ "%.1f".format(trend) } гПа/год)"
            else -> "→ Стабільний (${ "%.1f".format(trend) } гПа/год)"
        }

        return when {
            trend > 1.5f -> WeatherForecast(
                label = "Прояснення ☀️",
                description = "Тиск швидко зростає — покращення погоди.",
                trend = trendText,
                iconRes = R.drawable.ic_sunny
            )

            trend > 0.5f -> WeatherForecast(
                label = "Покращення ⛅",
                description = "Тиск зростає — погода стабілізується.",
                trend = trendText,
                iconRes = R.drawable.ic_cloudy
            )

            trend < -1.5f -> WeatherForecast(
                label = "Погіршення ⛈️",
                description = "Тиск різко падає — можливий шторм.",
                trend = trendText,
                iconRes = R.drawable.ic_storm
            )

            trend < -0.5f -> WeatherForecast(
                label = "Дощ 🌧️",
                description = "Тиск падає — можливі опади.",
                trend = trendText,
                iconRes = R.drawable.ic_rainy
            )

            else -> forecastByAbsolutePressure(current).copy(trend = trendText)
        }
    }
}