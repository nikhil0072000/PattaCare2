package com.pattacare.app.fhir.datatypes

import kotlinx.serialization.Serializable

/* FHIR R4 datatypes: only the fields PattaCare uses. Nulls are omitted from JSON. */

@Serializable
data class Meta(
    val versionId: String? = null,
    val lastUpdated: String? = null,
)

@Serializable
data class Coding(
    val system: String? = null,
    val code: String? = null,
    val display: String? = null,
)

@Serializable
data class CodeableConcept(
    val coding: List<Coding>? = null,
    val text: String? = null,
) {
    fun firstCode(): String? = coding?.firstOrNull()?.code
}

@Serializable
data class Reference(
    val reference: String? = null,
    val display: String? = null,
) {
    /** "Patient/pat-1" -> "pat-1" */
    fun id(): String? = reference?.substringAfter('/', missingDelimiterValue = "")?.ifEmpty { null }
    fun type(): String? = reference?.substringBefore('/')

    companion object {
        fun to(type: String, id: String, display: String? = null) = Reference("$type/$id", display)
    }
}

@Serializable
data class Identifier(
    val system: String? = null,
    val value: String? = null,
)

@Serializable
data class HumanName(
    val text: String? = null,
    val family: String? = null,
    val given: List<String>? = null,
)

@Serializable
data class ContactPoint(
    val system: String? = null,
    val value: String? = null,
)

@Serializable
data class Quantity(
    val value: Double? = null,
    val unit: String? = null,
    val system: String? = null,
    val code: String? = null,
)

@Serializable
data class Period(
    val start: String? = null,
    val end: String? = null,
)

@Serializable
data class Range(
    val low: Quantity? = null,
    val high: Quantity? = null,
)

@Serializable
data class Extension(
    val url: String,
    val valueString: String? = null,
    val valueCode: String? = null,
    val valueBoolean: Boolean? = null,
    val valueReference: Reference? = null,
    val extension: List<Extension>? = null,
)

@Serializable
data class TimingRepeat(
    val boundsPeriod: Period? = null,
    val frequency: Int? = null,
    val period: Double? = null,
    val periodUnit: String? = null,
    val timeOfDay: List<String>? = null,
)

@Serializable
data class Timing(
    val repeat: TimingRepeat? = null,
)

@Serializable
data class DoseAndRate(
    val doseQuantity: Quantity? = null,
)

@Serializable
data class Dosage(
    val text: String? = null,
    val timing: Timing? = null,
    val doseAndRate: List<DoseAndRate>? = null,
)

@Serializable
data class Expression(
    val language: String,
    val expression: String? = null,
)

fun List<Extension>?.find(url: String): Extension? = this?.firstOrNull { it.url == url }
