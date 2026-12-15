package org.tmar.fuelmetry.statistics

data class OverviewStatistics(
    val distanceKm: Double? = null,
    val consumption: Double? = null,
    val consumedFuel: Double? = null,
    val consumptionDistanceKm: Double = 0.0,
    val fuelCosts: Double? = null,
    val costPer100Km: Double? = null
)