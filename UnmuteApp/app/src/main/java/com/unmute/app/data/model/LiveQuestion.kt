package com.unmute.app.data.model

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
) {
    val answerStatus: AnswerStatus
        get() = when {
            isAnswered -> AnswerStatus.ANSWERED
            answerStartedAtMillis != null -> AnswerStatus.ANSWERING
            else -> AnswerStatus.WAITING
        }

    /** True when the lecturer answered out loud with the Jawab button, so captions hold the answer. */
    val hasSpokenAnswer: Boolean get() = answerStartedAtMillis != null
}
