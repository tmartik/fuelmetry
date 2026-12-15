package org.tmar.fuelmetry.statistics

import org.tmar.fuelmetry.data.database.entity.EventEntity

object OdometerResolver {

    private const val MAX_AVERAGE_SPEED_KMH = 200.0

    private const val DISTANCE_TOLERANCE_KM = 2.0

    private const val MIN_CONFIRMING_READINGS = 3

    fun resolve(
        events: List<EventEntity>
    ): List<ResolvedOdometerReading> {

        val odometerEvents = events.filter {
            it.imageType == "odometer" &&
                    it.processingStatus == "COMPLETED"
        }

        val readings = odometerEvents.mapNotNull {
            OdometerReading.fromEvent(it)
        }

        val invalidReadings = odometerEvents
            .filter { event ->
                readings.none {
                    it.eventId == event.id
                }
            }
            .map {
                ResolvedOdometerReading(
                    eventId = it.id,
                    reading = null,
                    status = OdometerValidationStatus.INVALID
                )
            }

        val resolvedReadings = readings
            .groupBy { it.vehicleId }
            .values
            .flatMap { resolveVehicle(it) }

        return (resolvedReadings + invalidReadings)
            .sortedBy {
                it.reading?.timestamp ?: Long.MAX_VALUE
            }
    }

    private fun resolveVehicle(
        readings: List<OdometerReading>
    ): List<ResolvedOdometerReading> {

        val sorted = readings.sortedWith(
            compareBy<OdometerReading> { it.timestamp }
                .thenBy { it.eventId }
        )

        val size = sorted.size

        if (size == 0) {
            return emptyList()
        }

        // Longest valid chain ending at each reading.
        val forward = IntArray(size) { 1 }

        for (i in 0 until size) {

            for (j in 0 until i) {

                if (isCompatible(sorted[j], sorted[i])) {

                    forward[i] = maxOf(
                        forward[i],
                        forward[j] + 1
                    )
                }
            }
        }

        // Longest valid chain starting at each reading.
        val backward = IntArray(size) { 1 }

        for (i in size - 1 downTo 0) {

            for (j in i + 1 until size) {

                if (isCompatible(sorted[i], sorted[j])) {

                    backward[i] = maxOf(
                        backward[i],
                        backward[j] + 1
                    )
                }
            }
        }

        val bestLength = forward.maxOrNull() ?: 0

        // Readings belonging to at least one best chain.
        val candidates = sorted.indices.filter { index ->

            forward[index] +
                    backward[index] - 1 == bestLength
        }

        // If multiple equally strong alternatives exist
        // at the same chain position, they are ambiguous.
        val candidatesByPosition = candidates.groupBy {
            forward[it]
        }

        return sorted.mapIndexed { index, reading ->

            val status = when {

                bestLength < MIN_CONFIRMING_READINGS ->
                    OdometerValidationStatus.UNCONFIRMED

                index !in candidates ->
                    OdometerValidationStatus.SUSPICIOUS

                candidatesByPosition[
                    forward[index]
                ]?.size != 1 ->
                    OdometerValidationStatus.UNCONFIRMED

                else ->
                    OdometerValidationStatus.VALID
            }

            ResolvedOdometerReading(
                eventId = reading.eventId,
                reading = reading,
                status = status
            )
        }
    }

    private fun isCompatible(
        previous: OdometerReading,
        current: OdometerReading
    ): Boolean {

        if (previous.vehicleId != current.vehicleId) {
            return false
        }

        val elapsedMillis =
            current.timestamp - previous.timestamp

        if (elapsedMillis < 0) {
            return false
        }

        val distance =
            current.distanceKm - previous.distanceKm

        // Odometer must not decrease.
        if (distance < 0) {
            return false
        }

        val elapsedHours =
            elapsedMillis / 3_600_000.0

        val maxDistance =
            elapsedHours * MAX_AVERAGE_SPEED_KMH +
                    DISTANCE_TOLERANCE_KM

        return distance <= maxDistance
    }

    fun getValidReadings(
        events: List<EventEntity>
    ): List<OdometerReading> {

        return resolve(events)
            .filter {
                it.status == OdometerValidationStatus.VALID
            }
            .mapNotNull {
                it.reading
            }
    }
}