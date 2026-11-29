package app.geeflow.data.device.impl.controller

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@OptIn(ExperimentalCoroutinesApi::class)
class WendougeeLinkWatchdogTest {
    @Test
    fun connectedRadioWithoutModbusRepliesIsUnresponsive() = runTest {
        val replies = MutableStateFlow(0L)
        val result = async { awaitWendougeeLinkFailure(replies, { true }, { false }) }

        advanceTimeBy(7_000)
        runCurrent()
        assertFalse(result.isCompleted)

        advanceTimeBy(1_000)
        assertEquals(WendougeeLinkFailure.MissingModbusReplies, result.await())
    }

    @Test
    fun initializationAndOccasionalMissingRepliesDoNotResetTheSession() = runTest {
        val replies = MutableStateFlow(0L)
        var ready = false
        var disconnected = false
        val result = async { awaitWendougeeLinkFailure(replies, { ready }, { disconnected }) }

        advanceTimeBy(12_000)
        runCurrent()
        assertFalse(result.isCompleted)
        ready = true
        repeat(3) {
            advanceTimeBy(7_000)
            replies.value++
            runCurrent()
        }
        assertFalse(result.isCompleted)

        disconnected = true
        assertEquals(WendougeeLinkFailure.Disconnected, result.await())
    }
}
