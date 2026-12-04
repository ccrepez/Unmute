package com.unmute.app.data.remote

import com.unmute.app.data.model.ClassroomDetail
import com.unmute.app.data.model.ClassroomSummary
import com.unmute.app.data.model.CreateClassroomRequest
import com.unmute.app.data.model.CreateClassroomResponse
import com.unmute.app.data.model.JoinClassroomRequest
import com.unmute.app.data.model.JoinClassroomResponse
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ClassroomApiService {
    @GET("classrooms")
    suspend fun getClassrooms(): ApiResponse<List<ClassroomSummary>>

    @GET("classrooms/{id}")
    suspend fun getClassroomDetail(@Path("id") classroomId: String): ApiResponse<ClassroomDetail>

    @POST("classrooms")
    suspend fun createClassroom(@Body body: CreateClassroomRequest): ApiResponse<CreateClassroomResponse>

    @POST("classrooms/join")
    suspend fun joinClassroom(@Body body: JoinClassroomRequest): ApiResponse<JoinClassroomResponse>
}