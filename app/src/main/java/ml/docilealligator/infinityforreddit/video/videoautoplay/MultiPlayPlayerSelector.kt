package ml.docilealligator.infinityforreddit.video.videoautoplay

import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container

class MultiPlayPlayerSelector(
    var simultaneousAutoplayLimit: Int,
    /**
     * Supplies the adapter positions allowed to autoplay in a given container, so that videos and
     * animating gifs draw on one budget instead of a limit each. Returns null for a container the
     * unified budget does not cover -- the nested gallery players, whose order is an index within
     * their own gallery and so cannot be compared against feed positions -- and those fall back to
     * taking the first [simultaneousAutoplayLimit] candidates.
     */
    private val unifiedSelection: UnifiedSelection
) : PlayerSelector {

    fun interface UnifiedSelection {
        fun selectedPositions(container: Container): Set<Int>?
    }

    override fun select(
        container: Container,
        items: List<ToroPlayer>
    ): Collection<ToroPlayer> {
        if (simultaneousAutoplayLimit < 0) {
            return items
        }

        unifiedSelection.selectedPositions(container)?.let { allowed ->
            // The gif cards have already been ranked against these players by adapter position, so
            // a slot a gif won is simply absent here and the video below it stays paused.
            return items.filter { it.getPlayerOrder() in allowed }
        }

        return items.take(simultaneousAutoplayLimit)
    }

    override fun reverse(): PlayerSelector = PlayerSelector.DEFAULT_REVERSE
}
