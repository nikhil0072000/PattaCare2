package com.pattacare.app.data.store

import com.pattacare.app.data.local.ResourceDao
import com.pattacare.app.data.local.ResourceEntity
import com.pattacare.app.fhir.Codes
import com.pattacare.app.fhir.FhirJson
import com.pattacare.app.fhir.FhirTime
import com.pattacare.app.fhir.datatypes.Meta
import com.pattacare.app.fhir.resourceFromJson
import com.pattacare.app.fhir.resourceType
import com.pattacare.app.fhir.resources.AuditEvent
import com.pattacare.app.fhir.resources.Basic
import com.pattacare.app.fhir.resources.CareTeam
import com.pattacare.app.fhir.resources.Communication
import com.pattacare.app.fhir.resources.Device
import com.pattacare.app.fhir.resources.Flag
import com.pattacare.app.fhir.resources.Medication
import com.pattacare.app.fhir.resources.MedicationAdministration
import com.pattacare.app.fhir.resources.MedicationRequest
import com.pattacare.app.fhir.resources.Observation
import com.pattacare.app.fhir.resources.Organization
import com.pattacare.app.fhir.resources.Patient
import com.pattacare.app.fhir.resources.PlanDefinition
import com.pattacare.app.fhir.resources.Practitioner
import com.pattacare.app.fhir.resources.PractitionerRole
import com.pattacare.app.fhir.resources.Questionnaire
import com.pattacare.app.fhir.resources.QuestionnaireResponse
import com.pattacare.app.fhir.resources.Resource
import com.pattacare.app.fhir.resources.Task
import com.pattacare.app.fhir.toJsonObject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.time.Clock
import java.util.concurrent.atomic.AtomicLong

/**
 * Generic FHIR resource store on top of the single Room table.
 * Sets meta.versionId / meta.lastUpdated on every write and derives the index columns.
 */
class FhirStore(private val dao: ResourceDao, private val clock: Clock) {

    private val lastStamp = AtomicLong(0)

    private fun nextStamp(): Long {
        val now = clock.millis()
        return lastStamp.updateAndGet { prev -> maxOf(now, prev + 1) }
    }

    suspend fun put(resource: Resource): Resource {
        val entity = toEntity(resource, dao.get(resource.resourceType, resource.id))
        dao.upsert(entity)
        return resourceFromJson(entity.json)
    }

    suspend fun putAll(resources: List<Resource>) {
        dao.upsertAll(resources.map { toEntity(it, null) })
    }

    suspend fun get(type: String, id: String): Resource? = dao.get(type, id)?.let { resourceFromJson(it.json) }

    suspend fun getJson(type: String, id: String): String? = dao.get(type, id)?.json

    suspend inline fun <reified T : Resource> get(id: String): T? = get(typeName<T>(), id) as? T

    suspend fun all(type: String): List<Resource> = dao.byType(type).map { resourceFromJson(it.json) }

    suspend inline fun <reified T : Resource> list(): List<T> = all(typeName<T>()).filterIsInstance<T>()

    suspend inline fun <reified T : Resource> forPatient(patientId: String): List<T> =
        byPatient(typeName<T>(), patientId).filterIsInstance<T>()

    suspend fun byPatient(type: String, patientId: String): List<Resource> =
        dao.byPatient(type, patientId).map { resourceFromJson(it.json) }

    suspend fun bySearchKey(type: String, key: String): List<Resource> =
        dao.bySearchKey(type, key).map { resourceFromJson(it.json) }

    suspend fun byCode(type: String, code: String): List<Resource> =
        dao.byCode(type, code).map { resourceFromJson(it.json) }

    suspend fun counts(): Map<String, Int> = dao.counts().associate { it.type to it.count }

    suspend fun count(type: String): Int = dao.count(type)

    suspend fun delete(type: String, id: String) = dao.delete(type, id)

    /** Emits a new value after every write, so screens can recompute what they show. */
    fun changes(): Flow<Unit> = dao.observeVersion().map { }

    private fun toEntity(resource: Resource, existing: ResourceEntity?): ResourceEntity {
        val stamp = nextStamp()
        val previousVersion = existing?.let {
            FhirJson.parseToJsonElement(it.json).jsonObject["meta"]?.jsonObject?.get("versionId")
                ?.jsonPrimitive?.content?.toIntOrNull()
        } ?: 0
        val meta = Meta(
            versionId = (previousVersion + 1).toString(),
            lastUpdated = FhirTime.format(java.time.Instant.ofEpochMilli(stamp), clock.zone),
        )
        val obj = resource.toJsonObject()
        val withMeta = buildJsonObject {
            obj.forEach { (k, v) -> if (k != "meta") put(k, v) }
            put("meta", FhirJson.encodeToJsonElement(Meta.serializer(), meta))
        }
        val type = resource.resourceType
        val idx = indexOf(resource)
        return ResourceEntity(
            type = type,
            id = resource.id,
            json = reorder(withMeta).toString(),
            patientId = idx.patientId,
            code = idx.code,
            status = idx.status,
            dateMillis = idx.dateMillis,
            searchKey = idx.searchKey,
            lastUpdated = stamp,
        )
    }

    /** Puts resourceType, id and meta first so the JSON reads naturally. */
    private fun reorder(obj: JsonObject): JsonObject = buildJsonObject {
        listOf("resourceType", "id", "meta").forEach { k -> obj[k]?.let { put(k, it) } }
        obj.forEach { (k, v) -> if (k !in setOf("resourceType", "id", "meta")) put(k, v) }
    }

    private data class Index(
        val patientId: String? = null,
        val code: String? = null,
        val status: String? = null,
        val dateMillis: Long? = null,
        val searchKey: String? = null,
    )

    private fun millis(v: String?): Long? = FhirTime.parse(v)?.toEpochMilli()

    private fun indexOf(r: Resource): Index = when (r) {
        is Organization -> Index(code = r.type?.firstOrNull()?.firstCode(), status = r.active.toString(), searchKey = r.partOf?.id())
        is Practitioner -> Index(
            status = r.active.toString(),
            searchKey = r.telecom?.firstOrNull { it.system == Codes.EMAIL }?.value?.lowercase(),
        )
        is PractitionerRole -> Index(
            code = r.code?.firstOrNull()?.firstCode(),
            status = r.active.toString(),
            searchKey = r.practitioner?.id(),
        )
        is Patient -> Index(
            patientId = r.id,
            status = r.active.toString(),
            searchKey = r.telecom?.firstOrNull { it.system == Codes.EMAIL }?.value?.lowercase(),
        )
        is CareTeam -> Index(patientId = r.subject?.id(), status = r.status)
        is Device -> Index(patientId = r.patient?.id(), code = r.type?.firstCode(), status = r.status)
        is Observation -> Index(
            patientId = r.subject?.id(),
            code = r.code.firstCode(),
            status = r.status,
            dateMillis = millis(r.effectiveDateTime),
        )
        is Questionnaire -> Index(status = r.status, searchKey = r.url)
        is QuestionnaireResponse -> Index(patientId = r.subject?.id(), status = r.status, dateMillis = millis(r.authored))
        is Medication -> Index(code = r.code?.text)
        is MedicationRequest -> Index(patientId = r.subject.id(), status = r.status, dateMillis = millis(r.authoredOn))
        is MedicationAdministration -> Index(
            patientId = r.subject.id(),
            status = r.status,
            dateMillis = millis(r.effectiveDateTime),
            searchKey = r.identifier?.firstOrNull()?.value,
        )
        is Communication -> Index(patientId = r.subject?.id(), status = r.status, dateMillis = millis(r.sent))
        is PlanDefinition -> Index(code = r.goal?.firstOrNull()?.target?.firstOrNull()?.measure?.firstCode(), status = r.status)
        is Flag -> Index(patientId = r.subject.id(), status = r.status, dateMillis = millis(r.period?.start))
        is Task -> Index(
            patientId = r.forPatient?.id(),
            code = r.performerType?.firstOrNull()?.firstCode(),
            status = r.status,
            dateMillis = millis(r.authoredOn),
        )
        is AuditEvent -> Index(code = r.subtype?.firstOrNull()?.code, dateMillis = millis(r.recorded))
        is Basic -> Index(code = r.code.firstCode(), searchKey = r.subject?.reference)
    }

    companion object {
        inline fun <reified T : Resource> typeName(): String = T::class.simpleName!!
    }
}
