package ml.docilealligator.infinityforreddit.activities

import com.google.android.material.appbar.AppBarLayout
import kotlin.math.abs

abstract class AppBarStateChangeListener : AppBarLayout.OnOffsetChangedListener {
    enum class State { EXPANDED, COLLAPSED, IDLE }

    private var currentState = State.IDLE
    private var lastOffset = -1

    final override fun onOffsetChanged(appBarLayout: AppBarLayout, verticalOffset: Int) {
        if (lastOffset == verticalOffset) return
        lastOffset = verticalOffset

        val state = when {
            verticalOffset == 0 -> State.EXPANDED
            abs(verticalOffset) >= appBarLayout.totalScrollRange -> State.COLLAPSED
            else -> State.IDLE
        }
        if (state != currentState) {
            currentState = state
            onStateChanged(appBarLayout, state)
        }
    }

    abstract fun onStateChanged(appBarLayout: AppBarLayout, state: State)
}
