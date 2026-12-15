package org.tmar.fuelmetry.statistics

data class ResolvedOdometerReading(
    val eventId: Long,
    val reading: OdometerReading?,
    val status: OdometerValidationStatus
)