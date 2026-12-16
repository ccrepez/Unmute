package com.unmute.app.data.model

/** WAITING: not answered yet. ANSWERING: lecturer pressed Jawab. ANSWERED: done. */
enum class AnswerStatus { WAITING, ANSWERING, ANSWERED }

data class LiveQuestion(
    val id: String,
    val studentId: String,
    val studentName: String,
    val text: String,
    val isAnswered: Boolean,
    val createdAtMillis: Long?,
    val answerStartedAtMillis: Long? = null,
    val answeredAtMillis: Long? = null,
    /** Saved by the lecturer's phone when they press Selesai menjawab. */
    val savedAnswerText: String = "",
) {
    val answerStatus: AnswerStatus
        get() = when {
            isAnswered -> AnswerStatus.ANSWERED
            answerStartedAtMillis != null -> AnswerStatus.ANSWERING
            else -> AnswerStatus.WAITING
        }

    /**
     * The lecturer's spoken answer: captions written between pressing Jawab and Selesai menjawab.
     * While the lecturer is still answering, every caption after Jawab counts.
     */
    fun answerCaptions(captions: List<Caption>): List<Caption> {
        val start = answerStartedAtMillis ?: return emptyList()
        val end = answeredAtMillis ?: Long.MAX_VALUE
        return captions.filter { caption ->
            val at = caption.createdAtMillis ?: return@filter false
            at in start..end && caption.text.isNotBlank()
        }
    }

    /**
     * The answer to show in the chat: the saved text once the lecturer is done, otherwise the
     * captions so far plus [liveText], the sentence the lecturer is still saying.
     */
    fun answerText(captions: List<Caption>, liveText: String = ""): String {
        if (savedAnswerText.isNotBlank()) return savedAnswerText.trim()
        val spoken = answerCaptions(captions).map { it.text.trim() }
        val live = liveText.trim().takeIf { answerStatus == AnswerStatus.ANSWERING && it.isNotEmpty() }
        return (spoken + listOfNotNull(live)).joinToString(" ")
    }
}
