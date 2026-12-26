package com.unmute.app.model

/** One finished sentence of the lecturer. Captions arrive already sorted by seq. */
data class Caption(
    val text: String,
    val createdAtMillis: Long? = null,
)

data class LiveSession(
    val title: String,
    val status: String,
    val classroomId: String,
    val liveText: String = "",
)
