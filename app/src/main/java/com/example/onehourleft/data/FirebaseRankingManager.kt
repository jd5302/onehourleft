package com.example.onehourleft.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

class FirebaseRankingManager {
    private val firestore = FirebaseFirestore.getInstance()
    private val rankingCollection = firestore.collection("rankings")

    suspend fun uploadScore(entry: RankingEntity) {
        val data = hashMapOf(
            "playerName" to entry.playerName,
            "isBoy" to entry.isBoy,
            "totalMs" to entry.totalMs,
            "achievedAt" to entry.achievedAt
        )
        rankingCollection.document(entry.playerName).set(data).await()
    }

    /**
     * Récupère le classement en ligne (les meilleurs temps en millisecondes).
     */
    suspend fun fetchTopRankings(limit: Long = 10): List<RankingEntity> {
        val snapshot = rankingCollection
            .orderBy("totalMs", Query.Direction.ASCENDING)
            .limit(limit)
            .get()
            .await()

        return snapshot.documents.mapNotNull { doc ->
            val name = doc.getString("playerName") ?: return@mapNotNull null
            val isBoy = doc.getBoolean("isBoy") ?: true
            val totalMs = doc.getLong("totalMs") ?: 0L
            val achievedAt = doc.getLong("achievedAt") ?: 0L
            RankingEntity(
                playerName = name,
                isBoy = isBoy,
                totalMs = totalMs,
                achievedAt = achievedAt
            )
        }
    }
}