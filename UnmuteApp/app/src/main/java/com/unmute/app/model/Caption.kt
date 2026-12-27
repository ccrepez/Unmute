package com.unmute.app.model

data class Caption(
    val text: String,
    val createdAtMillis: Long? = null,
)

/** Status sesi, di Firestore disimpan sebagai teks. */
enum class SessionStatus { LIVE, ENDED }

data class LiveSession(
    val title: String,
    val status: SessionStatus,
    val classroomId: String,
    val liveText: String = "",
)
