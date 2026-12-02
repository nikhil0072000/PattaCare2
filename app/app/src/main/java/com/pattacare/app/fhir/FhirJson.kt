package com.pattacare.app.fhir

import com.pattacare.app.fhir.resources.Resource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * JSON settings for FHIR R4. encodeDefaults is ON so required fields that have a Kotlin default
 * (for example status = "final") are always written; explicitNulls is OFF so empty fields are left out.
 */
val FhirJson: Json = Json {
    classDiscriminator = "resourceType"
    explicitNulls = false
    ignoreUnknownKeys = true
    encodeDefaults = true
}

val FhirJsonPretty: Json = Json(FhirJson) { prettyPrint = true }

fun Resource.toJson(): String = FhirJson.encodeToString(Resource.serializer(), this)

fun Resource.toJsonObject(): JsonObject = FhirJson.encodeToJsonElement(Resource.serializer(), this).jsonObject

fun resourceFromJson(json: String): Resource = FhirJson.decodeFromString(Resource.serializer(), json)

/** The FHIR resourceType name of this resource, e.g. "Observation". */
val Resource.resourceType: String
    get() = when (this) {
        is com.pattacare.app.fhir.resources.Organization -> "Organization"
        is com.pattacare.app.fhir.resources.Practitioner -> "Practitioner"
        is com.pattacare.app.fhir.resources.PractitionerRole -> "PractitionerRole"
        is com.pattacare.app.fhir.resources.Patient -> "Patient"
        is com.pattacare.app.fhir.resources.CareTeam -> "CareTeam"
        is com.pattacare.app.fhir.resources.Device -> "Device"
        is com.pattacare.app.fhir.resources.Observation -> "Observation"
        is com.pattacare.app.fhir.resources.Questionnaire -> "Questionnaire"
        is com.pattacare.app.fhir.resources.QuestionnaireResponse -> "QuestionnaireResponse"
        is com.pattacare.app.fhir.resources.Medication -> "Medication"
        is com.pattacare.app.fhir.resources.MedicationRequest -> "MedicationRequest"
        is com.pattacare.app.fhir.resources.MedicationAdministration -> "MedicationAdministration"
        is com.pattacare.app.fhir.resources.Communication -> "Communication"
        is com.pattacare.app.fhir.resources.PlanDefinition -> "PlanDefinition"
        is com.pattacare.app.fhir.resources.Flag -> "Flag"
        is com.pattacare.app.fhir.resources.Task -> "Task"
        is com.pattacare.app.fhir.resources.AuditEvent -> "AuditEvent"
        is com.pattacare.app.fhir.resources.Basic -> "Basic"
    }

/** All resource type names, in a stable order (used by the All Resources browser). */
val ALL_RESOURCE_TYPES: List<String> = listOf(
    "Organization",
    "Practitioner",
    "PractitionerRole",
    "Patient",
    "CareTeam",
    "Device",
    "Observation",
    "Questionnaire",
    "QuestionnaireResponse",
    "Medication",
    "MedicationRequest",
    "MedicationAdministration",
    "Communication",
    "PlanDefinition",
    "Flag",
    "Task",
    "AuditEvent",
    "Basic",
)
