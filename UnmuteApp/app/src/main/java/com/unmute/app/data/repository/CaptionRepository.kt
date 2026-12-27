package com.unmute.app.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.unmute.app.model.Caption
import com.unmute.app.model.LiveSession
import com.unmute.app.model.SessionStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CaptionRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) {
    /** Mendengarkan daftar caption secara langsung, urut sesuai nomor. */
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
                        text = text,
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time,
                    )
                }
                trySend(captions)
            }
        awaitClose { registration.remove() }
    }

    /** Membaca status sesi satu kali, null kalau sesinya tidak ada. */
    suspend fun fetchSessionStatus(sessionId: String): SessionStatus? {
        val snapshot = db.collection("sessions").document(sessionId).get().await()
        return if (snapshot.exists()) snapshot.sessionStatus() else null
    }

    /** Mendengarkan data sesi: judul, status, dan kalimat yang sedang diucapkan. */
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
                        status = it.sessionStatus(),
                        classroomId = it.getString("classroomId") ?: "",
                        liveText = it.getString("liveText") ?: "",
                    )
                }
                trySend(session)
            }
        awaitClose { registration.remove() }
    }

    /** Mengubah teks status dari Firestore menjadi enum. */
    private fun DocumentSnapshot.sessionStatus() =
        if (getString("status") == SessionStatus.ENDED.name) SessionStatus.ENDED else SessionStatus.LIVE
}
