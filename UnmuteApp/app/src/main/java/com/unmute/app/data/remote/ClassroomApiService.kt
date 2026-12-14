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
import com.unmute.app.data.model.DeleteClassroomResponse
import com.unmute.app.data.model.UpdateClassroomRequest
import com.unmute.app.data.model.UpdateClassroomResponse
import retrofit2.http.DELETE
import retrofit2.http.PATCH

interface ClassroomApiService {
    @GET("classrooms")
    suspend fun getClassrooms(): ApiResponse<List<ClassroomSummary>>

    @GET("classrooms/{id}")
    suspend fun getClassroomDetail(@Path("id") classroomId: String): ApiResponse<ClassroomDetail>

    @POST("classrooms")
    suspend fun createClassroom(@Body body: CreateClassroomRequest): ApiResponse<CreateClassroomResponse>

    @POST("classrooms/join")
    suspend fun joinClassroom(@Body body: JoinClassroomRequest): ApiResponse<JoinClassroomResponse>

    @PATCH("classrooms/{id}")
    suspend fun updateClassroom(
        @Path("id") classroomId: String,
        @Body body: UpdateClassroomRequest,
    ): ApiResponse<UpdateClassroomResponse>

    @DELETE("classrooms/{id}")
    suspend fun deleteClassroom(
        @Path("id") classroomId: String,
    ): ApiResponse<DeleteClassroomResponse>
}