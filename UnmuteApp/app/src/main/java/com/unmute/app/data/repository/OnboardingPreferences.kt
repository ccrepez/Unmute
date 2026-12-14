package com.unmute.app.data.repository

import android.content.Context

class OnboardingPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun hasCompleted(): Boolean = prefs.getBoolean(KEY_COMPLETED, false)

    fun markCompleted() {
        prefs.edit()
            .putBoolean(KEY_COMPLETED, true)
            .apply()
    }

    private companion object {
        const val FILE_NAME = "onboarding_prefs"
        const val KEY_COMPLETED = "onboarding_completed"
    }
}
