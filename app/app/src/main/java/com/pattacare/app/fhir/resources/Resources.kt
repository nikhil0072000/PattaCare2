package com.pattacare.app.fhir.resources

import com.pattacare.app.fhir.datatypes.CodeableConcept
import com.pattacare.app.fhir.datatypes.Coding
import com.pattacare.app.fhir.datatypes.ContactPoint
import com.pattacare.app.fhir.datatypes.Dosage
import com.pattacare.app.fhir.datatypes.Expression
import com.pattacare.app.fhir.datatypes.Extension
import com.pattacare.app.fhir.datatypes.HumanName
import com.pattacare.app.fhir.datatypes.Identifier
import com.pattacare.app.fhir.datatypes.Meta
import com.pattacare.app.fhir.datatypes.Period
import com.pattacare.app.fhir.datatypes.Quantity
import com.pattacare.app.fhir.datatypes.Range
import com.pattacare.app.fhir.datatypes.Reference
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The 18 FHIR R4 resource types PattaCare stores. JSON uses "resourceType" as the class
 * discriminator (see FhirJson). Only fields the app needs are modelled.
 */
@Serializable
sealed class Resource {
    abstract val id: String
    abstract val meta: Meta?
}

@Serializable
@SerialName("Organization")
data class Organization(
    override val id: String,
    override val meta: Meta? = null,
    val active: Boolean? = true,
    val type: List<CodeableConcept>? = null,
    val name: String? = null,
    val partOf: Reference? = null,
) : Resource()

@Serializable
@SerialName("Practitioner")
data class Practitioner(
    override val id: String,
    override val meta: Meta? = null,
    val extension: List<Extension>? = null,
    val active: Boolean? = true,
    val name: List<HumanName>? = null,
    val telecom: List<ContactPoint>? = null,
) : Resource()

@Serializable
@SerialName("PractitionerRole")
data class PractitionerRole(
    override val id: String,
    override val meta: Meta? = null,
    val active: Boolean? = true,
    val practitioner: Reference? = null,
    val organization: Reference? = null,
    val code: List<CodeableConcept>? = null,
) : Resource()

@Serializable
@SerialName("Patient")
data class Patient(
    override val id: String,
    override val meta: Meta? = null,
    val extension: List<Extension>? = null,
    val active: Boolean? = true,
    val name: List<HumanName>? = null,
    val telecom: List<ContactPoint>? = null,
    val gender: String? = null,
    val birthDate: String? = null,
    val managingOrganization: Reference? = null,
) : Resource()

@Serializable
data class CareTeamParticipant(
    val role: List<CodeableConcept>? = null,
    val member: Reference? = null,
)

@Serializable
@SerialName("CareTeam")
data class CareTeam(
    override val id: String,
    override val meta: Meta? = null,
    val status: String? = "active",
    val name: String? = null,
    val subject: Reference? = null,
    val participant: List<CareTeamParticipant>? = null,
    val managingOrganization: List<Reference>? = null,
) : Resource()

@Serializable
data class DeviceName(
    val name: String,
    val type: String = "user-friendly-name",
)

@Serializable
@SerialName("Device")
data class Device(
    override val id: String,
    override val meta: Meta? = null,
    val status: String? = "active",
    val deviceName: List<DeviceName>? = null,
    val type: CodeableConcept? = null,
    val patient: Reference? = null,
) : Resource()

@Serializable
data class ObservationComponent(
    val code: CodeableConcept,
    val valueQuantity: Quantity? = null,
    val interpretation: List<CodeableConcept>? = null,
)

@Serializable
@SerialName("Observation")
data class Observation(
    override val id: String,
    override val meta: Meta? = null,
    val status: String = "final",
    val category: List<CodeableConcept>? = null,
    val code: CodeableConcept,
    val subject: Reference? = null,
    val effectiveDateTime: String? = null,
    val performer: List<Reference>? = null,
    val valueQuantity: Quantity? = null,
    val interpretation: List<CodeableConcept>? = null,
    val device: Reference? = null,
    val component: List<ObservationComponent>? = null,
) : Resource()

@Serializable
data class AnswerOption(
    val valueCoding: Coding? = null,
)

@Serializable
data class QuestionnaireItem(
    val linkId: String,
    val text: String? = null,
    val type: String,
    val required: Boolean? = null,
    val answerOption: List<AnswerOption>? = null,
)

@Serializable
@SerialName("Questionnaire")
data class Questionnaire(
    override val id: String,
    override val meta: Meta? = null,
    val url: String? = null,
    val name: String? = null,
    val title: String? = null,
    val status: String = "active",
    val item: List<QuestionnaireItem>? = null,
) : Resource()

@Serializable
data class QrAnswer(
    val valueBoolean: Boolean? = null,
    val valueInteger: Int? = null,
    val valueString: String? = null,
    val valueCoding: Coding? = null,
)

@Serializable
data class QrItem(
    val linkId: String,
    val text: String? = null,
    val answer: List<QrAnswer>? = null,
)

@Serializable
@SerialName("QuestionnaireResponse")
data class QuestionnaireResponse(
    override val id: String,
    override val meta: Meta? = null,
    val questionnaire: String? = null,
    val status: String = "completed",
    val subject: Reference? = null,
    val authored: String? = null,
    val author: Reference? = null,
    val item: List<QrItem>? = null,
) : Resource()

@Serializable
@SerialName("Medication")
data class Medication(
    override val id: String,
    override val meta: Meta? = null,
    val code: CodeableConcept? = null,
) : Resource()

@Serializable
@SerialName("MedicationRequest")
data class MedicationRequest(
    override val id: String,
    override val meta: Meta? = null,
    val status: String = "active",
    val intent: String = "order",
    val medicationReference: Reference,
    val subject: Reference,
    val authoredOn: String? = null,
    val requester: Reference? = null,
    val dosageInstruction: List<Dosage>? = null,
) : Resource()

@Serializable
@SerialName("MedicationAdministration")
data class MedicationAdministration(
    override val id: String,
    override val meta: Meta? = null,
    val identifier: List<Identifier>? = null,
    val status: String,
    val medicationReference: Reference,
    val subject: Reference,
    val effectiveDateTime: String,
    val request: Reference? = null,
) : Resource()

@Serializable
data class CommunicationPayload(
    val contentString: String? = null,
)

@Serializable
@SerialName("Communication")
data class Communication(
    override val id: String,
    override val meta: Meta? = null,
    val status: String = "completed",
    val subject: Reference? = null,
    val about: List<Reference>? = null,
    val sent: String? = null,
    val sender: Reference? = null,
    val payload: List<CommunicationPayload>? = null,
) : Resource()

@Serializable
data class GoalTarget(
    val measure: CodeableConcept? = null,
    val detailRange: Range? = null,
)

@Serializable
data class PlanGoal(
    val description: CodeableConcept,
    val target: List<GoalTarget>? = null,
)

@Serializable
data class ActionParticipant(
    val type: String = "practitioner",
    val role: CodeableConcept? = null,
)

@Serializable
data class ActionCondition(
    val kind: String = "applicability",
    val expression: Expression? = null,
)

@Serializable
data class PlanAction(
    val title: String? = null,
    val condition: List<ActionCondition>? = null,
    val participant: List<ActionParticipant>? = null,
)

@Serializable
@SerialName("PlanDefinition")
data class PlanDefinition(
    override val id: String,
    override val meta: Meta? = null,
    val title: String? = null,
    val type: CodeableConcept? = null,
    val status: String = "active",
    val publisher: String? = null,
    val goal: List<PlanGoal>? = null,
    val action: List<PlanAction>? = null,
) : Resource()

@Serializable
@SerialName("Flag")
data class Flag(
    override val id: String,
    override val meta: Meta? = null,
    val extension: List<Extension>? = null,
    val status: String = "active",
    val code: CodeableConcept,
    val subject: Reference,
    val period: Period? = null,
    val author: Reference? = null,
) : Resource()

@Serializable
@SerialName("Task")
data class Task(
    override val id: String,
    override val meta: Meta? = null,
    val status: String = "requested",
    val intent: String = "order",
    val description: String? = null,
    val focus: Reference? = null,
    @SerialName("for") val forPatient: Reference? = null,
    val authoredOn: String? = null,
    val lastModified: String? = null,
    val performerType: List<CodeableConcept>? = null,
    val owner: Reference? = null,
) : Resource()

@Serializable
data class AuditAgent(
    val who: Reference? = null,
    val requestor: Boolean = true,
)

@Serializable
data class AuditSource(
    val observer: Reference,
)

@Serializable
data class AuditEntity(
    val what: Reference? = null,
)

@Serializable
@SerialName("AuditEvent")
data class AuditEvent(
    override val id: String,
    override val meta: Meta? = null,
    val type: Coding,
    val subtype: List<Coding>? = null,
    val action: String? = null,
    val recorded: String,
    val outcome: String? = null,
    val agent: List<AuditAgent>,
    val source: AuditSource,
    val entity: List<AuditEntity>? = null,
) : Resource()

@Serializable
@SerialName("Basic")
data class Basic(
    override val id: String,
    override val meta: Meta? = null,
    val extension: List<Extension>? = null,
    val code: CodeableConcept,
    val subject: Reference? = null,
    val author: Reference? = null,
) : Resource()
