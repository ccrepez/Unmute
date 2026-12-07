package com.unmute.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class StartSessionRequest(
    val classroomId: String,
    val title: String,
)

@Serializable
data class SessionInfo(
    val id: String,
    val title: String = "",
    val status: String,
)
