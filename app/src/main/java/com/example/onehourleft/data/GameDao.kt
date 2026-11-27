package com.example.onehourleft.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    // --- Save Slots ---
    @Query("SELECT * FROM save_slot ORDER BY slotId ASC")
    fun getAllSlotsFlow(): Flow<List<SaveSlotEntity>>

    @Query("SELECT * FROM save_slot WHERE slotId = :slotId LIMIT 1")
    suspend fun getSlotById(slotId: Int): SaveSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSlot(slot: SaveSlotEntity)

    @Query("DELETE FROM save_slot WHERE slotId = :slotId")
    suspend fun deleteSlotById(slotId: Int)

    // --- Chapter Results ---
    @Insert
    suspend fun insertChapterResult(result: ChapterResultEntity)

    @Query("SELECT * FROM chapter_result WHERE slotId = :slotId ORDER BY chapter ASC")
    suspend fun getResultsBySlot(slotId: Int): List<ChapterResultEntity>

    @Query("SELECT * FROM chapter_result WHERE slotId = :slotId ORDER BY chapter ASC")
    fun getResultsBySlotFlow(slotId: Int): Flow<List<ChapterResultEntity>>

    @Query("DELETE FROM chapter_result WHERE slotId = :slotId")
    suspend fun deleteResultsBySlot(slotId: Int)
}