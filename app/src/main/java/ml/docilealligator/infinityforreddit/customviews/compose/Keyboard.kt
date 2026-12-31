package ml.docilealligator.infinityforreddit.customviews.compose

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationSource
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalDensity

@Composable
fun keyboardVisibilityState(): State<Boolean> {
    val ime = WindowInsets.ime
    val density = LocalDensity.current
    return remember(ime, density) { derivedStateOf { ime.getBottom(density) > 0 } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ObserveKeyboardAnimationEnd(
    onKeyboardAnimationFinished: (isVisible: Boolean) -> Unit
) {
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val imeTarget = WindowInsets.imeAnimationTarget
    val imeSource = WindowInsets.imeAnimationSource
    val onFinished by rememberUpdatedState(onKeyboardAnimationFinished)

    LaunchedEffect(density, imeInsets, imeTarget, imeSource) {
        snapshotFlow {
            val currentBottom = imeInsets.getBottom(density)
            val targetBottom = imeTarget.getBottom(density)
            val sourceBottom = imeSource.getBottom(density)

            if (targetBottom == sourceBottom && currentBottom == targetBottom) currentBottom > 0 else null
        }.collect { visible ->
            if (visible != null) onFinished(visible)
        }
    }
}
