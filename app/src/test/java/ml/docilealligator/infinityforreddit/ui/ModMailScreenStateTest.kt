package ml.docilealligator.infinityforreddit.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import ml.docilealligator.infinityforreddit.activities.modMailBanDuration
import ml.docilealligator.infinityforreddit.composescreens.refreshModMail
import ml.docilealligator.infinityforreddit.state.DataLoadState
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ModMailScreenStateTest {
    @Test
    fun successfulRefreshShowsLoadingUntilTheRequestCompletes() = runBlocking {
        val states = mutableListOf<DataLoadState<Unit>>()
        refreshModMail(states::add, { error("Unexpected fallback") }) {
            assertEquals(listOf(DataLoadState.Loading), states)
        }
        assertEquals(listOf(DataLoadState.Loading, DataLoadState.Success(Unit)), states)
    }

    @Test
    fun failedRefreshUsesTheExceptionMessageOrLocalizedFallback() = runBlocking {
        for (message in listOf("offline", null)) {
            val states = mutableListOf<DataLoadState<Unit>>()
            refreshModMail(states::add, { "retry" }) { throw IllegalStateException(message) }
            assertEquals(listOf(DataLoadState.Loading, DataLoadState.Error<Unit>(message ?: "retry")), states)
        }
    }

    @Test
    fun cancelledRefreshClearsTheSpinnerAndPropagatesCancellation() {
        val states = mutableListOf<DataLoadState<Unit>>()
        val cancellation = CancellationException("left screen")
        val thrown = assertThrows(CancellationException::class.java) {
            runBlocking { refreshModMail(states::add, { "retry" }) { throw cancellation } }
        }
        assertSame(cancellation, thrown)
        assertEquals(listOf(DataLoadState.Loading, DataLoadState.Idle), states)
    }

    @Test
    fun permanentBanIgnoresEmptyOrStaleDuration() {
        assertEquals(0, modMailBanDuration("", permanent = true))
        assertEquals(0, modMailBanDuration("12", permanent = true))
    }

    @Test
    fun temporaryBanRequiresANumberWithinTheDisplayedRange() {
        assertEquals(0, modMailBanDuration("0", permanent = false))
        assertEquals(999, modMailBanDuration("999", permanent = false))
        for (input in listOf("", "-1", "1.5", "1000", "99999999999999")) {
            assertNull(modMailBanDuration(input, permanent = false))
        }
    }
}
