package com.unmute.app.ui.caption

import com.unmute.app.ui.caption.CaptionLiveUiState.Companion.DEFAULT_FONT_SP
import com.unmute.app.ui.caption.CaptionLiveUiState.Companion.FONT_STEP_SP
import com.unmute.app.ui.caption.CaptionLiveUiState.Companion.MAX_FONT_SP
import com.unmute.app.ui.caption.CaptionLiveUiState.Companion.MAX_QUESTION_LENGTH
import com.unmute.app.ui.caption.CaptionLiveUiState.Companion.MIN_FONT_SP
import com.unmute.app.data.model.Caption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptionLiveUiStateTest {

    @Test
    fun largerFontIncreasesByOneStep() {
        assertEquals(DEFAULT_FONT_SP + FONT_STEP_SP, CaptionLiveUiState().withLargerFont().fontSizeSp)
    }

    @Test
    fun smallerFontDecreasesByOneStep() {
        assertEquals(DEFAULT_FONT_SP - FONT_STEP_SP, CaptionLiveUiState().withSmallerFont().fontSizeSp)
    }

    @Test
    fun fontNeverExceedsMaximum() {
        var state = CaptionLiveUiState()
        repeat(50) { state = state.withLargerFont() }
        assertEquals(MAX_FONT_SP, state.fontSizeSp)
        assertFalse(state.canIncreaseFont)
        assertTrue(state.canDecreaseFont)
    }

    @Test
    fun fontNeverGoesBelowMinimum() {
        var state = CaptionLiveUiState()
        repeat(50) { state = state.withSmallerFont() }
        assertEquals(MIN_FONT_SP, state.fontSizeSp)
        assertFalse(state.canDecreaseFont)
        assertTrue(state.canIncreaseFont)
    }

    @Test
    fun cannotSendBlankQuestion() {
        assertFalse(CaptionLiveUiState(questionDraft = "   ").canSendQuestion)
    }

    @Test
    fun canSendFilledQuestion() {
        assertTrue(CaptionLiveUiState(phase = SessionPhase.LIVE, questionDraft = "Apa itu Compose?").canSendQuestion)
    }

    @Test
    fun cannotSendWhileSending() {
        assertFalse(CaptionLiveUiState(phase = SessionPhase.LIVE, questionDraft = "Halo", isSendingQuestion = true).canSendQuestion)
    }

    @Test
    fun cannotSendAfterSessionEnded() {
        assertFalse(CaptionLiveUiState(phase = SessionPhase.ENDED, questionDraft = "Halo").canSendQuestion)
    }

    @Test
    fun cannotSendWhileSessionLoading() {
        assertFalse(CaptionLiveUiState(questionDraft = "Halo").canSendQuestion)
    }

    @Test
    fun cannotSendWhenSessionNotFound() {
        assertFalse(CaptionLiveUiState(phase = SessionPhase.NOT_FOUND, questionDraft = "Halo").canSendQuestion)
    }

    @Test
    fun subtitleJoinsClassroomAndCourseCode() {
        assertEquals("Struktur Data · CS201", CaptionLiveUiState(classroomName = "Struktur Data", courseCode = "CS201").subtitle)
        assertEquals("Struktur Data", CaptionLiveUiState(classroomName = "Struktur Data").subtitle)
    }

    @Test
    fun cannotSendTooLongQuestion() {
        assertFalse(CaptionLiveUiState(phase = SessionPhase.LIVE, questionDraft = "a".repeat(MAX_QUESTION_LENGTH + 1)).canSendQuestion)
    }

    @Test
    fun liveTextFollowsFinalTextWithOneSpace() {
        val captions = listOf(Caption("a", 1, " Linked list "), Caption("b", 2, "punya node."))
        val paragraph = CaptionParagraphText.from(captions, "  lalu setiap node ")
        assertEquals("Linked list punya node.", paragraph.finalText)
        assertEquals(" lalu setiap node", paragraph.liveText)
    }

    @Test
    fun liveTextAloneHasNoLeadingSpace() {
        assertEquals("halo semua", CaptionParagraphText.from(emptyList(), " halo semua ").liveText)
    }

    @Test
    fun paragraphIsEmptyWithoutCaptionsOrLiveText() {
        assertTrue(CaptionParagraphText.from(emptyList(), "   ").isEmpty)
        assertFalse(CaptionParagraphText.from(emptyList(), "halo").isEmpty)
    }

    @Test
    fun blankCaptionsAreSkipped() {
        val captions = listOf(Caption("a", 1, "Satu."), Caption("b", 2, "  "), Caption("c", 3, "Dua."))
        assertEquals("Satu. Dua.", CaptionParagraphText.from(captions, "").finalText)
    }

    @Test
    fun savedDisplaySettingsAreRestoredWithinLimits() {
        val restored = CaptionLiveUiState().withDisplaySettings(
            com.unmute.app.data.repository.CaptionDisplaySettings(fontSizeSp = 99, highContrast = true),
        )
        assertEquals(MAX_FONT_SP, restored.fontSizeSp)
        assertTrue(restored.highContrast)
    }
}
