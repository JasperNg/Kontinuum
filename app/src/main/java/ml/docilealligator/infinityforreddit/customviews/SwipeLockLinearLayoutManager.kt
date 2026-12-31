package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.view.View

class SwipeLockLinearLayoutManager(
    context: Context,
    orientation: Int,
    reverseLayout: Boolean,
    private val swipeLockInterface: SwipeLockInterface?,
) : LinearLayoutManagerBugFixed(context, orientation, reverseLayout) {
    constructor(context: Context, swipeLockInterface: SwipeLockInterface?) :
        this(context, VERTICAL, false, swipeLockInterface)

    override fun addView(child: View) {
        super.addView(child)
        (child as? SwipeLockView)?.setSwipeLockInterface(swipeLockInterface)
    }
}
