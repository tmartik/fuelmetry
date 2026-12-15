package org.tmar.fuelmetry.statistics

data class RefuelingTransaction(
    val vehicleId: Long?,
    val timestamp: Long,
    val purchaseTimestamp: String?,
    val latitude: Double?,
    val longitude: Double?,
    val fuel: String?,
    val amount: Double?,
    val pricePerLiter: Double?,
    val total: Double?,
    val currency: String?,
    val sourceEventIds: List<Long>,
    val hasReceipt: Boolean,
    val hasPump: Boolean,
    val priceConsistent: Boolean?
) {

    val observationCount: Int
        get() = sourceEventIds.size
}