package com.pattacare.app.domain

import com.pattacare.app.fhir.Role

/** Every page that page access can control. `key` is stored in the Basic resource. */
enum class Page(val key: String) {
    HOSPITALS("hospitals"),
    DASHBOARD("dashboard"),
    PATIENTS("patients"),
    STAFF("staff"),
    MESSAGES("messages"),
    REVIEWS("reviews"),
    PAGE_ACCESS("page-access"),
    RULES("rules"),
    ANALYTICS("analytics"),
    REPORTS("reports"),
    ALL_RESOURCES("all-resources"),
    TODAY("today"),
    READINGS("readings"),
    CHECKIN("checkin"),
    MEDICINES("medicines"),
    SETTINGS("settings");

    companion object {
        fun fromKey(key: String?): Page? = entries.firstOrNull { it.key == key }
    }
}

/**
 * Decides which pages a user may open.
 * Resolution: per-user setting -> role setting -> built-in default.
 * Locked on: Settings for everyone, Page Access for Hospital Admin (no lock-out).
 */
object PageAccessPolicy {

    /** Pages each role can have at all, in menu order. */
    fun candidates(role: Role): List<Page> = when (role) {
        Role.TENANT_ADMIN -> listOf(Page.HOSPITALS, Page.SETTINGS)
        Role.HOSPITAL_ADMIN -> listOf(
            Page.DASHBOARD, Page.PATIENTS, Page.STAFF, Page.MESSAGES, Page.REVIEWS, Page.PAGE_ACCESS,
            Page.RULES, Page.ANALYTICS, Page.REPORTS, Page.ALL_RESOURCES, Page.SETTINGS,
        )
        Role.NURSE, Role.SURGEON -> listOf(
            Page.DASHBOARD, Page.PATIENTS, Page.MESSAGES, Page.REVIEWS, Page.ANALYTICS, Page.SETTINGS,
        )
        Role.PATIENT -> listOf(Page.TODAY, Page.READINGS, Page.CHECKIN, Page.MEDICINES, Page.SETTINGS)
    }

    /** Built-in default when nothing is stored. */
    fun defaultOn(role: Role, page: Page): Boolean = when (role) {
        Role.NURSE, Role.SURGEON -> page != Page.ANALYTICS
        else -> true
    } && page in candidates(role)

    fun isLocked(role: Role, page: Page): Boolean =
        page == Page.SETTINGS || (role == Role.HOSPITAL_ADMIN && page == Page.PAGE_ACCESS) || role == Role.TENANT_ADMIN

    /** Roles a Hospital Admin can configure. */
    val configurableRoles = listOf(Role.HOSPITAL_ADMIN, Role.NURSE, Role.SURGEON, Role.PATIENT)

    fun isAllowed(
        role: Role,
        page: Page,
        roleSettings: Map<Page, Boolean>,
        userSettings: Map<Page, Boolean>,
    ): Boolean {
        if (page !in candidates(role)) return false
        if (isLocked(role, page)) return true
        return userSettings[page] ?: roleSettings[page] ?: defaultOn(role, page)
    }

    fun allowedPages(
        role: Role,
        roleSettings: Map<Page, Boolean>,
        userSettings: Map<Page, Boolean>,
    ): List<Page> = candidates(role).filter { isAllowed(role, it, roleSettings, userSettings) }

    fun homePage(allowed: List<Page>): Page = allowed.firstOrNull() ?: Page.SETTINGS
}
