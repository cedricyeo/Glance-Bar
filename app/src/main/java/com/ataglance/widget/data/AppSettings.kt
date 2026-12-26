package com.ataglance.widget.data

enum class FontChoice(val key: String, val label: String) {
    GOOGLE_SANS("google_sans", "Google Sans"),
    SPACE_GROTESK("space_grotesk", "Space Grotesk"),
    INTER("inter", "Inter"),
    ROBOTO("roboto", "Roboto"),
    SEGOE_UI("segoe_ui", "Segoe UI");

    companion object {
        fun fromKey(key: String?): FontChoice = entries.firstOrNull { it.key == key } ?: GOOGLE_SANS
    }
}

enum class WidgetMode(val key: String, val label: String) {
    FULL("full", "Full"),
    MINIMAL("minimal", "Minimal");

    companion object {
        fun fromKey(key: String?): WidgetMode = entries.firstOrNull { it.key == key } ?: FULL
    }
}

enum class EventLeadTime(val key: String, val label: String, val minutes: Int?) {
    STATIC("static", "Static", null),
    ONE_HOUR("1h", "1 hr before", 60),
    THIRTY_MINUTES("30m", "30 mins before", 30),
    FIFTEEN_MINUTES("15m", "15 mins before", 15);

    companion object {
        fun fromKey(key: String?): EventLeadTime = entries.firstOrNull { it.key == key } ?: STATIC
    }
}

enum class FitnessSource(val key: String, val label: String) {
    HEALTH_CONNECT("health_connect", "Google Health Connect"),
    SAMSUNG_HEALTH("samsung_health", "Samsung Health"),
    STRAVA("strava", "Strava");

    companion object {
        fun fromKey(key: String?): FitnessSource = entries.firstOrNull { it.key == key } ?: HEALTH_CONNECT
    }
}

enum class BackgroundStyle(val key: String) {
    NONE("none"),
    ROUNDED("rounded");

    companion object {
        fun fromKey(key: String?): BackgroundStyle = entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class BackgroundPalette(val key: String, val label: String, val colorRgb: Int) {
    CHARCOAL("charcoal", "Charcoal", 0x1F1F24),
    SLATE("slate", "Slate", 0x2B3A46),
    ESPRESSO("espresso", "Espresso", 0x3A2B24),
    PINE("pine", "Pine", 0x1E3A33),
    PLUM("plum", "Plum", 0x35283A);

    companion object {
        fun fromKey(key: String?): BackgroundPalette = entries.firstOrNull { it.key == key } ?: CHARCOAL
    }
}

enum class TemperatureUnit(val key: String, val label: String, val symbol: String, val apiValue: String) {
    FAHRENHEIT("f", "Fahrenheit", "°F", "fahrenheit"),
    CELSIUS("c", "Celsius", "°C", "celsius");

    companion object {
        fun fromKey(key: String?): TemperatureUnit = entries.firstOrNull { it.key == key } ?: FAHRENHEIT
    }
}

enum class Feature(
    val key: String,
    val title: String,
    val description: String,
    val previewOnly: Boolean = false
) {
    TIMER(
        key = "timer_stopwatch",
        title = "Timer & stopwatch",
        description = "Running timer or stopwatch from your Clock app notifications."
    ),
    BEDTIME(
        key = "bedtime",
        title = "Bedtime",
        description = "Evening reminder for the bedtime you set in this app."
    ),
    FITNESS(
        key = "fitness",
        title = "Fitness",
        description = "Today's step count from Health Connect, Samsung Health, or Strava."
    ),
    CONNECTED_DEVICES(
        key = "connected_devices",
        title = "Connected devices",
        description = "A brief alert when Bluetooth earbuds or headphones connect."
    ),
    FLASHLIGHT(
        key = "flashlight",
        title = "Flashlight",
        description = "Shows when the flashlight is on."
    ),
    LOCATION_HISTORY(
        key = "location_history",
        title = "Location history",
        description = "Use your device location for local weather when you tap Use my location."
    ),
    HOME_WORK(
        key = "home_work",
        title = "Home and work",
        description = "Route time between your home, work, and current location."
    ),
    SENSITIVE_CONTENT(
        key = "sensitive_content",
        title = "Sensitive content on lock screen",
        description = "Show calendar titles and details. When off, the widget shows “Busy” instead."
    ),
    CALENDAR(
        key = "calendar",
        title = "Upcoming",
        description = "Today's calendar events: all-day events first, then timed events."
    ),
    COMMUTE(
        key = "commute",
        title = "Commute",
        description = "Drive time from your location to home or work."
    ),
    TIME_TO_LEAVE(
        key = "time_to_leave",
        title = "Time to leave",
        description = "Departure time for your next event, based on your commute buffer."
    ),
    WEATHER(
        key = "weather",
        title = "Weather",
        description = "Current conditions and temperature."
    ),
    ALERTS(
        key = "alerts",
        title = "Alerts",
        description = "Severe weather alerts for United States locations."
    )
}

val DEFAULT_FEATURES: Set<Feature> = Feature.entries.toSet() - Feature.BEDTIME

const val DEFAULT_LATITUDE = 37.7749
const val DEFAULT_LONGITUDE = -122.4194
const val DEFAULT_LOCATION_LABEL = "San Francisco"
const val DEFAULT_BEDTIME_MINUTES = 22 * 60 + 30
const val DEFAULT_COMMUTE_BUFFER_MINUTES = 20
const val MIN_FONT_SIZE_PERCENT = 80
const val MAX_FONT_SIZE_PERCENT = 140
const val DEFAULT_FONT_SIZE_PERCENT = 100
const val MIN_WIDGET_PADDING_DP = 0
const val MAX_WIDGET_PADDING_DP = 24
const val DEFAULT_WIDGET_PADDING_DP = 14

data class AppSettings(
    val features: Set<Feature> = DEFAULT_FEATURES,
    val widgetMode: WidgetMode = WidgetMode.FULL,
    val backgroundStyle: BackgroundStyle = BackgroundStyle.NONE,
    val backgroundOpacity: Int = 72,
    val backgroundPalette: BackgroundPalette = BackgroundPalette.CHARCOAL,
    val font: FontChoice = FontChoice.GOOGLE_SANS,
    val fontSizePercent: Int = DEFAULT_FONT_SIZE_PERCENT,
    val widgetPaddingDp: Int = DEFAULT_WIDGET_PADDING_DP,
    val calendarShowAllDay: Boolean = true,
    val calendarShowAllEvents: Boolean = true,
    val eventLeadTime: EventLeadTime = EventLeadTime.STATIC,
    val fitnessSource: FitnessSource = FitnessSource.HEALTH_CONNECT,
    val homeLabel: String = "",
    val homeLatitude: Double = 0.0,
    val homeLongitude: Double = 0.0,
    val workLabel: String = "",
    val workLatitude: Double = 0.0,
    val workLongitude: Double = 0.0,
    val weatherUnit: TemperatureUnit = TemperatureUnit.FAHRENHEIT,
    val locationLabel: String = DEFAULT_LOCATION_LABEL,
    val latitude: Double = DEFAULT_LATITUDE,
    val longitude: Double = DEFAULT_LONGITUDE,
    val bedtimeMinutes: Int = DEFAULT_BEDTIME_MINUTES,
    val commuteBufferMinutes: Int = DEFAULT_COMMUTE_BUFFER_MINUTES
) {
    fun isOn(feature: Feature): Boolean = feature in features
}

data class CachedSteps(
    val steps: Int? = null,
    val dayStart: Long = 0L,
    val source: String? = null,
    val updatedAt: Long = 0L,
    val lastAttemptAt: Long = 0L
)

data class CachedWeather(
    val temperature: Int? = null,
    val weatherCode: Int? = null,
    val isDay: Boolean = true,
    val alert: String? = null,
    val updatedAt: Long = 0L,
    val lastAttemptAt: Long = 0L
)
