package com.pattacare.app.domain

import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

data class DayValue(val date: LocalDate, val value: Int)

object Analytics {

    /** Count of readings per day for the last `days` days (oldest first, today last). */
    fun readingsPerDay(readingDates: List<LocalDate>, today: LocalDate, days: Int = 7): List<DayValue> {
        val counts = readingDates.groupingBy { it }.eachCount()
        return (days - 1 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            DayValue(d, counts[d] ?: 0)
        }
    }

    /**
     * Medication adherence % per day: taken / doses whose time has passed. Days with no past doses get -1.
     */
    fun adherencePerDay(
        slots: List<DoseSlot>,
        answers: Map<String, String>,
        now: LocalDateTime,
        days: Int = 7,
    ): List<DayValue> {
        val today = now.toLocalDate()
        return (days - 1 downTo 0).map { back ->
            val d = today.minusDays(back.toLong())
            val past = slots.filter { it.time.toLocalDate() == d && !it.time.isAfter(now) }
            val pct = adherencePercent(past, answers)
            DayValue(d, pct ?: -1)
        }
    }

    fun adherencePercent(slots: List<DoseSlot>, answers: Map<String, String>): Int? {
        if (slots.isEmpty()) return null
        val taken = slots.count { answers[it.key] == "completed" }
        return (taken * 100.0 / slots.size).roundToInt()
    }
}

/** One row of the patient summary report. */
data class PatientSummary(
    val name: String,
    val birthDate: String,
    val gender: String,
    val readings: Int,
    val lastReading: String,
    val checkIns: Int,
    val adherencePercent: Int?,
    val openAlerts: Int,
)

object CsvReport {
    val HEADER = listOf("Patient", "Birth date", "Gender", "Readings", "Last reading", "Check-ins", "Adherence %", "Open alerts")

    fun build(rows: List<PatientSummary>): String = buildString {
        append(HEADER.joinToString(",") { escape(it) }).append("\r\n")
        rows.forEach { r ->
            val cells = listOf(
                r.name, r.birthDate, r.gender, r.readings.toString(), r.lastReading, r.checkIns.toString(),
                r.adherencePercent?.toString() ?: "", r.openAlerts.toString(),
            )
            append(cells.joinToString(",") { escape(it) }).append("\r\n")
        }
    }

    /** RFC 4180 quoting; also neutralises spreadsheet formulas (=, +, -, @ at the start). */
    fun escape(value: String): String {
        val safe = if (value.isNotEmpty() && value[0] in "=+-@" && value.toDoubleOrNull() == null) "'$value" else value
        return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + safe.replace("\"", "\"\"") + "\""
        } else {
            safe
        }
    }
}
