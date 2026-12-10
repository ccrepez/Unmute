package com.unmute.app.data.repository

import android.content.Context

data class CaptionDisplaySettings(
    val fontSizeSp: Int,
    val highContrast: Boolean,
)

class CaptionPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun load(defaultFontSp: Int): CaptionDisplaySettings = CaptionDisplaySettings(
        fontSizeSp = prefs.getInt(KEY_FONT_SIZE, defaultFontSp),
        highContrast = prefs.getBoolean(KEY_HIGH_CONTRAST, false),
    )

    fun save(settings: CaptionDisplaySettings) {
        prefs.edit()
            .putInt(KEY_FONT_SIZE, settings.fontSizeSp)
            .putBoolean(KEY_HIGH_CONTRAST, settings.highContrast)
            .apply()
    }

    private companion object {
        const val FILE_NAME = "caption_display"
        const val KEY_FONT_SIZE = "font_size_sp"
        const val KEY_HIGH_CONTRAST = "high_contrast"
    }
}
