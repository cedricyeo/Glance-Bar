package com.ataglance.widget.data

import android.content.Context
import android.content.SharedPreferences

class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        features = Feature.entries.filter { prefs.getBoolean(featureKey(it), it != Feature.BEDTIME) }.toSet(),
        widgetMode = WidgetMode.fromKey(prefs.getString(KEY_WIDGET_MODE, null)),
        backgroundStyle = BackgroundStyle.fromKey(prefs.getString(KEY_BACKGROUND_STYLE, null)),
        backgroundOpacity = prefs.getInt(KEY_BACKGROUND_OPACITY, 72).coerceIn(0, 100),
        backgroundPalette = BackgroundPalette.fromKey(prefs.getString(KEY_BACKGROUND_PALETTE, null)),
        font = FontChoice.fromKey(prefs.getString(KEY_FONT, null)),
        fontSizePercent = prefs.getInt(KEY_FONT_SIZE, DEFAULT_FONT_SIZE_PERCENT)
            .coerceIn(MIN_FONT_SIZE_PERCENT, MAX_FONT_SIZE_PERCENT),
        widgetPaddingDp = prefs.getInt(KEY_WIDGET_PADDING, DEFAULT_WIDGET_PADDING_DP)
            .coerceIn(MIN_WIDGET_PADDING_DP, MAX_WIDGET_PADDING_DP),
        calendarShowAllDay = prefs.getBoolean(KEY_CALENDAR_SHOW_ALL_DAY, true),
        calendarShowAllEvents = prefs.getBoolean(KEY_CALENDAR_SHOW_ALL_EVENTS, true),
        eventLeadTime = EventLeadTime.fromKey(prefs.getString(KEY_EVENT_LEAD_TIME, null)),
        fitnessSource = FitnessSource.fromKey(prefs.getString(KEY_FITNESS_SOURCE, null)),
        homeLabel = prefs.getString(KEY_HOME_LABEL, "") ?: "",
        homeLatitude = prefs.getString(KEY_HOME_LAT, null)?.toDoubleOrNull() ?: 0.0,
        homeLongitude = prefs.getString(KEY_HOME_LON, null)?.toDoubleOrNull() ?: 0.0,
        workLabel = prefs.getString(KEY_WORK_LABEL, "") ?: "",
        workLatitude = prefs.getString(KEY_WORK_LAT, null)?.toDoubleOrNull() ?: 0.0,
        workLongitude = prefs.getString(KEY_WORK_LON, null)?.toDoubleOrNull() ?: 0.0,
        weatherUnit = TemperatureUnit.fromKey(prefs.getString(KEY_WEATHER_UNIT, null)),
        locationLabel = prefs.getString(KEY_LOCATION_LABEL, null) ?: DEFAULT_LOCATION_LABEL,
        latitude = prefs.getString(KEY_LATITUDE, null)?.toDoubleOrNull() ?: DEFAULT_LATITUDE,
        longitude = prefs.getString(KEY_LONGITUDE, null)?.toDoubleOrNull() ?: DEFAULT_LONGITUDE,
        bedtimeMinutes = prefs.getInt(KEY_BEDTIME_MINUTES, DEFAULT_BEDTIME_MINUTES),
        commuteBufferMinutes = prefs.getInt(KEY_COMMUTE_BUFFER, DEFAULT_COMMUTE_BUFFER_MINUTES)
    )

    fun save(settings: AppSettings) {
        val editor = prefs.edit()
        for (feature in Feature.entries) {
            editor.putBoolean(featureKey(feature), settings.isOn(feature))
        }
        editor.putString(KEY_WIDGET_MODE, settings.widgetMode.key)
        editor.putString(KEY_BACKGROUND_STYLE, settings.backgroundStyle.key)
        editor.putInt(KEY_BACKGROUND_OPACITY, settings.backgroundOpacity.coerceIn(0, 100))
        editor.putString(KEY_BACKGROUND_PALETTE, settings.backgroundPalette.key)
        editor.putString(KEY_FONT, settings.font.key)
        editor.putInt(
            KEY_FONT_SIZE,
            settings.fontSizePercent.coerceIn(MIN_FONT_SIZE_PERCENT, MAX_FONT_SIZE_PERCENT)
        )
        editor.putInt(
            KEY_WIDGET_PADDING,
            settings.widgetPaddingDp.coerceIn(MIN_WIDGET_PADDING_DP, MAX_WIDGET_PADDING_DP)
        )
        editor.putBoolean(KEY_CALENDAR_SHOW_ALL_DAY, settings.calendarShowAllDay)
        editor.putBoolean(KEY_CALENDAR_SHOW_ALL_EVENTS, settings.calendarShowAllEvents)
        editor.putString(KEY_EVENT_LEAD_TIME, settings.eventLeadTime.key)
        editor.putString(KEY_FITNESS_SOURCE, settings.fitnessSource.key)
        editor.putString(KEY_HOME_LABEL, settings.homeLabel)
        editor.putString(KEY_HOME_LAT, settings.homeLatitude.toString())
        editor.putString(KEY_HOME_LON, settings.homeLongitude.toString())
        editor.putString(KEY_WORK_LABEL, settings.workLabel)
        editor.putString(KEY_WORK_LAT, settings.workLatitude.toString())
        editor.putString(KEY_WORK_LON, settings.workLongitude.toString())
        editor.putString(KEY_WEATHER_UNIT, settings.weatherUnit.key)
        editor.putString(KEY_LOCATION_LABEL, settings.locationLabel)
        editor.putString(KEY_LATITUDE, settings.latitude.toString())
        editor.putString(KEY_LONGITUDE, settings.longitude.toString())
        editor.putInt(KEY_BEDTIME_MINUTES, settings.bedtimeMinutes.coerceIn(0, 1439))
        editor.putInt(KEY_COMMUTE_BUFFER, settings.commuteBufferMinutes.coerceIn(0, 90))
        editor.apply()
    }

    fun loadWeather(): CachedWeather = CachedWeather(
        temperature = prefs.getInt(KEY_WEATHER_TEMP, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE },
        weatherCode = prefs.getInt(KEY_WEATHER_CODE, -1).takeIf { it >= 0 },
        isDay = prefs.getBoolean(KEY_WEATHER_IS_DAY, true),
        alert = prefs.getString(KEY_WEATHER_ALERT, null)?.takeIf { it.isNotBlank() },
        updatedAt = prefs.getLong(KEY_WEATHER_UPDATED_AT, 0L),
        lastAttemptAt = prefs.getLong(KEY_WEATHER_LAST_ATTEMPT, 0L)
    )

    fun saveWeather(result: WeatherFetchResult) {
        val editor = prefs.edit()
        if (result.temperature != null) {
            editor.putInt(KEY_WEATHER_TEMP, result.temperature)
        } else {
            editor.remove(KEY_WEATHER_TEMP)
        }
        if (result.weatherCode != null) {
            editor.putInt(KEY_WEATHER_CODE, result.weatherCode)
        } else {
            editor.remove(KEY_WEATHER_CODE)
        }
        editor.putBoolean(KEY_WEATHER_IS_DAY, result.isDay)
        if (result.alert.isNullOrBlank()) {
            editor.remove(KEY_WEATHER_ALERT)
        } else {
            editor.putString(KEY_WEATHER_ALERT, result.alert)
        }
        editor.putLong(KEY_WEATHER_UPDATED_AT, result.fetchedAt)
        editor.putLong(KEY_WEATHER_LAST_ATTEMPT, result.fetchedAt)
        editor.apply()
    }

    fun markWeatherAttempt(timestamp: Long) {
        prefs.edit().putLong(KEY_WEATHER_LAST_ATTEMPT, timestamp).apply()
    }

    fun clearWeatherCache() {
        prefs.edit()
            .remove(KEY_WEATHER_TEMP)
            .remove(KEY_WEATHER_CODE)
            .remove(KEY_WEATHER_IS_DAY)
            .remove(KEY_WEATHER_ALERT)
            .remove(KEY_WEATHER_UPDATED_AT)
            .remove(KEY_WEATHER_LAST_ATTEMPT)
            .apply()
    }

    fun loadSteps(): CachedSteps = CachedSteps(
        steps = prefs.getInt(KEY_STEPS_COUNT, Int.MIN_VALUE).takeIf { it != Int.MIN_VALUE },
        dayStart = prefs.getLong(KEY_STEPS_DAY_START, 0L),
        source = prefs.getString(KEY_STEPS_SOURCE, null),
        updatedAt = prefs.getLong(KEY_STEPS_UPDATED_AT, 0L),
        lastAttemptAt = prefs.getLong(KEY_STEPS_LAST_ATTEMPT, 0L)
    )

    fun saveSteps(cached: CachedSteps) {
        val editor = prefs.edit()
        if (cached.steps != null) {
            editor.putInt(KEY_STEPS_COUNT, cached.steps)
        } else {
            editor.remove(KEY_STEPS_COUNT)
        }
        editor.putLong(KEY_STEPS_DAY_START, cached.dayStart)
        if (cached.source.isNullOrBlank()) {
            editor.remove(KEY_STEPS_SOURCE)
        } else {
            editor.putString(KEY_STEPS_SOURCE, cached.source)
        }
        editor.putLong(KEY_STEPS_UPDATED_AT, cached.updatedAt)
        editor.putLong(KEY_STEPS_LAST_ATTEMPT, cached.lastAttemptAt)
        editor.apply()
    }

    fun markStepsAttempt(timestamp: Long) {
        prefs.edit().putLong(KEY_STEPS_LAST_ATTEMPT, timestamp).apply()
    }

    fun clearSteps() {
        prefs.edit()
            .remove(KEY_STEPS_COUNT)
            .remove(KEY_STEPS_DAY_START)
            .remove(KEY_STEPS_SOURCE)
            .remove(KEY_STEPS_UPDATED_AT)
            .remove(KEY_STEPS_LAST_ATTEMPT)
            .apply()
    }

    fun loadTimerText(): String? = prefs.getString(KEY_TIMER_TEXT, null)?.takeIf { it.isNotBlank() }

    fun saveTimerText(text: String?, timestamp: Long) {
        val editor = prefs.edit()
        if (text.isNullOrBlank()) editor.remove(KEY_TIMER_TEXT) else editor.putString(KEY_TIMER_TEXT, text)
        editor.putLong(KEY_TIMER_UPDATED_AT, timestamp).putLong(KEY_EXTRAS_LAST_ATTEMPT, timestamp).apply()
    }

    fun loadDeviceText(): String? = prefs.getString(KEY_DEVICE_TEXT, null)?.takeIf { it.isNotBlank() }

    fun loadDeviceAlert(): String? = prefs.getString(KEY_DEVICE_ALERT, null)?.takeIf { it.isNotBlank() }

    fun loadDeviceAlertUntil(): Long = prefs.getLong(KEY_DEVICE_ALERT_UNTIL, 0L)

    fun saveDevice(name: String?, alert: String?, alertUntil: Long, timestamp: Long) {
        val editor = prefs.edit()
        if (name.isNullOrBlank()) editor.remove(KEY_DEVICE_TEXT) else editor.putString(KEY_DEVICE_TEXT, name)
        if (alert.isNullOrBlank()) editor.remove(KEY_DEVICE_ALERT) else editor.putString(KEY_DEVICE_ALERT, alert)
        editor.putLong(KEY_DEVICE_ALERT_UNTIL, alertUntil)
        editor.putLong(KEY_DEVICE_UPDATED_AT, timestamp).apply()
    }

    fun isFlashlightConnected(): Boolean = prefs.getBoolean(KEY_FLASHLIGHT_CONNECTED, false)

    fun setFlashlightConnected(connected: Boolean) {
        prefs.edit().putBoolean(KEY_FLASHLIGHT_CONNECTED, connected).apply()
    }

    fun loadCommuteMinutes(): Int? =
        prefs.getInt(KEY_COMMUTE_MINUTES, -1).takeIf { it >= 0 }

    fun loadCommuteToWork(): Boolean = prefs.getBoolean(KEY_COMMUTE_TO_WORK, true)

    fun saveCommute(minutes: Int?, toWork: Boolean, timestamp: Long) {
        val editor = prefs.edit()
        if (minutes == null) editor.remove(KEY_COMMUTE_MINUTES) else editor.putInt(KEY_COMMUTE_MINUTES, minutes)
        editor.putBoolean(KEY_COMMUTE_TO_WORK, toWork)
        editor.putLong(KEY_COMMUTE_UPDATED_AT, timestamp).apply()
    }

    fun markExtrasAttempt(timestamp: Long) {
        prefs.edit().putLong(KEY_EXTRAS_LAST_ATTEMPT, timestamp).apply()
    }

    fun loadExtrasLastAttempt(): Long = prefs.getLong(KEY_EXTRAS_LAST_ATTEMPT, 0L)

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    private fun featureKey(feature: Feature): String = "feature_${feature.key}"

    companion object {
        private const val PREFS_NAME = "at_a_glance_prefs"

        private const val KEY_WIDGET_MODE = "widget_mode"
        private const val KEY_BACKGROUND_STYLE = "background_style"
        private const val KEY_BACKGROUND_OPACITY = "background_opacity"
        private const val KEY_BACKGROUND_PALETTE = "background_palette"
        private const val KEY_FONT = "font"
        private const val KEY_FONT_SIZE = "font_size_percent"
        private const val KEY_WIDGET_PADDING = "widget_padding_dp"
        private const val KEY_CALENDAR_SHOW_ALL_DAY = "calendar_show_all_day"
        private const val KEY_CALENDAR_SHOW_ALL_EVENTS = "calendar_show_all_events"
        private const val KEY_EVENT_LEAD_TIME = "calendar_event_lead_time"
        private const val KEY_FITNESS_SOURCE = "fitness_source"
        private const val KEY_HOME_LABEL = "home_label"
        private const val KEY_HOME_LAT = "home_lat"
        private const val KEY_HOME_LON = "home_lon"
        private const val KEY_WORK_LABEL = "work_label"
        private const val KEY_WORK_LAT = "work_lat"
        private const val KEY_WORK_LON = "work_lon"
        private const val KEY_WEATHER_UNIT = "weather_unit"
        private const val KEY_LOCATION_LABEL = "location_label"
        private const val KEY_LATITUDE = "latitude"
        private const val KEY_LONGITUDE = "longitude"
        private const val KEY_BEDTIME_MINUTES = "bedtime_minutes"
        private const val KEY_COMMUTE_BUFFER = "commute_buffer_minutes"

        private const val KEY_WEATHER_TEMP = "weather_temp"
        private const val KEY_WEATHER_CODE = "weather_code"
        private const val KEY_WEATHER_IS_DAY = "weather_is_day"
        private const val KEY_WEATHER_ALERT = "weather_alert"
        private const val KEY_WEATHER_UPDATED_AT = "weather_updated_at"
        private const val KEY_WEATHER_LAST_ATTEMPT = "weather_last_attempt_at"

        private const val KEY_STEPS_COUNT = "steps_count"
        private const val KEY_STEPS_DAY_START = "steps_day_start"
        private const val KEY_STEPS_SOURCE = "steps_source"
        private const val KEY_STEPS_UPDATED_AT = "steps_updated_at"
        private const val KEY_STEPS_LAST_ATTEMPT = "steps_last_attempt_at"

        private const val KEY_TIMER_TEXT = "timer_text"
        private const val KEY_TIMER_UPDATED_AT = "timer_updated_at"
        private const val KEY_DEVICE_TEXT = "device_text"
        private const val KEY_DEVICE_ALERT = "device_alert"
        private const val KEY_DEVICE_ALERT_UNTIL = "device_alert_until"
        private const val KEY_DEVICE_UPDATED_AT = "device_updated_at"
        private const val KEY_FLASHLIGHT_CONNECTED = "flashlight_connected"
        private const val KEY_COMMUTE_MINUTES = "commute_minutes"
        private const val KEY_COMMUTE_TO_WORK = "commute_to_work"
        private const val KEY_COMMUTE_UPDATED_AT = "commute_updated_at"
        private const val KEY_EXTRAS_LAST_ATTEMPT = "extras_last_attempt_at"
    }
}
