package com.unmute.app.data.repository

import com.unmute.app.data.model.RegenerateNotesResponse
import com.unmute.app.data.model.SessionNotes
import com.unmute.app.data.model.SessionQuestionItem
import com.unmute.app.data.remote.ApiErrorParser
import com.unmute.app.data.remote.NotesApiService
import com.unmute.app.data.remote.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NotesRepository(
    private val api: NotesApiService = RetrofitClient.notesApi,
) {
    suspend fun getSessionNotes(sessionId: String): Result<SessionNotes> = withContext(Dispatchers.IO) {
        runCatching {
            val response = api.getSessionNotes(sessionId)
            response.data ?: error(response.message.ifBlank { "Catatan tidak ditemukan" })
        }.recoverCatching { e ->
            throw Exception(ApiErrorParser.message(e, "Gagal memuat catatan kuliah"))
        }
    }

    suspend fun regenerateSessionNotes(sessionId: String): Result<RegenerateNotesResponse> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.regenerateSessionNotes(sessionId)
                response.data ?: error(response.message.ifBlank { "Gagal membuat ulang ringkasan" })
            }.recoverCatching { e ->
                throw Exception(ApiErrorParser.message(e, "Gagal membuat ulang ringkasan"))
            }
        }

    suspend fun getSessionQuestions(sessionId: String): Result<List<SessionQuestionItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val response = api.getSessionQuestions(sessionId)
                response.data ?: emptyList()
            }.recoverCatching { e ->
                throw Exception(ApiErrorParser.message(e, "Gagal memuat daftar pertanyaan"))
            }
        }
}
