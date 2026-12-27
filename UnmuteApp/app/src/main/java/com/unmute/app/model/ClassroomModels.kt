package com.unmute.app.model

import kotlinx.serialization.Serializable

@Serializable
data class CreateClassroomRequest(
    val name: String,
    val courseCode: String,
)

@Serializable
data class CreateClassroomResponse(
    val id: String,
    val joinCode: String,
)

@Serializable
data class JoinClassroomRequest(
    val joinCode: String,
)

@Serializable
data class JoinClassroomResponse(
    val classroomId: String,
)

@Serializable
data class ClassroomSummary(
    val id: String,
    val name: String,
    val courseCode: String,
    val lecturerName: String,
    val liveSessionId: String? = null,
    val latestActivityAt: String? = null,
    val memberCount: Int = 0,
) {
    val isLive: Boolean get() = !liveSessionId.isNullOrBlank()
}

@Serializable
data class ClassroomSessionItem(
    val id: String,
    val title: String,
    val status: String,
    val startedAt: String,
    val endedAt: String? = null,
)

@Serializable
data class ClassroomDetail(
    val id: String,
    val name: String,
    val courseCode: String = "",
    val joinCode: String,
    val lecturerName: String,
    val memberCount: Int,
    val liveSessionId: String? = null,
    val sessions: List<ClassroomSessionItem> = emptyList(),
) {
    val isLive: Boolean get() = !liveSessionId.isNullOrBlank()
}

@Serializable
data class UpdateClassroomRequest(
    val name: String,
    val courseCode: String,
)

@Serializable
data class UpdateClassroomResponse(
    val id: String,
    val name: String,
    val courseCode: String,
)

@Serializable
data class DeleteClassroomResponse(
    val id: String,
)