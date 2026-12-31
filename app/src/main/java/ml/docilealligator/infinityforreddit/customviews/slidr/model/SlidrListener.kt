package ml.docilealligator.infinityforreddit.customviews.slidr.model

interface SlidrListener {
    fun onSlideStateChanged(state: Int)
    fun onSlideChange(percent: Float)
    fun onSlideOpened()

    /** Return true to consume the close event. */
    fun onSlideClosed(): Boolean
}
