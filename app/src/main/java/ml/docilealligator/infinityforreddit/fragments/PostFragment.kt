package ml.docilealligator.infinityforreddit.fragments

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.lifecycle.ViewModelProvider
import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Named
import kotlin.random.Random
import ml.docilealligator.infinityforreddit.Constants
import ml.docilealligator.infinityforreddit.FetchPostFilterAndConcatenatedSubredditNames
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.AccountPostsActivity
import ml.docilealligator.infinityforreddit.activities.AccountSavedThingActivity
import ml.docilealligator.infinityforreddit.activities.ActivityToolbarInterface
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.CustomizePostFilterActivity
import ml.docilealligator.infinityforreddit.activities.FilteredPostsActivity
import ml.docilealligator.infinityforreddit.activities.RedditWebSignInActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
import ml.docilealligator.infinityforreddit.adapters.PostRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FABMoreOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FlairBottomSheetFragment
import ml.docilealligator.infinityforreddit.databinding.FragmentPostBinding
import ml.docilealligator.infinityforreddit.events.ChangeAnonymousSubredditSubscriptionEvent
import ml.docilealligator.infinityforreddit.events.ChangeAutoplayVideoControllerUIEvent
import ml.docilealligator.infinityforreddit.events.ChangeDefaultPostLayoutEvent
import ml.docilealligator.infinityforreddit.events.ChangeDefaultPostLayoutUnfoldedEvent
import ml.docilealligator.infinityforreddit.events.ChangeNColumnsEvent
import ml.docilealligator.infinityforreddit.events.ChangePostHistorySettingsEvent
import ml.docilealligator.infinityforreddit.events.ChangeSavePostFeedScrolledPositionEvent
import ml.docilealligator.infinityforreddit.events.FlairSelectedEvent
import ml.docilealligator.infinityforreddit.events.NeedForPostListFromPostFragmentEvent
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostDetailFragment
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostList
import ml.docilealligator.infinityforreddit.events.ProvidePostListToViewPostDetailActivityEvent
import ml.docilealligator.infinityforreddit.events.RedditWebSignInEvent
import ml.docilealligator.infinityforreddit.moderation.PostModerationActionHandler
import ml.docilealligator.infinityforreddit.network.RedditWebSignInRequiredException
import ml.docilealligator.infinityforreddit.network.RedditWebTokenException
import ml.docilealligator.infinityforreddit.network.WebLogin
import ml.docilealligator.infinityforreddit.network.WebViewRedditWebTokenSource
import ml.docilealligator.infinityforreddit.post.FeedCache
import ml.docilealligator.infinityforreddit.post.PopularGeoFetcher
import ml.docilealligator.infinityforreddit.post.PopularGeoFilter
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.post.PostViewModel
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage
import ml.docilealligator.infinityforreddit.randomsubreddit.RandomSubredditNames
import ml.docilealligator.infinityforreddit.randomsubreddit.RandomSubredditRepository
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsList
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.resume.ScrollAnchor
import ml.docilealligator.infinityforreddit.shadowbox.ShadowboxActivity
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.booleanLiveData
import ml.docilealligator.infinityforreddit.utils.stringLiveData
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
class PostFragment : PostFragmentBase(), PostModerationActionHandler {
    companion object {
        const val EXTRA_NAME = "EN"
        const val EXTRA_USER_NAME = "EUN"
        const val EXTRA_USER_WHERE = "EUW"
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_TRENDING_SOURCE = "ETS"
        const val EXTRA_POST_TYPE = "EPT"
        const val EXTRA_FILTER = "EF"
        const val EXTRA_DISABLE_READ_POSTS = "EDRP"
        const val EXTRA_RESUME_FEED_SCOPE = "ERFS"
        const val EXTRA_INITIAL_SORT_TYPE = "EIST"
        const val EXTRA_INITIAL_SORT_TIME = "EISTM"
        private const val IS_IN_LAZY_MODE_STATE = "IILMS"
        private const val SORT_TYPE_STATE = "STS"
        private const val SORT_TIME_STATE = "STMS"
        private const val RECYCLER_VIEW_POSITION_STATE = "RVPS"
        private const val RECYCLER_VIEW_POSITION_OFFSET_STATE = "RVPOS"
        private const val RECYCLER_VIEW_USER_ANCHOR_STATE = "RVUA"
        private const val RECYCLER_VIEW_USER_ANCHOR_OFFSET_STATE = "RVUAO"
        private const val POST_FILTER_STATE = "PFS"
        private const val CONCATENATED_SUBREDDIT_NAMES_STATE = "CSNS"
        private const val POST_FRAGMENT_ID_STATE = "PFIS"
        private const val RESUME_REVEAL_TIMEOUT_MS = 8000L
        private const val RESUME_STORE_THROTTLE_MS = 5000L
        private const val TOP_AFTER_REFRESH_NONE = 0
        private const val TOP_AFTER_REFRESH_AWAIT_LOAD = 1
        private const val TOP_AFTER_REFRESH_AWAIT_DONE = 2
    }

    @Inject lateinit var mRandomSubredditRepository: RandomSubredditRepository
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject lateinit var mPopularGeoFetcher: PopularGeoFetcher

    private var binding: FragmentPostBinding? = null
    override val recycler get() = binding?.recyclerViewPostFragment
    override val swipeRefresh get() = binding?.swipeRefreshLayoutPostFragment
    override val info get() = binding?.fetchPostInfoLinearLayoutPostFragment
    override val infoText get() = binding?.fetchPostInfoTextViewPostFragment
    override val infoImage get() = binding?.fetchPostInfoImageViewPostFragment

    private var model: PostViewModel? = null
    private var bound = false
    private var postType = PostType.FRONT_PAGE
    private var subredditName: String? = null
    private var username: String? = null
    private var query: String? = null
    private var trendingSource: String? = null
    private var where: String? = null
    private var multiRedditPath: String? = null
    private var concatenatedSubredditNames: String? = null
    private var randomSubredditPseudoName: String? = null
    private var currentRandomSubreddit: String? = null
    private var popularGeoFilter: String? = null
    private var waitingForRedditWebSignIn = false
    private var postsHiddenForWebLogin = false
    private var topAfterRefresh = TOP_AFTER_REFRESH_NONE
    private var sortType = SortType(SortType.Type.BEST)
    private var settingsSortType: SortType? = null
    private var pendingSortType: SortType? = null
    private var postFilter: PostFilter? = null
    private lateinit var readPostsList: ReadPostsListInterface
    private var savePostFeedScrolledPosition = false
    private var maxPosition = RecyclerView.NO_POSITION
    private var userAnchorPos = RecyclerView.NO_POSITION
    private var userAnchorOffset = 0
    private var resumeState = FeedResumeState()
    private var resumePending = false
    private var resumeWhereILeftOff = false
    private var foldSupportEnabled = false
    private var resumeFeedKey: String? = null
    private var resumeFeedScope: String? = null
    private var lastResumeStoreAt = 0L
    private val resumeStoreRunnable = Runnable { storeResumeCache() }
    private var rotationRestore: ((CombinedLoadStates) -> Unit)? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ui = FragmentPostBinding.inflate(inflater, container, false)
        binding = ui
        val host = mActivity
        (host.application as Infinity).appComponent.inject(this)
        val list = ui.recyclerViewPostFragment
        initializeFeed(ui.root, list, ui.swipeRefreshLayoutPostFragment)
        val args = arguments ?: Bundle.EMPTY
        readPostsList = ReadPostsList(
            mRedditDataRoomDatabase.readPostDao(), host.accountName, args.getBoolean(EXTRA_DISABLE_READ_POSTS, false),
        )
        postType = args.getInt(EXTRA_POST_TYPE)
        where = args.getString(EXTRA_USER_WHERE)
        val name = args.getString(EXTRA_NAME)
        when (postType) {
            PostType.SEARCH -> {
                subredditName = name
                query = args.getString(EXTRA_QUERY)
                trendingSource = args.getString(EXTRA_TRENDING_SOURCE)
            }
            PostType.SUBREDDIT -> {
                subredditName = name
                randomSubredditPseudoName = RandomSubredditNames.canonicalise(name)
                if (isPopularFeed()) popularGeoFilter = selectedCountry()
            }
            PostType.MULTIREDDIT -> {
                multiRedditPath = name
                query = args.getString(EXTRA_QUERY)
            }
            PostType.ANONYMOUS_MULTIREDDIT -> multiRedditPath = name
            PostType.USER -> username = args.getString(EXTRA_USER_NAME)
            PostType.DUPLICATES -> subredditName = name
        }
        foldSupportEnabled = mSharedPreferences.getBoolean(Prefs.ENABLE_FOLD_SUPPORT, false)
        savePostFeedScrolledPosition = mSharedPreferences.getBoolean(Prefs.SAVE_FRONT_PAGE_SCROLLED_POSITION, false)
        resumeWhereILeftOff = mSharedPreferences.getBoolean(Prefs.RESUME_WHERE_I_LEFT_OFF, false)
        resumeFeedScope = args.getString(EXTRA_RESUME_FEED_SCOPE)
        if (savedInstanceState == null) {
            userAnchorPos = RecyclerView.NO_POSITION
            userAnchorOffset = 0
            postFilter = args.getParcelable(EXTRA_FILTER)
            val hash = when (postType) {
                PostType.SEARCH -> query.hashCode()
                PostType.USER -> username.hashCode()
                PostType.MULTIREDDIT, PostType.ANONYMOUS_MULTIREDDIT -> multiRedditPath.hashCode() + query.hashCode()
                else -> subredditName.hashCode()
            }
            postFragmentId = System.currentTimeMillis() + Random.nextInt(1000) + hash
            if (resumeWhereILeftOff) resumeState = FeedResumeState().apply { read(args) }
            resumePending = resumeWhereILeftOff && resumeState.isPending()
        } else {
            userAnchorPos = savedInstanceState.getInt(RECYCLER_VIEW_USER_ANCHOR_STATE, RecyclerView.NO_POSITION)
            userAnchorOffset = savedInstanceState.getInt(RECYCLER_VIEW_USER_ANCHOR_OFFSET_STATE)
            isInLazyMode = savedInstanceState.getBoolean(IS_IN_LAZY_MODE_STATE)
            postFilter = savedInstanceState.getParcelable(POST_FILTER_STATE)
            concatenatedSubredditNames = savedInstanceState.getString(CONCATENATED_SUBREDDIT_NAMES_STATE)
            postFragmentId = savedInstanceState.getLong(POST_FRAGMENT_ID_STATE)
            resumePending = false
        }

        val saved = savedOrDefaultSortType()
        if (postType == PostType.USER || postType == PostType.SUBREDDIT) settingsSortType = saved
        sortType = when {
            !supportsSortOverride() -> saved
            savedInstanceState != null -> parseFeedSort(
                savedInstanceState.getString(SORT_TYPE_STATE), savedInstanceState.getString(SORT_TIME_STATE),
            ) ?: saved
            else -> parseFeedSort(args.getString(EXTRA_INITIAL_SORT_TYPE), args.getString(EXTRA_INITIAL_SORT_TIME)) ?: saved
        }
        postLayout = mPostLayoutSharedPreferences.getInt(layoutPreferenceKey() ?: Prefs.POST_LAYOUT_FRONT_PAGE_POST, defaultPostLayout())
        val adapter = createAdapter(host)
        attachAdapter(list, adapter)
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE || resumeFeedKey == null) return
                recyclerView.removeCallbacks(resumeStoreRunnable)
                val since = SystemClock.uptimeMillis() - lastResumeStoreAt
                if (since >= RESUME_STORE_THROTTLE_MS) storeResumeCache()
                else recyclerView.postDelayed(resumeStoreRunnable, RESUME_STORE_THROTTLE_MS - since)
            }
        })
        if (resumePending) {
            restoreAnchorWhenLoaded(
                resumeState.anchorFullname, resumeState.anchorPosition, resumeState.anchorOffset,
                RESUME_REVEAL_TIMEOUT_MS, resumeState.galleryPages,
            )
        } else if (savedInstanceState != null) {
            val position = savedInstanceState.getInt(RECYCLER_VIEW_POSITION_STATE)
            val offset = savedInstanceState.getInt(RECYCLER_VIEW_POSITION_OFFSET_STATE)
            if (position > 0) {
                val listener = object : (CombinedLoadStates) -> Unit {
                    override fun invoke(states: CombinedLoadStates) {
                        if (states.refresh is LoadState.NotLoading && adapter.itemCount > 0) {
                            ScrollAnchor.scrollTo(list, position, offset)
                            adapter.removeLoadStateListener(this)
                            rotationRestore = null
                        }
                    }
                }
                rotationRestore = listener
                adapter.addLoadStateListener(listener)
            }
        }
        (host as? ActivityToolbarInterface)?.displaySortType()
        loadFilter(adapter)
        observeFeedPreferences()
        return ui.root
    }

    private fun createAdapter(host: BaseActivity): PostRecyclerViewAdapter {
        val displaySubreddit = postType != PostType.SUBREDDIT ||
            Constants.isFirehoseSubreddit(subredditName) || randomSubredditPseudoName != null
        return PostRecyclerViewAdapter(
            host, this, mRedditDataRoomDatabase, mExecutor, mOauthRetrofit, mRedgifsRetrofit, mStreamableApiProvider,
            mShortClipOkHttpClient, mImageHostOkHttpClient, mCustomThemeWrapper, resources.configuration.locale,
            host.accessToken, host.accountName, postType, postLayout, displaySubreddit, mSharedPreferences,
            mCurrentAccountSharedPreferences, mNsfwAndSpoilerSharedPreferences, mPostHistorySharedPreferences,
            mExoCreator, object : PostRecyclerViewAdapter.Callback {
                override fun typeChipClicked(filter: Int) {
                    if (postType == PostType.DUPLICATES || !isAdded) return
                    startActivity(filterIntent(false).putExtra(FilteredPostsActivity.EXTRA_POST_TYPE_FILTER, filter))
                }

                override fun flairChipClicked(flair: String) {
                    if (postType == PostType.DUPLICATES || !isAdded) return
                    startActivity(filterIntent(false).putExtra(FilteredPostsActivity.EXTRA_CONTAIN_FLAIR, flair))
                }

                override fun nsfwChipClicked() = typeChipClicked(Post.NSFW_TYPE)

                override fun currentlyBindItem(position: Int) {
                    if (position > maxPosition) maxPosition = position
                }

                override fun delayTransition() {
                    recycler?.let { TransitionManager.beginDelayedTransition(it, AutoTransition()) }
                }
            },
        )
    }

    private fun filterIntent(customize: Boolean): Intent {
        val target = if (customize) CustomizePostFilterActivity::class.java else FilteredPostsActivity::class.java
        return Intent(mActivity, target).apply {
            putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, postType)
            if (customize) putExtra(CustomizePostFilterActivity.EXTRA_START_FILTERED_POSTS_WHEN_FINISH, true)
            when (postType) {
                PostType.SEARCH -> {
                    putExtra(FilteredPostsActivity.EXTRA_NAME, subredditName)
                    putExtra(FilteredPostsActivity.EXTRA_QUERY, query)
                    putExtra(FilteredPostsActivity.EXTRA_TRENDING_SOURCE, trendingSource)
                }
                PostType.SUBREDDIT -> putExtra(FilteredPostsActivity.EXTRA_NAME, subredditName)
                PostType.MULTIREDDIT, PostType.ANONYMOUS_MULTIREDDIT -> {
                    putExtra(FilteredPostsActivity.EXTRA_NAME, multiRedditPath)
                    if (customize || postType == PostType.MULTIREDDIT) putExtra(FilteredPostsActivity.EXTRA_QUERY, query)
                }
                PostType.USER -> {
                    putExtra(FilteredPostsActivity.EXTRA_NAME, username)
                    putExtra(FilteredPostsActivity.EXTRA_USER_WHERE, where)
                }
                else -> if (customize) putExtra(FilteredPostsActivity.EXTRA_NAME, getString(R.string.best))
            }
        }
    }

    override fun filterPosts() {
        if (isAdded) startActivity(filterIntent(true))
    }

    private fun loadFilter(adapter: PostRecyclerViewAdapter) {
        if (isAnonymousFrontPageOrMultireddit() && (concatenatedSubredditNames == null || postFilter == null)) {
            reloadAnonymousFrontPageOrMultireddit()
            return
        }
        if (postFilter != null) {
            initializeModel()
            return
        }
        val accountUsage = if (mActivity.accountName == Account.ANONYMOUS_ACCOUNT) null else when (where) {
            PostPagingSource.USER_WHERE_UPVOTED -> PostFilterUsage.UPVOTED_TYPE
            PostPagingSource.USER_WHERE_DOWNVOTED -> PostFilterUsage.DOWNVOTED_TYPE
            PostPagingSource.USER_WHERE_HIDDEN -> PostFilterUsage.HIDDEN_TYPE
            PostPagingSource.USER_WHERE_SAVED -> PostFilterUsage.SAVED_TYPE
            else -> null
        }
        val (usage, name) = when {
            accountUsage != null -> accountUsage to PostFilterUsage.NO_USAGE
            postType == PostType.SEARCH -> PostFilterUsage.SEARCH_TYPE to PostFilterUsage.NO_USAGE
            postType == PostType.SUBREDDIT -> PostFilterUsage.SUBREDDIT_TYPE to subredditName
            postType == PostType.USER -> PostFilterUsage.USER_TYPE to username
            postType == PostType.MULTIREDDIT || postType == PostType.ANONYMOUS_MULTIREDDIT ->
                PostFilterUsage.MULTIREDDIT_TYPE to multiRedditPath
            else -> PostFilterUsage.HOME_TYPE to PostFilterUsage.NO_USAGE
        }
        FetchPostFilterAndConcatenatedSubredditNames.fetchPostFilter(
            mRedditDataRoomDatabase, mExecutor, mainHandler, usage, name,
        ) { filter ->
            if (!isCurrent(adapter)) return@fetchPostFilter
            postFilter = filter
            filter.allowNSFW = allowNsfw()
            initializeModel()
        }
    }

    private fun isCurrent(adapter: PostRecyclerViewAdapter): Boolean =
        mAdapter === adapter && isAdded && !mActivity.isFinishing && !mActivity.isDestroyed

    private fun allowNsfw() = mNsfwAndSpoilerSharedPreferences.getBoolean(
        AccountScope.key(mActivity.accountName, Prefs.NSFW_BASE), false,
    )

    private fun isAnonymousFrontPageOrMultireddit() =
        (activity as? BaseActivity)?.accountName == Account.ANONYMOUS_ACCOUNT &&
            (postType == PostType.ANONYMOUS_FRONT_PAGE || postType == PostType.ANONYMOUS_MULTIREDDIT)

    private fun reloadAnonymousFrontPageOrMultireddit() {
        val adapter = mAdapter ?: return
        concatenatedSubredditNames = null
        val listener = FetchPostFilterAndConcatenatedSubredditNames.FetchPostFilterAndConcatenatecSubredditNamesListener {
            fetched, names ->
            if (isCurrent(adapter)) {
                val filter = postFilter ?: fetched
                postFilter = filter
                filter.allowNSFW = allowNsfw()
                concatenatedSubredditNames = names
                if (names == null) {
                    adapter.submitData(viewLifecycleOwner.lifecycle, PagingData.empty())
                    showErrorView(emptyMessage())
                } else if (bound) {
                    model?.changeSubredditName(names)
                } else {
                    initializeModel()
                }
            }
        }
        if (postType == PostType.ANONYMOUS_MULTIREDDIT) {
            FetchPostFilterAndConcatenatedSubredditNames.fetchPostFilterAndConcatenatedSubredditNames(
                mRedditDataRoomDatabase, mExecutor, mainHandler, multiRedditPath,
                PostFilterUsage.MULTIREDDIT_TYPE, multiRedditPath, listener,
            )
        } else {
            FetchPostFilterAndConcatenatedSubredditNames.fetchPostFilterAndConcatenatedSubredditNames(
                mRedditDataRoomDatabase, mExecutor, mainHandler, PostFilterUsage.HOME_TYPE, PostFilterUsage.NO_USAGE, listener,
            )
        }
    }

    private fun initializeModel() {
        val filter = postFilter ?: return
        val adapter = mAdapter ?: return
        if (bound) return
        val host = mActivity
        val anonymous = host.accountName == Account.ANONYMOUS_ACCOUNT
        if (!anonymous && randomSubredditPseudoName != null && currentRandomSubreddit == null) {
            rollRandomSubreddit()
            return
        }
        val retrofit = if (anonymous) mRetrofit else mOauthRetrofit
        val token = if (anonymous) null else host.accessToken
        val factory = when (postType) {
            PostType.SEARCH -> PostViewModel.Factory(
                mExecutor, retrofit, mRedditDataRoomDatabase, token, host.accountName, mSharedPreferences,
                mPostFeedScrolledPositionSharedPreferences, mPostHistorySharedPreferences,
                subredditName, query, trendingSource, postType, sortType, filter, readPostsList, loader,
            )
            PostType.SUBREDDIT, PostType.DUPLICATES -> PostViewModel.Factory(
                mExecutor, retrofit, mRedditDataRoomDatabase, token, host.accountName, mSharedPreferences,
                mPostFeedScrolledPositionSharedPreferences, mPostHistorySharedPreferences,
                currentRandomSubreddit ?: subredditName, postType, sortType, filter, readPostsList, loader,
                randomSubredditPseudoName != null,
            )
            PostType.MULTIREDDIT -> PostViewModel.Factory(
                mExecutor, retrofit, mRedditDataRoomDatabase, token, host.accountName, mSharedPreferences,
                mPostFeedScrolledPositionSharedPreferences, mPostHistorySharedPreferences,
                multiRedditPath, query, postType, sortType, filter, readPostsList, loader,
            )
            PostType.USER -> PostViewModel.Factory(
                mExecutor, retrofit, mRedditDataRoomDatabase, token, host.accountName, mSharedPreferences,
                mPostFeedScrolledPositionSharedPreferences, mPostHistorySharedPreferences,
                username, postType, sortType, filter, where, readPostsList, loader,
            )
            else -> if (anonymous) {
                PostViewModel.Factory(
                    mExecutor, mRetrofit, mRedditDataRoomDatabase, mSharedPreferences, mPostHistorySharedPreferences,
                    concatenatedSubredditNames, postType, sortType, filter, readPostsList, loader,
                )
            } else {
                PostViewModel.Factory(
                    mExecutor, mOauthRetrofit, mRedditDataRoomDatabase, token, host.accountName, mSharedPreferences,
                    mPostFeedScrolledPositionSharedPreferences, mPostHistorySharedPreferences,
                    postType, sortType, filter, readPostsList, loader,
                )
            }
        }
        val vm = ViewModelProvider(this, factory)[PostViewModel::class.java]
        if (model != null && isAnonymousFrontPageOrMultireddit()) vm.changeSubredditName(concatenatedSubredditNames)
        model = vm
        bound = true
        applyMediaOnlyPosts()
        if (isPopularFeed() && vm.setPopularGeoFilter(mPopularGeoFetcher, popularGeoFilter)) {
            topAfterRefresh = TOP_AFTER_REFRESH_AWAIT_LOAD
        }
        resumeFeedKey = buildFeedKey()
        resumeFeedKey?.let { vm.setResumeRequest(it, resumePending, resumeState.expectedCount) }
        resumePending = false
        FeedResumeState.clearFrom(arguments)
        vm.setRefreshPrewarmer(compactThumbnailPreloader)
        val owner = viewLifecycleOwner
        vm.getPosts().observe(owner) { adapter.submitData(owner.lifecycle, it) }
        vm.moderationEventLiveData.observe(owner) { event ->
            event.post?.let {
                EventBus.getDefault().post(PostUpdateEventToPostList(it, event.position))
                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(it))
            }
            Toast.makeText(host, event.toastMessageResId, Toast.LENGTH_SHORT).show()
        }
        bindPaging(adapter)
        applyPendingSortType()
    }

    private fun observeFeedPreferences() = with(mSharedPreferences) {
        val owner = viewLifecycleOwner
        booleanLiveData(Prefs.RESUME_WHERE_I_LEFT_OFF, false).observe(owner) { enabled ->
            if (enabled == resumeWhereILeftOff) return@observe
            resumeWhereILeftOff = enabled
            resumeFeedKey = buildFeedKey()
            model?.setResumeRequest(resumeFeedKey, false, 0)
        }
        if (isPopularFeed()) {
            stringLiveData(Prefs.POPULAR_GEO_FILTER, "").observe(owner) {
                applyPopularGeoFilter(PopularGeoFilter.normalize(it))
            }
        }
        booleanLiveData(Prefs.ENABLE_FOLD_SUPPORT, false).observe(owner) { enabled ->
            if (enabled == foldSupportEnabled) return@observe
            foldSupportEnabled = enabled
            if (resources.getBoolean(R.bool.isTablet)) {
                changePostLayout(if (followsDefaultPostLayout()) defaultPostLayout() else postLayout, true)
            }
        }
        if (settingsSortType != null) {
            val user = postType == PostType.USER
            stringLiveData(
                if (user) Prefs.USER_DEFAULT_SORT_TYPE else Prefs.SUBREDDIT_DEFAULT_SORT_TYPE,
                if (user) SortType.Type.NEW.name else SortType.Type.HOT.name,
            ).observe(owner) { followDefaultSortType() }
            stringLiveData(
                if (user) Prefs.USER_DEFAULT_SORT_TIME else Prefs.SUBREDDIT_DEFAULT_SORT_TIME, SortType.Time.ALL.name,
            ).observe(owner) { followDefaultSortType() }
        }
        for (key in arrayOf(
            Prefs.HIDE_READ_POSTS_AUTOMATICALLY_BASE, Prefs.HIDE_READ_POSTS_AUTOMATICALLY_IN_SUBREDDITS_BASE,
            Prefs.HIDE_READ_POSTS_AUTOMATICALLY_IN_USERS_BASE, Prefs.HIDE_READ_POSTS_AUTOMATICALLY_IN_SEARCH_BASE,
        )) {
            mPostHistorySharedPreferences.booleanLiveData(AccountScope.key(mActivity.accountName, key), false)
                .observe(owner) { applyMediaOnlyPosts() }
        }
        booleanLiveData(Prefs.SHOW_GALLERY_MEDIA_AS_GRID, true).observe(owner) {
            if (mAdapter?.setShowGalleryMediaAsGrid(it) == true) refreshAdapter()
        }
        booleanLiveData(Prefs.SHOW_POST_AND_COMMENT_TOOLBAR_ITEMS_BASED_ON_SPACE, false).observe(owner) {
            if (mAdapter?.setShowToolbarItemsBasedOnSpace(it) == true) refreshAdapter()
        }
    }

    override fun onRefreshState(state: LoadState) {
        // Wait for the new country's refresh to land before moving past RecyclerView's retained anchor.
        if (state is LoadState.Loading) {
            if (topAfterRefresh == TOP_AFTER_REFRESH_AWAIT_LOAD) topAfterRefresh = TOP_AFTER_REFRESH_AWAIT_DONE
        } else if (topAfterRefresh == TOP_AFTER_REFRESH_AWAIT_DONE) {
            topAfterRefresh = TOP_AFTER_REFRESH_NONE
            if (state is LoadState.NotLoading) goBackToTop()
        }
        if (state is LoadState.NotLoading) {
            waitingForRedditWebSignIn = false
            if (postsHiddenForWebLogin) {
                postsHiddenForWebLogin = false
                recycler?.visibility = View.VISIBLE
            }
        }
    }

    override fun showLoadError(error: Throwable) {
        waitingForRedditWebSignIn = error is RedditWebSignInRequiredException
        when (error) {
            is RedditWebSignInRequiredException -> {
                val host = mActivity
                WebLogin.setLoggedIn(host, host.accountName, false)
                postsHiddenForWebLogin = true
                recycler?.visibility = View.INVISIBLE
                info?.setOnClickListener { startActivity(RedditWebSignInActivity.intent(host, host.accountName)) }
                showErrorView(getString(R.string.load_posts_error_popular_sign_in, popularCountryName(popularGeoFilter)))
            }
            is RedditWebTokenException -> showErrorView(R.string.load_posts_error_popular_country)
            else -> super.showLoadError(error)
        }
    }

    override fun emptyMessage(): Int = when {
        !isAnonymousFrontPageOrMultireddit() || concatenatedSubredditNames != null -> R.string.no_posts
        postType == PostType.ANONYMOUS_MULTIREDDIT -> R.string.anonymous_multireddit_no_subreddit
        else -> R.string.anonymous_front_page_no_subscriptions
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.post_fragment, menu)
        val host = mActivity
        for (i in 0 until menu.size()) Utils.setTitleWithCustomFontToMenuItem(host.typeface, menu.getItem(i), null)
        lazyModeItem = menu.findItem(R.id.action_lazy_mode_post_fragment)
        updateLazyModeTitle()
        if (host is FilteredPostsActivity) menu.findItem(R.id.action_filter_posts_post_fragment)?.isVisible = false
        if (host is FilteredPostsActivity || host is AccountPostsActivity || host is AccountSavedThingActivity) {
            menu.findItem(R.id.action_more_options_post_fragment)?.isVisible = false
        }
        val country = menu.findItem(R.id.action_popular_country_post_fragment) ?: return
        if (isPopularFeed()) {
            val geoFilter = selectedCountry()
            val title = if (geoFilter == null || PopularGeoFilter.appliesTo(sortType.type)) {
                R.string.action_popular_country
            } else R.string.action_popular_country_best_and_hot_only
            Utils.setTitleWithCustomFontToMenuItem(host.typeface, country, getString(title, popularCountryName(geoFilter)))
        } else country.isVisible = false
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_shadowbox_mode_post_fragment -> startShadowboxMode()
            R.id.action_lazy_mode_post_fragment -> if (isInLazyMode) stopLazyMode() else startLazyMode()
            R.id.action_filter_posts_post_fragment -> filterPosts()
            R.id.action_popular_country_post_fragment -> showPopularCountryDialog()
            R.id.action_more_options_post_fragment -> {
                val sheet = FABMoreOptionsBottomSheetFragment()
                sheet.arguments = Bundle().apply {
                    putBoolean(FABMoreOptionsBottomSheetFragment.EXTRA_ANONYMOUS_MODE, mActivity.accountName == Account.ANONYMOUS_ACCOUNT)
                }
                sheet.show(mActivity.supportFragmentManager, sheet.tag)
            }
            else -> return false
        }
        return true
    }

    private fun isPopularFeed() = postType == PostType.SUBREDDIT && Constants.isPopular(subredditName)

    private fun selectedCountry() = PopularGeoFilter.normalize(mSharedPreferences.getString(Prefs.POPULAR_GEO_FILTER, null))

    private fun popularCountryName(filter: String?) = if (filter == null) getString(R.string.popular_country_everywhere)
        else PopularGeoFilter.displayName(filter, resources.configuration.locales[0])

    private fun showPopularCountryDialog() {
        val host = mActivity
        val locale = resources.configuration.locales[0]
        val countries = PopularGeoFilter.countriesByName(locale)
        val current = selectedCountry()
        val names = Array(countries.size + 1) { i ->
            if (i == 0) getString(R.string.popular_country_everywhere) else PopularGeoFilter.displayName(countries[i - 1], locale)
        }
        MaterialAlertDialogBuilder(host, R.style.MaterialAlertDialogTheme)
            .setTitle(R.string.popular_country_dialog_title)
            .setSingleChoiceItems(names, countries.indexOf(current) + 1) { dialog, which ->
                dialog.dismiss()
                when {
                    which == 0 -> mSharedPreferences.edit().remove(Prefs.POPULAR_GEO_FILTER).apply()
                    WebViewRedditWebTokenSource.isSupported() ->
                        mSharedPreferences.edit().putString(Prefs.POPULAR_GEO_FILTER, countries[which - 1]).apply()
                    else -> Toast.makeText(host, R.string.popular_country_unsupported, Toast.LENGTH_LONG).show()
                }
            }.show()
    }

    @Subscribe
    fun onRedditWebSignInEvent(event: RedditWebSignInEvent) {
        if (waitingForRedditWebSignIn && view != null && model != null && event.accountName == mActivity.accountName) {
            waitingForRedditWebSignIn = false
            refresh()
        }
    }

    private fun applyPopularGeoFilter(geoFilter: String?) {
        if (geoFilter == popularGeoFilter) return
        popularGeoFilter = geoFilter
        mActivity.invalidateOptionsMenu()
        val vm = model ?: return
        prepareForReload()
        resumeFeedKey = buildFeedKey()
        vm.setResumeRequest(resumeFeedKey, false, 0)
        topAfterRefresh = TOP_AFTER_REFRESH_AWAIT_LOAD
        vm.changePopularGeoFilter(geoFilter)
        goBackToTop()
    }

    private fun startShadowboxMode() {
        val list = recycler ?: return
        if (!hasPost || mAdapter == null) {
            Toast.makeText(mActivity, R.string.no_posts_no_lazy_mode, Toast.LENGTH_SHORT).show()
            return
        }
        val position = ScrollAnchor.captureTopmost(list).position
        startActivity(Intent(mActivity, ShadowboxActivity::class.java).apply {
            putExtra(ShadowboxActivity.EXTRA_POST_FRAGMENT_ID, postFragmentId)
            putExtra(ShadowboxActivity.EXTRA_POST_LIST_POSITION, position.coerceAtLeast(0))
            putExtra(ShadowboxActivity.EXTRA_IS_NSFW_SUBREDDIT, getIsNsfwSubreddit())
        })
    }

    private fun prepareForReload() {
        if (info?.visibility != View.GONE) {
            info?.visibility = View.GONE
            infoImage?.let { Glide.with(this).clear(it) }
        }
        hasPost = false
        if (isInLazyMode) stopLazyMode()
    }

    private fun supportsSortOverride() = when (postType) {
        PostType.SUBREDDIT, PostType.MULTIREDDIT, PostType.ANONYMOUS_MULTIREDDIT, PostType.USER, PostType.SEARCH -> true
        else -> false
    }

    private fun sortKeys() = when (postType) {
        PostType.FRONT_PAGE -> Prefs.SORT_TYPE_BEST_POST to Prefs.SORT_TIME_BEST_POST
        PostType.ANONYMOUS_FRONT_PAGE -> Prefs.SORT_TYPE_ANONYMOUS_FRONT_PAGE_POST to Prefs.SORT_TIME_ANONYMOUS_FRONT_PAGE_POST
        PostType.SUBREDDIT -> Prefs.SORT_TYPE_SUBREDDIT_POST_BASE + subredditName to Prefs.SORT_TIME_SUBREDDIT_POST_BASE + subredditName
        PostType.USER -> Prefs.SORT_TYPE_USER_POST_BASE + username to Prefs.SORT_TIME_USER_POST_BASE + username
        PostType.SEARCH -> Prefs.SORT_TYPE_SEARCH_POST to Prefs.SORT_TIME_SEARCH_POST
        PostType.MULTIREDDIT, PostType.ANONYMOUS_MULTIREDDIT ->
            Prefs.SORT_TYPE_MULTI_REDDIT_POST_BASE + multiRedditPath to Prefs.SORT_TIME_MULTI_REDDIT_POST_BASE + multiRedditPath
        else -> null
    }

    private fun savedOrDefaultSortType(): SortType {
        val (typeKey, timeKey) = sortKeys() ?: return SortType(SortType.Type.BEST)
        val fallback = when (postType) {
            PostType.FRONT_PAGE -> SortType.Type.BEST
            PostType.USER -> SortType.Type.NEW
            PostType.SEARCH -> SortType.Type.RELEVANCE
            else -> SortType.Type.HOT
        }
        val defaultType = when (postType) {
            PostType.USER -> mSharedPreferences.getString(Prefs.USER_DEFAULT_SORT_TYPE, fallback.name)
            PostType.SUBREDDIT -> mSharedPreferences.getString(Prefs.SUBREDDIT_DEFAULT_SORT_TYPE, fallback.name)
            else -> fallback.name
        }
        val type = mSortTypeSharedPreferences.getString(typeKey, defaultType)
        val time = if (postType == PostType.SEARCH || type == SortType.Type.TOP.name || type == SortType.Type.CONTROVERSIAL.name) {
            val defaultTime = when (postType) {
                PostType.USER -> mSharedPreferences.getString(Prefs.USER_DEFAULT_SORT_TIME, SortType.Time.ALL.name)
                PostType.SUBREDDIT -> mSharedPreferences.getString(Prefs.SUBREDDIT_DEFAULT_SORT_TIME, SortType.Time.ALL.name)
                else -> SortType.Time.ALL.name
            }
            mSortTypeSharedPreferences.getString(timeKey, defaultTime)
        } else null
        return parseFeedSort(type, time) ?: SortType(fallback)
    }

    fun changeSortType(sortType: SortType) {
        if (model == null) return
        if (mSharedPreferences.getBoolean(Prefs.SAVE_POST_SORT, true)) {
            sortKeys()?.let { (type, time) ->
                val editor = mSortTypeSharedPreferences.edit().putString(type, sortType.type.name)
                sortType.time?.let { editor.putString(time, it.name) }
                editor.apply()
            }
        }
        applySortType(sortType)
    }

    private fun applySortType(sort: SortType) {
        prepareForReload()
        sortType = sort
        pendingSortType = null
        model?.changeSortType(sort)
        goBackToTop()
        if (isPopularFeed()) activity?.invalidateOptionsMenu()
    }

    private fun SortType.sameAs(other: SortType) = type == other.type && time == other.time

    private fun followDefaultSortType() {
        val previous = settingsSortType ?: return
        val latest = savedOrDefaultSortType()
        if (latest.sameAs(previous)) return
        settingsSortType = latest
        // A deep link or a temporary sort takes precedence over the changed preference.
        if ((pendingSortType ?: sortType).sameAs(previous)) {
            pendingSortType = latest
            applyPendingSortType()
        }
    }

    private fun applyPendingSortType() {
        val pending = pendingSortType ?: return
        if (!isResumed || model == null) return
        if (pending.sameAs(sortType)) {
            pendingSortType = null
            return
        }
        applySortType(pending)
        (activity as? ActivityToolbarInterface)?.displaySortType()
    }

    fun getSortType() = sortType

    @PostType
    fun getPostType() = postType

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(IS_IN_LAZY_MODE_STATE, isInLazyMode)
        recycler?.let {
            val anchor = ScrollAnchor.capture(it, userAnchorPos, userAnchorOffset)
            userAnchorPos = anchor.stickyPosition
            userAnchorOffset = anchor.stickyOffset
            if (anchor.isValid) {
                outState.putInt(RECYCLER_VIEW_POSITION_STATE, anchor.position)
                outState.putInt(RECYCLER_VIEW_POSITION_OFFSET_STATE, anchor.offset)
                outState.putInt(RECYCLER_VIEW_USER_ANCHOR_STATE, userAnchorPos)
                outState.putInt(RECYCLER_VIEW_USER_ANCHOR_OFFSET_STATE, userAnchorOffset)
            }
        }
        outState.putParcelable(POST_FILTER_STATE, postFilter)
        outState.putString(CONCATENATED_SUBREDDIT_NAMES_STATE, concatenatedSubredditNames)
        outState.putLong(POST_FRAGMENT_ID_STATE, postFragmentId)
        if (supportsSortOverride()) {
            val sort = pendingSortType ?: sortType
            outState.putString(SORT_TYPE_STATE, sort.type.name)
            sort.time?.let { outState.putString(SORT_TIME_STATE, it.name) }
        }
    }

    override fun onResume() {
        super.onResume()
        applyPendingSortType()
    }

    override fun onStop() {
        super.onStop()
        saveCache()
        storeResumeCache()
    }

    override fun onDestroyView() {
        recycler?.removeCallbacks(resumeStoreRunnable)
        rotationRestore?.let { mAdapter?.removeLoadStateListener(it) }
        rotationRestore = null
        model?.setRefreshPrewarmer(null)
        bound = false
        super.onDestroyView()
        binding = null
    }

    private fun storeResumeCache() {
        val vm = model ?: return
        val list = recycler ?: return
        if (resumeFeedKey == null || !isAdded) return
        list.removeCallbacks(resumeStoreRunnable)
        lastResumeStoreAt = SystemClock.uptimeMillis()
        vm.storeFeedCache(currentAnchorFullName(), mAdapter?.snapshot()?.items)
        ResumeState.capture(mActivity)
    }

    private fun buildFeedKey(): String? {
        if (!resumeWhereILeftOff) return null
        var name = when (postType) {
            PostType.FRONT_PAGE, PostType.ANONYMOUS_FRONT_PAGE -> ""
            PostType.SUBREDDIT, PostType.ANONYMOUS_MULTIREDDIT -> subredditName
            PostType.MULTIREDDIT -> multiRedditPath
            PostType.USER -> "$username/${where.orEmpty()}"
            PostType.SEARCH -> subredditName.orEmpty()
            else -> null
        } ?: return null
        query?.let { name += "?$it" + (trendingSource?.let { source -> "&$source" } ?: "") }
        if (popularGeoFilter != null && isPopularFeed()) name += "#geo=$popularGeoFilter"
        val scope = resumeFeedScope?.let { "$it|" }.orEmpty()
        return FeedCache.key(mActivity.accountName, "$scope$postType|${name.lowercase(Locale.US)}")
    }

    fun captureResumeState(out: Bundle) = captureAnchorInto(out, resumeFeedKey)

    private fun saveCache() {
        if (!savePostFeedScrolledPosition || postType != PostType.FRONT_PAGE || sortType.type != SortType.Type.BEST) return
        val post = mAdapter?.snapshot()?.getOrNull(maxPosition) ?: return
        val key = mActivity.accountName + Prefs.FRONT_PAGE_SCROLLED_POSITION_FRONT_PAGE_BASE
        mPostFeedScrolledPositionSharedPreferences.edit().putString(key, post.fullName).apply()
    }

    fun filterSaved(query: String?) {
        model?.searchSaved(query)
    }

    fun forceFreshSaved() {
        model?.forceFreshSavedLoad()
    }

    fun onSavedThingChanged() {
        model?.invalidateInMemorySavedSearchCache()
    }

    override fun refresh() {
        val adapter = mAdapter ?: return
        info?.visibility = View.GONE
        hasPost = false
        resumePending = false
        model?.cancelResumeRestore()
        cancelAnchorRestore()
        rotationRestore?.let(adapter::removeLoadStateListener)
        rotationRestore = null
        if (postsHiddenForWebLogin) recycler?.visibility = View.INVISIBLE
        if (isInLazyMode) stopLazyMode()
        when {
            randomSubredditPseudoName != null -> {
                saveCache()
                rollRandomSubreddit()
            }
            isAnonymousFrontPageOrMultireddit() -> reloadAnonymousFrontPageOrMultireddit()
            else -> {
                saveCache()
                model?.invalidateSavedSearchCache()
                adapter.refresh()
                goBackToTop()
            }
        }
    }

    private fun rollRandomSubreddit() {
        val adapter = mAdapter ?: return
        val host = mActivity
        val anonymous = host.accountName == Account.ANONYMOUS_ACCOUNT
        mRandomSubredditRepository.pickForName(
            randomSubredditPseudoName, host.accountName, if (anonymous) mRetrofit else mOauthRetrofit,
            if (anonymous) emptyMap() else APIUtils.getOAuthHeader(host.accessToken),
            mainHandler, object : RandomSubredditRepository.PickListener {
                override fun onRandomSubredditPicked(subredditName: String) {
                    if (!isCurrent(adapter)) return
                    currentRandomSubreddit = subredditName
                    info?.visibility = View.GONE
                    if (!bound) initializeModel() else {
                        model?.changeSubredditName(subredditName)
                        goBackToTop()
                    }
                }

                override fun onRandomSubredditPickFailed() {
                    if (isCurrent(adapter)) showErrorView(R.string.fetch_random_thing_failed)
                }
            },
        )
    }

    @Subscribe
    fun onChangeAnonymousSubredditSubscriptionEvent(event: ChangeAnonymousSubredditSubscriptionEvent) {
        if (isAnonymousFrontPageOrMultireddit()) reloadAnonymousFrontPageOrMultireddit()
    }

    override fun loadUserIcon(posts: List<Post>, loadIconListener: UserProfileImagesBatchLoader.LoadIconListener) {
        model?.loadAuthorIcons(posts, loadIconListener)
    }

    override fun changeNSFW(nsfw: Boolean) {
        val filter = postFilter ?: return
        filter.allowNSFW = nsfw
        model?.changePostFilter(filter)
    }

    override fun applyMediaOnlyPosts() {
        model?.applyFeedFilters(shouldShowMediaOnlyPosts())
    }

    override fun hideReadPosts() {
        model?.hideReadPosts()
    }

    override fun changePostFilter(postFilter: PostFilter) {
        this.postFilter = postFilter
        model?.changePostFilter(postFilter)
    }

    override fun getPostFilter() = postFilter

    override fun getIsNsfwSubreddit() = when (val host = activity) {
        is ViewSubredditDetailActivity -> host.isNsfwSubreddit
        is FilteredPostsActivity -> host.isNsfwSubreddit
        else -> false
    }

    override fun layoutPreferenceKey() = when (postType) {
        PostType.SEARCH -> Prefs.POST_LAYOUT_SEARCH_POST
        PostType.SUBREDDIT -> Prefs.POST_LAYOUT_SUBREDDIT_POST_BASE + subredditName
        PostType.USER -> Prefs.POST_LAYOUT_USER_POST_BASE + username
        PostType.MULTIREDDIT, PostType.ANONYMOUS_MULTIREDDIT -> Prefs.POST_LAYOUT_MULTI_REDDIT_POST_BASE + multiRedditPath
        PostType.FRONT_PAGE, PostType.ANONYMOUS_FRONT_PAGE -> Prefs.POST_LAYOUT_FRONT_PAGE_POST
        else -> null
    }

    private fun followsDefaultPostLayout() =
        !mPostLayoutSharedPreferences.contains(layoutPreferenceKey() ?: Prefs.POST_LAYOUT_FRONT_PAGE_POST)

    @Subscribe
    fun onChangeNColumnsEvent(event: ChangeNColumnsEvent) {
        changePostLayout(postLayout, true)
    }

    @Subscribe
    fun onChangePostHistorySettingsEvent(event: ChangePostHistorySettingsEvent) {
        mAdapter?.setMarkPostsAsReadSettings(event.markPostsAsRead, event.markPostsAsReadAfterVoting, event.markPostsAsReadOnScroll)
    }

    @Subscribe
    fun onChangeAutoplayVideoControllerUIEvent(event: ChangeAutoplayVideoControllerUIEvent) {
        mAdapter?.setLegacyAutoplayVideoControllerUI(event.legacyAutoplayVideoControllerUI)
        refreshAdapter()
    }

    @Subscribe
    fun onChangeDefaultPostLayoutEvent(event: ChangeDefaultPostLayoutEvent) {
        if (!usesUnfoldedPostLayout() && followsDefaultPostLayout()) changePostLayout(event.defaultPostLayout, true)
    }

    @Subscribe
    fun onChangeDefaultPostLayoutUnfoldedEvent(event: ChangeDefaultPostLayoutUnfoldedEvent) {
        if (usesUnfoldedPostLayout() && followsDefaultPostLayout()) changePostLayout(event.defaultPostLayoutUnfolded, true)
    }

    @Subscribe
    fun onChangeSavePostFeedScrolledPositionEvent(event: ChangeSavePostFeedScrolledPositionEvent) {
        savePostFeedScrolledPosition = event.savePostFeedScrolledPosition
    }

    @Subscribe
    fun onNeedForPostListFromPostRecyclerViewAdapterEvent(event: NeedForPostListFromPostFragmentEvent) {
        if (postFragmentId != event.postFragmentTimeId) return
        val adapter = mAdapter ?: return
        EventBus.getDefault().post(ProvidePostListToViewPostDetailActivityEvent(
            postFragmentId, ArrayList(adapter.snapshot().items), postType, subredditName, concatenatedSubredditNames,
            username, where, multiRedditPath, query, trendingSource, ReadPostType.INVALID, postFilter, sortType,
            readPostsList, shouldShowMediaOnlyPosts(),
        ))
    }

    @Subscribe
    fun onFlairSelectedEvent(event: FlairSelectedEvent) {}

    override fun approvePost(post: Post, position: Int) {
        model?.approvePost(post, position)
    }

    override fun removePost(post: Post, position: Int, isSpam: Boolean) {
        model?.removePost(post, position, isSpam)
    }

    override fun toggleSticky(post: Post, position: Int) {
        model?.toggleSticky(post, position)
    }

    override fun toggleLock(post: Post, position: Int) {
        model?.toggleLock(post, position)
    }

    override fun toggleNSFW(post: Post, position: Int) {
        model?.toggleNSFW(post, position)
    }

    override fun toggleSpoiler(post: Post, position: Int) {
        model?.toggleSpoiler(post, position)
    }

    override fun toggleMod(post: Post, position: Int) {
        model?.toggleMod(post, position)
    }

    override fun toggleNotification(post: Post, position: Int) {
        model?.toggleNotification(post, position)
    }

    override fun changeFlair(post: Post, position: Int) {
        if (!isAdded) return
        val sheet = FlairBottomSheetFragment()
        sheet.arguments = Bundle().apply {
            putString(FlairBottomSheetFragment.EXTRA_SUBREDDIT_NAME, post.subredditName)
            putLong(FlairBottomSheetFragment.EXTRA_CALLING_FRAGMENT_ID, postFragmentId)
            putBoolean(FlairBottomSheetFragment.EXTRA_SHOW_REMOVE_FLAIR_OPTION, true)
        }
        sheet.show(mActivity.supportFragmentManager, sheet.tag)
    }
}
