package com.unmute.app.data.remote

import com.unmute.app.data.model.RegenerateNotesResponse
import com.unmute.app.data.model.SessionNotes
import com.unmute.app.data.model.SessionQuestionItem
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface NotesApiService {
    @GET("sessions/{id}/notes")
    suspend fun getSessionNotes(@Path("id") sessionId: String): ApiResponse<SessionNotes>

    @POST("sessions/{id}/notes/regenerate")
    suspend fun regenerateSessionNotes(@Path("id") sessionId: String): ApiResponse<RegenerateNotesResponse>

    @GET("sessions/{id}/questions")
    suspend fun getSessionQuestions(@Path("id") sessionId: String): ApiResponse<List<SessionQuestionItem>>
}
