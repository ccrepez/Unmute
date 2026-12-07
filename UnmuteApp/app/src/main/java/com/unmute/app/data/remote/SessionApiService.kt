package com.unmute.app.data.remote

import com.unmute.app.data.model.SessionInfo
import com.unmute.app.data.model.StartSessionRequest
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

interface SessionApiService {
    @POST("sessions")
    suspend fun startSession(@Body body: StartSessionRequest): ApiResponse<SessionInfo>

    @POST("sessions/{id}/end")
    suspend fun endSession(@Path("id") sessionId: String): ApiResponse<SessionInfo>
}
