package com.unmute.app.data.repository

import com.unmute.app.data.remote.RetrofitClient
import com.unmute.app.model.UpdateNameRequest
import com.unmute.app.model.UserProfile

class ProfileRepository {
    private val api = RetrofitClient.userApi

    suspend fun updateName(name: String): UserProfile {
        val response = api.updateName(UpdateNameRequest(name))
        val profile = response.data
        if (profile == null) {
            throw Exception(response.message)
        }
        CurrentUserStore.set(profile)
        return profile
    }
}
