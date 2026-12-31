package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.util.AttributeSet
import androidx.recyclerview.widget.LinearLayoutManager

open class LinearLayoutManagerBugFixed : LinearLayoutManager {
    constructor(context: Context) : super(context)

    constructor(context: Context, orientation: Int, reverseLayout: Boolean) :
        super(context, orientation, reverseLayout)

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int) :
        super(context, attrs, defStyleAttr, defStyleRes)

    override fun supportsPredictiveItemAnimations() = false

    fun setStackFromEndAndReturnCurrentObject() = apply { stackFromEnd = true }
}
