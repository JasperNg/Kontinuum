package ml.docilealligator.infinityforreddit.events

import ml.docilealligator.infinityforreddit.subreddit.Flair

class FlairSelectedEvent(
    @JvmField var viewPostDetailFragmentId: Long,
    @JvmField var flair: Flair,
)
