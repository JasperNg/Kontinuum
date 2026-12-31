package ml.docilealligator.infinityforreddit

interface SetAsWallpaperCallback {
    fun setToHomeScreen(viewPagerPosition: Int)
    fun setToLockScreen(viewPagerPosition: Int)
    fun setToBoth(viewPagerPosition: Int)
}
