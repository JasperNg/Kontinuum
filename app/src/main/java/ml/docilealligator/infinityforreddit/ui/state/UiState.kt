package ml.docilealligator.infinityforreddit.ui.state

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Success inherits the payload's stability. T may be a mutable legacy model. */
sealed interface UiState<out T> {
    @Immutable
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
    @Immutable
    data object Empty : UiState<Nothing>
}

/**
 * Buffered single-consumer effects (snackbars, focus requests). A stopped screen can
 * receive queued events when it starts again. Keep durable results in UiState because
 * cancellation during delivery or process death may discard an effect.
 */
@Stable
class UiEvent<E> {
    private val channel = Channel<E>(Channel.BUFFERED)
    val events: Flow<E> = channel.receiveAsFlow()

    suspend fun send(event: E) = channel.send(event)
    fun trySend(event: E): Boolean = channel.trySend(event).isSuccess
}

/** Collect sequentially without restarting collection when the callback changes. */
@Composable
fun <E> ObserveAsEvents(
    events: Flow<E>,
    minActiveState: Lifecycle.State = Lifecycle.State.STARTED,
    onEvent: suspend (E) -> Unit,
) {
    val owner = LocalLifecycleOwner.current
    val handler by rememberUpdatedState(onEvent)
    LaunchedEffect(events, owner, minActiveState) {
        owner.lifecycle.repeatOnLifecycle(minActiveState) {
            events.collect { handler(it) }
        }
    }
}
