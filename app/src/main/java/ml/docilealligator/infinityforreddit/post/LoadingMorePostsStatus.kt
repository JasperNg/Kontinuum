package ml.docilealligator.infinityforreddit.post

import androidx.annotation.IntDef

@IntDef(
    LoadingMorePostsStatus.LOADING,
    LoadingMorePostsStatus.FAILED,
    LoadingMorePostsStatus.LOADED,
    LoadingMorePostsStatus.NO_MORE_POSTS,
    LoadingMorePostsStatus.NOT_LOADING,
)
@Retention(AnnotationRetention.SOURCE)
annotation class LoadingMorePostsStatus {
    companion object {
        const val LOADING = 0
        const val FAILED = 1
        const val LOADED = 2
        const val NO_MORE_POSTS = 3
        const val NOT_LOADING = 4
    }
}
