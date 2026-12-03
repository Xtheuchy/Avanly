package com.theuchy.avanly.core.common

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateTimeFormatterUtil {
    private val spanishLocale = Locale.forLanguageTag("es")
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", spanishLocale)
    private val dayDateFormatter = DateTimeFormatter.ofPattern("EEE, d 'de' MMM", spanishLocale)
    private val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", spanishLocale)
    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val fullDateTimeFormatter = DateTimeFormatter.ofPattern("EEE, d 'de' MMM · h:mm a", spanishLocale)

    fun millisToLocalDate(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDate =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDate()

    fun millisToLocalDateTime(millis: Long, zoneId: ZoneId = ZoneId.systemDefault()): LocalDateTime =
        Instant.ofEpochMilli(millis).atZone(zoneId).toLocalDateTime()

    fun localDateToStartOfDayMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.atStartOfDay(zoneId).toInstant().toEpochMilli()

    fun localDateToEndOfDayMillis(date: LocalDate, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        date.atTime(LocalTime.MAX).atZone(zoneId).toInstant().toEpochMilli()

    fun localDateTimeToMillis(dateTime: LocalDateTime, zoneId: ZoneId = ZoneId.systemDefault()): Long =
        dateTime.atZone(zoneId).toInstant().toEpochMilli()

    fun formatShortDate(millis: Long?): String {
        if (millis == null) return "Sin fecha"
        return millisToLocalDate(millis).format(shortDateFormatter).replace(".", "").capitalizeFirst()
    }

    fun formatDayDate(millis: Long?): String {
        if (millis == null) return "Sin fecha"
        return millisToLocalDate(millis).format(dayDateFormatter).replace(".", "").capitalizeFirst()
    }

    fun formatDayDate(date: LocalDate): String =
        date.format(dayDateFormatter).replace(".", "").capitalizeFirst()

    fun formatMonthYear(yearMonth: YearMonth): String =
        yearMonth.format(monthYearFormatter).capitalizeFirst()

    fun formatTime(millis: Long): String =
        millisToLocalDateTime(millis).format(timeFormatter)

    fun formatTime(time: LocalTime): String =
        time.format(timeFormatter)

    fun formatRelativeDateTime(millis: Long, now: LocalDate = LocalDate.now()): String {
        val dateTime = millisToLocalDateTime(millis)
        val date = dateTime.toLocalDate()
        val timeText = dateTime.format(timeFormatter)
        return when (date) {
            now -> "Hoy, $timeText"
            now.plusDays(1) -> "Mañana, $timeText"
            now.minusDays(1) -> "Ayer, $timeText"
            else -> "${formatDayDate(date)}, $timeText"
        }
    }

    fun formatFullDateTime(millis: Long): String =
        millisToLocalDateTime(millis).format(fullDateTimeFormatter).replace(".", "").capitalizeFirst()

    fun isSameLocalDate(millis: Long, date: LocalDate): Boolean =
        millisToLocalDate(millis) == date

    private fun String.capitalizeFirst(): String =
        replaceFirstChar { if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString() }
}
