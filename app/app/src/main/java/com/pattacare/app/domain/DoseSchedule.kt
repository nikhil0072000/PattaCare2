package com.pattacare.app.domain

import com.pattacare.app.fhir.resources.MedicationRequest
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

enum class DoseStatus { DUE, TAKEN, SKIPPED, MISSED }

/** One planned dose: a MedicationRequest at a time of day on a date. */
data class DoseSlot(
    val requestId: String,
    val patientId: String,
    val time: LocalDateTime,
    val medicationName: String,
    val doseText: String,
) {
    val key: String get() = DoseSchedule.slotKey(requestId, time)
}

object DoseSchedule {
    const val MISSED_AFTER_MINUTES = 60L
    private val KEY_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm")

    fun slotKey(requestId: String, time: LocalDateTime): String = "$requestId|${time.format(KEY_FORMAT)}"

    fun timesOf(request: MedicationRequest): List<LocalTime> =
        request.dosageInstruction.orEmpty()
            .flatMap { it.timing?.repeat?.timeOfDay.orEmpty() }
            .mapNotNull { runCatching { LocalTime.parse(it) }.getOrNull() }
            .distinct()
            .sorted()

    private fun isWithinBounds(request: MedicationRequest, date: LocalDate): Boolean {
        val bounds = request.dosageInstruction?.firstOrNull()?.timing?.repeat?.boundsPeriod ?: return true
        val start = bounds.start?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val end = bounds.end?.take(10)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        return (start == null || !date.isBefore(start)) && (end == null || !date.isAfter(end))
    }

    /** Dose slots of one active request on one date. */
    fun slotsFor(request: MedicationRequest, date: LocalDate, medicationName: String): List<DoseSlot> {
        if (request.status != "active" || !isWithinBounds(request, date)) return emptyList()
        val patientId = request.subject.id() ?: return emptyList()
        val dose = request.dosageInstruction?.firstOrNull()?.text.orEmpty()
        return timesOf(request).map { t -> DoseSlot(request.id, patientId, date.atTime(t), medicationName, dose) }
    }

    /** Slots strictly after `from` and not later than `from + hours`. */
    fun upcoming(
        requests: List<MedicationRequest>,
        names: Map<String, String>,
        from: LocalDateTime,
        hours: Long = 24,
    ): List<DoseSlot> {
        val until = from.plusHours(hours)
        val dates = listOf(from.toLocalDate(), from.toLocalDate().plusDays(1))
        return requests.flatMap { r ->
            dates.flatMap { d -> slotsFor(r, d, names[r.id].orEmpty()) }
        }.filter { it.time.isAfter(from) && !it.time.isAfter(until) }.sortedBy { it.time }
    }

    /** Status of a slot. `answers` maps slot key -> MedicationAdministration.status. */
    fun status(slot: DoseSlot, answers: Map<String, String>, now: LocalDateTime): DoseStatus = when (answers[slot.key]) {
        "completed" -> DoseStatus.TAKEN
        "not-done" -> DoseStatus.SKIPPED
        else -> if (!now.isBefore(slot.time.plusMinutes(MISSED_AFTER_MINUTES))) DoseStatus.MISSED else DoseStatus.DUE
    }
}
