package ml.docilealligator.infinityforreddit.post

import android.content.SharedPreferences
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.map
import androidx.lifecycle.switchMap
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.PagingSource
import androidx.paging.cachedIn
import androidx.paging.filter
import androidx.paging.liveData
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.utils.SavedSearchCache
import retrofit2.Retrofit

class HistoryPostViewModel : ViewModel {
    companion object {
        private const val PREFETCH_DISTANCE = 20
    }

    // Most of a 25-post page, for the reason PostViewModel#PREFETCH_DISTANCE gives.

    private val executor: Executor
    private val retrofit: Retrofit
    private val redditDataRoomDatabase: RedditDataRoomDatabase
    private val accessToken: String?
    private val accountName: String
    private val sharedPreferences: SharedPreferences
    private val readPostType: Int
    private val postFilter: PostFilter
    private val loader: UserProfileImagesBatchLoader

    private val posts: LiveData<PagingData<Post>>
    private val filteredPosts: LiveData<PagingData<Post>>

    /**
     * Whether the feed is currently showing media posts only -- the gallery layout's "Media Posts
     * Only" setting, re-applied by the fragment whenever the post layout changes (issue #377).
     */
    private val mediaOnlyValue = MutableLiveData<Boolean>(false)

    private val postFilterLiveData: MutableLiveData<PostFilter>
    // Saved-screen search for the Local Saved posts tab. When non-empty the paging source loads the
    // whole local_saved list, filters, and returns every match at once. Read on the paging executor
    // when a source is built, written from the main thread, so it is volatile.
    @Volatile private var searchQuery: String? = null
    // Full unfiltered local_saved posts listing shared with the current source so refining the query
    // filters in memory instead of re-hydrating. Invalidated on filter change, refresh, search cleared.
    private val savedSearchCache = SavedSearchCache<Post>()
    // Most recently created source, refreshed in place via invalidate() on a query change instead of
    // reposting a LiveData (which would tear down and rebuild the pager mid-load).
    @Volatile private var pagingSource: PagingSource<String, Post>? = null
    // Handed to every source this view model builds; see PostPagingSource#refreshPrewarmer.
    @Volatile private var refreshPrewarmer: RefreshPrewarmer<Post>? = null

    constructor(
        executor: Executor,
        retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        accountName: String,
        sharedPreferences: SharedPreferences,
        readPostType: Int,
        postFilter: PostFilter,
        loader: UserProfileImagesBatchLoader,
    ) : super() {
        this.executor = executor
        this.retrofit = retrofit
        this.redditDataRoomDatabase = redditDataRoomDatabase
        this.accessToken = accessToken
        this.accountName = accountName
        this.sharedPreferences = sharedPreferences
        this.readPostType = readPostType
        this.postFilter = postFilter
        this.loader = loader

        postFilterLiveData = MutableLiveData(postFilter)

        val pager = Pager<String, Post>(PagingConfig(25, PREFETCH_DISTANCE, false, 10), pagingSourceFactory = this::returnPagingSource)

        posts = postFilterLiveData.switchMap { pager.liveData.cachedIn(viewModelScope) }

        // Filters the cached paging stream on the way out rather than being handed to the paging
        // source, so turning the setting off brings the hidden posts back without re-reading the
        // history.
        filteredPosts = mediaOnlyValue.switchMap {
            posts.map { page ->
                page.filter { mediaOnlyValue.value != true || it.isMediaPost }
            }
        }.cachedIn(viewModelScope)
    }

    fun getPosts(): LiveData<PagingData<Post>> {
        return filteredPosts
    }

    /**
     * Show only media posts, or stop doing so. Called by the fragment with the gallery layout's
     * "Media Posts Only" setting when the feed is bound and again on every post layout change.
     *
     * Only an actual change is posted: re-posting the current value would rebuild the filter
     * pipeline while the previous collection is still cancelling, which is what crashes paging with
     * a ConcurrentModificationException (issue #321).
     */
    fun setMediaOnly(mediaOnly: Boolean) {
        if (mediaOnly != true.equals(mediaOnlyValue.value)) {
            mediaOnlyValue.setValue(mediaOnly)
        }
    }

    // Refreshes the current source in place (invalidate() rebuilds it from the factory with the new
    // query) rather than reposting a LiveData, so the pager is not torn down and rebuilt while a slow
    // load-all is still collecting. A non-empty query loads the whole local_saved list and returns
    // every match at once; an empty query restores the normal paginated listing and drops the cache.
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

    fun returnPagingSource(): PagingSource<String, Post> {
        var source: PagingSource<String, Post>
        if (readPostType == ReadPostType.LOCAL_SAVED_POSTS) {
            val localSavedSource = LocalSavedPostPagingSource(retrofit, executor,
                    redditDataRoomDatabase, accessToken, accountName, postFilter, searchQuery, savedSearchCache)
            localSavedSource.setRefreshPrewarmer(refreshPrewarmer)
            source = localSavedSource
        } else {
            val historySource = HistoryPostPagingSource(retrofit, executor,
                    redditDataRoomDatabase, accessToken, accountName, sharedPreferences, accountName,
                    readPostType, postFilter)
            historySource.setRefreshPrewarmer(refreshPrewarmer)
            source = historySource
        }
        pagingSource = source
        return source
    }

    /**
     * Have every refreshed page warmed by `refreshPrewarmer` before the feed shows it, or stop
     * with null. See PostViewModel#setRefreshPrewarmer.
     */
    fun setRefreshPrewarmer(refreshPrewarmer: RefreshPrewarmer<Post>?) {
        this.refreshPrewarmer = refreshPrewarmer
        val currentSource = pagingSource
        if (currentSource is LocalSavedPostPagingSource) {
            currentSource.setRefreshPrewarmer(refreshPrewarmer)
        } else if (currentSource is HistoryPostPagingSource) {
            currentSource.setRefreshPrewarmer(refreshPrewarmer)
        }
    }

    // Called by the Saved screen's pull-to-refresh so a refresh while a search is active refetches
    // the listing instead of serving the cached copy.
    fun invalidateSavedSearchCache() {
        savedSearchCache.invalidate()
    }

    fun changePostFilter(postFilter: PostFilter) {
        // A different filter changes which items pass, so the cached search copy is stale.
        savedSearchCache.invalidate()
        postFilterLiveData.postValue(postFilter)
    }

    fun loadAuthorIcons(
        posts: List<Post>,
        loadIconListener: UserProfileImagesBatchLoader.LoadIconListener,
    ) {
        loader.loadAuthorImagesInPosts(accessToken, posts, loadIconListener)
    }

    class Factory : ViewModelProvider.NewInstanceFactory {
        private val executor: Executor
        private val retrofit: Retrofit
        private val redditDataRoomDatabase: RedditDataRoomDatabase
        private val accessToken: String?
        private val accountName: String
        private val sharedPreferences: SharedPreferences
        private val readPostType: Int
        private val postFilter: PostFilter
        private val loader: UserProfileImagesBatchLoader

        constructor(
            executor: Executor,
            retrofit: Retrofit,
            redditDataRoomDatabase: RedditDataRoomDatabase,
            accessToken: String?,
            accountName: String,
            sharedPreferences: SharedPreferences,
            readPostType: Int,
            postFilter: PostFilter,
            loader: UserProfileImagesBatchLoader,
        ) : super() {
            this.executor = executor
            this.retrofit = retrofit
            this.redditDataRoomDatabase = redditDataRoomDatabase
            this.accessToken = accessToken
            this.accountName = accountName
            this.sharedPreferences = sharedPreferences
            this.readPostType = readPostType
            this.postFilter = postFilter
            this.loader = loader
        }

        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return requireNotNull(modelClass.cast(HistoryPostViewModel(
                executor, retrofit, redditDataRoomDatabase, accessToken, accountName, sharedPreferences,
                readPostType, postFilter, loader,
            )))
        }
    }
}
