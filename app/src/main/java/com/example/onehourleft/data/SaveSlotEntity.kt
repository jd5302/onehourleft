package com.example.onehourleft.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "save_slot")
data class SaveSlotEntity(
    @PrimaryKey val slotId: Int, // 1, 2, ou 3
    val playerName: String,
    val isBoy: Boolean,
    val currentChapter: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)