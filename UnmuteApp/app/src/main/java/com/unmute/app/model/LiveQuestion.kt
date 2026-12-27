package com.unmute.app.model

/** WAITING: belum dijawab. ANSWERING: dosen sedang menjawab. ANSWERED: selesai. */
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
    val savedAnswerText: String = "",
) {
    val answerStatus: AnswerStatus
        get() = when {
            isAnswered -> AnswerStatus.ANSWERED
            answerStartedAtMillis != null -> AnswerStatus.ANSWERING
            else -> AnswerStatus.WAITING
        }

    /** Jawaban untuk chat: teks tersimpan, atau caption sejak dosen mulai menjawab. */
    fun answerText(captions: List<Caption>, liveText: String = ""): String {
        if (savedAnswerText.isNotBlank()) return savedAnswerText.trim()
        val start = answerStartedAtMillis ?: return ""
        val end = answeredAtMillis ?: Long.MAX_VALUE
        val spoken = captions.filter { caption -> caption.createdAtMillis?.let { it in start..end } == true }
        val live = if (answerStatus == AnswerStatus.ANSWERING) liveText else ""
        return (spoken.map { it.text } + live).map { it.trim() }.filter { it.isNotEmpty() }.joinToString(" ")
    }
}
