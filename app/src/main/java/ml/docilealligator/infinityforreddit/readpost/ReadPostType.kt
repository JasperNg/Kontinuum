package ml.docilealligator.infinityforreddit.readpost

import androidx.annotation.IntDef

@IntDef(
    ReadPostType.INVALID,
    ReadPostType.READ_POSTS,
    ReadPostType.ANONYMOUS_UPVOTED_POSTS,
    ReadPostType.ANONYMOUS_DOWNVOTED_POSTS,
    ReadPostType.ANONYMOUS_HIDDEN_POSTS,
    ReadPostType.ANONYMOUS_SAVED_POSTS,
    ReadPostType.LOCAL_SAVED_POSTS,
)
@Retention(AnnotationRetention.SOURCE)
annotation class ReadPostType {
    companion object {
        const val INVALID = -1
        const val READ_POSTS = 0
        const val ANONYMOUS_UPVOTED_POSTS = 1
        const val ANONYMOUS_DOWNVOTED_POSTS = 2
        const val ANONYMOUS_HIDDEN_POSTS = 3
        const val ANONYMOUS_SAVED_POSTS = 4
        // Routing tag only. Local saves are stored separately from read_posts.
        const val LOCAL_SAVED_POSTS = 5
    }
}
