package com.pattacare.app.domain

import com.pattacare.app.fhir.Codes
import com.pattacare.app.fhir.Loinc
import com.pattacare.app.fhir.Role
import com.pattacare.app.fhir.datatypes.CodeableConcept
import com.pattacare.app.fhir.datatypes.Coding
import com.pattacare.app.fhir.datatypes.Expression
import com.pattacare.app.fhir.datatypes.Quantity
import com.pattacare.app.fhir.datatypes.Range
import com.pattacare.app.fhir.resources.ActionCondition
import com.pattacare.app.fhir.resources.ActionParticipant
import com.pattacare.app.fhir.resources.GoalTarget
import com.pattacare.app.fhir.resources.Observation
import com.pattacare.app.fhir.resources.PlanAction
import com.pattacare.app.fhir.resources.PlanDefinition
import com.pattacare.app.fhir.resources.PlanGoal

/** Metrics a rule can watch (BP is split into systolic / diastolic). */
enum class RuleMetric(val loinc: String, val label: String, val unit: String) {
    SPO2(Loinc.SPO2, "SpO₂", "%"),
    HEART_RATE(Loinc.HEART_RATE, "Heart rate", "/min"),
    TEMPERATURE(Loinc.TEMPERATURE, "Temperature", "°C"),
    SYSTOLIC(Loinc.SYSTOLIC, "Systolic BP", "mmHg"),
    DIASTOLIC(Loinc.DIASTOLIC, "Diastolic BP", "mmHg"),
    GLUCOSE(Loinc.GLUCOSE, "Glucose", "mg/dL"),
    WEIGHT(Loinc.WEIGHT, "Weight", "kg");

    companion object {
        fun fromLoinc(code: String?): RuleMetric? = entries.firstOrNull { it.loinc == code }
    }
}

enum class Operator(val symbol: String) { LESS_THAN("<"), GREATER_THAN(">") }

/** A threshold rule, stored as a PlanDefinition. */
data class Rule(
    val id: String,
    val metric: RuleMetric,
    val operator: Operator,
    val threshold: Double,
    val reviewRole: Role,
    val active: Boolean,
) {
    fun label(): String = "${metric.label} ${operator.symbol} ${fmt(threshold)}"
}

/** A reading that broke a rule: the repository turns it into a Flag and a review Task. */
data class Breach(val rule: Rule, val value: Double) {
    fun text(): String = "${rule.metric.label} ${fmt(value)} ${rule.metric.unit} " +
        (if (rule.operator == Operator.LESS_THAN) "below" else "above") + " ${fmt(rule.threshold)}"
}

internal fun fmt(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

object RuleEngine {

    /** All (loinc, value) pairs in an Observation, including BP components. */
    fun values(obs: Observation): List<Pair<String, Double>> {
        val list = mutableListOf<Pair<String, Double>>()
        val main = obs.code.firstCode()
        obs.valueQuantity?.value?.let { v -> if (main != null) list += main to v }
        obs.component.orEmpty().forEach { c ->
            val code = c.code.firstCode()
            val v = c.valueQuantity?.value
            if (code != null && v != null) list += code to v
        }
        return list
    }

    fun breaches(obs: Observation, rules: List<Rule>): List<Breach> {
        val vals = values(obs)
        return rules.filter { it.active }.mapNotNull { rule ->
            vals.firstOrNull { it.first == rule.metric.loinc }?.second?.let { v ->
                val broken = when (rule.operator) {
                    Operator.LESS_THAN -> v < rule.threshold
                    Operator.GREATER_THAN -> v > rule.threshold
                }
                if (broken) Breach(rule, v) else null
            }
        }
    }

    fun toPlanDefinition(rule: Rule, hospitalName: String?): PlanDefinition {
        val q = Quantity(value = rule.threshold, unit = rule.metric.unit)
        val range = if (rule.operator == Operator.LESS_THAN) Range(low = q) else Range(high = q)
        return PlanDefinition(
            id = rule.id,
            title = rule.label(),
            type = CodeableConcept(coding = listOf(Coding(Codes.PLAN_TYPE_SYSTEM, "eca-rule", "ECA Rule"))),
            status = if (rule.active) "active" else "retired",
            publisher = hospitalName,
            goal = listOf(
                PlanGoal(
                    description = CodeableConcept(text = rule.label()),
                    target = listOf(
                        GoalTarget(
                            measure = CodeableConcept(coding = listOf(Coding(Codes.LOINC, rule.metric.loinc, rule.metric.label))),
                            detailRange = range,
                        ),
                    ),
                ),
            ),
            action = listOf(
                PlanAction(
                    title = "Create ${rule.reviewRole.code} review",
                    condition = listOf(
                        ActionCondition(
                            expression = Expression(
                                language = "text/fhirpath",
                                expression = "Observation.value ${rule.operator.symbol} ${fmt(rule.threshold)}",
                            ),
                        ),
                    ),
                    participant = listOf(
                        ActionParticipant(role = CodeableConcept(coding = listOf(Coding(Codes.ROLE_SYSTEM, rule.reviewRole.code)))),
                    ),
                ),
            ),
        )
    }

    fun fromPlanDefinition(pd: PlanDefinition): Rule? {
        val target = pd.goal?.firstOrNull()?.target?.firstOrNull() ?: return null
        val metric = RuleMetric.fromLoinc(target.measure?.firstCode()) ?: return null
        val low = target.detailRange?.low?.value
        val high = target.detailRange?.high?.value
        val (op, value) = when {
            low != null -> Operator.LESS_THAN to low
            high != null -> Operator.GREATER_THAN to high
            else -> return null
        }
        val role = Role.fromCode(pd.action?.firstOrNull()?.participant?.firstOrNull()?.role?.firstCode()) ?: Role.NURSE
        return Rule(pd.id, metric, op, value, role, pd.status == "active")
    }
}
