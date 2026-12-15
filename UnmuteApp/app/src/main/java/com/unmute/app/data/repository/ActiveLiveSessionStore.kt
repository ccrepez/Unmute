package com.unmute.app.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth

data class ActiveLiveSession(
    val sessionId: String,
    val classroomName: String,
)

interface ActiveLiveSessionStore {
    fun get(): ActiveLiveSession?
    fun set(session: ActiveLiveSession)
    fun clear()
}

class SharedPrefsActiveLiveSessionStore(
    context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) : ActiveLiveSessionStore {

    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val userKey: String? get() = auth.currentUser?.uid

    override fun get(): ActiveLiveSession? {
        val user = userKey ?: return null
        val sessionId = prefs.getString("$user.$KEY_SESSION", null) ?: return null
        return ActiveLiveSession(sessionId, prefs.getString("$user.$KEY_CLASSROOM", "").orEmpty())
    }

    override fun set(session: ActiveLiveSession) {
        val user = userKey ?: return
        prefs.edit()
            .putString("$user.$KEY_SESSION", session.sessionId)
            .putString("$user.$KEY_CLASSROOM", session.classroomName)
            .apply()
    }

    override fun clear() {
        val user = userKey ?: return
        prefs.edit().remove("$user.$KEY_SESSION").remove("$user.$KEY_CLASSROOM").apply()
    }

    private companion object {
        const val FILE_NAME = "active_live_session"
        const val KEY_SESSION = "session_id"
        const val KEY_CLASSROOM = "classroom_name"
    }
}
