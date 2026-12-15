package org.tmar.fuelmetry.statistics

import org.json.JSONObject
import org.tmar.fuelmetry.data.database.entity.EventEntity

data class RefuelingObservation(
    val eventId: Long,
    val vehicleId: Long?,
    val imageType: String,
    val capturedAt: Long,
    val purchaseTimestamp: String?,
    val latitude: Double?,
    val longitude: Double?,
    val fuel: String?,
    val amount: Double?,
    val pricePerLiter: Double?,
    val total: Double?,
    val currency: String?
) {

    companion object {

        fun fromEvent(
            event: EventEntity
        ): RefuelingObservation? {

            if (event.imageType !in setOf("pump", "receipt")) {
                return null
            }

            if (event.processingStatus != "COMPLETED") {
                return null
            }

            val data = event.parsedData ?: return null

            return runCatching {

                val json = JSONObject(data)

                RefuelingObservation(
                    eventId = event.id,
                    vehicleId = event.vehicleId,
                    imageType = event.imageType!!,
                    capturedAt = event.capturedAt,
                    purchaseTimestamp = readString(
                        json, "timestamp"
                    ),
                    latitude = event.latitude,
                    longitude = event.longitude,
                    fuel = readString(json, "fuel"),
                    amount = readNumber(json, "amount"),
                    pricePerLiter = readNumber(
                        json, "price_per_liter"
                    ),
                    total = readNumber(json, "total"),
                    currency = readString(json, "currency")
                )

            }.getOrNull()
        }

        private fun readString(
            json: JSONObject,
            key: String
        ): String? {

            return (json.opt(key) as? String)
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
        }

        private fun readNumber(
            json: JSONObject,
            key: String
        ): Double? {

            return json.optDouble(key)
                .takeIf {
                    it.isFinite() && it >= 0
                }
        }
    }
}