package ml.docilealligator.infinityforreddit.post

import androidx.paging.ListenableFuturePagingSource
import androidx.paging.PagingState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import java.io.IOException
import java.util.ArrayList
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPIKt
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.localsaved.LocalSavedThing
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.NullReadPostsList
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SavedSearchCache
import ml.docilealligator.infinityforreddit.utils.SavedThingSearchFilter
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit

/**
 * Paging source for the Local Saved "posts" tab. Reads promoted post fullnames (t3_) from the
 * local_saved table and hydrates them live through [PostLookup]. Mirrors
 * [HistoryPostPagingSource] but is sourced from the local_saved table (logged-in only).
 */
class LocalSavedPostPagingSource : ListenableFuturePagingSource<String, Post> {
    companion object {
        private const val INFO_BATCH_SIZE = 100
    }

    private val oauthRetrofit: Retrofit
    private val executor: Executor
    private val redditDataRoomDatabase: RedditDataRoomDatabase
    private val accessToken: String?
    private val accountName: String
    private val postFilter: PostFilter
    private val searchQuery: String?
    // Full unfiltered local_saved posts listing, shared with the ViewModel so a refined query filters
    // it in memory instead of re-hydrating every post again (null when not searching).
    private val savedSearchCache: SavedSearchCache<Post>?
    // See PostPagingSource#refreshPrewarmer.
    @Volatile private var refreshPrewarmer: RefreshPrewarmer<Post>? = null

    // /api/info accepts up to 100 fullnames per call; the load-all search path hydrates in batches
    // of this size, which is also as many posts as one batch fetches one by one without it.

    constructor(
        oauthRetrofit: Retrofit,
        executor: Executor,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        postFilter: PostFilter,
        searchQuery: String?,
        savedSearchCache: SavedSearchCache<Post>?,
    ) : super() {
        this.oauthRetrofit = oauthRetrofit
        this.executor = executor
        this.redditDataRoomDatabase = redditDataRoomDatabase
        this.accessToken = accessToken
        this.accountName = accountName
        this.postFilter = postFilter
        this.searchQuery = searchQuery
        this.savedSearchCache = savedSearchCache
    }

    private fun isSearchActive(): Boolean {
        return !searchQuery.isNullOrBlank()
    }

    override fun getRefreshKey(state: PagingState<String, Post>): String? {
        return null
    }

    override fun loadFuture(params: LoadParams<String>): ListenableFuture<LoadResult<String, Post>> {
        if (isSearchActive()) {
            // Load the whole local_saved posts list, hydrate, filter, and return every match at once
            // (with the normal loading indicator) rather than trickling in as pages arrive.
            val searchFuture = Futures.submit(this::loadAllFiltered, executor)
            val partial = Futures.catching(searchFuture, HttpException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
            val searchResult = Futures.catching(partial, IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
            return RefreshPrewarm.wrap(params, searchResult, refreshPrewarmer, executor)
        }

        val before = params.key?.toLongOrNull()
        val promoted = redditDataRoomDatabase.localSavedThingDao().getPromotedPosts(accountName, before)

        val pageFuture = Futures.transform(promoted, this::transformData, executor)

        val partialLoadResultFuture = Futures.catching(pageFuture, HttpException::class.java, { LoadResult.Error<String, Post>(it) }, executor)

        val pageResult = Futures.catching(partialLoadResultFuture, IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
        return RefreshPrewarm.wrap(params, pageResult, refreshPrewarmer, executor)
    }

    fun setRefreshPrewarmer(refreshPrewarmer: RefreshPrewarmer<Post>?) {
        this.refreshPrewarmer = refreshPrewarmer
    }

    private @Throws(IOException::class)
    fun loadAllFiltered(): LoadResult<String, Post> {
        // A refined query reuses the listing already hydrated for this search session.
        val cached = savedSearchCache?.snapshot()
        if (cached != null) {
            return filterToPage(cached)
        }

        val promotedPosts = redditDataRoomDatabase.localSavedThingDao().getAllPromotedPostsSync(accountName)
        val allPosts = ArrayList<Post>()

        for (start in 0 until promotedPosts.size step INFO_BATCH_SIZE) {
            val end = Math.min(start + INFO_BATCH_SIZE, promotedPosts.size)
            val response = lookUp(promotedPosts.subList(start, end))
            if (!response.isSuccessful) {
                return LoadResult.Error(Exception("Response failed"))
            }
            val newPosts = ParsePost.parsePostsSync(response.body(), -1, postFilter,
                    NullReadPostsList.getInstance())
            if (newPosts == null) {
                return LoadResult.Error(Exception("Error parsing posts"))
            }
            for (p in newPosts) {
                p.isSaved = true
                allPosts.add(p)
            }
        }

        // Cache the full unfiltered hydrate so refining the query filters it in memory.
        if (savedSearchCache != null) {
            savedSearchCache.set(allPosts)
        }
        return filterToPage(allPosts)
    }

    private fun filterToPage(unfiltered: List<Post>): LoadResult<String, Post> {
        val matches = ArrayList<Post>()
        for (p in unfiltered) {
            if (SavedThingSearchFilter.matches(p, searchQuery)) {
                matches.add(p)
            }
        }
        return LoadResult.Page(matches, null, null)
    }

    /**
     * The posts behind `things`, in order. Reddit refuses /api/info for some client IDs (issue
     * #476), so the lookup can fetch each post on its own instead.
     */
    private @Throws(IOException::class)
    fun lookUp(things: List<LocalSavedThing>): Response<String> {
        val postIds = ArrayList<String>(things.size)
        for (t in things) {
            // Stored value is a full name (t3_...); the lookup takes the bare id.
            val fullName = t.fullName
            postIds.add(if (fullName.startsWith("t3_")) fullName.substring(3) else fullName)
        }
        return PostLookup.forOauthApi(oauthRetrofit.create(RedditAPIKt::class.java),
                APIUtils.getOAuthHeader(accessToken), APIUtils.useOldApiInfo()).loadBlocking(postIds)
    }

    private fun transformData(promotedPosts: List<LocalSavedThing>): LoadResult<String, Post> {
        if (promotedPosts.isEmpty()) {
            return LoadResult.Page(ArrayList(), null, null)
        }
        val lastItem = promotedPosts.get(promotedPosts.size - 1).time

        try {
            val response = lookUp(promotedPosts)
            if (response.isSuccessful) {
                val newPosts = ParsePost.parsePostsSync(response.body(), -1, postFilter,
                        NullReadPostsList.getInstance())
                if (newPosts == null) {
                    return LoadResult.Error(Exception("Error parsing posts"))
                }
                for (p in newPosts) {
                    p.isSaved = true
                }
                if (promotedPosts.size < 25) {
                    return LoadResult.Page(ArrayList(newPosts), null, null)
                }
                return LoadResult.Page(ArrayList(newPosts), null, lastItem.toString())
            } else {
                return LoadResult.Error(Exception("Response failed"))
            }
        } catch (e: IOException) {
            e.printStackTrace()
            return LoadResult.Error(Exception("Response failed"))
        }
    }
}
