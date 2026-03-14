package ru.yandex.buggyweatherapp.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.yandex.buggyweatherapp.model.Location
import ru.yandex.buggyweatherapp.repository.LocationRepository
import ru.yandex.buggyweatherapp.repository.WeatherRepository
import ru.yandex.buggyweatherapp.utils.ImageLoader
import ru.yandex.buggyweatherapp.utils.WeatherState
import java.util.Timer
import java.util.TimerTask
import javax.inject.Inject

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository,
    private val locationRepository: LocationRepository,
    @ApplicationContext private val activityContext: Context
) : ViewModel() {

    private var _weatherState = MutableStateFlow(WeatherState())
    val weatherState = _weatherState.asStateFlow()

    private val coroutineScope = CoroutineScope(Dispatchers.Main + Job())


    private var refreshTimer: Timer? = null


    init {
        fetchCurrentLocationWeather()
        startAutoRefresh()
    }


    fun fetchCurrentLocationWeather() {
        _weatherState.update {
            it.copy(
                isLoading = true,
                error = null
            )
        }

        locationRepository.getCurrentLocation { location ->
            if (location != null) {
                _weatherState.update {
                    it.copy(
                        currentLocation = location
                    )
                }


                val cityNameFromLocation = locationRepository.getCityNameFromLocation(location)
                _weatherState.update {
                    it.copy(
                        cityName = cityNameFromLocation
                    )
                }
                getWeatherForLocation(location)
            } else {
                _weatherState.update {
                    it.copy(
                        isLoading = false,
                        error = "Unable to get current location"
                    )
                }
            }
        }
    }

    fun getWeatherForLocation(location: Location) {
        viewModelScope.launch {
            _weatherState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }
            try {
                weatherRepository.getWeatherData(location).fold(
                    onSuccess = { data ->
                        _weatherState.update {
                            it.copy(
                                isLoading = false,
                                weatherData = data

                            )
                        }
                    },
                    onFailure = { error ->
                        _weatherState.update {
                            it.copy(
                                error = error.message ?: "Unknown error"
                            )
                        }
                    }
                )
            } catch (e: Exception) {
                _weatherState.update {
                    it.copy(
                        error = e.message ?: "Unknown error"
                    )
                }
            }
        }
    }


    fun searchWeatherByCity(city: String) {
        if (city.isBlank()) {
            _weatherState.update {
                it.copy(
                    error = "City name cannot be empty"
                )
            }
            return
        }
        viewModelScope.launch {

            _weatherState.update {
                it.copy(
                    isLoading = true,
                    error = null
                )
            }
            try {
                weatherRepository.getWeatherByCity(city).fold(
                    onSuccess = { data ->
                        _weatherState.update {
                            it.copy(
                                isLoading = false,
                                weatherData = data,
                                cityName = data.cityName,
                                currentLocation = Location(0.0, 0.0, data.cityName)
                            )
                        }

                    }, onFailure = { error ->
                        _weatherState.update {
                            it.copy(
                                error = error.message ?: "Unknown error"
                            )
                        }
                    })
            } catch (e: Exception) {
                _weatherState.update {
                    it.copy(
                        error = e.message ?: "Unknown error"
                    )
                }
            }
        }


    }


    fun formatTemperature(temp: Double): String {
        return "${temp.toInt()}°C"
    }


    fun loadWeatherIcon(iconCode: String) {
        coroutineScope.launch {
            val iconUrl = "https://openweathermap.org/img/wn/$iconCode@2x.png"
            ImageLoader.loadImage(iconUrl)
        }
    }


    private fun startAutoRefresh() {
        refreshTimer = Timer()
        refreshTimer?.schedule(object : TimerTask() {
            override fun run() {

                _weatherState.value.currentLocation.let { location ->
                    if (location != null) {
                        getWeatherForLocation(location)
                    }
                }
            }
        }, 60000, 60000)
    }


    fun toggleFavorite() {
        _weatherState.value.weatherData.let { data ->
            data?.isFavorite = !data.isFavorite
            _weatherState.update {
                it.copy(
                    weatherData = data
                )
            }
        }
    }


    override fun onCleared() {
        super.onCleared()
        refreshTimer?.cancel()
        coroutineScope.cancel()
    }
}