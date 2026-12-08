package com.unmute.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.unmute.app.data.model.LiveQuestion
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

data class QuestionAuthor(
    val id: String,
    val name: String,
)

class QuestionRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    fun currentAuthor(): QuestionAuthor? {
        val uid = auth.currentUser?.uid ?: return null
        val profile = CurrentUserStore.profile.value
        val name = profile?.name?.takeIf { it.isNotBlank() }
            ?: auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: "Mahasiswa"
        return QuestionAuthor(id = profile?.id ?: uid, name = name)
    }

    suspend fun submitQuestion(
        sessionId: String,
        author: QuestionAuthor,
        text: String,
    ) {
        questions(sessionId)
            .add(
                mapOf(
                    "studentId" to author.id,
                    "studentName" to author.name,
                    "text" to text,
                    "isAnswered" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            .await()
    }

    fun observeQuestions(sessionId: String): Flow<List<LiveQuestion>> = callbackFlow {
        val registration = questions(sessionId)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val items = snapshot?.documents.orEmpty().mapNotNull { doc ->
                    val text = doc.getString("text") ?: return@mapNotNull null
                    LiveQuestion(
                        id = doc.id,
                        studentId = doc.getString("studentId").orEmpty(),
                        studentName = doc.getString("studentName").orEmpty(),
                        text = text,
                        isAnswered = doc.getBoolean("isAnswered") ?: false,
                        createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time,
                    )
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    suspend fun markAnswered(sessionId: String, questionId: String) {
        questions(sessionId).document(questionId).update("isAnswered", true).await()
    }

    private fun questions(sessionId: String) =
        db.collection("sessions").document(sessionId).collection("questions")
}
