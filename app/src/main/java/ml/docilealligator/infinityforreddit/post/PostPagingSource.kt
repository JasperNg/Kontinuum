package ml.docilealligator.infinityforreddit.post

import android.content.SharedPreferences
import androidx.paging.ListenableFuturePagingSource
import androidx.paging.PagingState
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.gson.Gson
import java.io.IOException
import java.util.ArrayList
import java.util.HashSet
import java.util.LinkedHashSet
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.Constants
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.error.RedditError
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.SavedPostCache
import ml.docilealligator.infinityforreddit.utils.SavedSearchCache
import ml.docilealligator.infinityforreddit.utils.SavedThingSearchFilter
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import retrofit2.HttpException
import retrofit2.Response
import retrofit2.Retrofit

class PostPagingSource private constructor(
    private val executor: Executor,
    private val retrofit: Retrofit,
    private val redditDataRoomDatabase: RedditDataRoomDatabase,
    private val accessToken: String?,
    private val accountName: String,
    private val sharedPreferences: SharedPreferences,
    private val postFeedScrolledPositionSharedPreferences: SharedPreferences?,
    @param:PostType private val postType: Int,
    private val sortType: SortType,
    private val postFilter: PostFilter,
    private val readPostsList: ReadPostsListInterface,
    private val subredditOrUserName: String? = null,
    private val query: String? = null,
    private val trendingSource: String? = null,
    private val multiRedditPath: String? = null,
    private val userWhere: String? = null,
    private val searchQuery: String? = null,
    private val savedSearchCache: SavedSearchCache<Post>? = null,
) : ListenableFuturePagingSource<String, Post>() {
    companion object {
        const val USER_WHERE_SUBMITTED = "submitted"
        const val USER_WHERE_UPVOTED = "upvoted"
        const val USER_WHERE_DOWNVOTED = "downvoted"
        const val USER_WHERE_HIDDEN = "hidden"
        const val USER_WHERE_SAVED = "saved"
        private const val HTTP_INTERNAL_SERVER_ERROR = 500
        // Reddit caps saved posts around 1,000. Leave room for partially filled pages.
        private const val SAVED_SEARCH_MAX_PAGES = 15
        private const val MIN_RESUME_FRACTION = 0.5f
        // Bound the extra requests when a filter hides every item in a feed.
        private const val MAX_BARREN_PAGE_HOPS = 5
        private const val BARREN_PAGE_HOP_LOAD_SIZE = 100
        private const val MERGED_MAIN_PAGE_SIZE = 75
        private const val MERGED_USER_PAGE_SIZE = 25
    }

    // Accumulated raw t3 listing children, built as pages are walked. Feeds the persistent
    // SavedPostCache (saved feed only) and the resume FeedCache (any feed, when the setting is on),
    // so that a later open can be served from disk with no network call.
    private val cacheChildren = JSONArray()
    private val cacheSeenFullnames: MutableSet<String> = HashSet<String>()
    // Resume where I left off. When resumeFeedKey is non-null this source accumulates its pages
    // under that key; resumeFromCache additionally asks the first load to come from disk. Both are
    // null/false when the setting is off, which is what makes the whole feature cost nothing.
    //
    // volatile for the same reason mediaOnly below is: the feed observes the setting now, so these
    // are written from the main thread the moment the user toggles it, which can be in the middle
    // of a load running on the paging executor. Without it that load reads a stale key, does not
    // accumulate its page, and the feed silently keeps not caching itself -- intermittently, which
    // is the worst way to have the bug this change exists to fix.
    @Volatile private var resumeFeedKey: String? = null
    @Volatile private var resumeFromCache = false
    @Volatile private var resumeExpectedCount = 0
    // The `after` cursor of the most recent page -- the key Paging would continue from. Stored with
    // the cache so a resumed feed pages onward instead of restarting at the top of the listing.
    private var resumeAfterToken: String? = null
    /**
     * Whether this feed's cache holds parsed posts rather than raw listing children.
     *
     * Set when a restore came from that shape, and it has to stick. Paging on from a parsed restore
     * accumulates raw children for the NEW pages only, and writing those would replace a cache of
     * the whole feed with one holding just the tail -- so the next launch would find its anchor
     * missing, fall back to the recorded index, and scroll that far into a feed that now starts a
     * hundred posts later. Wrong content, silently.
     */
    @Volatile private var cacheIsParsed = false
    // Whether this source has served a load yet. Past the first one, a keyless load is a refresh.
    private var hasLoaded = false
    private val posts = ArrayList<Post>()
    private val existingPostIds: MutableSet<String> = HashSet<String>()
    private var previousLastItem: String? = null
    private var multiRedditUsernamesFetched = false
    // A multireddit with users in it, whose posts are merged in alongside its own; null while it
    // has none. Its sources are the multireddit's own listing first, when it has subreddits, and
    // then mergedUsers in order.
    private var mergedListing: MergedListing? = null
    private var mergedUsers: List<String> = ArrayList<String>()
    private var mergedHasMain = false
    private var mergedPages = 0
    private var subredditOnlyName: String? = null

    /**
     * Whether the feed reading this source is showing media posts only, so that a page carrying no
     * media is a page it will display nothing from (issue #377).
     *
     * Only pagination consults this. The posts themselves are never dropped here -- the feed
     * filters them on the way out of the view model, which is what lets the setting be turned off
     * without refetching -- so all this changes is when a load is allowed to stop.
     *
     * Written from the main thread when the setting or the post layout changes, read on the
     * paging executor while a load runs, hence volatile. A change does not invalidate the source:
     * pages already loaded stay, and only the next load sees the new value.
     */
    @Volatile private var mediaOnly = false

    /**
     * Gets a refreshed page's first screen ready to draw before the feed shows it; see
     * [RefreshPrewarm.wrap]. Null while no feed is listening.
     *
     * Written from the main thread as the feed's view comes and goes, read when a load starts on
     * the paging executor, hence volatile.
     */
    @Volatile private var refreshPrewarmer: RefreshPrewarmer<Post>? = null

    /**
     * The country r/popular is narrowed to, and what fetches it; see [setPopularGeoFilter].
     * Both null on every other feed, and on r/popular when it shows Everywhere.
     *
     * Set from the main thread before the source serves a load, read on the paging executor,
     * hence volatile.
     */
    @Volatile private var popularGeoFetcher: PopularGeoFetcher? = null
    @Volatile private var popularGeoFilter: String? = null

    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        @PostType postType: Int,
        sortType: SortType?,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postType,
        sortType ?: SortType(SortType.Type.BEST),
        postFilter, readPostsList,
        subredditOrUserName = null,
    )

    // PostPagingSource.TYPE_SUBREDDIT || PostPagingSource.TYPE_ANONYMOUS_FRONT_PAGE || PostPagingSource.TYPE_ANONYMOUS_MULTIREDDIT:
    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        name: String?,
        @PostType postType: Int,
        sortType: SortType?,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postType,
        sortType ?: SortType(if (Constants.isFirehoseSubreddit(name)) SortType.Type.HOT else SortType.Type.BEST),
        postFilter, readPostsList,
        subredditOrUserName = name ?: "popular",
    )

    // PostPagingSource.TYPE_MULTI_REDDIT
    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        path: String?,
        query: String?,
        @PostType postType: Int,
        sortType: SortType?,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postType,
        sortType ?: SortType(SortType.Type.HOT),
        postFilter, readPostsList,
        multiRedditPath = path.orEmpty().removeSuffix("/"), query = query,
    )

    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        subredditOrUserName: String?,
        @PostType postType: Int,
        sortType: SortType?,
        postFilter: PostFilter,
        where: String?,
        searchQuery: String?,
        savedSearchCache: SavedSearchCache<Post>?,
        readPostsList: ReadPostsListInterface,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postType,
        sortType ?: SortType(SortType.Type.NEW),
        postFilter, readPostsList,
        subredditOrUserName = subredditOrUserName, userWhere = where,
        searchQuery = searchQuery, savedSearchCache = savedSearchCache,
    )

    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        subredditOrUserName: String?,
        query: String?,
        trendingSource: String?,
        @PostType postType: Int,
        sortType: SortType?,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postType,
        sortType ?: SortType(SortType.Type.RELEVANCE),
        postFilter, readPostsList,
        subredditOrUserName = subredditOrUserName, query = query, trendingSource = trendingSource,
    )

    class PostPagingSourceError(@JvmField val code: Int, reason: String?) : Exception(reason)

    override fun getRefreshKey(state: PagingState<String, Post>): String? {
        return null
    }

    fun setMediaOnly(mediaOnly: Boolean) {
        this.mediaOnly = mediaOnly
    }

    /**
     * Load a page the feed can actually show something from.
     *
     * Paging appends more data when the presenter reaches the end of what is on screen, and the
     * presenter asks by way of the item it is binding. A page every item of which is filtered out
     * downstream therefore ends the feed for good: nothing is presented, so nothing is bound, so no
     * hint is raised and no further page is ever requested. What the user sees is a blank feed with
     * no posts and no "no posts found" -- the latter is gated on end-of-pagination, which never
     * arrives either.
     *
     * Three things empty a page out from under the feed: a post filter that excludes everything
     * on it, "Media Posts Only" on a page of text and link posts, and Reddit repeating a cursor so
     * that [transformData] discards the lot as duplicates. All three land here as a page with
     * nothing to present and a next key still in hand, and the answer to all three is the same one
     * [loadUserPostsWithKey] already applies on the user listing: keep following the next key
     * until a page yields something, and hand back everything gathered on the way as one page.
     *
     * Nothing is discarded while hopping. The non-media and filtered-out posts are still returned
     * and still cached, so turning the setting back off shows them without a refetch.
     *
     * If [MAX_BARREN_PAGE_HOPS] pages go by with nothing to show, the page comes back with
     * a null next key. That is a deliberate lie about the listing being over, and the honest option
     * -- keeping the key -- is worse: it restores exactly the blank screen this exists to remove,
     * whereas ending pagination lets the feed say "no posts found", which is what a listing with no
     * media in its first several hundred posts effectively means.
     */
    override fun loadFuture(params: LoadParams<String>): ListenableFuture<LoadResult<String, Post>> {
        // A resume serves the posts the user already had, for the first load only and with no
        // network call. The cache read touches disk and parses, so it MUST run on the executor:
        // loadFuture() is invoked on the main thread (see loadUserPosts for the same constraint).
        hasLoaded = true
        val prewarmer = refreshPrewarmer
        if (params.key == null && resumeFromCache && resumeFeedKey != null) {
            resumeFromCache = false
            val resumed = Futures.submitAsync({
                val restored = loadFromFeedCache()
                if (restored != null) {
                    return@submitAsync Futures.immediateFuture(restored)
                }
                // Too little of the recorded feed survived. Fetch it instead, and note that the
                // fragment keys its scroll restore off the same cache, so it will not scroll.
                return@submitAsync loadPastBarrenPages(params, 0)
            }, executor)
            return RefreshPrewarm.wrap(params, resumed, prewarmer, executor)
        }
        return RefreshPrewarm.wrap(params, loadPastBarrenPages(params, 0), prewarmer, executor)
    }

    /**
     * Point this source at a resume cache entry.
     *
     * `fromCache` asks the first load to come from disk rather than the network.
     * `expectedCount` is how many posts the feed held when it was recorded, against which
     * [MIN_RESUME_FRACTION] decides whether what survived is still worth restoring onto.
     */
    fun hasLoaded(): Boolean {
        return hasLoaded
    }

    fun setResumeRequest(feedKey: String?, fromCache: Boolean, expectedCount: Int) {
        this.resumeFeedKey = feedKey
        this.resumeFromCache = fromCache && feedKey != null
        this.resumeExpectedCount = expectedCount
    }

    fun setRefreshPrewarmer(refreshPrewarmer: RefreshPrewarmer<Post>?) {
        this.refreshPrewarmer = refreshPrewarmer
    }

    /**
     * Narrow r/popular to `geoFilter`'s country, fetched through `fetcher`; a null
     * `geoFilter` is Everywhere, the ordinary listing. Ignored by every feed but r/popular.
     */
    fun setPopularGeoFilter(fetcher: PopularGeoFetcher?, geoFilter: String?) {
        this.popularGeoFetcher = fetcher
        this.popularGeoFilter = geoFilter
    }

    /**
     * Write what this source has accumulated to the resume cache, anchored on the post the user is
     * looking at so a trimmed window keeps what is above it. No-op when the setting is off or
     * nothing has been loaded yet.
     */
    fun storeFeedCache(anchorFullname: String?, shownPosts: List<Post>?) {
        val feedKey = resumeFeedKey
        if (feedKey == null) {
            return
        }
        // A snapshot, taken under the same lock the paging thread appends under, and never the live
        // accumulator. This runs on the main thread when the list comes to rest, which is exactly
        // when a load for the next page is in flight on the executor -- and FeedCache walks what it
        // is given on a third thread. Handing over the live JSONArray let all three touch one
        // ArrayList at once, for a ConcurrentModificationException or a half-written cache file.
        var snapshot: JSONArray
        val cursor: String?
        synchronized(cacheChildren) {
            if (cacheIsParsed || cacheChildren.length() == 0) {
                // Nothing raw to write. That is the mid-session case: the setting was turned on
                // after these pages had been fetched and parsed, so their JSON is long gone and
                // this feed would otherwise record a position with nothing behind it. The posts
                // themselves are still on screen, so they are what gets written -- handed in by the
                // fragment from the adapter's own snapshot, which is safe to read from the main
                // thread, unlike this source's list.
                if (shownPosts != null && !shownPosts.isEmpty()) {
                    cacheIsParsed = true
                    FeedCache.storeParsed(feedKey, shownPosts, resumeAfterToken, anchorFullname)
                }
                return
            }
            snapshot = JSONArray()
            for (i in 0 until cacheChildren.length()) {
                snapshot.put(cacheChildren.opt(i))
            }
            cursor = resumeAfterToken
        }
        FeedCache.store(feedKey, snapshot, cursor, anchorFullname)
    }

    /**
     * The feed the user left, rebuilt from disk, or null when there is no usable cache -- in which
     * case the caller falls through to the network.
     */
    private fun loadFromFeedCache(): LoadResult<String, Post>? {
        val feedKey = resumeFeedKey
        if (feedKey == null) {
            return null
        }
        val hit = FeedCache.load(feedKey, postFilter, readPostsList)
        if (hit == null || hit.posts.isEmpty()) {
            return null
        }
        if (resumeExpectedCount > 0 && hit.posts.size < resumeExpectedCount * MIN_RESUME_FRACTION) {
            return null
        }
        // Seed the dedup set and the accumulator from what came back: a page fetched after the
        // resume then appends to the feed instead of repeating it, and storing the cache again
        // writes the whole feed rather than only what arrived since the resume.
        for (p in hit.posts) {
            if (existingPostIds.add(p.id)) {
                posts.add(p)
            }
        }
        // An empty children array alongside posts means the entry was written in the parsed shape.
        // The feed has to keep writing it, or the next store would cover only what came after.
        cacheIsParsed = hit.children.length() == 0
        seedCacheChildren(hit.children)
        synchronized(cacheChildren) {
            resumeAfterToken = hit.afterToken
        }
        previousLastItem = hit.afterToken
        return LoadResult.Page(ArrayList(hit.posts), null, hit.afterToken)
    }

    private fun seedCacheChildren(children: JSONArray) {
        synchronized(cacheChildren) {
            for (i in 0 until children.length()) {
                val child = children.optJSONObject(i)
                if (child == null) {
                    continue
                }
                val data = child.optJSONObject(JSONUtils.DATA_KEY)
                val fullname = if (data == null) "" else data.optString(JSONUtils.NAME_KEY)
                if (fullname.isEmpty() || !cacheSeenFullnames.add(fullname)) {
                    continue
                }
                cacheChildren.put(child)
            }
        }
    }

    private fun loadPastBarrenPages(loadParams: LoadParams<String>, hopsSoFar: Int): ListenableFuture<LoadResult<String, Post>> {
        return Futures.transformAsync(loadOnce(loadParams), { result ->
            if (!(result is LoadResult.Page)) {
                return@transformAsync Futures.immediateFuture(result)
            }

            val page = result
            val nextKey = page.nextKey
            if (nextKey == null || presentsSomething(page.data)) {
                return@transformAsync Futures.immediateFuture(result)
            }

            if (hopsSoFar >= MAX_BARREN_PAGE_HOPS) {
                return@transformAsync Futures.immediateFuture(
                        LoadResult.Page(page.data, page.prevKey, null))
            }

            val nextParams = LoadParams.Append<String>(
                    nextKey,
                    Math.max(loadParams.loadSize, BARREN_PAGE_HOP_LOAD_SIZE),
                    loadParams.placeholdersEnabled)
            return@transformAsync Futures.transform(loadPastBarrenPages(nextParams, hopsSoFar + 1),
                    { tail -> concatenatePages(page, tail) }, executor)
        }, executor)
    }

    /**
     * Whether the feed will render at least one of these posts. Read posts are not considered: a
     * feed hiding those can still empty a page out, but that filter lives in the view model and the
     * source is not told about it.
     */
    private fun presentsSomething(pagePosts: List<Post>): Boolean {
        if (pagePosts.isEmpty()) {
            return false
        }
        if (!mediaOnly) {
            return true
        }
        for (post in pagePosts) {
            if (post.isMediaPost) {
                return true
            }
        }
        return false
    }

    /**
     * Joins a barren page to whatever the hop after it returned. The prev key stays the first page's
     * and the next key becomes the last one's, so the merged page keys as though it had been loaded
     * in one go. An error from the hop is returned as the error -- the head presents nothing on its
     * own, so surfacing it with a retry beats showing the blank feed.
     */
    private fun concatenatePages(head: LoadResult.Page<String, Post>, tail: LoadResult<String, Post>): LoadResult<String, Post> {
        if (!(tail is LoadResult.Page)) {
            return tail
        }
        val tailPage = tail
        val merged = ArrayList<Post>(head.data.size + tailPage.data.size)
        merged.addAll(head.data)
        merged.addAll(tailPage.data)
        return LoadResult.Page(merged, head.prevKey, tailPage.nextKey)
    }

    private fun loadOnce(loadParams: LoadParams<String>): ListenableFuture<LoadResult<String, Post>> {
        val api = retrofit.create(RedditAPI::class.java)
        when (postType) {
            PostType.FRONT_PAGE -> {
                return loadHomePosts(loadParams, api)
            }
            PostType.SUBREDDIT -> {
                return loadSubredditPosts(loadParams, api)
            }
            PostType.USER -> {
                return loadUserPosts(loadParams, api)
            }
            PostType.SEARCH -> {
                return loadSearchPosts(loadParams, api)
            }
            PostType.DUPLICATES -> {
                return loadDuplicatesPosts(loadParams, api)
            }
            PostType.MULTIREDDIT -> {
                return loadMultiRedditPosts(loadParams, api)
            }
            else -> {
                return loadAnonymousFrontPageOrMultiredditPosts(loadParams, api)
            }
        }
    }

    fun transformData(response: Response<String>): LoadResult<String, Post> {
        if (!response.isSuccessful) {
            //{"reason": "banned", "message": "Not Found", "error": 404}
            try {
                response.errorBody().use { errorBody ->
                    if (errorBody != null) {
                        // Gson returns null for an empty or literal-null body. Reading the reason
                        // off it threw an NPE that the catch below swallowed, silently discarding the
                        // specific reason instead of reporting it.
                        val redditError = Gson().fromJson(errorBody.string(), RedditError::class.java)
                        if (redditError != null) {
                            return LoadResult.Error(PostPagingSourceError(response.code(), redditError.reason))
                        }
                    }
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                e.printStackTrace()
            }
            return LoadResult.Error(PostPagingSourceError(response.code(), null))
        }
        return transformData(parseListing(response.body()), response.code())
    }

    // Parses the response body once and shares it (versus re-parsing for the posts and the `after`
    // separately, plus again for the Saved cache). Returns null on a null/malformed body.
    private fun parseListing(body: String?): JSONObject? {
        if (body == null) {
            return null
        }
        try {
            return JSONObject(body)
        } catch (e: JSONException) {
            return null
        }
    }

    private fun transformData(json: JSONObject?, responseCode: Int): LoadResult<String, Post> {
        val newPosts = ParsePost.parsePostsSync(json, -1, postFilter, readPostsList)
        if (newPosts == null) {
            return LoadResult.Error(PostPagingSourceError(responseCode, "Error parsing posts"))
        }
        var lastItem = ParsePost.getLastItem(json)
        val currentPostsSize = posts.size
        if (lastItem != null && lastItem.equals(previousLastItem)) {
            lastItem = null
        }
        previousLastItem = lastItem

        // Every feed type reaches this one method, which makes it the place the resume cache is
        // built from. Dedup by fullname means the saved feed accumulating here as well as in its
        // own walk costs nothing.
        if (resumeFeedKey != null) {
            // Cursor and pages under one lock, so a reader can never pair this page's posts with
            // the previous page's cursor. That mismatch would store posts sitting past their own
            // cursor, and the next resume would re-fetch a page the user already had and show it
            // twice.
            synchronized(cacheChildren) {
                resumeAfterToken = lastItem
            }
            accumulateCacheChildren(json)
        }

        if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
            setMetadataToAnonymousPosts(newPosts)
        }

        for (p in newPosts) {
            if (existingPostIds.contains(p.id)) {
                continue
            }

            existingPostIds.add(p.id)
            posts.add(p)
        }

        if (currentPostsSize == posts.size) {
            return LoadResult.Page(ArrayList(), null, lastItem)
        } else {
            // Copy the slice: subList() is a live view of posts, which a later load()
            // structurally modifies via add(), invalidating the view (CME on iteration).
            return LoadResult.Page(ArrayList(posts.subList(currentPostsSize, posts.size)), null, lastItem)
        }
    }

    private fun setMetadataToAnonymousPosts(posts: LinkedHashSet<Post>) {
        AnonymousPostState.apply(redditDataRoomDatabase.readPostDao(), accountName, posts)
    }

    private fun loadHomePosts(loadParams: LoadParams<String>, api: RedditAPI): ListenableFuture<LoadResult<String, Post>> {
        var bestPost: ListenableFuture<Response<String>>
        val afterKey: String?
        if (loadParams.key == null) {
            val savePostFeedScrolledPosition = sortType.type == SortType.Type.BEST && sharedPreferences.getBoolean(SharedPreferencesUtils.SAVE_FRONT_PAGE_SCROLLED_POSITION, false)
            if (savePostFeedScrolledPosition && postFeedScrolledPositionSharedPreferences != null) {
                afterKey = postFeedScrolledPositionSharedPreferences.getString(
                        accountName + SharedPreferencesUtils.FRONT_PAGE_SCROLLED_POSITION_FRONT_PAGE_BASE, null)
            } else {
                afterKey = null
            }
        } else {
            afterKey = loadParams.key
        }
        bestPost = api.getBestPostsListenableFuture(sortType.type, sortType.time, afterKey,
                APIUtils.getOAuthHeader(accessToken))

        val pageFuture = Futures.transform(bestPost, this::transformData, executor)

        val partialLoadResultFuture = Futures.catching(pageFuture, HttpException::class.java,
                        { LoadResult.Error<String, Post>(it) }, executor)

        return Futures.catching(partialLoadResultFuture,
                IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
    }

    private fun fetchSubredditPosts(loadParams: LoadParams<String>, api: RedditAPI, limit: Int): ListenableFuture<Response<String>> {
        val geoFetcher = popularGeoFetcher
        val geoFilter = popularGeoFilter
        if (geoFetcher != null && geoFilter != null && Constants.isPopular(subredditOrUserName) &&
                PopularGeoFilter.appliesTo(sortType.type)) {
            // A country goes out with Reddit's website token, the only token Reddit narrows
            // r/popular for (issue #510): the account's own reddit.com sign-in, so its votes and
            // saves come back, or a logged-out visitor's for the anonymous account. Sorts Reddit
            // does not narrow go out the ordinary way below.
            return geoFetcher.fetchAsync(accountName, sortType.type, sortType.time,
                    loadParams.key, limit, geoFilter)
        }
        // r/KontinuumAll is a name the app gives r/all's listing so a post filter can target it on
        // its own. Only the API path is rewritten; everything else keeps the KontinuumAll identity.
        val apiName = Constants.apiSubredditName(subredditOrUserName)
        if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
            return api.getSubredditBestPostsListenableFuture(apiName, sortType.type,
                    sortType.time, loadParams.key, limit)
        } else {
            return api.getSubredditBestPostsOauthListenableFuture(apiName, sortType.type,
                    sortType.time, loadParams.key, limit,
                    APIUtils.getOAuthHeader(accessToken))
        }
    }

    private fun loadSubredditPosts(loadParams: LoadParams<String>, api: RedditAPI): ListenableFuture<LoadResult<String, Post>> {
        var limit = APIUtils.subredditAPICallLimit(subredditOrUserName)
        val subredditPost = fetchSubredditPosts(loadParams, api, limit)

        // Retry with halved limit on HTTP 500
        val retryOnce = Futures.transformAsync(subredditPost, { response ->
            if (response.code() == HTTP_INTERNAL_SERVER_ERROR) {
                limit /= 2
                return@transformAsync fetchSubredditPosts(loadParams, api, limit)
            }
            return@transformAsync Futures.immediateFuture(response)
        }, executor)

        // Retry with halved limit again on HTTP 500
        val retryTwice = Futures.transformAsync(retryOnce, { response ->
            if (response.code() == HTTP_INTERNAL_SERVER_ERROR) {
                limit /= 2
                return@transformAsync fetchSubredditPosts(loadParams, api, limit)
            }
            return@transformAsync Futures.immediateFuture(response)
        }, executor)

        val pageFuture = Futures.transform(retryTwice, this::transformData, executor)

        val partialLoadResultFuture = Futures.catching(pageFuture, HttpException::class.java,
                        { LoadResult.Error<String, Post>(it) }, executor)

        return Futures.catching(partialLoadResultFuture,
                IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
    }

    private fun fetchUserPosts(api: RedditAPI, afterKey: String?): ListenableFuture<Response<String>> {
        if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
            return api.getUserPostsListenableFuture(subredditOrUserName, afterKey, sortType.type,
                    sortType.time, 100)
        } else {
            return api.getUserPostsOauthListenableFuture(APIUtils.AUTHORIZATION_BASE + accessToken,
                    subredditOrUserName, userWhere, afterKey, if (USER_WHERE_SUBMITTED.equals(userWhere)) sortType.type else null, if (USER_WHERE_SUBMITTED.equals(userWhere)) sortType.time else null, 100)
        }
    }

    private fun isSavedSearchActive(): Boolean {
        return !searchQuery.isNullOrBlank()
    }

    // The server-side Saved posts tab, the only user feed the hard-TTL SavedPostCache applies to.
    private fun isSavedFeed(): Boolean {
        return postType == PostType.USER && USER_WHERE_SAVED.equals(userWhere)
    }

    private fun loadUserPosts(loadParams: LoadParams<String>, api: RedditAPI): ListenableFuture<LoadResult<String, Post>> {
        val reset = loadParams.key == null

        if (isSavedSearchActive()) {
            // A refined query reuses the listing already walked for this search session (see
            // SavedSearchCache), so only the first query of a session hits the network.
            val cached = savedSearchCache?.snapshot()
            if (cached != null) {
                return Futures.immediateFuture(filterToPage(cached))
            }
            // First search after a tab reopen: if the persistent cache holds the whole saved list and
            // is still fresh, filter it instead of re-walking the network. The cache read touches Room
            // and disk, so it MUST run on the executor: loadFuture() is invoked on the main thread (the
            // feed is a PagingLiveData driven from a CoroutineLiveData on Dispatchers.Main.immediate).
            if (reset && isSavedFeed() && SavedPostCache.isFresh(accountName, userWhere)) {
                return Futures.submitAsync({
                    val hit = SavedPostCache.load(accountName, userWhere, postFilter, readPostsList)
                    if (hit != null && hit.complete) {
                        if (savedSearchCache != null) {
                            savedSearchCache.set(hit.posts)
                        }
                        return@submitAsync Futures.immediateFuture(filterToPage(hit.posts))
                    }
                    // Cache miss (file cleared / incomplete): walk the listing over the network.
                    return@submitAsync catchErrors(loadAllUserPostsFiltered(api, loadParams.key, 0))
                }, executor)
            }
            // Load the entire saved listing up front, then filter, so every match is presented at
            // once (with the normal loading indicator) rather than trickling in as pages arrive.
            return catchErrors(loadAllUserPostsFiltered(api, loadParams.key, 0))
        }

        // Tab open (no search): serve the whole saved list from the fresh persistent cache with no
        // network call. The cache read touches Room and disk, so it MUST run on the executor (see
        // above); loadFuture() runs on the main thread. nextKey null == "no more".
        if (reset && isSavedFeed() && SavedPostCache.isFresh(accountName, userWhere)) {
            return Futures.submitAsync({
                val hit = SavedPostCache.load(accountName, userWhere, postFilter, readPostsList)
                if (hit != null && hit.complete) {
                    return@submitAsync Futures.immediateFuture(LoadResult.Page(hit.posts, null, null))
                }
                // Cache miss after a fresh check (file cleared / incomplete): fall back to the network.
                return@submitAsync catchErrors(loadUserPostsWithKey(api, loadParams.key))
            }, executor)
        }
        return catchErrors(loadUserPostsWithKey(api, loadParams.key))
    }

    private fun filterToPage(unfiltered: List<Post>): LoadResult<String, Post> {
        val filtered = ArrayList<Post>()
        for (p in unfiltered) {
            if (SavedThingSearchFilter.matches(p, searchQuery)) {
                filtered.add(p)
            }
        }
        return LoadResult.Page(filtered, null, null)
    }

    // Collect this page's raw t3 children (deduped, in order) for the persistent SavedPostCache. The
    // whole unfiltered t3 listing is stored -- the current postFilter is re-applied on load -- so a
    // filter change needs no invalidation. Takes the already-parsed listing to avoid re-parsing.
    private fun accumulateCacheChildren(json: JSONObject?) {
        if (json == null) {
            return
        }
        try {
            val children = json.getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY)
            for (i in 0 until children.length()) {
                val child = children.getJSONObject(i)
                // Saved listings interleave t1 comments; the posts tab keeps only submissions.
                if (!"t3".equals(child.optString(JSONUtils.KIND_KEY))) {
                    continue
                }
                val fullname = child.getJSONObject(JSONUtils.DATA_KEY).optString(JSONUtils.NAME_KEY)
                if (fullname.isEmpty() || !cacheSeenFullnames.add(fullname)) {
                    continue
                }
                synchronized(cacheChildren) {
                    cacheChildren.put(child)
                }
            }
        } catch (e: JSONException) {
            // A malformed page just means a smaller cache; never fail the load over it.
        }
    }

    // Walks the saved/user listing from afterKey to the end (accumulating into `posts` with dedup),
    // then returns every post that matches the search query as a single terminal page (next key
    // null). Bounded by SAVED_SEARCH_MAX_PAGES; transformData's previousLastItem guard and the finite
    // listing also terminate it.
    private fun loadAllUserPostsFiltered(api: RedditAPI, afterKey: String?, pagesLoaded: Int): ListenableFuture<LoadResult<String, Post>> {
        val userPosts = fetchUserPosts(api, afterKey)
        return Futures.transformAsync(userPosts, { response ->
            if (!response.isSuccessful) {
                val error = LoadResult.Error<String, Post>(Exception("Error getting response"))
                return@transformAsync Futures.immediateFuture(error)
            }
            val json = parseListing(response.body())
            val newPosts = ParsePost.parsePostsSync(json, -1, postFilter, readPostsList)
            if (newPosts == null) {
                val error = LoadResult.Error<String, Post>(Exception("Error parsing posts"))
                return@transformAsync Futures.immediateFuture(error)
            }
            val lastItem = ParsePost.getLastItem(json)
            val repeated = lastItem != null && lastItem.equals(previousLastItem)
            previousLastItem = lastItem

            for (p in newPosts) {
                if (!existingPostIds.contains(p.id)) {
                    existingPostIds.add(p.id)
                    posts.add(p)
                }
            }

            // Keep the raw t3 children so a complete walk can be persisted for the Saved tab cache.
            if (isSavedFeed()) {
                accumulateCacheChildren(json)
            }

            val nextPagesLoaded = pagesLoaded + 1
            // Genuine end = Reddit gave a null/empty `after`. A repeated cursor also stops the walk
            // (defensive), but it may mean we stopped short, so it does NOT count the list as complete.
            val genuineEnd = lastItem == null || lastItem.isEmpty()
            val atEnd = genuineEnd || repeated || nextPagesLoaded >= SAVED_SEARCH_MAX_PAGES
            if (!atEnd) {
                return@transformAsync loadAllUserPostsFiltered(api, lastItem, nextPagesLoaded)
            }

            // Cache the full unfiltered walk so refining the query filters it in memory instead of
            // re-walking the listing over the network.
            if (savedSearchCache != null) {
                savedSearchCache.set(posts)
            }
            // Persist to disk so a later tab open is instant -- only when we truly reached the end
            // (a capped or repeated-cursor walk is not known to be the complete list).
            if (isSavedFeed() && genuineEnd) {
                SavedPostCache.store(accountName, userWhere, cacheChildren, true)
            }
            return@transformAsync Futures.immediateFuture(filterToPage(posts))
        }, executor)
    }

    // Saved/upvoted/downvoted/hidden listings interleave posts (t3) and comments (t1). A page that
    // contains only comments parses to zero posts, which would make us hand Paging an empty page with
    // a non-null next key — Paging 3 does not reliably continue from an empty page, so pagination
    // would stall wherever a run of saved comments begins. When that happens, keep following the next
    // key until a page yields at least one post or the listing ends (next key becomes null). The
    // listing is finite and transformData's previousLastItem guard nulls a repeated key, so this
    // terminates.
    private fun loadUserPostsWithKey(api: RedditAPI, afterKey: String?): ListenableFuture<LoadResult<String, Post>> {
        val userPosts = fetchUserPosts(api, afterKey)
        return Futures.transformAsync(userPosts, { response ->
            if (!response.isSuccessful) {
                return@transformAsync Futures.immediateFuture(LoadResult.Error(Exception("Error getting response")))
            }
            // Parse once and share the listing between transformData and the Saved-cache accumulation.
            val json = parseListing(response.body())
            val result = transformData(json, 200)
            // Accumulate raw children as the user pages so that reaching the end via normal browsing
            // (not just search) warms the persistent Saved cache too.
            if (isSavedFeed()) {
                accumulateCacheChildren(json)
            }
            if (result is LoadResult.Page) {
                val page = result
                if (page.data.isEmpty() && page.nextKey != null) {
                    return@transformAsync loadUserPostsWithKey(api, page.nextKey)
                }
                // Persist as complete only when Reddit genuinely ended the listing (null/empty
                // `after`). A null next key can also come from the repeated-cursor guard, which may
                // mean we stopped short -- getLastItem gives the raw `after` to tell them apart.
                if (isSavedFeed() && page.nextKey == null) {
                    val after = ParsePost.getLastItem(json)
                    if (after == null || after.isEmpty()) {
                        SavedPostCache.store(accountName, userWhere, cacheChildren, true)
                    }
                }
            }
            return@transformAsync Futures.immediateFuture(result)
        }, executor)
    }

    private fun loadSearchPosts(loadParams: LoadParams<String>, api: RedditAPI): ListenableFuture<LoadResult<String, Post>> {
        var searchPosts: ListenableFuture<Response<String>>
        if (subredditOrUserName == null) {
            if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
                searchPosts = api.searchPostsListenableFuture(query, loadParams.key, sortType.type, sortType.time,
                        trendingSource)
            } else {
                searchPosts = api.searchPostsOauthListenableFuture(query, loadParams.key, sortType.type,
                        sortType.time, trendingSource, APIUtils.getOAuthHeader(accessToken))
            }
        } else {
            if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
                searchPosts = api.searchPostsInSpecificSubredditListenableFuture(subredditOrUserName, query,
                        sortType.type, sortType.time, loadParams.key)
            } else {
                searchPosts = api.searchPostsInSpecificSubredditOauthListenableFuture(subredditOrUserName, query,
                        sortType.type, sortType.time, loadParams.key,
                        APIUtils.getOAuthHeader(accessToken))
            }
        }

        val pageFuture = Futures.transform(searchPosts, this::transformData, executor)

        val partialLoadResultFuture = Futures.catching(pageFuture, HttpException::class.java,
                        { LoadResult.Error<String, Post>(it) }, executor)

        return Futures.catching(partialLoadResultFuture,
                IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
    }

    private fun loadDuplicatesPosts(loadParams: LoadParams<String>, api: RedditAPI): ListenableFuture<LoadResult<String, Post>> {
        var duplicatesPosts: ListenableFuture<Response<String>>
        if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
            duplicatesPosts = api.getDuplicatesListenableFuture(subredditOrUserName, loadParams.key,
                    APIUtils.ANONYMOUS_USER_AGENT)
        } else {
            duplicatesPosts = api.getDuplicatesOauthListenableFuture(subredditOrUserName, loadParams.key,
                    APIUtils.getOAuthHeader(accessToken))
        }

        val pageFuture = Futures.transform(duplicatesPosts, this::transformDuplicatesData, executor)

        val partialLoadResultFuture = Futures.catching(pageFuture, HttpException::class.java,
                        { LoadResult.Error<String, Post>(it) }, executor)

        return Futures.catching(partialLoadResultFuture,
                IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
    }

    // Mirrors transformData() but reads the duplicates listing (element 1 of the response array)
    // rather than a top-level listing object.
    fun transformDuplicatesData(response: Response<String>): LoadResult<String, Post> {
        if (response.isSuccessful) {
            val responseString = response.body()
            val newPosts = ParsePost.parseDuplicatePostsSync(responseString, postFilter, readPostsList)
            var lastItem = ParsePost.getDuplicatesLastItem(responseString)
            if (newPosts == null) {
                return LoadResult.Error(PostPagingSourceError(response.code(), "Error parsing posts"))
            } else {
                val currentPostsSize = posts.size
                if (lastItem != null && lastItem.equals(previousLastItem)) {
                    lastItem = null
                }
                previousLastItem = lastItem

                if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
                    setMetadataToAnonymousPosts(newPosts)
                }

                for (p in newPosts) {
                    if (existingPostIds.contains(p.id)) {
                        continue
                    }

                    existingPostIds.add(p.id)
                    posts.add(p)
                }

                if (currentPostsSize == posts.size) {
                    return LoadResult.Page(ArrayList(), null, lastItem)
                } else {
                    // Copy the slice: subList() is a live view of posts, which a later load()
                    // structurally modifies via add(), invalidating the view (CME on iteration).
                    return LoadResult.Page(ArrayList(posts.subList(currentPostsSize, posts.size)), null, lastItem)
                }
            }
        } else {
            return LoadResult.Error(PostPagingSourceError(response.code(), null))
        }
    }

    private fun loadMultiRedditPosts(loadParams: LoadParams<String>, api: RedditAPI): ListenableFuture<LoadResult<String, Post>> {
        // When searching within multi-reddit, keep original behavior (no user post merging)
        if (!query.isNullOrEmpty()) {
            var multiRedditPosts: ListenableFuture<Response<String>>
            if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                multiRedditPosts = api.searchMultiRedditPostsListenableFuture(multiRedditPath, query, loadParams.key,
                        sortType.type, sortType.time)
            } else {
                multiRedditPosts = api.searchMultiRedditPostsOauthListenableFuture(multiRedditPath, query, loadParams.key,
                        sortType.type, sortType.time, APIUtils.getOAuthHeader(accessToken))
            }

            val pageFuture = Futures.transform(multiRedditPosts, this::transformData, executor)
            return catchErrors(pageFuture)
        }

        val merge = mergedListing
        if (merge != null) {
            return catchErrors(loadMergedPage(api, merge, null))
        }

        if (accountName.equals(Account.ANONYMOUS_ACCOUNT) || multiRedditUsernamesFetched) {
            var multiRedditPosts: ListenableFuture<Response<String>>
            if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                multiRedditPosts = api.getMultiRedditPostsListenableFuture(multiRedditPath, sortType.type,
                        loadParams.key, sortType.time)
            } else {
                multiRedditPosts = api.getMultiRedditPostsOauthListenableFuture(multiRedditPath, sortType.type,
                        loadParams.key, sortType.time, APIUtils.getOAuthHeader(accessToken), 100)
            }
            return catchErrors(Futures.transform(multiRedditPosts, this::transformData, executor))
        }

        // The first load asks the multireddit which users are in it while its first page is already
        // on the way, so that one with no users in it costs no extra wait.
        val firstPage = fetchMergedMainPage(api, loadParams.key)
        val info = api.getMultiRedditInfoListenableFuture(
                APIUtils.getOAuthHeader(accessToken), multiRedditPath)
        return catchErrors(Futures.transformAsync(info, { infoResponse ->
            val users = parseMultiRedditUsernames(infoResponse)
            multiRedditUsernamesFetched = true
            if (users.isEmpty()) {
                return@transformAsync Futures.transform(firstPage, this::transformData, executor)
            }
            mergedUsers = users
            mergedHasMain = true
            val newMerge = MergedListing(1 + users.size, sortType.type)
            mergedListing = newMerge
            return@transformAsync loadMergedPage(api, newMerge, firstPage)
        }, executor))
    }

    // The users added to a multireddit, which lists them among its subreddits as u_<name>. None when
    // its details did not load.
    private fun parseMultiRedditUsernames(response: Response<String>?): List<String> {
        val users = ArrayList<String>()
        val body = if (response == null || !response.isSuccessful) null else response.body()
        if (body == null) {
            return users
        }
        try {
            val subreddits = JSONObject(body).getJSONObject("data").getJSONArray("subreddits")
            for (i in 0 until subreddits.length()) {
                val name = subreddits.getJSONObject(i).getString("name")
                if (name.startsWith("u_")) {
                    users.add(name.substring(2))
                }
            }
        } catch (e: JSONException) {
            // Failed to parse multi-reddit info
        }
        return users
    }

    /**
     * Pages whichever listings of a merged multireddit have run dry and returns every post that can
     * now be placed; see [MergedListing]. Nothing is queued unless the multireddit's own page
     * came back, so a load that fails leaves the merge as it was and its retry asks again.
     */
    private fun loadMergedPage(
        api: RedditAPI,
        merge: MergedListing,
        firstMainPage: ListenableFuture<Response<String>>?,
    ): ListenableFuture<LoadResult<String, Post>> {
        var mainPage: ListenableFuture<out Response<String>?> = Futures.immediateFuture(null)
        val userSources = ArrayList<Int>()
        val userPages = ArrayList<ListenableFuture<Response<String>>>()
        for (source in merge.sourcesToFetch()) {
            if (mergedHasMain && source == 0) {
                mainPage = if (firstMainPage != null) firstMainPage else fetchMergedMainPage(api, merge.cursor(0))
            } else {
                userSources.add(source)
                userPages.add(fetchMergedUserPage(api, mergedUsers.get(if (mergedHasMain) source - 1 else source),
                        merge.cursor(source)))
            }
        }

        // A user whose listing fails to load drops out of the merge. The multireddit's own failing
        // fails the load, as it does for a multireddit with no users in it.
        val main = mainPage
        val users = Futures.successfulAsList(userPages)
        return Futures.whenAllSucceed(main, users).call({
            val mainResponse = Futures.getDone(main)
            if (mainResponse != null) {
                if (!mainResponse.isSuccessful) {
                    return@call transformData(mainResponse)
                }
                if (!addMergedPage(merge, 0, mainResponse)) {
                    return@call LoadResult.Error<String, Post>(PostPagingSourceError(mainResponse.code(), "Error parsing posts"))
                }
            }
            val userResponses = Futures.getDone(users)
            for (i in 0 until userSources.size) {
                val response = userResponses[i]
                if (response == null || !response.isSuccessful || !addMergedPage(merge, userSources[i], response)) {
                    merge.endSource(userSources[i])
                }
            }

            val placed = merge.drain()
            posts.addAll(placed)
            // Where each listing has got to is kept on the merge, so the key only has to differ from
            // the last one, which Paging requires.
            return@call LoadResult.Page(placed, null, if (merge.hasMore()) "merged:" + ++mergedPages else null)
        }, executor)
    }

    // Queues one listing's page on the merge, less what the feed already has. False when the page
    // does not parse.
    private fun addMergedPage(merge: MergedListing, source: Int, response: Response<String>): Boolean {
        val listing = parseListing(response.body())
        val parsed = ParsePost.parsePostsSync(listing, -1, postFilter, readPostsList)
        if (parsed == null) {
            return false
        }
        if (Account.ANONYMOUS_ACCOUNT.equals(accountName)) {
            setMetadataToAnonymousPosts(parsed)
        }
        val fresh = ArrayList<Post>(parsed.size)
        for (p in parsed) {
            if (existingPostIds.add(p.id)) {
                fresh.add(p)
            }
        }
        var after = ParsePost.getLastItem(listing)
        // A listing that answers with the cursor it was asked from would be paged forever.
        if (after != null && after.equals(merge.cursor(source))) {
            after = null
        }
        merge.addPage(source, fresh, listing, after)
        return true
    }

    private fun fetchMergedMainPage(api: RedditAPI, after: String?): ListenableFuture<Response<String>> {
        if (postType == PostType.MULTIREDDIT) {
            return api.getMultiRedditPostsOauthListenableFuture(multiRedditPath, sortType.type, after,
                    sortType.time, APIUtils.getOAuthHeader(accessToken), MERGED_MAIN_PAGE_SIZE)
        }
        return api.getAnonymousFrontPageOrMultiredditPostsListenableFuture(subredditOnlyName, sortType.type,
                sortType.time, after, MERGED_MAIN_PAGE_SIZE, APIUtils.ANONYMOUS_USER_AGENT)
    }

    private fun fetchMergedUserPage(api: RedditAPI, username: String, after: String?): ListenableFuture<Response<String>> {
        // A user's listing knows hot, new, top and controversial, and answers anything else newest
        // first, which ranks nothing like the multireddit it is merged into.
        val type = if (sortType.type == SortType.Type.BEST || sortType.type == SortType.Type.RISING) SortType.Type.HOT else sortType.type
        if (accountName.equals(Account.ANONYMOUS_ACCOUNT)) {
            return api.getUserPostsListenableFuture(username, after, type, sortType.time, MERGED_USER_PAGE_SIZE)
        }
        return api.getUserPostsOauthListenableFuture(APIUtils.AUTHORIZATION_BASE + accessToken, username,
                USER_WHERE_SUBMITTED, after, type, sortType.time, MERGED_USER_PAGE_SIZE)
    }

    // A future that yields a null "no main response" sentinel; loadMergedPage handles the null.

    private fun catchErrors(future: ListenableFuture<LoadResult<String, Post>>): ListenableFuture<LoadResult<String, Post>> {
        val partial = Futures.catching(future, HttpException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
        return Futures.catching(partial, IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
    }

    private fun loadAnonymousFrontPageOrMultiredditPosts(loadParams: LoadParams<String>, api: RedditAPI): ListenableFuture<LoadResult<String, Post>> {
        // An anonymous multireddit names its users among its subreddits, as u_<name>
        if (postType == PostType.ANONYMOUS_MULTIREDDIT && !multiRedditUsernamesFetched) {
            multiRedditUsernamesFetched = true
            val parts = subredditOrUserName.orEmpty().split("+")
            val subreddits = ArrayList<String>()
            val users = ArrayList<String>()
            for (part in parts) {
                if (part.startsWith("u_")) {
                    users.add(part.substring(2))
                } else if (part.isNotEmpty()) {
                    subreddits.add(part)
                }
            }
            if (users.isNotEmpty()) {
                subredditOnlyName = subreddits.joinToString("+")
                mergedUsers = users
                mergedHasMain = !subreddits.isEmpty()
                mergedListing = MergedListing((if (mergedHasMain) 1 else 0) + users.size, sortType.type)
            }
        }

        val merge = mergedListing
        if (merge != null) {
            return catchErrors(loadMergedPage(api, merge, null))
        }

        val anonymousHomePosts = api.getAnonymousFrontPageOrMultiredditPostsListenableFuture(
                subredditOrUserName, sortType.type, sortType.time, loadParams.key,
                APIUtils.subredditAPICallLimit(subredditOrUserName), APIUtils.ANONYMOUS_USER_AGENT)

        val pageFuture = Futures.transform(anonymousHomePosts, this::transformData, executor)
        val partialLoadResultFuture = Futures.catching(pageFuture, HttpException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
        return Futures.catching(partialLoadResultFuture, IOException::class.java, { LoadResult.Error<String, Post>(it) }, executor)
    }
}
