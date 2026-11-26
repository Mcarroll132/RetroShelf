package com.example.retroshelf.util

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Formatting and parsing helpers. Every formatter takes the locale the UI is shown in. */
object Formatters {

    fun euro(amount: Double, locale: Locale): String =
        "€" + String.format(locale, "%.2f", amount)

    /** Whole euro amounts for the statistics tiles, e.g. €610. */
    fun euroWhole(amount: Double, locale: Locale): String =
        "€" + String.format(locale, "%.0f", amount)

    /** Text for a price field when editing: "30.00", or blank when there is no price. */
    fun priceInput(amount: Double?): String =
        if (amount == null) "" else String.format(Locale.US, "%.2f", amount)

    fun date(epochMillis: Long, locale: Locale): String =
        DateTimeFormatter.ofPattern("d MMM yyyy", locale).format(toLocalDate(epochMillis))

    fun toLocalDate(epochMillis: Long): LocalDate =
        Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).toLocalDate()

    /** Stores a calendar date as noon local time, so time-zone shifts never move it to another day. */
    fun localDateToMillis(date: LocalDate): Long =
        date.atTime(LocalTime.NOON).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun todayMillis(): Long = localDateToMillis(LocalDate.now())

    /** The Material date picker works in UTC midnight millis. */
    fun toPickerMillis(epochMillis: Long): Long =
        toLocalDate(epochMillis).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun fromPickerMillis(pickerMillis: Long): Long =
        localDateToMillis(Instant.ofEpochMilli(pickerMillis).atZone(ZoneOffset.UTC).toLocalDate())

    /** Accepts both "30.50" and "30,50". Returns null for anything that is not a finite number. */
    fun parseDecimal(text: String): Double? =
        text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}
