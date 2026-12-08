package com.unmute.app.data.repository

import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

const val TEST_SESSION_ID = "test"

class CaptionWriteRepository {
    private val db = FirebaseFirestore.getInstance()

    private fun captions(sessionId: String): CollectionReference {
        return db.collection("sessions").document(sessionId).collection("captions")
    }

    suspend fun lastSeq(sessionId: String): Long {
        val result = captions(sessionId)
            .orderBy("seq", Query.Direction.DESCENDING)
            .limit(1)
            .get()
            .await()
        if (result.isEmpty) {
            return 0
        }
        val seq = result.documents[0].getLong("seq")
        if (seq == null) {
            return 0
        }
        return seq
    }

    suspend fun addCaption(sessionId: String, seq: Long, text: String) {
        val data = HashMap<String, Any>()
        data["seq"] = seq
        data["text"] = text
        data["createdAt"] = FieldValue.serverTimestamp()
        captions(sessionId).add(data).await()
    }

    suspend fun updateLiveText(sessionId: String, text: String) {
        db.collection("sessions").document(sessionId).update("liveText", text).await()
    }

    suspend fun resetSession(sessionId: String) {
        val result = captions(sessionId).get().await()
        for (document in result.documents) {
            document.reference.delete().await()
        }

        val data = HashMap<String, Any>()
        data["status"] = "LIVE"
        data["liveText"] = ""
        db.collection("sessions").document(sessionId).set(data, SetOptions.merge()).await()
    }
}
