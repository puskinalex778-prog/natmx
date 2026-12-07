package ru.zdorovayaposadka.session

/** Pure state machine; no Android dependency. A due session always waits for the user. */
data class SessionState(
    val phase: String = IDLE,
    val deadline: Long = 0L,
    val elapsedDeadline: Long = 0L,
    val boot: Int = -1,
    val workMinutes: Int = 45,
    val breakMinutes: Int = 3,
    val version: Long = 0L
) {
    val timed: Boolean get() = phase == WORK || phase == REST
    fun remaining(now: Long, elapsed: Long, currentBoot: Int): Long =
        if (!timed) 0 else (if (boot == currentBoot && boot >= 0) elapsedDeadline - elapsed else deadline - now).coerceAtLeast(0L)
    fun apply(action: String, now: Long, elapsed: Long, currentBoot: Int): SessionState {
        fun timer(next: String, minutes: Int) = copy(phase = next,
            deadline = now + minutes * 60_000L, elapsedDeadline = elapsed + minutes * 60_000L,
            boot = currentBoot, version = version + 1)
        return when (action) {
            START -> if (phase == IDLE || phase == READY) timer(WORK, workMinutes) else this
            RESUME -> if (phase != WORK) timer(WORK, workMinutes) else this
            TAKE_BREAK -> if (phase == WORK || phase == DUE) timer(REST, breakMinutes) else this
            SNOOZE -> if (phase == DUE) timer(WORK, 5) else this
            STOP -> if (phase != IDLE) copy(phase = IDLE, deadline = 0, elapsedDeadline = 0, version = version + 1) else this
            EXPIRE -> if (timed && remaining(now, elapsed, currentBoot) == 0L)
                copy(phase = if (phase == WORK) DUE else READY, deadline = 0, elapsedDeadline = 0, version = version + 1) else this
            else -> this
        }
    }
    companion object {
        const val IDLE = "idle"; const val WORK = "work"; const val DUE = "due"
        const val REST = "rest"; const val READY = "ready"
        const val START = "start"; const val RESUME = "resume"; const val TAKE_BREAK = "take_break"
        const val SNOOZE = "snooze"; const val STOP = "stop"; const val EXPIRE = "expire"
    }
}
