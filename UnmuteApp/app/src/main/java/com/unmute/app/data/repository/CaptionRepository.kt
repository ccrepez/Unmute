package com.unmute.app.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.unmute.app.data.model.Caption
import com.unmute.app.data.model.LiveSession
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CaptionRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {

    fun observeCaptions(sessionId: String): Flow<List<Caption>> = callbackFlow {
        val registration = db.collection("sessions").document(sessionId)
            .collection("captions")
            .orderBy("seq", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val captions = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val text = doc.getString("text") ?: return@mapNotNull null
                    Caption(
                        id = doc.id,
                        seq = doc.getLong("seq") ?: 0L,
                        text = text,
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time,
                    )
                }
                trySend(captions)
            }
        awaitClose { registration.remove() }
    }

    /** One-shot read of a session's status: null when the session does not exist. */
    suspend fun fetchSessionStatus(sessionId: String): String? {
        val snapshot = db.collection("sessions").document(sessionId).get().await()
        return if (snapshot.exists()) snapshot.getString("status") ?: "LIVE" else null
    }

    fun observeSession(sessionId: String): Flow<LiveSession?> = callbackFlow {
        val registration = db.collection("sessions").document(sessionId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null || (!snapshot.exists() && snapshot.metadata.isFromCache)) {
                    return@addSnapshotListener
                }
                val session = snapshot.takeIf { it.exists() }?.let {
                    LiveSession(
                        title = it.getString("title") ?: "",
                        status = it.getString("status") ?: "LIVE",
                        classroomId = it.getString("classroomId") ?: "",
                        liveText = it.getString("liveText") ?: "",
                    )
                }
                trySend(session)
            }
        awaitClose { registration.remove() }
    }
}
