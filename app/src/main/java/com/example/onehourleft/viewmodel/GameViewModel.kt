package com.example.onehourleft.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.onehourleft.data.ChapterResultEntity
import com.example.onehourleft.data.GameDatabase
import com.example.onehourleft.data.RankingEntity
import com.example.onehourleft.data.RankingResult
import com.example.onehourleft.data.SaveSlotEntity
import com.example.onehourleft.data.FirebaseRankingManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = GameDatabase.getInstance(application)
    private val firebaseManager = FirebaseRankingManager()

    val allSlots: StateFlow<List<SaveSlotEntity>> = db.slotsFlow

    private val _currentSlotId = MutableStateFlow(1)
    val currentSlotId: StateFlow<Int> = _currentSlotId.asStateFlow()

    private val _currentPlayerName = MutableStateFlow("")
    val currentPlayerName: StateFlow<String> = _currentPlayerName.asStateFlow()

    private val _isBoy = MutableStateFlow(true)
    val isBoy: StateFlow<Boolean> = _isBoy.asStateFlow()

    private val _currentResults = MutableStateFlow<List<ChapterResultEntity>>(emptyList())
    val currentResults: StateFlow<List<ChapterResultEntity>> = _currentResults.asStateFlow()

    private val _ranking = MutableStateFlow<List<RankingEntity>>(emptyList())
    val ranking: StateFlow<List<RankingEntity>> = _ranking.asStateFlow()

    init {
        // Envoi automatique d'un score de test vers Firebase au démarrage de l'app
        viewModelScope.launch {
            runCatching {
                firebaseManager.uploadScore(
                    RankingEntity(
                        playerName = "TestFirebase",
                        isBoy = true,
                        totalMs = 28400L
                    )
                )
            }.onSuccess {
                android.util.Log.d("FIREBASE_TEST", "Score de test envoyé avec succès sur Firestore !")
            }.onFailure { error ->
                android.util.Log.e("FIREBASE_TEST", "Erreur d'envoi Firestore : ${error.message}")
            }
        }
    }

    /** 리더보드 화면에 보여줄 상위 10개 기록을 다시 읽어 온다. */
    fun loadRanking() {
        viewModelScope.launch {
            try {
                val onlineRanking = firebaseManager.fetchTopRankings(10)
                if (onlineRanking.isNotEmpty()) {
                    _ranking.value = onlineRanking
                } else {
                    _ranking.value = db.getTopRanking(10)
                }
            } catch (e: Exception) {
                // En cas de problème réseau, affichage du cache local
                _ranking.value = runCatching { db.getTopRanking(10) }.getOrDefault(emptyList())
            }
        }
    }

    /** 눈치 리포트에서 "랭킹에 등록"을 눌렀을 때. 같은 이름의 기록은 한 줄만 남고, 더 빠를 때만 갱신된다. */
    fun submitRanking(playerName: String, isBoy: Boolean, totalMs: Long, onResult: (RankingResult) -> Unit) {
        viewModelScope.launch {
            val entry = RankingEntity(playerName, isBoy, totalMs)
            
            // 1. Sauvegarde locale
            val result = db.submitBestRanking(entry)

            // 2. Synchronisation Firebase en arrière-plan
            try {
                firebaseManager.uploadScore(entry)
                loadRanking() // Recharge la liste à jour
            } catch (e: Exception) {
                _ranking.value = db.getTopRanking(10)
            }

            onResult(result)
        }
    }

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

    /**
     * 저장 파일을 지운다. [removeRanking]이 true면(불러오기 화면의 DELETE) 그 이름의 리더보드 기록도 함께 지운다.
     * 같은 이름의 다른 저장 파일이 남아 있으면 그 파일의 것일 수 있으니 리더보드 기록은 남겨 둔다.
     */
    fun deleteSlot(slotId: Int, removeRanking: Boolean = false) {
        viewModelScope.launch {
            val name = db.getSlotById(slotId)?.playerName
            db.deleteSlotById(slotId)
            if (_currentSlotId.value == slotId) {
                _currentResults.value = emptyList()
            }
            if (removeRanking && name != null && db.slotsFlow.value.none { it.playerName == name }) {
                db.deleteRankingByName(name)
                _ranking.value = runCatching { db.getTopRanking(10) }.getOrDefault(emptyList())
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