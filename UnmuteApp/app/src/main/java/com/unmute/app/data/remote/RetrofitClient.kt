package com.unmute.app.data.remote

import com.unmute.app.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

object RetrofitClient {
    private val json = Json { ignoreUnknownKeys = true }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor())
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY })
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    val notesApi: NotesApiService = retrofit.create(NotesApiService::class.java)
    val userApi: UserApiService = retrofit.create(UserApiService::class.java)
    val classroomApi: ClassroomApiService = retrofit.create(ClassroomApiService::class.java)
    val sessionApi: SessionApiService = retrofit.create(SessionApiService::class.java)
}
