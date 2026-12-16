package com.unmute.app.model

data class Caption(
    val id: String,
    val seq: Long,
    val text: String,
    val createdAtMillis: Long? = null,
)

data class LiveSession(
    val title: String,
    val status: String,
    val classroomId: String,
    val liveText: String = "",
)
