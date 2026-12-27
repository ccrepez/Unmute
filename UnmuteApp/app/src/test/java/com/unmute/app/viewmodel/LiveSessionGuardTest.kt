package com.unmute.app.viewmodel

import com.unmute.app.data.repository.ActiveLiveSession
import com.unmute.app.model.SessionStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveSessionGuardTest {

    private val other = ActiveLiveSession(sessionId = "a", classroomName = "Visual Programming")

    @Test
    fun allowsWhenStudentIsNotFollowingAnySession() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("b", SessionStatus.LIVE, null, null))
    }

    @Test
    fun allowsReopeningTheSameSession() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("a", SessionStatus.LIVE, other, SessionStatus.LIVE))
    }

    @Test
    fun blocksASecondLiveSessionWhileTheFirstIsStillLive() {
        assertEquals(JoinDecision.Blocked(other), LiveSessionGuard.decide("b", SessionStatus.LIVE, other, SessionStatus.LIVE))
    }

    @Test
    fun allowsWhenTheEarlierSessionHasEnded() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("b", SessionStatus.LIVE, other, SessionStatus.ENDED))
    }

    @Test
    fun allowsWhenTheEarlierSessionNoLongerExists() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("b", SessionStatus.LIVE, other, null))
    }

    @Test
    fun allowsReadingAnEndedSessionEvenWhileFollowingAnother() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("b", SessionStatus.ENDED, other, SessionStatus.LIVE))
    }
}
