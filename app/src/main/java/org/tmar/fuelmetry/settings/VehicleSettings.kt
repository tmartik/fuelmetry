package org.tmar.fuelmetry.settings

import android.content.Context

object VehicleSettings {

    private const val PREFS_NAME = "vehicle_settings"
    private const val TANK_CAPACITY = "tank_capacity"
    private const val FUEL_TYPE = "fuel_type"

    val fuelTypes = listOf(
        "95 E10",
        "98 E5",
        "Diesel",
        "E85",
        "Other"
    )

    fun getTankCapacity(context: Context): Double? {

        return context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
            .getString(TANK_CAPACITY, null)
            ?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it > 0 }
    }

    fun setTankCapacity(
        context: Context,
        capacity: Double
    ) {

        require(capacity.isFinite() && capacity > 0)

        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
            .edit()
            .putString(TANK_CAPACITY, capacity.toString())
            .apply()
    }

    fun removeTankCapacity(context: Context) {

        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
            .edit()
            .remove(TANK_CAPACITY)
            .apply()
    }

    fun getFuelType(context: Context): String? {

        return context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
            .getString(FUEL_TYPE, null)
            ?.takeIf { it in fuelTypes }
    }

    fun setFuelType(
        context: Context,
        fuelType: String
    ) {

        require(fuelType in fuelTypes)

        context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )
            .edit()
            .putString(FUEL_TYPE, fuelType)
            .apply()
    }
}