package com.unmute.app.data.repository

import com.unmute.app.data.model.SessionInfo
import com.unmute.app.data.model.StartSessionRequest
import com.unmute.app.data.remote.RetrofitClient

class SessionRepository {
    private val api = RetrofitClient.sessionApi

    suspend fun startSession(classroomId: String, title: String): SessionInfo {
        val response = api.startSession(StartSessionRequest(classroomId, title))
        val session = response.data
        if (session == null) {
            throw Exception(response.message)
        }
        return session
    }

    suspend fun endSession(sessionId: String) {
        api.endSession(sessionId)
    }
}
