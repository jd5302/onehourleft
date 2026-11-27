package com.example.onehourleft.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "chapter_result",
    foreignKeys = [
        ForeignKey(
            entity = SaveSlotEntity::class,
            parentColumns = ["slotId"],
            childColumns = ["slotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["slotId"])]
)
data class ChapterResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val slotId: Int,
    val chapter: Int,
    val success: Boolean,
    val reactionMs: Long,
    val attempts: Int,
    val playedAt: Long = System.currentTimeMillis()
)