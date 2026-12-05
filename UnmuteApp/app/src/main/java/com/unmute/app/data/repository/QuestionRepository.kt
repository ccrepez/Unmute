package com.unmute.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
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
        db.collection("sessions").document(sessionId)
            .collection("questions")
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
}
