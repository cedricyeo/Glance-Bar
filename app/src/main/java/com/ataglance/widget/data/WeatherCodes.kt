package com.ataglance.widget.data

import com.ataglance.widget.R

enum class WeatherIcon {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    PARTLY_CLOUDY_NIGHT,
    CLOUDY,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    THUNDER,
    UNKNOWN
}

fun WeatherIcon.drawableRes(): Int = when (this) {
    WeatherIcon.CLEAR_DAY -> R.drawable.ic_weather_clear_day
    WeatherIcon.CLEAR_NIGHT -> R.drawable.ic_weather_clear_night
    WeatherIcon.PARTLY_CLOUDY_DAY -> R.drawable.ic_weather_partly_cloudy_day
    WeatherIcon.PARTLY_CLOUDY_NIGHT -> R.drawable.ic_weather_partly_cloudy_night
    WeatherIcon.CLOUDY -> R.drawable.ic_weather_cloudy
    WeatherIcon.FOG -> R.drawable.ic_weather_fog
    WeatherIcon.DRIZZLE -> R.drawable.ic_weather_drizzle
    WeatherIcon.RAIN -> R.drawable.ic_weather_rain
    WeatherIcon.SNOW -> R.drawable.ic_weather_snow
    WeatherIcon.THUNDER -> R.drawable.ic_weather_thunder
    WeatherIcon.UNKNOWN -> R.drawable.ic_weather_cloudy
}

data class WeatherCondition(val label: String, val icon: WeatherIcon)

/** Maps WMO weather interpretation codes from Open-Meteo to a small icon set. */
object WeatherCodes {
    fun condition(code: Int?, isDay: Boolean): WeatherCondition {
        if (code == null) return WeatherCondition("Weather unavailable", WeatherIcon.UNKNOWN)
        return when (code) {
            0 -> if (isDay) {
                WeatherCondition("Sunny", WeatherIcon.CLEAR_DAY)
            } else {
                WeatherCondition("Clear", WeatherIcon.CLEAR_NIGHT)
            }

            1 -> if (isDay) {
                WeatherCondition("Mainly clear", WeatherIcon.PARTLY_CLOUDY_DAY)
            } else {
                WeatherCondition("Mainly clear", WeatherIcon.PARTLY_CLOUDY_NIGHT)
            }

            2 -> if (isDay) {
                WeatherCondition("Partly cloudy", WeatherIcon.PARTLY_CLOUDY_DAY)
            } else {
                WeatherCondition("Partly cloudy", WeatherIcon.PARTLY_CLOUDY_NIGHT)
            }

            3 -> WeatherCondition("Overcast", WeatherIcon.CLOUDY)
            45, 48 -> WeatherCondition("Fog", WeatherIcon.FOG)
            51, 53, 55, 56, 57 -> WeatherCondition("Drizzle", WeatherIcon.DRIZZLE)
            61, 63, 65, 66, 67, 80, 81, 82 -> WeatherCondition("Rain", WeatherIcon.RAIN)
            71, 73, 75, 77, 85, 86 -> WeatherCondition("Snow", WeatherIcon.SNOW)
            95, 96, 99 -> WeatherCondition("Thunderstorm", WeatherIcon.THUNDER)
            else -> WeatherCondition("Weather", WeatherIcon.CLOUDY)
        }
    }
}
