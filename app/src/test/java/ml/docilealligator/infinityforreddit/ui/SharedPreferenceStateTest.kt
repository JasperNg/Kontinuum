package ml.docilealligator.infinityforreddit.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.content.SharedPreferences.OnSharedPreferenceChangeListener
import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Composition
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.State
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceInt
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceString
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceStringSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class SharedPreferenceStateTest {
    // These helpers install effects but emit no UI nodes. Initial composition is synchronous,
    // and the test reads the returned State directly as the IO reads complete.
    private class NoNodes : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun onClear() = Unit
    }

    private class TrackedPreferences(private val delegate: SharedPreferences) : SharedPreferences by delegate {
        val listeners = mutableSetOf<OnSharedPreferenceChangeListener>()

        override fun registerOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) {
            listeners.add(listener)
            delegate.registerOnSharedPreferenceChangeListener(listener)
        }

        override fun unregisterOnSharedPreferenceChangeListener(listener: OnSharedPreferenceChangeListener) {
            listeners.remove(listener)
            delegate.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }

    private class PreferenceHost(private val composition: Composition) : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)

        fun setContent(content: @Composable () -> Unit) {
            composition.setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides this, content = content)
            }
        }
    }

    private fun withPreferences(test: suspend (TrackedPreferences, PreferenceHost) -> Unit) = runBlocking {
        val prefs = TrackedPreferences(
            RuntimeEnvironment.getApplication().getSharedPreferences("compose", Context.MODE_PRIVATE)
        )
        val recomposer = Recomposer(coroutineContext)
        val composition = Composition(NoNodes(), recomposer)
        val host = PreferenceHost(composition)
        host.lifecycle.currentState = Lifecycle.State.STARTED
        try {
            test(prefs, host)
        } finally {
            composition.dispose()
            recomposer.cancel()
        }
        assertTrue("Listeners still registered after disposal", prefs.listeners.isEmpty())
        host.lifecycle.currentState = Lifecycle.State.DESTROYED
    }

    private suspend fun <T> State<T>.awaitValue(expected: T) {
        withTimeoutOrNull(3_000) {
            while (value != expected) delay(1)
        }
        assertEquals(expected, value)
    }

    @Test
    fun readsStoredValuesAndReactsToChangesRemovalAndClear() = withPreferences { prefs, composition ->
        prefs.edit().putBoolean("enabled", true).putInt("count", 3).commit()
        lateinit var enabled: State<Boolean>
        lateinit var count: State<Int>
        composition.setContent {
            enabled = rememberSharedPreferenceBoolean(prefs, "enabled")
            count = rememberSharedPreferenceInt(prefs, "count", -1)
        }
        assertEquals(2, prefs.listeners.size)
        assertEquals(false, enabled.value)
        assertEquals(-1, count.value)
        enabled.awaitValue(true)
        count.awaitValue(3)

        prefs.edit().putInt("count", 7).remove("enabled").commit()
        count.awaitValue(7)
        enabled.awaitValue(false)
        prefs.edit().clear().commit()
        count.awaitValue(-1)

        composition.lifecycle.currentState = Lifecycle.State.CREATED
        assertTrue(prefs.listeners.isEmpty())
        prefs.edit().putInt("count", 8).commit()
        composition.lifecycle.currentState = Lifecycle.State.STARTED
        assertEquals(2, prefs.listeners.size)
        count.awaitValue(8)
    }

    @Test
    fun aWrongTypeFallsBackAndLaterValidWritesStillArrive() = withPreferences { prefs, composition ->
        lateinit var name: State<String>
        composition.setContent {
            name = rememberSharedPreferenceString(prefs, "name", "anonymous")
        }
        prefs.edit().putString("name", "first").commit()
        name.awaitValue("first")
        prefs.edit().putInt("name", 42).commit()
        name.awaitValue("anonymous")
        prefs.edit().putString("name", "second").commit()
        name.awaitValue("second")
    }

    @Test
    fun stringSetsRetainOldSnapshotsAndFollowReplacement() = withPreferences { prefs, composition ->
        lateinit var selected: State<Set<String>>
        composition.setContent {
            selected = rememberSharedPreferenceStringSet(prefs, "selected")
        }
        prefs.edit().putStringSet("selected", setOf("one", "two")).commit()
        selected.awaitValue(setOf("one", "two"))
        val previous = selected.value
        assertNotSame(prefs.getStringSet("selected", null), previous)
        prefs.edit().putStringSet("selected", setOf("three")).commit()
        selected.awaitValue(setOf("three"))
        assertEquals(setOf("one", "two"), previous)
        prefs.edit().remove("selected").commit()
        selected.awaitValue(emptySet())
    }
}
