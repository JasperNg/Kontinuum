package androidx.recyclerview.widget

/** Exposes RecyclerView's package-private calculation to the gallery grid tests. */
object GridLayoutManagerBorders {
    @JvmStatic
    fun of(spanCount: Int, totalSpace: Int): IntArray =
        GridLayoutManager.calculateItemBorders(null, spanCount, totalSpace)
}
