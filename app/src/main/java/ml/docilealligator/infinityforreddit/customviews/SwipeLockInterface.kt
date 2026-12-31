package ml.docilealligator.infinityforreddit.customviews

interface SwipeLockInterface {
    fun lockSwipe()
    fun unlockSwipe()
    fun setSwipeLocked(swipeLocked: Boolean) {}
}
