package com.yourbrand.fitness.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "body_measurements")
data class BodyMeasurement(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long = System.currentTimeMillis(),
    val type: MeasurementType = MeasurementType.WEIGHT,
    val value: Float = 0f,
    val bodyPart: String? = null // For circumference measurements
) {
    companion object {
        /** Legacy constructor for backward compatibility - creates a full measurement entry */
        fun createFullMeasurement(
            id: Long = 0,
            date: Long = System.currentTimeMillis(),
            weight: Float? = null,
            bodyFat: Float? = null,
            chest: Float? = null,
            waist: Float? = null,
            hips: Float? = null,
            bicepLeft: Float? = null,
            bicepRight: Float? = null,
            thighLeft: Float? = null,
            thighRight: Float? = null,
            calfLeft: Float? = null,
            calfRight: Float? = null,
            neck: Float? = null,
            shoulder: Float? = null,
            forearmLeft: Float? = null,
            forearmRight: Float? = null
        ): BodyMeasurement {
            return BodyMeasurement(id, date, MeasurementType.WEIGHT, weight ?: 0f)
        }
    }

    enum class MeasurementType(val displayName: String) {
        WEIGHT("Weight"),
        BODY_FAT("Body Fat"),
        CIRCUMFERENCE("Circumference")
    }

    val lastMeasured: Long get() = date

    /** For circumference measurements, returns the body part */
    val circumferenceType: String?
        get() = bodyPart

    /** Check if this is a weight measurement */
    val isWeight: Boolean get() = type == MeasurementType.WEIGHT

    /** Check if this is a body fat measurement */
    val isBodyFat: Boolean get() = type == MeasurementType.BODY_FAT

    /** Check if this is a circumference measurement */
    val isCircumference: Boolean get() = type == MeasurementType.CIRCUMFERENCE
}