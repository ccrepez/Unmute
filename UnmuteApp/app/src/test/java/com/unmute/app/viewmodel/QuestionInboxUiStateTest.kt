package com.unmute.app.viewmodel

import com.unmute.app.model.LiveQuestion
import com.unmute.app.util.initialsOf
import com.unmute.app.util.relativeTime
import org.junit.Assert.assertEquals
import org.junit.Test

class QuestionInboxUiStateTest {

    private fun question(id: String, answered: Boolean) =
        LiveQuestion(id, "s-$id", "Mahasiswa $id", "Pertanyaan $id", answered, 1_000L)

    @Test
    fun countsOnlyUnansweredQuestions() {
        val state = QuestionInboxUiState(
            questions = listOf(question("1", false), question("2", true), question("3", false)),
        )
        assertEquals(2, state.unansweredCount)
        assertEquals(listOf("1", "3"), state.unanswered.map { it.id })
        assertEquals(listOf("2"), state.answered.map { it.id })
    }

    @Test
    fun initialsUseFirstTwoWords() {
        assertEquals("AK", initialsOf("Aditya Kurniawan"))
        assertEquals("MR", initialsOf("  maya   rahmawati putri "))
    }

    @Test
    fun initialsOfSingleWordTakeTwoLetters() {
        assertEquals("IN", initialsOf("ina"))
        assertEquals("?", initialsOf("   "))
    }

    @Test
    fun relativeTimeInIndonesian() {
        val now = 10 * 60 * 60_000L
        assertEquals("baru saja", relativeTime(null, now))
        assertEquals("baru saja", relativeTime(now - 30_000L, now))
        assertEquals("5 menit lalu", relativeTime(now - 5 * 60_000L, now))
        assertEquals("2 jam lalu", relativeTime(now - 125 * 60_000L, now))
        assertEquals("6 hari lalu", relativeTime(now + 150 * 60 * 60_000L, now + 300 * 60 * 60_000L))
    }
}
