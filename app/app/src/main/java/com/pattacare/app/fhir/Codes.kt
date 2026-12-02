package com.pattacare.app.fhir

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

/** Code systems, LOINC codes, UCUM units and extension URLs used by PattaCare. */
object Codes {
    const val LOINC = "http://loinc.org"
    const val UCUM = "http://unitsofmeasure.org"
    const val OBS_CATEGORY = "http://terminology.hl7.org/CodeSystem/observation-category"
    const val INTERPRETATION = "http://terminology.hl7.org/CodeSystem/v3-ObservationInterpretation"
    const val ROLE_SYSTEM = "https://pattacare.app/fhir/CodeSystem/role"
    const val ORG_TYPE_SYSTEM = "https://pattacare.app/fhir/CodeSystem/org-type"
    const val DEVICE_TYPE_SYSTEM = "https://pattacare.app/fhir/CodeSystem/device-type"
    const val BASIC_CODE_SYSTEM = "https://pattacare.app/fhir/CodeSystem/basic-type"
    const val PAGE_SYSTEM = "https://pattacare.app/fhir/CodeSystem/page"
    const val AUDIT_TYPE_SYSTEM = "http://terminology.hl7.org/CodeSystem/audit-event-type"
    const val AUDIT_SUBTYPE_SYSTEM = "https://pattacare.app/fhir/CodeSystem/audit-subtype"
    const val PLAN_TYPE_SYSTEM = "http://terminology.hl7.org/CodeSystem/plan-definition-type"
    const val DOSE_IDENTIFIER_SYSTEM = "urn:pattacare:dose"
    const val MOOD_SYSTEM = "https://pattacare.app/fhir/CodeSystem/mood"
    const val EMAIL = "email"

    const val PAGE_ACCESS = "page-access"

    private const val SD = "https://pattacare.app/fhir/StructureDefinition/"
    const val EXT_PASSWORD_HASH = SD + "password-hash"
    const val EXT_PAGE_ENTRY = SD + "page-access-entry"
    const val EXT_APPLIES_TO_ROLE = SD + "applies-to-role"
    const val EXT_FLAG_OBSERVATION = SD + "flag-observation"
    const val EXT_TASK_ROLE = SD + "review-role"

    const val CHECKIN_QUESTIONNAIRE_ID = "daily-checkin"
    const val CHECKIN_URL = "https://pattacare.app/fhir/Questionnaire/daily-checkin"
}

object Loinc {
    const val HEART_RATE = "8867-4"
    const val SPO2 = "59408-5"
    const val SYSTOLIC = "8480-6"
    const val DIASTOLIC = "8462-4"
    const val BP_PANEL = "85354-9"
    const val TEMPERATURE = "8310-5"
    const val GLUCOSE = "2339-0"
    const val WEIGHT = "29463-7"
}

/** User roles. The code is stored in PractitionerRole.code (patients have the implicit "patient" role). */
enum class Role(val code: String) {
    TENANT_ADMIN("tenant-admin"),
    HOSPITAL_ADMIN("hospital-admin"),
    NURSE("nurse"),
    SURGEON("surgeon"),
    PATIENT("patient");

    companion object {
        fun fromCode(code: String?): Role? = entries.firstOrNull { it.code == code }
    }
}

/** FHIR dateTime / instant helpers. Always second precision with an offset, e.g. 2026-11-27T09:00:00+05:30. */
object FhirTime {
    private val DATE_TIME = DateTimeFormatter.ISO_OFFSET_DATE_TIME

    fun format(instant: Instant, zone: ZoneId): String =
        OffsetDateTime.ofInstant(instant.truncatedTo(ChronoUnit.SECONDS), zone).format(DATE_TIME)

    fun parse(value: String?): Instant? = try {
        when {
            value == null -> null
            value.length == 10 -> LocalDate.parse(value).atStartOfDay(ZoneId.systemDefault()).toInstant()
            else -> OffsetDateTime.parse(value).toInstant()
        }
    } catch (_: Exception) {
        null
    }
}
