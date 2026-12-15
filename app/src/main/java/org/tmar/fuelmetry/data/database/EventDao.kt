package org.tmar.fuelmetry.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import org.tmar.fuelmetry.data.database.entity.EventEntity

@Dao
interface EventDao {

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Delete
    suspend fun delete(event: EventEntity)

    @Query("SELECT * FROM events ORDER BY capturedAt DESC")
    fun getAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Long): EventEntity?

    @Query("""
        SELECT * FROM events
        WHERE processingStatus = 'PENDING'
        ORDER BY capturedAt ASC
    """)
    suspend fun getPending(): List<EventEntity>

    @Query("""
    SELECT * FROM events
    WHERE imageType = 'odometer'
    AND processingStatus = 'COMPLETED'
    AND parsedData IS NOT NULL
    ORDER BY capturedAt DESC, id DESC
""")
    fun getOdometerEvents(): Flow<List<EventEntity>>
}