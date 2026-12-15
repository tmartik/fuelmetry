package org.tmar.fuelmetry.statistics

import org.json.JSONObject
import org.tmar.fuelmetry.data.database.entity.EventEntity

data class OdometerReading(
    val eventId: Long,
    val vehicleId: Long?,
    val timestamp: Long,
    val distanceKm: Double,
    val fuelLevel: Double?
) {

    companion object {

        fun fromEvent(
            event: EventEntity
        ): OdometerReading? {

            val data = event.parsedData ?: return null

            return runCatching {

                val json = JSONObject(data)

                val odometer = json.optDouble("odometer")

                if (!odometer.isFinite() || odometer < 0) {
                    return null
                }

                val distanceKm = when (
                    json.optString("unit")
                ) {
                    "km" -> odometer
                    "mi" -> odometer * 1.609344
                    else -> return null
                }

                if (!distanceKm.isFinite()) {
                    return null
                }

                val fuelLevel = json
                    .optDouble("fuel_level")
                    .takeIf {
                        it in 0.0..100.0
                    }

                OdometerReading(
                    eventId = event.id,
                    vehicleId = event.vehicleId,
                    timestamp = event.capturedAt,
                    distanceKm = distanceKm,
                    fuelLevel = fuelLevel
                )

            }.getOrNull()
        }
    }
}