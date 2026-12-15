package com.unmute.app.ui.caption

import com.unmute.app.data.repository.ActiveLiveSession
import org.junit.Assert.assertEquals
import org.junit.Test

class LiveSessionGuardTest {

    private val other = ActiveLiveSession(sessionId = "a", classroomName = "Visual Programming")

    @Test
    fun allowsWhenStudentIsNotFollowingAnySession() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("b", "LIVE", null, null))
    }

    @Test
    fun allowsReopeningTheSameSession() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("a", "LIVE", other, "LIVE"))
    }

    @Test
    fun blocksASecondLiveSessionWhileTheFirstIsStillLive() {
        assertEquals(JoinDecision.Blocked(other), LiveSessionGuard.decide("b", "LIVE", other, "LIVE"))
    }

    @Test
    fun allowsWhenTheEarlierSessionHasEnded() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("b", "LIVE", other, "ENDED"))
    }

    @Test
    fun allowsWhenTheEarlierSessionNoLongerExists() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("b", "LIVE", other, null))
    }

    @Test
    fun allowsReadingAnEndedSessionEvenWhileFollowingAnother() {
        assertEquals(JoinDecision.Allow, LiveSessionGuard.decide("b", "ENDED", other, "LIVE"))
    }
}
