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
                        answerStartedAtMillis = doc.getTimestamp("answerStartedAt")?.toDate()?.time,
                        answeredAtMillis = doc.getTimestamp("answeredAt")?.toDate()?.time,
                        savedAnswerText = doc.getString("answerText").orEmpty(),
                    )
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }

    suspend fun markAnswered(sessionId: String, questionId: String) {
        questions(sessionId).document(questionId).update("isAnswered", true).await()
    }

    /**
     * The lecturer starts answering out loud. Captions written from now on belong to this question.
     * A question that was still being answered is closed first, so only one answer runs at a time.
     */
    suspend fun startAnswering(sessionId: String, questionId: String, previousQuestionId: String?) {
        val batch = db.batch()
        if (previousQuestionId != null && previousQuestionId != questionId) {
            batch.update(
                questions(sessionId).document(previousQuestionId),
                mapOf("isAnswered" to true, "answeredAt" to FieldValue.serverTimestamp()),
            )
        }
        batch.update(
            questions(sessionId).document(questionId),
            mapOf("answerStartedAt" to FieldValue.serverTimestamp(), "isAnswered" to false),
        )
        batch.update(session(sessionId), "activeQuestionId", questionId)
        batch.commit().await()
    }

    /**
     * The lecturer is done answering. The spoken answer (captions since Jawab plus the sentence still
     * being spoken) is saved as answerText, so the student's chat shows it even if the last sentence
     * lands after Selesai was pressed.
     */
    suspend fun finishAnswering(sessionId: String, questionId: String) {
        val answerText = spokenAnswerSoFar(sessionId, questionId)
        val batch = db.batch()
        batch.update(
            questions(sessionId).document(questionId),
            mapOf(
                "isAnswered" to true,
                "answeredAt" to FieldValue.serverTimestamp(),
                "answerText" to answerText,
            ),
        )
        batch.update(session(sessionId), "activeQuestionId", FieldValue.delete())
        batch.commit().await()
    }

    private suspend fun spokenAnswerSoFar(sessionId: String, questionId: String): String {
        val startedAt = questions(sessionId).document(questionId).get().await()
            .getTimestamp("answerStartedAt") ?: return ""
        val sentences = session(sessionId).collection("captions")
            .whereGreaterThanOrEqualTo("createdAt", startedAt)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .get().await()
            .documents.mapNotNull { it.getString("text")?.trim() }
        val stillSpeaking = session(sessionId).get().await().getString("liveText").orEmpty().trim()
        return (sentences + stillSpeaking).filter { it.isNotEmpty() }.joinToString(" ")
    }

    private fun session(sessionId: String) = db.collection("sessions").document(sessionId)

    private fun questions(sessionId: String) =
        db.collection("sessions").document(sessionId).collection("questions")
}
