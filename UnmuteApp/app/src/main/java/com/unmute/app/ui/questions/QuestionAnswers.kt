package com.unmute.app.ui.questions

import com.unmute.app.data.model.Caption
import com.unmute.app.data.model.LiveQuestion

/**
 * The lecturer's spoken answer to a question: the captions written between pressing Jawab and
 * Selesai menjawab. While the answer is still running, every caption after Jawab counts.
 */
object QuestionAnswers {

    fun captionsFor(question: LiveQuestion, captions: List<Caption>): List<Caption> {
        val start = question.answerStartedAtMillis ?: return emptyList()
        val end = question.answeredAtMillis ?: Long.MAX_VALUE
        return captions.filter { caption ->
            val at = caption.createdAtMillis ?: return@filter false
            at in start..end && caption.text.isNotBlank()
        }
    }

    fun textFor(question: LiveQuestion, captions: List<Caption>): String =
        captionsFor(question, captions).joinToString(" ") { it.text.trim() }
}
