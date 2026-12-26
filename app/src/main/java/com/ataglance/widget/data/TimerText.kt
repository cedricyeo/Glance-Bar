package com.ataglance.widget.data

import java.util.Locale

/** Turns a Clock app notification title and text into one widget row. */
object TimerText {

    fun parse(title: String, text: String): String? {
        val cleanTitle = title.trim()
        val cleanText = text.trim()
        val lower = "$cleanTitle $cleanText".lowercase(Locale.US)
        val kind = when {
            lower.contains("stopwatch") -> "Stopwatch"
            lower.contains("timer") -> "Timer"
            else -> return null
        }
        val detail = cleanText.takeIf {
            it.isNotBlank() &&
                !it.equals(cleanTitle, ignoreCase = true) &&
                !it.equals(kind, ignoreCase = true)
        }
        return listOfNotNull(kind, detail).joinToString(" · ").take(48)
    }
}
