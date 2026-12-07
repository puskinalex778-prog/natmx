package ru.zdorovayaposadka.session

import org.junit.Assert.*
import org.junit.Test

class SessionStateTest {
    private val now = 1_000_000L
    private val elapsed = 100_000L
    private val boot = 7
    private fun start() = SessionState().apply(SessionState.START, now, elapsed, boot)
    @Test fun idleHasNoTimer() { assertFalse(SessionState().timed); assertEquals(0L, SessionState().remaining(now, elapsed, boot)) }
    @Test fun startCreates45MinuteTimer() {
        val s = start(); assertEquals(SessionState.WORK, s.phase)
        assertEquals(2_700_000L, s.remaining(now, elapsed, boot))
    }
    @Test fun duplicateStartDoesNotResetCountdown() { val s = start(); assertEquals(s, s.apply(SessionState.START, now + 50_000, elapsed + 50_000, boot)) }
    @Test fun expiryDoesNotFireEarly() { val s = start(); assertEquals(s, s.apply(SessionState.EXPIRE, now + 1000, elapsed + 1000, boot)) }
    @Test fun workExpiryWaitsForUser() { assertEquals(SessionState.DUE, start().apply(SessionState.EXPIRE, now + 2_700_000, elapsed + 2_700_000, boot).phase) }
    @Test fun breakCanStartEarly() { assertEquals(SessionState.REST, start().apply(SessionState.TAKE_BREAK, now, elapsed, boot).phase) }
    @Test fun breakUsesConfiguredDuration() {
        val s = start().apply(SessionState.TAKE_BREAK, now, elapsed, boot)
        assertEquals(180_000L, s.remaining(now, elapsed, boot))
    }
    @Test fun breakExpiryDoesNotRestartWork() {
        val s = start().apply(SessionState.TAKE_BREAK, now, elapsed, boot).apply(SessionState.EXPIRE, now + 180_000, elapsed + 180_000, boot)
        assertEquals(SessionState.READY, s.phase); assertFalse(s.timed)
    }
    @Test fun resumeStartsNewWorkInterval() {
        val s = SessionState(phase = SessionState.READY).apply(SessionState.RESUME, now, elapsed, boot)
        assertEquals(SessionState.WORK, s.phase); assertEquals(2_700_000L, s.remaining(now, elapsed, boot))
    }
    @Test fun snoozeIsFiveMinutes() {
        val s = SessionState(phase = SessionState.DUE).apply(SessionState.SNOOZE, now, elapsed, boot)
        assertEquals(300_000L, s.remaining(now, elapsed, boot))
    }
    @Test fun snoozeIgnoredWhenIdle() { val s = SessionState(); assertEquals(s, s.apply(SessionState.SNOOZE, now, elapsed, boot)) }
    @Test fun stopCancelsSession() { val s = start().apply(SessionState.STOP, now, elapsed, boot); assertEquals(SessionState.IDLE, s.phase); assertEquals(0L, s.deadline) }
    @Test fun clockChangeDoesNotAffectSameBootCountdown() { assertEquals(2_699_000L, start().remaining(now + 99_000_000, elapsed + 1000, boot)) }
    @Test fun rebootFallsBackToWallDeadline() { assertEquals(2_640_000L, start().remaining(now + 60_000, 10, boot + 1)) }
    @Test fun expiredRemainingNeverNegative() { assertEquals(0L, start().remaining(now, elapsed + 9_000_000, boot)) }
    @Test fun durationChangeAffectsNextIntervalOnly() {
        val s = start().copy(workMinutes = 25)
        assertEquals(2_700_000L, s.remaining(now, elapsed, boot))
        val resumed = s.apply(SessionState.STOP, now, elapsed, boot).apply(SessionState.START, now, elapsed, boot)
        assertEquals(1_500_000L, resumed.remaining(now, elapsed, boot))
    }
    @Test fun transitionChangesVersion() { assertEquals(start().version + 1, start().apply(SessionState.STOP, now, elapsed, boot).version) }
}
