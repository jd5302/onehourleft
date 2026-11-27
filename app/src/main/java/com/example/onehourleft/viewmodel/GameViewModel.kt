package com.example.onehourleft.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.onehourleft.data.ChapterResultEntity
import com.example.onehourleft.data.GameDatabase
import com.example.onehourleft.data.SaveSlotEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = GameDatabase.getInstance(application)

    val allSlots: StateFlow<List<SaveSlotEntity>> = db.slotsFlow

    private val _currentSlotId = MutableStateFlow(1)
    val currentSlotId: StateFlow<Int> = _currentSlotId.asStateFlow()

    private val _currentPlayerName = MutableStateFlow("")
    val currentPlayerName: StateFlow<String> = _currentPlayerName.asStateFlow()

    private val _isBoy = MutableStateFlow(true)
    val isBoy: StateFlow<Boolean> = _isBoy.asStateFlow()

    private val _currentResults = MutableStateFlow<List<ChapterResultEntity>>(emptyList())
    val currentResults: StateFlow<List<ChapterResultEntity>> = _currentResults.asStateFlow()

    fun selectSlot(slotId: Int) {
        _currentSlotId.value = slotId
    }

    fun startNewGame(slotId: Int, playerName: String, isBoy: Boolean, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _currentSlotId.value = slotId
            _currentPlayerName.value = playerName
            _isBoy.value = isBoy

            db.deleteSlotById(slotId)
            val slot = SaveSlotEntity(
                slotId = slotId,
                playerName = playerName,
                isBoy = isBoy,
                currentChapter = 1,
                updatedAt = System.currentTimeMillis()
            )
            db.insertOrUpdateSlot(slot)
            _currentResults.value = emptyList()
            onComplete()
        }
    }

    fun loadGame(slotId: Int, onLoaded: (SaveSlotEntity) -> Unit) {
        viewModelScope.launch {
            val slot = db.getSlotById(slotId)
            if (slot != null) {
                _currentSlotId.value = slot.slotId
                _currentPlayerName.value = slot.playerName
                _isBoy.value = slot.isBoy
                _currentResults.value = db.getResultsBySlot(slotId)
                onLoaded(slot)
            }
        }
    }

    fun deleteSlot(slotId: Int) {
        viewModelScope.launch {
            db.deleteSlotById(slotId)
            if (_currentSlotId.value == slotId) {
                _currentResults.value = emptyList()
            }
        }
    }

    fun recordChapterResult(
        chapter: Int,
        success: Boolean,
        reactionMs: Long,
        attempts: Int,
        nextChapter: Int
    ) {
        val slotId = _currentSlotId.value
        viewModelScope.launch {
            val record = ChapterResultEntity(
                slotId = slotId,
                chapter = chapter,
                success = success,
                reactionMs = reactionMs,
                attempts = attempts,
                playedAt = System.currentTimeMillis()
            )
            db.insertChapterResult(record)

            val slot = db.getSlotById(slotId)
            if (slot != null) {
                db.insertOrUpdateSlot(
                    slot.copy(
                        currentChapter = nextChapter,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
            _currentResults.value = db.getResultsBySlot(slotId)
        }
    }
}