package com.unmute.app.data.repository

import android.content.Context
import com.google.firebase.auth.FirebaseAuth

data class CaptionDisplaySettings(
    val fontSizeSp: Int,
    val highContrast: Boolean,
)

/** Menyimpan pilihan ukuran huruf dan kontras di HP. */
class CaptionPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("caption_display", Context.MODE_PRIVATE)

    /** Membaca pilihan yang tersimpan. */
    fun load(defaultFontSp: Int) = CaptionDisplaySettings(
        fontSizeSp = prefs.getInt("font_size_sp", defaultFontSp),
        highContrast = prefs.getBoolean("high_contrast", false),
    )

    /** Menyimpan pilihan. */
    fun save(settings: CaptionDisplaySettings) {
        prefs.edit()
            .putInt("font_size_sp", settings.fontSizeSp)
            .putBoolean("high_contrast", settings.highContrast)
            .apply()
    }
}

data class ActiveLiveSession(
    val sessionId: String,
    val classroomName: String,
)

/** Mengingat sesi live yang sedang diikuti, terpisah untuk tiap akun. */
class ActiveLiveSessionStore(
    context: Context,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    private val prefs = context.applicationContext.getSharedPreferences("active_live_session", Context.MODE_PRIVATE)

    private val user: String? get() = auth.currentUser?.uid

    /** Membaca sesi live yang tersimpan. */
    fun get(): ActiveLiveSession? {
        val user = user ?: return null
        val sessionId = prefs.getString("$user.session_id", null) ?: return null
        return ActiveLiveSession(sessionId, prefs.getString("$user.classroom_name", "").orEmpty())
    }

    /** Menyimpan sesi live yang sedang diikuti. */
    fun set(session: ActiveLiveSession) {
        val user = user ?: return
        prefs.edit()
            .putString("$user.session_id", session.sessionId)
            .putString("$user.classroom_name", session.classroomName)
            .apply()
    }

    /** Menghapus catatan sesi. */
    fun clear() {
        val user = user ?: return
        prefs.edit().remove("$user.session_id").remove("$user.classroom_name").apply()
    }
}
