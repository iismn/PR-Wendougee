package app.geeflow.data.device.impl.controller

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow

internal enum class WendougeeLinkFailure { Disconnected, MissingModbusReplies }

/** Counts awake checks so iPad suspension does not immediately expire a healthy session. */
internal suspend fun awaitWendougeeLinkFailure(
    replies: StateFlow<Long>,
    isReady: () -> Boolean,
    isDisconnected: () -> Boolean,
): WendougeeLinkFailure {
    var lastReplyCount = replies.value
    var missedChecks = 0
    while (true) {
        delay(WATCHDOG_INTERVAL_MS)
        if (isDisconnected()) return WendougeeLinkFailure.Disconnected

        val replyCount = replies.value
        missedChecks = if (isReady() && replyCount == lastReplyCount) missedChecks + 1 else 0
        if (missedChecks >= MAX_SILENT_CHECKS) return WendougeeLinkFailure.MissingModbusReplies
        lastReplyCount = replyCount
    }
}

private const val MAX_SILENT_CHECKS = 8
