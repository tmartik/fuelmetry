package org.tmar.fuelmetry.statistics

import org.tmar.fuelmetry.data.database.entity.EventEntity
import java.text.SimpleDateFormat
import java.text.ParsePosition
import java.util.Locale
import kotlin.math.*

object RefuelingResolver {

    private const val TIME_TOLERANCE_MS =
        10L * 60 * 1000

    private const val LOCATION_TOLERANCE_METERS =
        200.0

    private const val AMOUNT_TOLERANCE =
        0.10

    private const val TOTAL_TOLERANCE =
        0.10

    private const val UNIT_PRICE_TOLERANCE =
        0.005

    fun resolve(
        events: List<EventEntity>
    ): List<RefuelingTransaction> {

        val observations = events
            .mapNotNull {
                RefuelingObservation.fromEvent(it)
            }
            .sortedWith(
                compareBy<RefuelingObservation> {
                    effectiveTimestamp(it)
                }.thenBy {
                    it.eventId
                }
            )

        val groups =
            mutableListOf<MutableList<RefuelingObservation>>()

        for (observation in observations) {

            val matchingGroups = groups.filter { group ->

                group.all { existing ->
                    isSameTransaction(
                        existing,
                        observation
                    )
                }
            }

            if (matchingGroups.size == 1) {

                matchingGroups.first().add(observation)

            } else {

                // No match or ambiguous match.
                groups.add(mutableListOf(observation))
            }
        }

        return groups
            .map { merge(it) }
            .sortedBy { it.timestamp }
    }

    private fun isSameTransaction(
        first: RefuelingObservation,
        second: RefuelingObservation
    ): Boolean {

        if (first.vehicleId != second.vehicleId) {
            return false
        }

        if (
            first.currency != null &&
            second.currency != null &&
            first.currency != second.currency
        ) {
            return false
        }

        val firstPurchaseTime =
            parsePurchaseTimestamp(first.purchaseTimestamp)

        val secondPurchaseTime =
            parsePurchaseTimestamp(second.purchaseTimestamp)

        // Two receipts with different purchase times
        // are treated as separate transactions.
        if (
            firstPurchaseTime != null &&
            secondPurchaseTime != null &&
            firstPurchaseTime != secondPurchaseTime
        ) {
            return false
        }

        val sameReceiptTimestamp =
            firstPurchaseTime != null &&
                    firstPurchaseTime == secondPurchaseTime

        val timeDifference = abs(
            effectiveTimestamp(first) -
                    effectiveTimestamp(second)
        )

        if (timeDifference > TIME_TOLERANCE_MS) {
            return false
        }

        // A receipt may have been photographed later
        // at a different location.
        val firstDelayedReceipt =
            firstPurchaseTime != null &&
                    abs(first.capturedAt - firstPurchaseTime) >
                    TIME_TOLERANCE_MS

        val secondDelayedReceipt =
            secondPurchaseTime != null &&
                    abs(second.capturedAt - secondPurchaseTime) >
                    TIME_TOLERANCE_MS

        if (
            !sameReceiptTimestamp &&
            !firstDelayedReceipt &&
            !secondDelayedReceipt
        ) {

            val locationDistance =
                locationDistance(first, second)

            if (
                locationDistance != null &&
                locationDistance >
                LOCATION_TOLERANCE_METERS
            ) {
                return false
            }
        }

        val firstFuel = normalizeFuel(first.fuel)
        val secondFuel = normalizeFuel(second.fuel)

        if (
            firstFuel != null &&
            secondFuel != null &&
            firstFuel != secondFuel
        ) {
            return false
        }

        var matchingValues = 0

        if (
            first.amount != null &&
            second.amount != null
        ) {

            if (
                abs(first.amount - second.amount) >
                AMOUNT_TOLERANCE
            ) {
                return false
            }

            matchingValues++
        }

        if (
            first.total != null &&
            second.total != null
        ) {

            if (
                abs(first.total - second.total) >
                TOTAL_TOLERANCE
            ) {
                return false
            }

            matchingValues++
        }

        if (
            first.pricePerLiter != null &&
            second.pricePerLiter != null
        ) {

            if (
                abs(
                    first.pricePerLiter -
                            second.pricePerLiter
                ) > UNIT_PRICE_TOLERANCE
            ) {
                return false
            }

            matchingValues++
        }

        // Time and location alone are not sufficient.
        return matchingValues >= 2 ||
                (sameReceiptTimestamp && matchingValues >= 1)
    }

    private fun merge(
        observations: List<RefuelingObservation>
    ): RefuelingTransaction {

        // Prefer receipts and observations with
        // more complete information.
        val sorted = observations.sortedWith(

            compareByDescending<RefuelingObservation> {
                it.imageType == "receipt"
            }.thenByDescending {
                completeness(it)
            }.thenBy {
                it.capturedAt
            }
        )

        val primary = sorted.first()

        val amount = sorted.firstNotNullOfOrNull {
            it.amount
        }

        val pricePerLiter = sorted.firstNotNullOfOrNull {
            it.pricePerLiter
        }

        val total = sorted.firstNotNullOfOrNull {
            it.total
        }

        val purchaseTimestamp =
            sorted.firstNotNullOfOrNull {
                it.purchaseTimestamp?.takeIf { timestamp ->
                    parsePurchaseTimestamp(timestamp) != null
                }
            }

        val timestamp =
            parsePurchaseTimestamp(purchaseTimestamp)
                ?: observations.minOf { it.capturedAt }

        // Prefer pump location over receipt photo location.
        val locationSource = observations
            .sortedByDescending {
                it.imageType == "pump"
            }
            .firstOrNull {
                it.latitude != null &&
                        it.longitude != null
            }

        val priceConsistent =
            if (
                amount != null &&
                pricePerLiter != null &&
                total != null
            ) {

                abs(amount * pricePerLiter - total) <=
                        TOTAL_TOLERANCE

            } else {
                null
            }

        return RefuelingTransaction(
            vehicleId = primary.vehicleId,
            timestamp = timestamp,
            purchaseTimestamp = purchaseTimestamp,
            latitude = locationSource?.latitude,
            longitude = locationSource?.longitude,
            fuel = sorted.firstNotNullOfOrNull {
                it.fuel
            },
            amount = amount,
            pricePerLiter = pricePerLiter,
            total = total,
            currency = sorted.firstNotNullOfOrNull {
                it.currency
            },
            sourceEventIds = observations
                .map { it.eventId }
                .distinct()
                .sorted(),
            hasReceipt = observations.any {
                it.imageType == "receipt"
            },
            hasPump = observations.any {
                it.imageType == "pump"
            },
            priceConsistent = priceConsistent
        )
    }

    private fun completeness(
        observation: RefuelingObservation
    ): Int {

        return listOf(
            observation.fuel,
            observation.amount,
            observation.pricePerLiter,
            observation.total,
            observation.currency,
            observation.purchaseTimestamp
        ).count {
            it != null
        }
    }

    private fun effectiveTimestamp(
        observation: RefuelingObservation
    ): Long {

        return parsePurchaseTimestamp(
            observation.purchaseTimestamp
        ) ?: observation.capturedAt
    }

    private fun parsePurchaseTimestamp(
        timestamp: String?
    ): Long? {

        if (timestamp.isNullOrBlank()) {
            return null
        }

        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm"
        )

        for (pattern in patterns) {

            val formatter = SimpleDateFormat(
                pattern,
                Locale.ROOT
            ).apply {
                isLenient = false
            }

            val position = ParsePosition(0)

            val date = formatter.parse(
                timestamp,
                position
            )

            if (
                date != null &&
                position.index == timestamp.length
            ) {
                return date.time
            }
        }

        return null
    }

    private fun normalizeFuel(
        fuel: String?
    ): String? {

        return fuel
            ?.uppercase(Locale.ROOT)
            ?.replace(Regex("[^A-Z0-9]"), "")
            ?.takeIf { it.isNotEmpty() }
    }

    private fun locationDistance(
        first: RefuelingObservation,
        second: RefuelingObservation
    ): Double? {

        val lat1 = first.latitude ?: return null
        val lon1 = first.longitude ?: return null

        val lat2 = second.latitude ?: return null
        val lon2 = second.longitude ?: return null

        val earthRadius = 6_371_000.0

        val deltaLat = Math.toRadians(lat2 - lat1)
        val deltaLon = Math.toRadians(lon2 - lon1)

        val a =
            sin(deltaLat / 2).pow(2) +
                    cos(Math.toRadians(lat1)) *
                    cos(Math.toRadians(lat2)) *
                    sin(deltaLon / 2).pow(2)

        return 2 * earthRadius *
                asin(sqrt(a.coerceIn(0.0, 1.0)))
    }
}