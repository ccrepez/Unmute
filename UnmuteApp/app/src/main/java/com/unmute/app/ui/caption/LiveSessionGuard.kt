package com.unmute.app.ui.caption

import com.unmute.app.data.repository.ActiveLiveSession

sealed interface JoinDecision {
    data object Allow : JoinDecision
    data class Blocked(val activeSession: ActiveLiveSession) : JoinDecision
}

/**
 * A student follows one live session at a time. Opening a second live session is blocked
 * while the one they already joined is still live; anything else is let through.
 */
object LiveSessionGuard {
    private const val LIVE = "LIVE"

    fun decide(
        sessionId: String,
        sessionStatus: String?,
        active: ActiveLiveSession?,
        activeStatus: String?,
    ): JoinDecision = when {
        active == null -> JoinDecision.Allow
        active.sessionId == sessionId -> JoinDecision.Allow
        sessionStatus != LIVE -> JoinDecision.Allow
        activeStatus != LIVE -> JoinDecision.Allow
        else -> JoinDecision.Blocked(active)
    }
}
