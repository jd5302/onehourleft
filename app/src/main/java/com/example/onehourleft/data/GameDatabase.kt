package com.example.onehourleft.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class GameDatabase private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "one_hour_left.db",
    null,
    3
) {
    private val _slotsFlow = MutableStateFlow<List<SaveSlotEntity>>(emptyList())
    val slotsFlow: StateFlow<List<SaveSlotEntity>> = _slotsFlow.asStateFlow()

    init {
        refreshSlots()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS save_slot (
                slotId INTEGER PRIMARY KEY NOT NULL,
                playerName TEXT NOT NULL,
                isBoy INTEGER NOT NULL,
                currentChapter INTEGER NOT NULL,
                updatedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS chapter_result (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                slotId INTEGER NOT NULL,
                chapter INTEGER NOT NULL,
                success INTEGER NOT NULL,
                reactionMs INTEGER NOT NULL,
                attempts INTEGER NOT NULL,
                playedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
        createRankingTable(db)

        // Insertion des données virtuelles pour la démonstration
        seedVirtualProfiles(db)
    }

    private fun seedVirtualProfiles(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()

        // 1. Classement (Leaderboard) avec différents temps de réaction (en ms)
        val dummyRankings = listOf(
            Triple("Minho", true, 34200L),    // ~34.2s (1er rang)
            Triple("Yuna", false, 38500L),    // ~38.5s
            Triple("Alexandre", true, 41100L), // ~41.1s
            Triple("Chloé", false, 45800L),   // ~45.8s
            Triple("Kenji", true, 52300L),    // ~52.3s
            Triple("Sara", false, 59700L)     // ~59.7s
        )

        for ((name, isBoy, totalMs) in dummyRankings) {
            val cv = ContentValues().apply {
                put("playerName", name)
                put("isBoy", if (isBoy) 1 else 0)
                put("totalMs", totalMs)
                put("achievedAt", now - (dummyRankings.indexOfFirst { it.first == name } * 3600000L))
            }
            db.insertWithOnConflict("ranking_by_name", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        }

        // 2. Trois slots de sauvegarde prêts pour l'écran de chargement (LoadGameScreen)
        // Slot 1 : Minho (Jeu terminé - Chapitre 8 / Final)
        val slot1 = ContentValues().apply {
            put("slotId", 1)
            put("playerName", "Minho")
            put("isBoy", 1)
            put("currentChapter", 8)
            put("updatedAt", now)
        }
        db.insertWithOnConflict("save_slot", null, slot1, SQLiteDatabase.CONFLICT_REPLACE)

        // Slot 2 : Yuna (Jeu terminé - Chapitre 8 / Final)
        val slot2 = ContentValues().apply {
            put("slotId", 2)
            put("playerName", "Yuna")
            put("isBoy", 0)
            put("currentChapter", 8)
            put("updatedAt", now - 7200000L)
        }
        db.insertWithOnConflict("save_slot", null, slot2, SQLiteDatabase.CONFLICT_REPLACE)

        // Slot 3 : Alexandre (En cours - Chapitre 5)
        val slot3 = ContentValues().apply {
            put("slotId", 3)
            put("playerName", "Alexandre")
            put("isBoy", 1)
            put("currentChapter", 5)
            put("updatedAt", now - 14400000L)
        }
        db.insertWithOnConflict("save_slot", null, slot3, SQLiteDatabase.CONFLICT_REPLACE)

        // 3. Résultats par chapitre pour Minho (Slot 1 - 7 chapitres réussis très rapidement)
        val minhoChapters = listOf(
            Pair(4200L, 1),
            Pair(5100L, 1),
            Pair(4800L, 1),
            Pair(3900L, 1),
            Pair(6200L, 1),
            Pair(5300L, 1),
            Pair(4700L, 1)
        )
        minhoChapters.forEachIndexed { index, pair ->
            val res = ContentValues().apply {
                put("slotId", 1)
                put("chapter", index + 1)
                put("success", 1)
                put("reactionMs", pair.first)
                put("attempts", pair.second)
                put("playedAt", now - 3600000L + (index * 60000L))
            }
            db.insert("chapter_result", null, res)
        }

        // 4. Résultats par chapitre pour Yuna (Slot 2 - 7 chapitres réussis avec quelques essais en plus)
        val yunaChapters = listOf(
            Pair(5200L, 1),
            Pair(6100L, 2),
            Pair(5400L, 1),
            Pair(4300L, 1),
            Pair(7100L, 2),
            Pair(5800L, 1),
            Pair(4600L, 1)
        )
        yunaChapters.forEachIndexed { index, pair ->
            val res = ContentValues().apply {
                put("slotId", 2)
                put("chapter", index + 1)
                put("success", 1)
                put("reactionMs", pair.first)
                put("attempts", pair.second)
                put("playedAt", now - 7200000L + (index * 60000L))
            }
            db.insert("chapter_result", null, res)
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        createRankingTable(db) // 버전 2·3에서 만든 랭킹 테이블이 없거나 이름이 달라도 항상 보장한다 (IF NOT EXISTS)
    }

    private fun createRankingTable(db: SQLiteDatabase) {
        // 이름(playerName)당 한 줄: 같은 이름으로 올린 최고 기록만 남는다
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS ranking_by_name (
                playerName TEXT PRIMARY KEY NOT NULL,
                isBoy INTEGER NOT NULL,
                totalMs INTEGER NOT NULL,
                achievedAt INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    /** 이 이름의 기록을 올린다. 처음이거나 기존보다 빠를 때만 저장하고, 결과를 돌려준다. */
    suspend fun submitBestRanking(entry: RankingEntity): RankingResult = withContext(Dispatchers.IO) {
        val db = writableDatabase
        val old = db.rawQuery("SELECT totalMs FROM ranking_by_name WHERE playerName = ?", arrayOf(entry.playerName)).use {
            if (it.moveToFirst()) it.getLong(0) else null
        }
        if (old != null && old <= entry.totalMs) return@withContext RankingResult.NOT_BETTER
        val values = ContentValues().apply {
            put("playerName", entry.playerName)
            put("isBoy", if (entry.isBoy) 1 else 0)
            put("totalMs", entry.totalMs)
            put("achievedAt", entry.achievedAt)
        }
        db.insertWithOnConflict("ranking_by_name", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        if (old == null) RankingResult.NEW else RankingResult.IMPROVED
    }

    /** 이 이름의 리더보드 기록을 지운다. */
    suspend fun deleteRankingByName(playerName: String) = withContext(Dispatchers.IO) {
        writableDatabase.delete("ranking_by_name", "playerName = ?", arrayOf(playerName))
    }

    /** 총 시간이 짧은 순으로 [limit]개 (같으면 먼저 달성한 기록이 위) */
    suspend fun getTopRanking(limit: Int = 10): List<RankingEntity> = withContext(Dispatchers.IO) {
        val list = mutableListOf<RankingEntity>()
        readableDatabase.rawQuery(
            "SELECT playerName, isBoy, totalMs, achievedAt FROM ranking_by_name ORDER BY totalMs ASC, achievedAt ASC LIMIT ?",
            arrayOf(limit.toString())
        ).use {
            while (it.moveToNext()) {
                list.add(RankingEntity(it.getString(0), it.getInt(1) == 1, it.getLong(2), it.getLong(3)))
            }
        }
        list
    }

    fun refreshSlots() {
        val list = mutableListOf<SaveSlotEntity>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT slotId, playerName, isBoy, currentChapter, updatedAt FROM save_slot ORDER BY slotId ASC", null)
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    SaveSlotEntity(
                        slotId = it.getInt(0),
                        playerName = it.getString(1),
                        isBoy = it.getInt(2) == 1,
                        currentChapter = it.getInt(3),
                        updatedAt = it.getLong(4)
                    )
                )
            }
        }
        _slotsFlow.value = list
    }

    suspend fun insertOrUpdateSlot(slot: SaveSlotEntity) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("slotId", slot.slotId)
            put("playerName", slot.playerName)
            put("isBoy", if (slot.isBoy) 1 else 0)
            put("currentChapter", slot.currentChapter)
            put("updatedAt", slot.updatedAt)
        }
        writableDatabase.insertWithOnConflict("save_slot", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        refreshSlots()
    }

    suspend fun getSlotById(slotId: Int): SaveSlotEntity? = withContext(Dispatchers.IO) {
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT slotId, playerName, isBoy, currentChapter, updatedAt FROM save_slot WHERE slotId = ? LIMIT 1", arrayOf(slotId.toString()))
        cursor.use {
            if (it.moveToFirst()) {
                SaveSlotEntity(
                    slotId = it.getInt(0),
                    playerName = it.getString(1),
                    isBoy = it.getInt(2) == 1,
                    currentChapter = it.getInt(3),
                    updatedAt = it.getLong(4)
                )
            } else null
        }
    }

    suspend fun deleteSlotById(slotId: Int) = withContext(Dispatchers.IO) {
        writableDatabase.delete("save_slot", "slotId = ?", arrayOf(slotId.toString()))
        writableDatabase.delete("chapter_result", "slotId = ?", arrayOf(slotId.toString()))
        refreshSlots()
    }

    suspend fun insertChapterResult(result: ChapterResultEntity) = withContext(Dispatchers.IO) {
        val values = ContentValues().apply {
            put("slotId", result.slotId)
            put("chapter", result.chapter)
            put("success", if (result.success) 1 else 0)
            put("reactionMs", result.reactionMs)
            put("attempts", result.attempts)
            put("playedAt", result.playedAt)
        }
        writableDatabase.insert("chapter_result", null, values)
    }

    suspend fun getResultsBySlot(slotId: Int): List<ChapterResultEntity> = withContext(Dispatchers.IO) {
        val list = mutableListOf<ChapterResultEntity>()
        val db = readableDatabase
        val cursor = db.rawQuery("SELECT id, slotId, chapter, success, reactionMs, attempts, playedAt FROM chapter_result WHERE slotId = ? ORDER BY chapter ASC", arrayOf(slotId.toString()))
        cursor.use {
            while (it.moveToNext()) {
                list.add(
                    ChapterResultEntity(
                        id = it.getLong(0),
                        slotId = it.getInt(1),
                        chapter = it.getInt(2),
                        success = it.getInt(3) == 1,
                        reactionMs = it.getLong(4),
                        attempts = it.getInt(5),
                        playedAt = it.getLong(6)
                    )
                )
            }
        }
        list
    }

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = GameDatabase(context)
                INSTANCE = instance
                instance
            }
        }
    }
}