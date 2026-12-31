package ml.docilealligator.infinityforreddit.subreddit

import android.os.Handler
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.thing.RedditListingSource
import ml.docilealligator.infinityforreddit.thing.SortType
import retrofit2.Retrofit

class SubredditListingDataSource(
    private val executor: Executor,
    private val handler: Handler,
    private val retrofit: Retrofit,
    private val oauthRetrofit: Retrofit,
    private val query: String?,
    private val sortType: SortType,
    private val accessToken: String?,
    private val accountName: String,
    private val nsfw: Boolean,
    private val excludedSubreddits: ExcludedSubreddits,
) : RedditListingSource<SubredditData>() {
    fun hasSubredditLiveData() = hasItems

    override fun fetch(
        cursor: String?, success: (List<SubredditData>, String?) -> Unit, failure: () -> Unit,
    ) {
        FetchSubredditData.fetchSubredditListingData(
            executor, handler, retrofit, oauthRetrofit, query, cursor, sortType.type, accessToken, accountName, nsfw,
            object : FetchSubredditData.FetchSubredditListingDataListener {
                override fun onFetchSubredditListingDataSuccess(subredditData: ArrayList<SubredditData>, after: String) {
                    val kept = excludedSubreddits.filter(subredditData)
                    val next = after.normalized()?.takeUnless { it == cursor }
                    // Paging treats an empty page as the end. Skip pages emptied by exclusions.
                    if (kept.isEmpty() && subredditData.isNotEmpty() && next != null && !isInvalid) {
                        fetch(next, success, failure)
                    } else success(kept, next)
                }

                override fun onFetchSubredditListingDataFail() = failure()
            },
        )
    }

    override fun errorMessage(initial: Boolean) = "Error retrieving subreddit list"
}
