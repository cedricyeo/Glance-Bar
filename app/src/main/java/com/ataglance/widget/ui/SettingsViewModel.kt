package com.ataglance.widget.ui

import android.Manifest
import android.app.Application
import android.content.SharedPreferences
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ataglance.widget.data.AppSettings
import com.ataglance.widget.data.BackgroundPalette
import com.ataglance.widget.data.BackgroundStyle
import com.ataglance.widget.data.CachedWeather
import com.ataglance.widget.data.CommuteRepository
import com.ataglance.widget.data.ConnectedDevicesRepository
import com.ataglance.widget.data.EventLeadTime
import com.ataglance.widget.data.Feature
import com.ataglance.widget.data.FitnessRepository
import com.ataglance.widget.data.FitnessSource
import com.ataglance.widget.data.FlashlightRepository
import com.ataglance.widget.data.FontChoice
import com.ataglance.widget.data.LocationHelper
import com.ataglance.widget.data.MAX_FONT_SIZE_PERCENT
import com.ataglance.widget.data.MAX_WIDGET_PADDING_DP
import com.ataglance.widget.data.MIN_FONT_SIZE_PERCENT
import com.ataglance.widget.data.MIN_WIDGET_PADDING_DP
import com.ataglance.widget.data.SettingsStore
import com.ataglance.widget.data.TemperatureUnit
import com.ataglance.widget.data.WeatherApi
import com.ataglance.widget.data.WidgetMode
import com.ataglance.widget.widget.NotificationAccess
import com.ataglance.widget.widget.WidgetRenderer
import com.ataglance.widget.widget.WidgetUpdateScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.ZoneId

data class ConnectionsUiState(
    val healthConnectAvailable: Boolean = false,
    val fitnessPermission: Boolean = false,
    val stepsToday: Int? = null,
    val fitnessUpdatedAt: Long = 0L,
    val notificationAccess: Boolean = false,
    val timerText: String? = null,
    val bluetoothPermission: Boolean = false,
    val deviceText: String? = null,
    val flashlightConnected: Boolean = false,
    val torchOn: Boolean = false,
    val locationPermission: Boolean = false,
    val homeLabel: String = "",
    val workLabel: String = "",
    val commuteMinutes: Int? = null
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val store = SettingsStore(application)

    private val _settings = MutableStateFlow(store.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _weather = MutableStateFlow(store.loadWeather())
    val weather: StateFlow<CachedWeather> = _weather.asStateFlow()

    private val _permissionVersion = MutableStateFlow(0)
    val permissionVersion: StateFlow<Int> = _permissionVersion.asStateFlow()

    private val _connections = MutableStateFlow(ConnectionsUiState())
    val connections: StateFlow<ConnectionsUiState> = _connections.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = store.load()
        _weather.value = store.loadWeather()
        _connections.value = _connections.value.copy(
            timerText = store.loadTimerText(),
            deviceText = store.loadDeviceText()
        )
    }

    init {
        store.registerListener(listener)
        refreshConnections()
    }

    override fun onCleared() {
        store.unregisterListener(listener)
        super.onCleared()
    }

    private fun mutate(transform: (AppSettings) -> AppSettings, refreshWeather: Boolean = false) {
        val updated = transform(_settings.value)
        store.save(updated)
        _settings.value = store.load()
        WidgetRenderer.updateAllWidgets(getApplication())
        if (refreshWeather) {
            WidgetUpdateScheduler.refreshWeatherIfStale(getApplication(), force = true)
        }
    }

    /** Rechecks every supporting permission and refreshes live values. */
    fun refreshConnections(forceFitness: Boolean = false) {
        viewModelScope.launch {
            val app = getApplication<Application>()
            val now = System.currentTimeMillis()
            val settings = store.load()

            val hcAvailable = FitnessRepository.isHealthConnectAvailable(app)
            val fitnessGranted = hcAvailable && FitnessRepository.hasPermission(app)
            if (fitnessGranted) {
                val cached = store.loadSteps()
                val stale = cached.dayStart != FitnessRepository.startOfDay(now, ZoneId.systemDefault()) ||
                    now - maxOf(cached.updatedAt, cached.lastAttemptAt) > 60_000L
                if (forceFitness || stale) {
                    if (FitnessRepository.refresh(app, now)) WidgetRenderer.updateAllWidgets(app)
                }
            }

            val bluetoothGranted = ConnectedDevicesRepository.hasPermission(app)
            if (bluetoothGranted && settings.isOn(Feature.CONNECTED_DEVICES)) {
                if (runCatching { ConnectedDevicesRepository.refresh(app, now) }.getOrDefault(false)) {
                    WidgetRenderer.updateAllWidgets(app)
                }
            }

            val locationGranted = ContextCompat.checkSelfPermission(
                app,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val commuteReady = locationGranted &&
                (settings.isOn(Feature.COMMUTE) || settings.isOn(Feature.HOME_WORK)) &&
                settings.homeLabel.isNotBlank() && settings.workLabel.isNotBlank()
            if (commuteReady) {
                if (runCatching { CommuteRepository.refresh(app, now) }.getOrDefault(false)) {
                    WidgetRenderer.updateAllWidgets(app)
                }
            }

            _connections.value = ConnectionsUiState(
                healthConnectAvailable = hcAvailable,
                fitnessPermission = fitnessGranted,
                stepsToday = FitnessRepository.cachedSteps(store, now),
                fitnessUpdatedAt = store.loadSteps().updatedAt,
                notificationAccess = NotificationAccess.isGranted(app),
                timerText = store.loadTimerText(),
                bluetoothPermission = bluetoothGranted,
                deviceText = store.loadDeviceText(),
                flashlightConnected = store.isFlashlightConnected(),
                torchOn = FlashlightRepository.isTorchOn(app) == true,
                locationPermission = locationGranted,
                homeLabel = settings.homeLabel,
                workLabel = settings.workLabel,
                commuteMinutes = store.loadCommuteMinutes()
            )
        }
    }

    fun setFitnessSource(source: FitnessSource) {
        mutate({ it.copy(fitnessSource = source) })
        refreshConnections()
    }

    fun onFitnessConnected() {
        val app = getApplication<Application>()
        WidgetUpdateScheduler.schedulePeriodicFitness(app)
        refreshConnections(forceFitness = true)
    }

    fun disconnectFitness() {
        viewModelScope.launch {
            val app = getApplication<Application>()
            FitnessRepository.revokePermission(app)
            store.clearSteps()
            WidgetRenderer.updateAllWidgets(app)
            refreshConnections()
        }
    }

    fun connectFlashlight() {
        val app = getApplication<Application>()
        store.setFlashlightConnected(true)
        WidgetRenderer.updateAllWidgets(app)
        refreshConnections()
    }

    fun disconnectFlashlight() {
        val app = getApplication<Application>()
        store.setFlashlightConnected(false)
        WidgetRenderer.updateAllWidgets(app)
        refreshConnections()
    }

    fun savePlace(kind: String, query: String, onResult: (String) -> Unit) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) {
            onResult("Enter an address first.")
            return
        }
        viewModelScope.launch {
            val result = runCatching { WeatherApi.geocode(cleaned) }.getOrNull()
            if (result == null) {
                onResult("Could not find \"$cleaned\". Check the spelling and your connection.")
                return@launch
            }
            val isHome = kind == "home"
            mutate({ current ->
                if (isHome) {
                    current.copy(
                        homeLabel = result.label,
                        homeLatitude = result.latitude,
                        homeLongitude = result.longitude
                    )
                } else {
                    current.copy(
                        workLabel = result.label,
                        workLatitude = result.latitude,
                        workLongitude = result.longitude
                    )
                }
            })
            WidgetUpdateScheduler.refreshExtrasIfStale(getApplication(), force = true)
            refreshConnections()
            onResult("${if (isHome) "Home" else "Work"} set to ${result.label}")
        }
    }

    fun toggleFeature(feature: Feature, enabled: Boolean) {
        val shouldRefreshWeather = enabled && (feature == Feature.WEATHER || feature == Feature.ALERTS)
        mutate(
            transform = { current ->
                current.copy(
                    features = if (enabled) current.features + feature else current.features - feature
                )
            },
            refreshWeather = shouldRefreshWeather
        )
        val app = getApplication<Application>()
        when (feature) {
            Feature.FITNESS -> {
                if (enabled) {
                    WidgetUpdateScheduler.schedulePeriodicFitness(app)
                    WidgetUpdateScheduler.refreshFitnessIfStale(app, force = true)
                } else {
                    WidgetUpdateScheduler.cancelFitnessWork(app)
                }
                refreshConnections(forceFitness = enabled)
            }

            Feature.CONNECTED_DEVICES, Feature.COMMUTE, Feature.HOME_WORK -> {
                if (enabled) {
                    WidgetUpdateScheduler.schedulePeriodicExtras(app)
                    WidgetUpdateScheduler.refreshExtrasIfStale(app, force = true)
                }
                refreshConnections()
            }

            else -> Unit
        }
    }

    fun setWidgetMode(mode: WidgetMode) {
        mutate({ it.copy(widgetMode = mode) })
    }

    fun setBackgroundStyle(style: BackgroundStyle) {
        mutate({ it.copy(backgroundStyle = style) })
    }

    fun setBackgroundOpacity(opacity: Int) {
        mutate({ it.copy(backgroundOpacity = opacity.coerceIn(0, 100)) })
    }

    fun setBackgroundPalette(palette: BackgroundPalette) {
        mutate({ it.copy(backgroundPalette = palette) })
    }

    fun setFont(font: FontChoice) {
        mutate({ it.copy(font = font) })
    }

    fun setFontSizePercent(percent: Int) {
        mutate({
            it.copy(
                fontSizePercent = percent.coerceIn(MIN_FONT_SIZE_PERCENT, MAX_FONT_SIZE_PERCENT)
            )
        })
    }

    fun setWidgetPaddingDp(paddingDp: Int) {
        mutate({
            it.copy(
                widgetPaddingDp = paddingDp.coerceIn(MIN_WIDGET_PADDING_DP, MAX_WIDGET_PADDING_DP)
            )
        })
    }

    fun setCalendarShowAllDay(show: Boolean) {
        mutate({ it.copy(calendarShowAllDay = show) })
    }

    fun setCalendarShowAllEvents(showAll: Boolean) {
        mutate({ it.copy(calendarShowAllEvents = showAll) })
    }

    fun setEventLeadTime(leadTime: EventLeadTime) {
        mutate({ it.copy(eventLeadTime = leadTime) })
    }

    fun setWeatherUnit(unit: TemperatureUnit) {
        mutate({ it.copy(weatherUnit = unit) }, refreshWeather = true)
    }

    fun setBedtimeMinutes(minutes: Int) {
        mutate({ it.copy(bedtimeMinutes = Math.floorMod(minutes, 1440)) })
    }

    fun setCommuteBuffer(minutes: Int) {
        mutate({ it.copy(commuteBufferMinutes = minutes.coerceIn(5, 60)) })
    }

    fun onPermissionChanged() {
        _permissionVersion.value += 1
        WidgetRenderer.updateAllWidgets(getApplication())
        refreshConnections()
    }

    fun saveCity(query: String, onResult: (String) -> Unit) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) {
            onResult("Enter a city first.")
            return
        }
        viewModelScope.launch {
            val result = runCatching { WeatherApi.geocode(cleaned) }.getOrNull()
            if (result == null) {
                onResult("Could not find \"$cleaned\". Check the spelling and your connection.")
                return@launch
            }
            store.clearWeatherCache()
            mutate(
                transform = {
                    it.copy(
                        locationLabel = result.label,
                        latitude = result.latitude,
                        longitude = result.longitude
                    )
                },
                refreshWeather = true
            )
            _weather.value = store.loadWeather()
            onResult("Weather location set to ${result.label}")
        }
    }

    fun useDeviceLocation(onResult: (String) -> Unit) {
        val location = LocationHelper.lastKnownLocation(getApplication())
        if (location == null) {
            onResult("No recent device location. Turn on location services or enter a city.")
            return
        }
        store.clearWeatherCache()
        mutate(
            transform = {
                it.copy(
                    locationLabel = "Current location",
                    latitude = location.latitude,
                    longitude = location.longitude,
                    features = it.features + Feature.LOCATION_HISTORY
                )
            },
            refreshWeather = true
        )
        _weather.value = store.loadWeather()
        onResult("Using your current location")
    }
}
