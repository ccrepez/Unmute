package com.unmute.app.model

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
     * The answer to show in the chat. Once the lecturer pressed Selesai menjawab it is the saved text.
     * Before that it is the captions written since Jawab, plus [liveText] (the sentence still being said).
     */
    fun answerText(captions: List<Caption>, liveText: String = ""): String {
        if (savedAnswerText.isNotBlank()) return savedAnswerText.trim()
        val start = answerStartedAtMillis ?: return ""
        val end = answeredAtMillis ?: Long.MAX_VALUE
        val spoken = captions.filter { caption -> caption.createdAtMillis?.let { it in start..end } == true }
        val live = if (answerStatus == AnswerStatus.ANSWERING) liveText else ""
        return (spoken.map { it.text } + live).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
    }
}
