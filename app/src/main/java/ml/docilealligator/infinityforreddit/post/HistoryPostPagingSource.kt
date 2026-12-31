package ml.docilealligator.infinityforreddit.post

import android.content.SharedPreferences
import androidx.paging.ListenableFuturePagingSource
import androidx.paging.PagingState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.gson.Gson
import java.io.IOException
import java.util.ArrayList
import java.util.LinkedHashSet
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPIKt
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.error.RedditError
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.NullReadPostsList
import ml.docilealligator.infinityforreddit.readpost.ReadPost
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.HttpException
import retrofit2.Retrofit

class HistoryPostPagingSource : ListenableFuturePagingSource<String, Post> {
    private val retrofit: Retrofit
    private val executor: Executor
    private val redditDataRoomDatabase: RedditDataRoomDatabase
    private val accessToken: String?
    private val accountName: String
    private val username: String
    private val readPostType: Int
    private val postFilter: PostFilter
    // See PostPagingSource#refreshPrewarmer.
    @Volatile private var refreshPrewarmer: RefreshPrewarmer<Post>? = null

    constructor(
        retrofit: Retrofit,
        executor: Executor,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        username: String,
        readPostType: Int,
        postFilter: PostFilter,
    ) : super() {
        this.retrofit = retrofit
        this.executor = executor
        this.redditDataRoomDatabase = redditDataRoomDatabase
        this.accessToken = accessToken
        this.accountName = accountName
        this.username = username
        this.readPostType = readPostType
        this.postFilter = postFilter
    }

    override fun getRefreshKey(state: PagingState<String, Post>): String? {
        return null
    }

    override fun loadFuture(params: LoadParams<String>): ListenableFuture<LoadResult<String, Post>> {
        return RefreshPrewarm.wrap(params, loadReadPosts(params, redditDataRoomDatabase),
                refreshPrewarmer, executor)
    }

    fun setRefreshPrewarmer(refreshPrewarmer: RefreshPrewarmer<Post>?) {
        this.refreshPrewarmer = refreshPrewarmer
    }

    fun transformData(readPosts: List<ReadPost>): LoadResult<String, Post> {
        val postIds = ArrayList<String>()
        var lastItem: Long = 0
        for (readPost in readPosts) {
            postIds.add(readPost.id)
            lastItem = readPost.time
        }

        try {
            // Reddit refuses /api/info for some client IDs (issue #476), so the lookup can fetch
            // each post on its own instead.
            val api = retrofit.create(RedditAPIKt::class.java)
            val lookup = if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) PostLookup.forApi(api) else PostLookup.forOauthApi(api, APIUtils.getOAuthHeader(accessToken), APIUtils.useOldApiInfo())
            val response = lookup.loadBlocking(postIds)
            if (response.isSuccessful) {
                val responseString = response.body()
                val newPosts = ParsePost.parsePostsSync(responseString, -1, postFilter, NullReadPostsList.getInstance())
                if (newPosts == null) {
                    return LoadResult.Error(PostPagingSource.PostPagingSourceError(response.code(), "Error parsing posts"))
                } else {
                    if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                        setMetadataToAnonymousPosts(newPosts)
                    }

                    // By rows, not posts: a post that is gone, private or filtered out is left out
                    // of the page, and must not end the history before the rows after it.
                    if (readPosts.size < 25) {
                        return LoadResult.Page(ArrayList(newPosts), null, null)
                    }
                    return LoadResult.Page(ArrayList(newPosts), null, lastItem.toString())
                }
            } else {
                try {
                    response.errorBody().use { errorBody ->
                        if (errorBody != null) {
                            // Gson returns null for an empty or literal-null body. Reading the reason
                            // off it threw an NPE that the catch below swallowed, silently discarding
                            // the specific reason instead of reporting it.
                            val redditError = Gson().fromJson(errorBody.string(), RedditError::class.java)
                            if (redditError != null) {
                                return LoadResult.Error(PostPagingSource.PostPagingSourceError(response.code(), redditError.reason))
                            }
                        }
                    }
                } catch (e: Exception) {
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    e.printStackTrace()
                }
                return LoadResult.Error(PostPagingSource.PostPagingSourceError(response.code(), null))
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return LoadResult.Error(PostPagingSource.PostPagingSourceError(0, "Error getting response"))
        }
    }

    private fun setMetadataToAnonymousPosts(posts: LinkedHashSet<Post>) {
        for (p in posts) {
            when (readPostType) {
                ReadPostType.ANONYMOUS_UPVOTED_POSTS -> {
                    p.voteType = 1
                }
                ReadPostType.ANONYMOUS_DOWNVOTED_POSTS -> {
                    p.voteType = -1
                }
                ReadPostType.ANONYMOUS_HIDDEN_POSTS -> {
                    p.isHidden = true
                }
                ReadPostType.ANONYMOUS_SAVED_POSTS -> {
                    p.isSaved = true
                }
            }
        }

        val readPostsInDatabase = redditDataRoomDatabase.readPostDao().getAllReadPostsForMetadata(
                accountName, readPostType, posts.map { it.id })
        val existingPostsMap = posts.associateBy { it.id }
        for (r in readPostsInDatabase) {
            val existingPost = existingPostsMap.get(r.id)
            if (existingPost != null) {
                when (r.readPostType) {
                    ReadPostType.ANONYMOUS_UPVOTED_POSTS -> {
                        existingPost.voteType = 1
                    }
                    ReadPostType.ANONYMOUS_DOWNVOTED_POSTS -> {
                        existingPost.voteType = -1
                    }
                    ReadPostType.ANONYMOUS_HIDDEN_POSTS -> {
                        existingPost.isHidden = true
                    }
                    ReadPostType.ANONYMOUS_SAVED_POSTS -> {
                        existingPost.isSaved = true
                    }
                }
            }
        }
    }

    private fun loadReadPosts(loadParams: LoadParams<String>, redditDataRoomDatabase: RedditDataRoomDatabase): ListenableFuture<LoadResult<String, Post>> {
        val before = loadParams.key?.toLongOrNull()
        val readPosts = redditDataRoomDatabase.readPostDao().getAllReadPostsListenableFuture(username, before, readPostType)

        val pageFuture = Futures.transform(readPosts, this::transformData, executor)

        val partialLoadResultFuture = Futures.catching(pageFuture, HttpException::class.java,
                        { LoadResult.Error<String, Post>(it) }, executor)

        return Futures.catching(partialLoadResultFuture,
                IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
    }
}
