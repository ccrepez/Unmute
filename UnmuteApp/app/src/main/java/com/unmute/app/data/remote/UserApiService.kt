package com.unmute.app.data.remote

import com.unmute.app.model.SaveProfileRequest
import com.unmute.app.model.UpdateNameRequest
import com.unmute.app.model.UserProfile
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST

interface UserApiService {
    @POST("users/me")
    suspend fun saveProfile(@Body body: SaveProfileRequest): ApiResponse<UserProfile>

    @GET("users/me")
    suspend fun getProfile(): ApiResponse<UserProfile>

    @PATCH("users/me")
    suspend fun updateName(@Body body: UpdateNameRequest): ApiResponse<UserProfile>
}
