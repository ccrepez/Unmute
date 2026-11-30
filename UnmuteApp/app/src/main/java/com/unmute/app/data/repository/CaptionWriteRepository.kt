package com.unmute.app.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

class CaptionWriteRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    private fun captions(sessionId: String) =
        db.collection("sessions").document(sessionId).collection("captions")

    suspend fun lastSeq(sessionId: String): Long {
        val snapshot = captions(sessionId)
            .orderBy("seq", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .await()
        return snapshot.documents.firstOrNull()?.getLong("seq") ?: 0L
    }

    suspend fun addCaption(sessionId: String, seq: Long, text: String) {
        captions(sessionId)
            .add(
                mapOf(
                    "seq" to seq,
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            .await()
    }

    suspend fun resetSession(sessionId: String) {
        val documents = captions(sessionId).get().await().documents
        documents.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it.reference) }
            batch.commit().await()
        }
        db.collection("sessions").document(sessionId)
            .set(mapOf("status" to "LIVE", "liveText" to ""), SetOptions.merge())
            .await()
    }

    companion object {
        const val TEST_SESSION_ID = "test"
    }
}
