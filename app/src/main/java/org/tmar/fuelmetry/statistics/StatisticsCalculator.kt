package org.tmar.fuelmetry.statistics

import org.tmar.fuelmetry.data.database.entity.EventEntity

object StatisticsCalculator {

    private const val MIN_CONSUMPTION_DISTANCE_KM = 500.0

    private const val MIN_REFUELING_COUNT = 2

    fun calculate(
        events: List<EventEntity>,
        tankCapacity: Double?,
        days: Int = 30,
        now: Long = System.currentTimeMillis()
    ): OverviewStatistics {

        require(days > 0)

        val startTime =
            now - days * 24L * 60 * 60 * 1000

        // Currently using the default vehicle.
        val vehicleEvents = events.filter {
            it.vehicleId == null &&
                    it.capturedAt <= now
        }

        // Resolve the complete event history before
        // applying the statistics period.
        val readings = OdometerResolver
            .getValidReadings(vehicleEvents)
            .filter {
                it.timestamp in startTime..now
            }
            .sortedBy {
                it.timestamp
            }

        val transactions = RefuelingResolver
            .resolve(vehicleEvents)
            .filter {
                it.timestamp in startTime..now
            }

        val firstReading = readings.firstOrNull()
        val lastReading = readings.lastOrNull()

        val distanceKm =
            if (
                firstReading != null &&
                lastReading != null &&
                readings.size >= 2
            ) {
                (
                        lastReading.distanceKm -
                                firstReading.distanceKm
                        ).takeIf {
                        it.isFinite() && it > 0
                    }
            } else {
                null
            }

        // Fuel purchases during the statistics period.
        // Unknown currency is currently assumed to be EUR.
        val fuelCosts = calculateFuelCosts(transactions)

        // Select transactions within the actual
        // odometer measurement interval.
        val intervalTransactions =
            if (
                firstReading != null &&
                lastReading != null
            ) {
                transactions.filter {
                    it.timestamp > firstReading.timestamp &&
                            it.timestamp <= lastReading.timestamp
                }
            } else {
                emptyList()
            }

        val intervalFuelCosts =
            calculateFuelCosts(intervalTransactions)

        val refueledAmount =
            calculateRefueledAmount(intervalTransactions)

        // Long-term consumption estimate.
        // Fuel gauge readings are not used.
        val consumption =
            if (
                distanceKm != null &&
                distanceKm >= MIN_CONSUMPTION_DISTANCE_KM &&
                intervalTransactions.size >= MIN_REFUELING_COUNT &&
                refueledAmount != null
            ) {
                refueledAmount / distanceKm * 100.0
            } else {
                null
            }

        val costPer100Km =
            if (
                intervalFuelCosts != null &&
                distanceKm != null
            ) {
                intervalFuelCosts / distanceKm * 100.0
            } else {
                null
            }

        return OverviewStatistics(
            distanceKm = distanceKm,
            consumption = consumption,

            // Actual consumed fuel cannot currently
            // be determined reliably.
            consumedFuel = null,

            consumptionDistanceKm =
                if (consumption != null) {
                    distanceKm ?: 0.0
                } else {
                    0.0
                },

            fuelCosts = fuelCosts,
            costPer100Km = costPer100Km
        )
    }

    private fun calculateFuelCosts(
        transactions: List<RefuelingTransaction>
    ): Double? {

        if (transactions.isEmpty()) {
            return null
        }

        // Do not mix different currencies.
        if (transactions.any {
                it.currency != null &&
                        it.currency != "EUR"
            }
        ) {
            return null
        }

        // Do not silently omit transactions
        // with missing totals.
        if (transactions.any { it.total == null }) {
            return null
        }

        return transactions.sumOf {
            it.total ?: 0.0
        }
    }

    private fun calculateRefueledAmount(
        transactions: List<RefuelingTransaction>
    ): Double? {

        if (transactions.isEmpty()) {
            return null
        }

        // Missing amounts would underestimate consumption.
        if (transactions.any { it.amount == null }) {
            return null
        }

        return transactions.sumOf {
            it.amount ?: 0.0
        }.takeIf {
            it.isFinite() && it > 0
        }
    }
}