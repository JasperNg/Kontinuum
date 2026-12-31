package ml.docilealligator.infinityforreddit.ui.settings

import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.LifecycleStartEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Read-only snapshots, initially the supplied default. Write through the same editor as
 * legacy screens. SharedPreferences can block on its first read while the XML is loading.
 */
@Composable
internal fun <T> rememberPreferenceSnapshot(
    preferences: SharedPreferences,
    keys: Set<String>,
    default: T,
    read: SharedPreferences.() -> T,
): State<T> {
    val state = remember(preferences, keys, default) { mutableStateOf(default) }
    val scope = rememberCoroutineScope()
    // Keep a strong reference for as long as the listener is registered.
    LifecycleStartEffect(preferences, keys, default) {
        val changes = Channel<Unit>(Channel.CONFLATED)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, changed ->
            // Android R+ can notify clear() with a null key.
            if (changed == null || changed in keys) changes.trySend(Unit)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        changes.trySend(Unit)
        val job = scope.launch {
            for (change in changes) {
                state.value = withContext(Dispatchers.IO) {
                    try {
                        preferences.read()
                    } catch (_: ClassCastException) {
                        // Backups from an older version may store this key with a different type.
                        default
                    }
                }
            }
        }
        onStopOrDispose {
            preferences.unregisterOnSharedPreferenceChangeListener(listener)
            changes.close()
            job.cancel()
        }
    }
    return state
}

@Composable
private fun <T> preferenceState(
    preferences: SharedPreferences,
    key: String,
    default: T,
    read: SharedPreferences.(String, T) -> T,
): State<T> = rememberPreferenceSnapshot(preferences, remember(key) { setOf(key) }, default) {
    read(key, default)
}

@Composable
fun rememberSharedPreferenceBoolean(
    preferences: SharedPreferences, key: String, default: Boolean = false,
): State<Boolean> = preferenceState(preferences, key, default, SharedPreferences::getBoolean)

@Composable
fun rememberSharedPreferenceInt(
    preferences: SharedPreferences, key: String, default: Int = 0,
): State<Int> = preferenceState(preferences, key, default, SharedPreferences::getInt)

@Composable
fun rememberSharedPreferenceString(
    preferences: SharedPreferences, key: String, default: String = "",
): State<String> = preferenceState(preferences, key, default) { name, fallback ->
    getString(name, fallback) ?: fallback
}

@Composable
fun rememberSharedPreferenceStringSet(
    preferences: SharedPreferences, key: String, default: Set<String> = emptySet(),
): State<Set<String>> = preferenceState(preferences, key, default) { name, fallback ->
    (getStringSet(name, fallback) ?: fallback).toSet()
}
