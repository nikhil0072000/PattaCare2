package com.pattacare.app.domain

import com.pattacare.app.fhir.Role
import com.pattacare.app.fhir.resources.CareTeam
import com.pattacare.app.fhir.resources.Patient

/**
 * "My patients": Hospital Admin -> patients of the own hospital; Nurse/Surgeon -> patients of an active
 * CareTeam with them as participant; Patient -> self only; Tenant Admin -> none.
 */
object PatientAccessPolicy {

    fun visiblePatients(user: CurrentUser, patients: List<Patient>, careTeams: List<CareTeam>): List<Patient> =
        when (user.role) {
            Role.HOSPITAL_ADMIN -> patients.filter { it.managingOrganization?.id() == user.hospitalId }
            Role.NURSE, Role.SURGEON -> {
                val mine = careTeams
                    .filter { it.status == "active" && it.participant.orEmpty().any { p -> p.member?.reference == user.ref } }
                    .mapNotNull { it.subject?.id() }
                    .toSet()
                patients.filter { it.id in mine && it.managingOrganization?.id() == user.hospitalId }
            }
            Role.PATIENT -> patients.filter { it.id == user.id }
            Role.TENANT_ADMIN -> emptyList()
        }

    fun canSee(user: CurrentUser, patientId: String, patients: List<Patient>, careTeams: List<CareTeam>): Boolean =
        visiblePatients(user, patients, careTeams).any { it.id == patientId }

    /** Members of the patient's active care teams (Practitioner refs). */
    fun careTeamMembers(patientId: String, careTeams: List<CareTeam>): Set<String> =
        careTeams.filter { it.status == "active" && it.subject?.id() == patientId }
            .flatMap { it.participant.orEmpty() }
            .mapNotNull { it.member?.reference }
            .toSet()
}
