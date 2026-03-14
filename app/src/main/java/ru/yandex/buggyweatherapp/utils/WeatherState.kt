package ru.yandex.buggyweatherapp.utils

import ru.yandex.buggyweatherapp.model.Location
import ru.yandex.buggyweatherapp.model.WeatherData

data class WeatherState(
    val weatherData: WeatherData? = null,
    val currentLocation: Location? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val cityName: String? = null,
)

