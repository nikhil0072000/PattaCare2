package com.pattacare.app.domain

import com.pattacare.app.fhir.Loinc
import kotlin.math.roundToInt
import kotlin.random.Random

/** A vital sign the app can record. BP has two values (systolic / diastolic). */
enum class Metric(
    val key: String,
    val loinc: String,
    val unit: String,
    val ucum: String,
    val display: String,
    val min: Double,
    val max: Double,
    val normalLow: Double?,
    val normalHigh: Double?,
) {
    SPO2("spo2", Loinc.SPO2, "%", "%", "Oxygen saturation", 50.0, 100.0, 92.0, null),
    HEART_RATE("hr", Loinc.HEART_RATE, "beats/min", "/min", "Heart rate", 20.0, 250.0, 50.0, 120.0),
    BLOOD_PRESSURE("bp", Loinc.BP_PANEL, "mmHg", "mm[Hg]", "Blood pressure", 40.0, 260.0, 90.0, 160.0),
    TEMPERATURE("temp", Loinc.TEMPERATURE, "°C", "Cel", "Body temperature", 30.0, 45.0, 35.0, 38.0),
    GLUCOSE("glucose", Loinc.GLUCOSE, "mg/dL", "mg/dL", "Glucose", 20.0, 600.0, 70.0, 180.0),
    WEIGHT("weight", Loinc.WEIGHT, "kg", "kg", "Body weight", 1.0, 400.0, null, null);

    companion object {
        fun fromLoinc(code: String?): Metric? = entries.firstOrNull { it.loinc == code }
        fun fromKey(key: String?): Metric? = entries.firstOrNull { it.key == key }

        /** BP diastolic input range. */
        const val DIASTOLIC_MIN = 20.0
        const val DIASTOLIC_MAX = 200.0
    }
}

/** Simulated devices and the metric each one measures. */
enum class DeviceKind(val code: String, val display: String, val metric: Metric) {
    PULSE_OXIMETER("pulse-oximeter", "Pulse oximeter", Metric.SPO2),
    BP_CUFF("bp-cuff", "BP cuff", Metric.BLOOD_PRESSURE),
    THERMOMETER("thermometer", "Thermometer", Metric.TEMPERATURE),
    GLUCOMETER("glucometer", "Glucometer", Metric.GLUCOSE),
    SCALE("scale", "Scale", Metric.WEIGHT);

    companion object {
        fun fromCode(code: String?): DeviceKind? = entries.firstOrNull { it.code == code }
    }
}

/** One measured value. For BP, value = systolic and value2 = diastolic. For the oximeter, value2 = heart rate. */
data class Reading(val metric: Metric, val value: Double, val value2: Double? = null)

sealed interface ValidationResult {
    data object Ok : ValidationResult
    data object Missing : ValidationResult
    data class OutOfRange(val metric: Metric, val min: Double, val max: Double) : ValidationResult
}

/** Safe input ranges for manual entry (e.g. SpO2 must be 50–100). */
object ReadingValidator {
    fun validate(metric: Metric, value: Double?, value2: Double? = null): ValidationResult {
        if (value == null) return ValidationResult.Missing
        if (value.isNaN() || value < metric.min || value > metric.max) {
            return ValidationResult.OutOfRange(metric, metric.min, metric.max)
        }
        if (metric == Metric.BLOOD_PRESSURE) {
            if (value2 == null) return ValidationResult.Missing
            if (value2 < Metric.DIASTOLIC_MIN || value2 > Metric.DIASTOLIC_MAX || value2 >= value) {
                return ValidationResult.OutOfRange(metric, Metric.DIASTOLIC_MIN, Metric.DIASTOLIC_MAX)
            }
        }
        return ValidationResult.Ok
    }

    /** "High" / "Low" / null for display (never colour alone). */
    fun interpretation(metric: Metric, value: Double): String? {
        val low = metric.normalLow
        val high = metric.normalHigh
        return when {
            low != null && value < low -> "L"
            high != null && value > high -> "H"
            else -> null
        }
    }
}

/** Produces realistic readings for the simulated devices. Seeded Random makes tests repeatable. */
class DeviceSimulator(private val random: Random = Random.Default) {
    fun read(kind: DeviceKind): Reading = when (kind) {
        DeviceKind.PULSE_OXIMETER -> Reading(Metric.SPO2, between(93, 99).toDouble(), between(62, 98).toDouble())
        DeviceKind.BP_CUFF -> {
            val sys = between(108, 148)
            Reading(Metric.BLOOD_PRESSURE, sys.toDouble(), between(68, minOf(95, sys - 20)).toDouble())
        }
        DeviceKind.THERMOMETER -> Reading(Metric.TEMPERATURE, oneDecimal(36.2 + random.nextDouble() * 1.3))
        DeviceKind.GLUCOMETER -> Reading(Metric.GLUCOSE, between(85, 165).toDouble())
        DeviceKind.SCALE -> Reading(Metric.WEIGHT, oneDecimal(55.0 + random.nextDouble() * 35.0))
    }

    private fun between(lo: Int, hi: Int) = random.nextInt(lo, hi + 1)
    private fun oneDecimal(v: Double) = (v * 10).roundToInt() / 10.0
}
