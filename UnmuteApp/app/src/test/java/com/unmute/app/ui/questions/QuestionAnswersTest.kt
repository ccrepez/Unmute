package com.unmute.app.ui.questions

import com.unmute.app.data.model.AnswerStatus
import com.unmute.app.data.model.Caption
import com.unmute.app.data.model.LiveQuestion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuestionAnswersTest {

    private fun question(id: String = "q", start: Long? = null, end: Long? = null, answered: Boolean = false) =
        LiveQuestion(
            id = id,
            studentId = "s",
            studentName = "Sinta",
            text = "Apa itu rekursi?",
            isAnswered = answered,
            createdAtMillis = 0L,
            answerStartedAtMillis = start,
            answeredAtMillis = end,
        )

    private val captions = listOf(
        Caption("1", 1, "Materi hari ini adalah fungsi.", createdAtMillis = 1_000),
        Caption("2", 2, "Rekursi adalah fungsi yang memanggil dirinya sendiri.", createdAtMillis = 5_000),
        Caption("3", 3, "Contohnya faktorial.", createdAtMillis = 7_000),
        Caption("4", 4, "Lanjut ke materi berikutnya.", createdAtMillis = 12_000),
    )

    @Test
    fun answerIsTheCaptionsBetweenJawabAndSelesai() {
        val answer = QuestionAnswers.textFor(question(start = 4_000, end = 8_000, answered = true), captions)
        assertEquals("Rekursi adalah fungsi yang memanggil dirinya sendiri. Contohnya faktorial.", answer)
    }

    @Test
    fun answerKeepsGrowingWhileTheLecturerIsStillAnswering() {
        val answer = QuestionAnswers.textFor(question(start = 4_000), captions)
        assertEquals(
            "Rekursi adalah fungsi yang memanggil dirinya sendiri. Contohnya faktorial. Lanjut ke materi berikutnya.",
            answer,
        )
    }

    @Test
    fun questionMarkedWithoutJawabHasNoSpokenAnswer() {
        assertEquals("", QuestionAnswers.textFor(question(answered = true), captions))
    }

    @Test
    fun statusFollowsTheAnswerFlow() {
        assertEquals(AnswerStatus.WAITING, question().answerStatus)
        assertEquals(AnswerStatus.ANSWERING, question(start = 1).answerStatus)
        assertEquals(AnswerStatus.ANSWERED, question(start = 1, end = 2, answered = true).answerStatus)
    }

    @Test
    fun questionBeingAnsweredIsListedFirstForTheLecturer() {
        val waiting = question(id = "a")
        val answering = question(id = "b", start = 10)
        val state = QuestionInboxUiState(questions = listOf(waiting, answering))
        assertEquals(listOf("b", "a"), state.unanswered.map { it.id })
        assertEquals("b", state.answering?.id)
        assertNull(QuestionInboxUiState(questions = listOf(waiting)).answering)
    }
}
