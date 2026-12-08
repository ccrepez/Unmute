package com.unmute.app.data.model

data class LiveQuestion(
    val id: String,
    val studentId: String,
    val studentName: String,
    val text: String,
    val isAnswered: Boolean,
    val createdAtMillis: Long?,
)
