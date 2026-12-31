package ml.docilealligator.infinityforreddit.ui

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import ml.docilealligator.infinityforreddit.ui.state.UiEvent
import ml.docilealligator.infinityforreddit.ui.state.UiState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UiStateTest {
    @Test
    fun loadFailureRetryAndEmptyResultsRemainDistinct() {
        val state = MutableStateFlow<UiState<List<String>>>(UiState.Loading)
        val cause = IllegalStateException("offline")
        val failure = UiState.Error("load failed", cause)
        assertTrue(state.compareAndSet(UiState.Loading, failure))
        assertSame(cause, (state.value as? UiState.Error)?.cause)
        assertTrue(state.compareAndSet(failure, UiState.Loading))
        assertTrue(state.compareAndSet(UiState.Loading, UiState.Success(listOf("r/test"))))
        assertTrue(state.compareAndSet(UiState.Success(listOf("r/test")), UiState.Empty))
        assertSame(UiState.Empty, state.value)
    }

    @Test
    fun eventsQueueInOrderBeforeCollectionAndPreserveDuplicates() = runBlocking {
        withTimeout(2_000) {
            val events = UiEvent<String>()
            assertTrue(events.trySend("first"))
            events.send("second")
            assertTrue(events.trySend("second"))
            assertEquals(listOf("first", "second", "second"), events.events.take(3).toList())
        }
    }

    @Test
    fun competingCollectorsReceiveEachEventOnce() = runBlocking {
        withTimeout(2_000) {
            val events = UiEvent<Int>()
            val first = async(start = CoroutineStart.UNDISPATCHED) { events.events.first() }
            val second = async(start = CoroutineStart.UNDISPATCHED) { events.events.first() }
            events.send(1)
            events.send(2)
            assertEquals(setOf(1, 2), setOf(first.await(), second.await()))
        }
    }

    @Test
    fun stoppingACollectorLeavesTheChannelOpenWithoutReplayingConsumedEvents() = runBlocking {
        withTimeout(2_000) {
            val events = UiEvent<String>()
            events.send("consumed")
            assertEquals("consumed", events.events.first())
            val stopped = async(start = CoroutineStart.UNDISPATCHED) { events.events.first() }
            stopped.cancelAndJoin()
            assertTrue(events.trySend("queued"))
            assertEquals("queued", events.events.first())
        }
    }
}
