package org.tmar.fuelmetry.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import org.tmar.fuelmetry.data.database.entity.EventEntity

@Database(
    entities = [EventEntity::class],
    version = 1,
    exportSchema = false
)
abstract class FuelmetryDatabase : RoomDatabase() {

    abstract fun eventDao(): EventDao

    companion object {

        @Volatile
        private var INSTANCE: FuelmetryDatabase? = null

        fun getInstance(context: Context): FuelmetryDatabase {

            return INSTANCE ?: synchronized(this) {

                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FuelmetryDatabase::class.java,
                    "fuelmetry.db"
                )
                    .build()
                    .also {
                        INSTANCE = it
                    }
            }
        }
    }
}