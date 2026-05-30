package com.example.autoclicker

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

object ClickerConfig {
    const val PREFS = "clicker_settings"
    const val START_TIME = "start_time"
    const val DURATION_SEC = "duration_sec"
    const val CLICKS_PER_SEC = "clicks_per_sec"

    const val DEFAULT_START_TIME = "12:00:00"
    const val DEFAULT_DURATION_SEC = 60
    const val DEFAULT_CPS = 5.0f

    const val MIN_DURATION_SEC = 1
    const val MAX_DURATION_SEC = 3600

    const val MIN_CPS = 0.2f
    const val MAX_CPS = 30.0f

    val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.getDefault())

    fun parseTimeOrNull(value: String): LocalTime? {
        return try {
            LocalTime.parse(value.trim(), TIME_FORMATTER)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    fun normalizeTime(value: String): String? {
        return parseTimeOrNull(value)?.format(TIME_FORMATTER)
    }
}
