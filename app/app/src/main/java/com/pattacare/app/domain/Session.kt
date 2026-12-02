package com.pattacare.app.domain

import com.pattacare.app.fhir.Role

/**
 * The person using the app right now.
 * @param ref "Practitioner/<id>" or "Patient/<id>"
 * @param hospitalId hospital Organization id (null for the Tenant Admin)
 */
data class CurrentUser(
    val ref: String,
    val role: Role,
    val name: String,
    val hospitalId: String?,
    val email: String,
) {
    val id: String get() = ref.substringAfter('/')
    val isPatient: Boolean get() = role == Role.PATIENT
    val isStaff: Boolean get() = role == Role.NURSE || role == Role.SURGEON
    val isHospitalAdmin: Boolean get() = role == Role.HOSPITAL_ADMIN
}
