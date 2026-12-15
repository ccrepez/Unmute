package com.unmute.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class SessionNotes(
    val title: String = "",
    val status: String = STATUS_PROCESSING,
    val transcript: String = "",
    val summary: LectureNotesSummary? = null,
) {
    val isProcessing: Boolean get() = status == STATUS_PROCESSING
    val isReady: Boolean get() = status == STATUS_READY
    val isFailed: Boolean get() = status == STATUS_FAILED

    companion object {
        const val STATUS_PROCESSING = "PROCESSING"
        const val STATUS_READY = "READY"
        const val STATUS_FAILED = "FAILED"
    }
}

@Serializable
data class LectureNotesSummary(
    val summary: String = "",
    val keyPoints: List<String> = emptyList(),
    val terms: List<NoteTerm> = emptyList(),
    val tasksAndAnnouncements: List<String> = emptyList(),
)

@Serializable
data class NoteTerm(
    val term: String,
    val definition: String,
)

@Serializable
data class RegenerateNotesResponse(
    val status: String,
)

@Serializable
data class SessionQuestionItem(
    val id: String = "",
    val studentName: String = "",
    val text: String,
    val isAnswered: Boolean = false,
    val answerText: String? = null,
    val createdAt: String = "",
)
