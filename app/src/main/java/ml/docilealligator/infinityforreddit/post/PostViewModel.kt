package ml.docilealligator.infinityforreddit.post

import android.content.SharedPreferences
import androidx.core.util.Pair
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.liveData
import java.util.HashMap
import java.util.Objects
import java.util.concurrent.Executor
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Constants
import ml.docilealligator.infinityforreddit.SingleLiveEvent
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.requestOrNull
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.moderation.PostModerationEvent
import ml.docilealligator.infinityforreddit.moderation.PostModerationEvent.*
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SavedPostCache
import ml.docilealligator.infinityforreddit.utils.SavedSearchCache
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.awaitResponse

class PostViewModel private constructor(
    private val executor: Executor,
    private val retrofit: Retrofit,
    private val redditDataRoomDatabase: RedditDataRoomDatabase,
    private val accessToken: String?,
    private val accountName: String,
    private val sharedPreferences: SharedPreferences,
    private val postFeedScrolledPositionSharedPreferences: SharedPreferences?,
    private val postHistorySharedPreferences: SharedPreferences?,
    @param:PostType private val postType: Int,
    private var sortType: SortType,
    private var postFilter: PostFilter,
    private val readPostsList: ReadPostsListInterface,
    private val loader: UserProfileImagesBatchLoader,
    private var name: String? = null,
    private val query: String? = null,
    private val trendingSource: String? = null,
    private val userWhere: String? = null,
    private val randomSubredditFeed: Boolean = false,
) : ViewModel() {
    companion object {
        private const val PREFETCH_DISTANCE = 30
    }

    private val hideReadPostsValue = MutableLiveData<Boolean>()
    /**
     * Whether the user has asked to hide read posts from the FAB or the toolbar. Kept apart from the
     * automatic setting so that switching the setting off does not bring back posts they hid by hand.
     */
    private var hideReadPostsRequested = false
    /**
     * Whether the feed is currently showing media posts only -- the gallery layout's "Media Posts
     * Only" setting, which the fragment re-applies whenever the layout it is showing changes
     * (issue #377). Not part of [PostFilter]: it is a property of the layout on screen, not
     * of the feed, and it must not follow the user into the card layouts.
     */
    private val mediaOnlyValue = MutableLiveData<Boolean>(false)
    private val hideReadPostsAndMediaOnlyLiveData = HideReadPostsAndMediaOnlyLiveData(hideReadPostsValue, mediaOnlyValue)

    private val posts: LiveData<PagingData<Post>>
    private val filteredPosts: LiveData<PagingData<Post>>
    // Saved-screen search. Only the Saved tab sets this; when non-empty the paging source loads the
    // whole saved listing, filters by the query, and returns every match at once (see
    // PostPagingSource#loadAllUserPostsFiltered). Read on the paging executor when a source is built,
    // written from the main thread, so it is volatile.
    @Volatile private var searchQuery: String? = null
    // Full unfiltered saved listing shared with the current PostPagingSource so refining the query
    // filters in memory instead of re-walking the listing. Invalidated whenever the listing must be
    // refetched (sort/filter change, refresh, search cleared).
    private val savedSearchCache = SavedSearchCache<Post>()
    // The most recently created source, kept so a query change can refresh it in place via
    // invalidate() instead of reposting a LiveData (which would tear down and rebuild the whole
    // pipeline while a slow load-all is still collecting — the rebuild race behind the paging CMEs).
    @Volatile private var pagingSource: PostPagingSource? = null
    // Resume where I left off. The key is sticky (every source this view model builds accumulates
    // under it); the request to READ from the cache is one-shot, consumed by the first source, so a
    // pull-to-refresh or a sort change goes to the network as it should.
    //
    // volatile for the same reason pagingSource above is: these are written by the fragment on the
    // main thread and read in returnPagingSoruce(), which Paging calls on its fetch dispatcher. A
    // source built from a stale null key accumulates nothing, so the feed silently stops caching
    // itself and the next launch has nothing to resume onto.
    @Volatile private var resumeFeedKey: String? = null
    @Volatile private var resumeFromCache = false
    @Volatile private var resumeExpectedCount = 0
    // Handed to every source this view model builds, for the same reason and with the same threading
    // as the resume fields above. See PostPagingSource#refreshPrewarmer.
    @Volatile private var refreshPrewarmer: RefreshPrewarmer<Post>? = null
    // The country r/popular is narrowed to (issue #510), handed to every source this view model
    // builds. Same threading as the resume fields above. Null on every other feed, and on Everywhere.
    @Volatile private var popularGeoFetcher: PopularGeoFetcher? = null
    @Volatile private var popularGeoFilter: String? = null

    private val sortTypeLiveData: MutableLiveData<SortType>
    private val postFilterLiveData: MutableLiveData<PostFilter>
    private val sortTypeAndPostFilterLiveData: SortTypeAndPostFilterLiveData

    @JvmField val moderationEventLiveData = SingleLiveEvent<PostModerationEvent>()

    init {
        sortTypeLiveData = MutableLiveData(sortType)
        postFilterLiveData = MutableLiveData(postFilter)
        sortTypeAndPostFilterLiveData = SortTypeAndPostFilterLiveData(sortTypeLiveData, postFilterLiveData)
        val pager = Pager(
            PagingConfig(pageSize = 100, prefetchDistance = PREFETCH_DISTANCE, enablePlaceholders = false, initialLoadSize = 10),
            pagingSourceFactory = this::returnPagingSoruce,
        )
        posts = sortTypeAndPostFilterLiveData.switchMap {
            changeSortTypeAndPostFilter(requireNotNull(sortTypeLiveData.value), requireNotNull(postFilterLiveData.value))
            pager.liveData.cachedIn(viewModelScope)
        }
        filteredPosts = buildFilteredPosts()
        hideReadPostsValue.value = isHideReadPostsAutomaticallyOn()
    }

    // PostType.FRONT_PAGE
    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        postHistorySharedPreferences: SharedPreferences?,
        @PostType postType: Int,
        sortType: SortType,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface,
        loader: UserProfileImagesBatchLoader,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, postType, sortType,
        postFilter, readPostsList, loader,
        name = null,
    )

    // PostType.SUBREDDIT || PostType.ANONYMOUS_FRONT_PAGE || PostType.ANONYMOUS_MULTIREDDIT
    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        postHistorySharedPreferences: SharedPreferences?,
        subredditName: String?,
        @PostType postType: Int,
        sortType: SortType,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface,
        loader: UserProfileImagesBatchLoader,
        randomSubredditFeed: Boolean,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, postType, sortType,
        postFilter, readPostsList, loader,
        name = subredditName, randomSubredditFeed = randomSubredditFeed,
    )

    // PostType.MULTIREDDIT
    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        postHistorySharedPreferences: SharedPreferences?,
        multiredditPath: String?,
        query: String?,
        @PostType postType: Int,
        sortType: SortType,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface,
        loader: UserProfileImagesBatchLoader,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, postType, sortType,
        postFilter, readPostsList, loader,
        name = multiredditPath, query = query,
    )

    // PostPagingSource.TYPE_USER
    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        postHistorySharedPreferences: SharedPreferences?,
        username: String?,
        @PostType postType: Int,
        sortType: SortType,
        postFilter: PostFilter,
        userWhere: String?,
        readPostsList: ReadPostsListInterface,
        loader: UserProfileImagesBatchLoader,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, postType, sortType,
        postFilter, readPostsList, loader,
        name = username, userWhere = userWhere,
    )

    // postType == PostType.SEARCH
    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        postFeedScrolledPositionSharedPreferences: SharedPreferences?,
        postHistorySharedPreferences: SharedPreferences?,
        subredditName: String?,
        query: String?,
        trendingSource: String?,
        @PostType postType: Int,
        sortType: SortType,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface,
        loader: UserProfileImagesBatchLoader,
    ) : this(
        executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
        postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, postType, sortType,
        postFilter, readPostsList, loader,
        name = subredditName, query = query, trendingSource = trendingSource,
    )

    /**
     * The feed as the fragment sees it: [posts] with the two filters that belong to the
     * screen rather than to the listing layered on top -- read posts, once the user has hidden
     * them, and non-media posts, while the gallery layout is showing media only.
     *
     * Both filter the cached paging stream on the way out instead of being handed to the paging
     * source, so toggling either one re-filters what is already loaded rather than refetching the
     * feed. [PostFilter], by contrast, is applied while parsing the response, which is why a
     * change to it costs a whole new fetch.
     */
    private fun buildFilteredPosts(): LiveData<PagingData<Post>> {
        return hideReadPostsAndMediaOnlyLiveData.switchMap {
            posts.map { page -> page.filter { isPostVisible(it) } }
        }.cachedIn(viewModelScope)
    }

    private fun isPostVisible(post: Post): Boolean {
        if ((hideReadPostsValue.value == true) && post.isRead && !isPinnedHere(post)) {
            return false
        }
        return mediaOnlyValue.value != true || post.isMediaPost
    }

    /**
     * Whether `post`'s pin belongs to the feed on screen: stickied, on a feed the reader
     * reached by naming one place -- a subreddit's own page, a search, or the other-discussions
     * listing for a single post.
     *
     * Such a post survives hiding read posts. A subreddit's announcement and its daily thread are
     * what a reader comes back to, and hiding read posts is a convenience switched on once rather
     * than a request aimed at any particular post, so opening one should not be what makes it
     * disappear. A post filter is the opposite -- a rule the user wrote -- and {@link
     * PostFilter#isPostAllowed} applies those to pinned posts like any other (issue #420).
     *
     * Reddit sends `stickied: true` to every listing that carries the post, not just to the
     * subreddit that pinned it, so the flag alone would also exempt a post pinned somewhere else
     * entirely. Hence the rest of the test: Home and a multireddit are their own post types, and the
     * two [PostType.SUBREDDIT] feeds carrying subreddits the reader never opened are ruled out
     * separately -- a firehose (r/all, r/popular, KontinuumAll) by name, and a random tab by {@link
     * #randomSubredditFeed}, whose [name] is whichever subreddit the roll landed on. Each of
     * those labels every post with its own subreddit and draws no pin, so a read post lingering
     * there would have nothing on screen to explain it.
     *
     * The two feeds that are neither: a [PostType.SEARCH] run from outside any subreddit
     * has a null `name` and is exempt like the rest of search, and a `DUPLICATES` feed
     * keys on a post id rather than a subreddit name, which no firehose name can collide with.
     */
    private fun isPinnedHere(post: Post): Boolean {
        return post.isStickied &&
                (postType == PostType.SUBREDDIT || postType == PostType.SEARCH ||
                        postType == PostType.DUPLICATES) &&
                !randomSubredditFeed &&
                !Constants.isFirehoseSubreddit(name)
    }

    fun getPosts(): LiveData<PagingData<Post>> {
        return filteredPosts
    }

    /**
     * Show only media posts, or stop doing so. Called by the fragment with the gallery layout's
     * "Media Posts Only" setting when the feed is first bound and again whenever the post layout
     * changes, so leaving the gallery layout brings the text, poll and link posts straight back.
     *
     * Only an actual change is posted. Re-posting the current value would make the switchMap
     * tear down and rebuild the filter pipeline while the previous collection is still cancelling,
     * and the two collectors then race over the cached post stream and crash paging with a
     * ConcurrentModificationException -- the same trap [hideReadPosts] guards against
     * (issue #321).
     */
    fun setMediaOnly(mediaOnly: Boolean) {
        if (mediaOnly != (mediaOnlyValue.value == true)) {
            mediaOnlyValue.setValue(mediaOnly)
            val currentSource = pagingSource
            if (currentSource != null) {
                currentSource.setMediaOnly(mediaOnly)
                if (mediaOnly) {
                    // Turning it on can leave nothing on screen: the pages already loaded were
                    // fetched without it and may hold no media at all, and a feed presenting nothing
                    // never asks Paging for more (see PostPagingSource#loadFuture). Reload so those
                    // pages are fetched again by a source that now knows to keep going until it has
                    // something to show. Only on the way on -- turning it off can only add posts
                    // back, and those are already cached.
                    currentSource.invalidate()
                }
            }
        }
    }

    fun getSearchQuery(): String? {
        return searchQuery
    }

    // Refreshes the current PostPagingSource in place (invalidate() rebuilds it from the factory with
    // the new query) rather than reposting a LiveData, so the LiveData/cachedIn/read-hidden-filter
    // pipeline is not torn down and rebuilt while a slow load-all is still collecting. A non-empty
    // query makes the source load the whole saved listing, filter it, and return every match at once;
    // an empty query restores the normal paginated listing. Clearing the query drops the cached
    // listing so reopening search refetches.
    fun searchSaved(query: String?) {
        val normalized = query.orEmpty()
        if (normalized != searchQuery.orEmpty()) {
            searchQuery = normalized
            if (normalized.isEmpty()) {
                savedSearchCache.invalidate()
            }
            val currentSource = pagingSource
            if (currentSource != null) {
                currentSource.invalidate()
            }
        }
    }

    fun hideReadPosts() {
        hideReadPostsRequested = true
        updateHideReadPosts()
    }

    /**
     * Brings both feed filters up to date at once: media-only as the fragment passes it, and
     * Settings > Post History > Hide Read Posts Automatically re-read. The fragment calls this
     * whenever either setting changes: MainActivity outlives a settings change, so its feeds would
     * otherwise keep the hide-read value they were built with, and a refresh would go on showing
     * read posts until the app was restarted (issue #442).
     *
     * Both in one emission: coming back from Settings with both changed would otherwise rebuild
     * the filter pipeline twice back to back, the second while the first collection is still
     * cancelling -- the race behind issue #321.
     */
    fun applyFeedFilters(mediaOnly: Boolean) {
        hideReadPostsAndMediaOnlyLiveData.hold()
        try {
            setMediaOnly(mediaOnly)
            updateHideReadPosts()
        } finally {
            hideReadPostsAndMediaOnlyLiveData.release()
        }
    }

    private fun updateHideReadPosts() {
        val hide = hideReadPostsRequested || isHideReadPostsAutomaticallyOn()
        // Only an actual change is posted. Re-setting the same value makes the switchMap tear down and
        // rebuild the filter pipeline while the previous collection is still cancelling; the two
        // collectors then race over the cached post stream and crash paging with a
        // ConcurrentModificationException (issue #321). A real change is the safe single-rebuild case.
        if (hide != (hideReadPostsValue.value == true)) {
            hideReadPostsValue.setValue(hide)
        }
    }

    /**
     * Whether the Post History settings hide read posts in this feed: the main switch, and for a
     * subreddit, a user or a search the switch for that kind of feed as well. The firehose
     * subreddits count as front pages rather than as subreddits the reader chose.
     */
    private fun isHideReadPostsAutomaticallyOn(): Boolean {
        val prefs = postHistorySharedPreferences
        if (prefs == null || !prefs.getBoolean(
                AccountScope.key(accountName, SharedPreferencesUtils.HIDE_READ_POSTS_AUTOMATICALLY_BASE), false)) {
            return false
        }
        when (postType) {
            PostType.FRONT_PAGE, PostType.MULTIREDDIT, PostType.DUPLICATES, PostType.ANONYMOUS_FRONT_PAGE, PostType.ANONYMOUS_MULTIREDDIT -> {
                return true
            }
            PostType.SUBREDDIT -> {
                return Constants.isFirehoseSubreddit(name) || prefs.getBoolean(
                        AccountScope.key(accountName, SharedPreferencesUtils.HIDE_READ_POSTS_AUTOMATICALLY_IN_SUBREDDITS_BASE), false)
            }
            PostType.SEARCH -> {
                return prefs.getBoolean(
                        AccountScope.key(accountName, SharedPreferencesUtils.HIDE_READ_POSTS_AUTOMATICALLY_IN_SEARCH_BASE), false)
            }
            else -> {
                // Every other type is built by the user-posts constructor.
                return prefs.getBoolean(
                        AccountScope.key(accountName, SharedPreferencesUtils.HIDE_READ_POSTS_AUTOMATICALLY_IN_USERS_BASE), false)
            }
        }
    }

    fun returnPagingSoruce(): PostPagingSource {
        var paging3PagingSource: PostPagingSource
        when (postType) {
            PostType.FRONT_PAGE -> {
                paging3PagingSource = PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        postType, sortType, postFilter, readPostsList)
            }
            PostType.SUBREDDIT, PostType.ANONYMOUS_FRONT_PAGE, PostType.ANONYMOUS_MULTIREDDIT, PostType.DUPLICATES -> {
                paging3PagingSource = PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        name, postType, sortType, postFilter, readPostsList)
            }
            PostType.MULTIREDDIT -> {
                paging3PagingSource = PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        name, query, postType, sortType, postFilter, readPostsList)
            }
            PostType.SEARCH -> {
                paging3PagingSource = PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        name, query, trendingSource, postType, sortType, postFilter, readPostsList)
            }
            else -> {
                //User
                paging3PagingSource = PostPagingSource(executor, retrofit, redditDataRoomDatabase,
                        accessToken, accountName, sharedPreferences, postFeedScrolledPositionSharedPreferences,
                        name, postType, sortType, postFilter, userWhere, searchQuery, savedSearchCache, readPostsList)
            }
        }
        // Pagination only: the source never drops a post for this, it just refuses to stop on a page
        // the feed would show nothing from. See PostPagingSource#loadFuture.
        paging3PagingSource.setMediaOnly((mediaOnlyValue.value == true))
        // Not consumed here. Setting up the feed builds a source and then immediately invalidates
        // it -- the sort/filter LiveData settles a moment after the first one is made -- so a
        // request spent on creation would be spent on a source that never serves a load. The source
        // itself clears the flag once a load has actually used it.
        paging3PagingSource.setResumeRequest(resumeFeedKey, resumeFromCache, resumeExpectedCount)
        paging3PagingSource.setRefreshPrewarmer(refreshPrewarmer)
        paging3PagingSource.setPopularGeoFilter(popularGeoFetcher, popularGeoFilter)
        pagingSource = paging3PagingSource
        return paging3PagingSource
    }

    /**
     * Ask the feed to be restored from the resume cache rather than fetched, and to keep writing
     * itself back to `feedKey`. Call before the feed is first observed.
     *
     * @param fromCache      whether the first load should come from disk
     * @param expectedCount  how many posts the feed held when it was recorded
     */
    fun setResumeRequest(feedKey: String?, fromCache: Boolean, expectedCount: Int) {
        this.resumeFeedKey = feedKey
        this.resumeFromCache = fromCache
        this.resumeExpectedCount = expectedCount
        val currentSource = pagingSource
        if (currentSource != null) {
            // The source is built before the fragment reaches this point, so it needs the request
            // too -- unless it has already served a load, past which a keyless load is a refresh,
            // and a refresh is a request for the top of the listing rather than the cache.
            currentSource.setResumeRequest(feedKey, fromCache && !currentSource.hasLoaded(),
                    expectedCount)
        }
    }

    /**
     * Drop a pending restore without dropping the key. A refresh, a sort change or a filter change
     * is a request for the top of the listing, which is the one thing the cached copy must not
     * serve -- but the feed still records itself for next time.
     */
    fun cancelResumeRestore() {
        resumeFromCache = false
        val currentSource = pagingSource
        if (currentSource != null) {
            currentSource.setResumeRequest(resumeFeedKey, false, resumeExpectedCount)
        }
    }

    /**
     * Have every refreshed page warmed by `refreshPrewarmer` before the feed shows it, or stop
     * with null. The fragment sets it while it has a view and clears it when the view goes, because
     * this view model outlives the view and must not keep it.
     */
    fun setRefreshPrewarmer(refreshPrewarmer: RefreshPrewarmer<Post>?) {
        this.refreshPrewarmer = refreshPrewarmer
        val currentSource = pagingSource
        if (currentSource != null) {
            currentSource.setRefreshPrewarmer(refreshPrewarmer)
        }
    }

    /**
     * Narrow r/popular to `geoFilter`'s country, or show Everywhere with null. Call before the
     * feed is first observed; [changePopularGeoFilter] is for a change after that.
     *
     * @return whether the feed is reloading for it: a view model handed back to a new view, with
     *         the country changed while there was no view to hear it
     */
    fun setPopularGeoFilter(fetcher: PopularGeoFetcher, geoFilter: String?): Boolean {
        val changed = !Objects.equals(this.popularGeoFilter, geoFilter)
        this.popularGeoFetcher = fetcher
        this.popularGeoFilter = geoFilter
        val currentSource = pagingSource
        if (currentSource == null) {
            return false
        }
        if (!currentSource.hasLoaded()) {
            // Built before the fragment got here, as with the resume request.
            currentSource.setPopularGeoFilter(fetcher, geoFilter)
            return false
        }
        if (changed) {
            // Its pages are the old country's, and a source never mixes two.
            cancelResumeRestore()
            currentSource.invalidate()
            return true
        }
        return false
    }

    /**
     * Show r/popular for another country, or Everywhere with null. A different country is a
     * different listing, so the feed reloads from the top rather than from the resume cache.
     *
     * The current source is invalidated rather than a LiveData reposted: Paging builds the next
     * one from [returnPagingSoruce] with the new country, and the filter pipeline is not
     * torn down and rebuilt while the old collection is still cancelling (the race behind issue
     * #321).
     */
    fun changePopularGeoFilter(geoFilter: String?) {
        this.popularGeoFilter = geoFilter
        cancelResumeRestore()
        val currentSource = pagingSource
        if (currentSource != null) {
            currentSource.invalidate()
        }
    }

    /** Persist the loaded feed for a later resume, anchored on `anchorFullname`. */
    fun storeFeedCache(anchorFullname: String?, shownPosts: List<Post>?) {
        val currentSource = pagingSource
        if (currentSource != null) {
            currentSource.storeFeedCache(anchorFullname, shownPosts)
        }
    }

    // Called by the Saved screen's pull-to-refresh so a refresh while a search is active refetches
    // the listing instead of serving the cached copy. Also drops the persistent hard-TTL cache so a
    // later tab reopen won't serve the pre-refresh list.
    fun invalidateSavedSearchCache() {
        savedSearchCache.invalidate()
        if (PostPagingSource.USER_WHERE_SAVED.equals(userWhere)) {
            SavedPostCache.invalidate()
        }
    }

    // Drops only the in-memory Saved search cache. Used after an in-app save/unsave (the persistent
    // SavedPostCache is already invalidated at the SaveThing funnel), so a search in progress on the
    // Saved tab refetches instead of re-filtering a list that still holds the just-unsaved item.
    fun invalidateInMemorySavedSearchCache() {
        savedSearchCache.invalidate()
    }

    // The "Bypass cache (fetch fresh)" toggle. Drops the persistent and in-memory Saved caches and
    // rebuilds the source, so the reload re-walks the network for the whole history and rewrites the
    // cache, instead of serving the copy still within its TTL.
    fun forceFreshSavedLoad() {
        SavedPostCache.invalidate()
        savedSearchCache.invalidate()
        val currentSource = pagingSource
        if (currentSource != null) {
            currentSource.invalidate()
        }
    }

    private fun changeSortTypeAndPostFilter(sortType: SortType, postFilter: PostFilter) {
        this.sortType = sortType
        this.postFilter = postFilter
    }

    fun changeSortType(sortType: SortType) {
        // A different sort reorders the saved listing, so the cached search copy is stale.
        savedSearchCache.invalidate()
        cancelResumeRestore()
        sortTypeLiveData.postValue(sortType)
    }

    fun changePostFilter(postFilter: PostFilter) {
        // A different filter changes which items pass, so the cached search copy is stale.
        savedSearchCache.invalidate()
        cancelResumeRestore()
        postFilterLiveData.postValue(postFilter)
    }

    // Used by the anonymous home/multireddit feed, whose subreddit list is assembled locally and can
    // change while this ViewModel is alive (e.g. subscribing from another screen). Updates the names
    // read by returnPagingSoruce() and re-triggers the paging pipeline so a fresh PostPagingSource is
    // built with them. Re-posting the current sort type rebuilds the feed exactly as changeSortType
    // does; without it the cached PagingData (and its stale names) would stick around.
    fun changeSubredditName(name: String?) {
        this.name = name
        sortTypeLiveData.postValue(sortTypeLiveData.value)
    }

    class Factory private constructor(
        private val newViewModel: () -> PostViewModel,
    ) : ViewModelProvider.NewInstanceFactory() {
        constructor(
            executor: Executor,
            retrofit: Retrofit,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            accessToken: String?,
            accountName: String,
            sharedPreferences: SharedPreferences,
            postFeedScrolledPositionSharedPreferences: SharedPreferences?,
            postHistorySharedPreferences: SharedPreferences?,
            @PostType postType: Int,
            sortType: SortType,
            postFilter: PostFilter,
            readPostsList: ReadPostsListInterface,
            loader: UserProfileImagesBatchLoader,
        ) : this({
            PostViewModel(
                executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
                postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, postType, sortType,
                postFilter, readPostsList, loader,
            )
        })

        constructor(
            executor: Executor,
            retrofit: Retrofit,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            accessToken: String?,
            accountName: String,
            sharedPreferences: SharedPreferences,
            postFeedScrolledPositionSharedPreferences: SharedPreferences?,
            postHistorySharedPreferences: SharedPreferences?,
            name: String?,
            @PostType postType: Int,
            sortType: SortType,
            postFilter: PostFilter,
            readPostsList: ReadPostsListInterface,
            loader: UserProfileImagesBatchLoader,
            randomSubredditFeed: Boolean,
        ) : this({
            PostViewModel(
                executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
                postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, name, postType,
                sortType, postFilter, readPostsList, loader, randomSubredditFeed,
            )
        })

        constructor(
            executor: Executor,
            retrofit: Retrofit,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            accessToken: String?,
            accountName: String,
            sharedPreferences: SharedPreferences,
            postFeedScrolledPositionSharedPreferences: SharedPreferences?,
            postHistorySharedPreferences: SharedPreferences,
            name: String?,
            query: String?,
            @PostType postType: Int,
            sortType: SortType,
            postFilter: PostFilter,
            readPostsList: ReadPostsListInterface,
            loader: UserProfileImagesBatchLoader,
        ) : this({
            PostViewModel(
                executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
                postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, name, query,
                postType, sortType, postFilter, readPostsList, loader,
            )
        })

        constructor(
            executor: Executor,
            retrofit: Retrofit,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            accessToken: String?,
            accountName: String,
            sharedPreferences: SharedPreferences,
            postFeedScrolledPositionSharedPreferences: SharedPreferences?,
            postHistorySharedPreferences: SharedPreferences?,
            username: String?,
            @PostType postType: Int,
            sortType: SortType,
            postFilter: PostFilter,
            where: String?,
            readPostsList: ReadPostsListInterface,
            loader: UserProfileImagesBatchLoader,
        ) : this({
            PostViewModel(
                executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
                postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, username, postType,
                sortType, postFilter, where, readPostsList, loader,
            )
        })

        constructor(
            executor: Executor,
            retrofit: Retrofit,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            accessToken: String?,
            accountName: String,
            sharedPreferences: SharedPreferences,
            postFeedScrolledPositionSharedPreferences: SharedPreferences?,
            postHistorySharedPreferences: SharedPreferences?,
            name: String?,
            query: String?,
            trendingSource: String?,
            @PostType postType: Int,
            sortType: SortType,
            postFilter: PostFilter,
            readPostsList: ReadPostsListInterface,
            loader: UserProfileImagesBatchLoader,
        ) : this({
            PostViewModel(
                executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
                postFeedScrolledPositionSharedPreferences, postHistorySharedPreferences, name, query,
                trendingSource, postType, sortType, postFilter, readPostsList, loader,
            )
        })

        // Use the anonymous sentinel so local votes, hides and saves follow this feed.
        constructor(
            executor: Executor,
            retrofit: Retrofit,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            sharedPreferences: SharedPreferences,
            postHistorySharedPreferences: SharedPreferences?,
            concatenatedSubredditNames: String?,
            @PostType postType: Int,
            sortType: SortType,
            postFilter: PostFilter,
            readPostsList: ReadPostsListInterface,
            loader: UserProfileImagesBatchLoader,
        ) : this({
            PostViewModel(
                executor, retrofit, redditDataRoomDatabase, null, Account.ANONYMOUS_ACCOUNT,
                sharedPreferences, null, postHistorySharedPreferences, concatenatedSubredditNames, postType,
                sortType, postFilter, readPostsList, loader, false,
            )
        })

        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            requireNotNull(modelClass.cast(newViewModel()))
    }

    /**
     * The two feed-level filter flags as one trigger, so the filtered stream is rebuilt once when
     * either changes rather than being wired to whichever one happened to be added first.
     *
     * Emits only on a real change. A MediatorLiveData dispatches every source when it becomes
     * active, so without this an ordinary combine would fire twice on the first observer and
     * rebuild the pipeline twice back to back -- the rebuild race behind issue #321.
     */
    private class HideReadPostsAndMediaOnlyLiveData : MediatorLiveData<Pair<Boolean, Boolean>> {
        private val hideReadPostsValue: LiveData<Boolean>
        private val mediaOnlyValue: LiveData<Boolean>
        // While held, a change to either flag waits for release(), which emits once for both.
        private var held = false

        constructor(
            hideReadPostsValue: LiveData<Boolean>,
            mediaOnlyValue: LiveData<Boolean>,
        ) : super() {
            this.hideReadPostsValue = hideReadPostsValue
            this.mediaOnlyValue = mediaOnlyValue
            addSource(hideReadPostsValue, { hideReadPosts -> update() })
            addSource(mediaOnlyValue, { mediaOnly -> update() })
        }

        fun hold() {
            held = true
        }

        fun release() {
            held = false
            update()
        }

        private fun update() {
            if (held) {
                return
            }
            val hideReadPostsAndMediaOnly = Pair.create(hideReadPostsValue.value == true, mediaOnlyValue.value == true)
            if (!hideReadPostsAndMediaOnly.equals(getValue())) {
                setValue(hideReadPostsAndMediaOnly)
            }
        }
    }

    private class SortTypeAndPostFilterLiveData : MediatorLiveData<Pair<PostFilter, SortType>> {
        constructor(
            sortTypeLiveData: LiveData<SortType>,
            postFilterLiveData: LiveData<PostFilter>,
        ) : super() {
            addSource(sortTypeLiveData, { sortType -> setValue(Pair.create(requireNotNull(postFilterLiveData.value), sortType)) })
            addSource(postFilterLiveData, { postFilter -> setValue(Pair.create(postFilter, requireNotNull(sortTypeLiveData.value))) })
        }
    }

    fun loadAuthorIcons(
        posts: List<Post>,
        loadIconListener: UserProfileImagesBatchLoader.LoadIconListener,
    ) {
        loader.loadAuthorImagesInPosts(accessToken, posts, loadIconListener)
    }

    private fun moderate(
        call: Call<String>,
        success: () -> PostModerationEvent,
        failed: () -> PostModerationEvent,
    ) {
        viewModelScope.launch {
            val accepted = requestOrNull { call.awaitResponse().isSuccessful } == true
            moderationEventLiveData.value = if (accepted) success() else failed()
        }
    }

    fun approvePost(post: Post, position: Int) {
        val params = HashMap<String, String>()
        params[APIUtils.ID_KEY] = post.fullName
        moderate(retrofit.create(RedditAPI::class.java).approveThing(APIUtils.getOAuthHeader(accessToken), params), {
            post.isApproved = true
            post.approvedBy = accountName
            post.approvedAtUTC = System.currentTimeMillis()
            post.setRemoved(false, false)
            Approved(post, position)
        }, {
            ApproveFailed(post, position)
        })
    }

    fun removePost(post: Post, position: Int, isSpam: Boolean) {
        val params = HashMap<String, String>()
        params[APIUtils.ID_KEY] = post.fullName
        params[APIUtils.SPAM_KEY] = isSpam.toString()
        moderate(retrofit.create(RedditAPI::class.java).removeThing(APIUtils.getOAuthHeader(accessToken), params), {
            post.isApproved = false
            post.approvedBy = null
            post.approvedAtUTC = 0
            post.setRemoved(true, isSpam)
            if (isSpam) MarkedAsSpam(post, position) else Removed(post, position)
        }, {
            if (isSpam) MarkAsSpamFailed(post, position)
                else RemoveFailed(post, position)
        })
    }

    fun toggleSticky(post: Post, position: Int) {
        val params = HashMap<String, String>()
        params[APIUtils.ID_KEY] = post.fullName
        params[APIUtils.STATE_KEY] = (!post.isStickied).toString()
        params[APIUtils.API_TYPE_KEY] = APIUtils.API_TYPE_JSON
        moderate(retrofit.create(RedditAPI::class.java).toggleStickyPost(APIUtils.getOAuthHeader(accessToken), params), {
            post.setIsStickied(!post.isStickied)
            if (post.isStickied) SetStickyPost(post, position) else UnsetStickyPost(post, position)
        }, {
            if (post.isStickied) UnsetStickyPostFailed(post, position)
                else SetStickyPostFailed(post, position)
        })
    }

    fun toggleLock(post: Post, position: Int) {
        val params = HashMap<String, String>()
        params[APIUtils.ID_KEY] = post.fullName
        val api = retrofit.create(RedditAPI::class.java)
        val headers = APIUtils.getOAuthHeader(accessToken)
        val call = if (post.isLocked) api.unLockThing(headers, params) else api.lockThing(headers, params)
        moderate(call, {
            post.setIsLocked(!post.isLocked)
            if (post.isLocked) Locked(post, position) else Unlocked(post, position)
        }, {
            if (post.isLocked) UnlockFailed(post, position)
                else LockFailed(post, position)
        })
    }

    fun toggleNSFW(post: Post, position: Int) {
        val params = HashMap<String, String>()
        params[APIUtils.ID_KEY] = post.fullName
        val api = retrofit.create(RedditAPI::class.java)
        val headers = APIUtils.getOAuthHeader(accessToken)
        val call = if (post.isNSFW) api.unmarkNSFW(headers, params) else api.markNSFW(headers, params)
        moderate(call, {
            post.isNSFW = !post.isNSFW
            if (post.isNSFW) MarkedNSFW(post, position) else UnmarkedNSFW(post, position)
        }, {
            if (post.isNSFW) UnmarkNSFWFailed(post, position)
                else MarkNSFWFailed(post, position)
        })
    }

    fun toggleSpoiler(post: Post, position: Int) {
        val params = HashMap<String, String>()
        params[APIUtils.ID_KEY] = post.fullName
        val api = retrofit.create(RedditAPI::class.java)
        val headers = APIUtils.getOAuthHeader(accessToken)
        val call = if (post.isSpoiler) api.unmarkSpoiler(headers, params) else api.markSpoiler(headers, params)
        moderate(call, {
            post.isSpoiler = !post.isSpoiler
            if (post.isSpoiler) MarkedSpoiler(post, position) else UnmarkedSpoiler(post, position)
        }, {
            if (post.isSpoiler) UnmarkSpoilerFailed(post, position)
                else MarkSpoilerFailed(post, position)
        })
    }

    fun toggleMod(post: Post, position: Int) {
        val params = HashMap<String, String>()
        params[APIUtils.ID_KEY] = post.fullName
        params[APIUtils.HOW_KEY] = if (post.isModerator) APIUtils.HOW_NO else APIUtils.HOW_YES
        moderate(retrofit.create(RedditAPI::class.java).toggleDistinguishedThing(APIUtils.getOAuthHeader(accessToken), params), {
            post.setIsModerator(!post.isModerator)
            if (post.isModerator) DistinguishedAsMod(post, position) else UndistinguishedAsMod(post, position)
        }, {
            if (post.isModerator) UndistinguishAsModFailed(post, position)
                else DistinguishAsModFailed(post, position)
        })
    }

    fun toggleNotification(post: Post, position: Int) {
        val params = HashMap<String, String>()
        params[APIUtils.ID_KEY] = post.fullName
        params[APIUtils.STATE_KEY] = (!post.isSendReplies).toString()
        moderate(retrofit.create(RedditAPI::class.java).toggleRepliesNotification(APIUtils.getOAuthHeader(accessToken), params), {
            post.isSendReplies = !post.isSendReplies
            if (post.isSendReplies) SetReceiveNotification(post, position) else UnsetReceiveNotification(post, position)
        }, {
            if (post.isSendReplies) UnsetReceiveNotificationFailed(post, position)
                else SetReceiveNotificationFailed(post, position)
        })
    }

}
