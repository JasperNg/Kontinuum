package ml.docilealligator.infinityforreddit.fragments

import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.RecyclerView
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import kotlin.random.Random
import ml.docilealligator.infinityforreddit.FetchPostFilterAndConcatenatedSubredditNames
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.adapters.PostRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.databinding.FragmentHistoryPostBinding
import ml.docilealligator.infinityforreddit.events.ChangeDefaultPostLayoutEvent
import ml.docilealligator.infinityforreddit.events.ChangeDefaultPostLayoutUnfoldedEvent
import ml.docilealligator.infinityforreddit.events.ChangeNColumnsEvent
import ml.docilealligator.infinityforreddit.events.NeedForPostListFromPostFragmentEvent
import ml.docilealligator.infinityforreddit.events.ProvidePostListToViewPostDetailActivityEvent
import ml.docilealligator.infinityforreddit.post.FeedCache
import ml.docilealligator.infinityforreddit.post.HistoryPostViewModel
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.booleanLiveData
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe

@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
class HistoryPostFragment : PostFragmentBase() {
    companion object {
        const val EXTRA_READ_POST_TYPE = "EHT"
        const val EXTRA_FILTER = "EF"
        private const val IS_IN_LAZY_MODE_STATE = "IILMS"
        private const val RECYCLER_VIEW_POSITION_STATE = "RVPS"
        private const val POST_FILTER_STATE = "PFS"
        private const val POST_FRAGMENT_ID_STATE = "PFIS"
        private const val RESUME_REVEAL_TIMEOUT_MS = 4000L
        private const val RESUME_STORE_THROTTLE_MS = 5000L

        @JvmStatic
        fun newInstance() = HistoryPostFragment().apply { arguments = Bundle() }
    }

    private var binding: FragmentHistoryPostBinding? = null
    override val recycler get() = binding?.recyclerViewHistoryPostFragment
    override val swipeRefresh get() = binding?.swipeRefreshLayoutHistoryPostFragment
    override val info get() = binding?.fetchPostInfoLinearLayoutHistoryPostFragment
    override val infoText get() = binding?.fetchPostInfoTextViewHistoryPostFragment
    override val infoImage get() = binding?.fetchPostInfoImageViewHistoryPostFragment

    private var model: HistoryPostViewModel? = null
    private var postFilter: PostFilter? = null
    private var readPostType = ReadPostType.READ_POSTS
    private var resumeFeedKey: String? = null
    private var lastResumeStoreAt = 0L
    private val resumeStoreRunnable = Runnable { storeResumeSnapshot() }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val ui = FragmentHistoryPostBinding.inflate(inflater, container, false)
        binding = ui
        val host = mActivity
        (host.application as Infinity).appComponent.inject(this)
        val list = ui.recyclerViewHistoryPostFragment
        initializeFeed(ui.root, list, ui.swipeRefreshLayoutHistoryPostFragment)
        val args = arguments
        readPostType = args?.getInt(EXTRA_READ_POST_TYPE, ReadPostType.READ_POSTS) ?: ReadPostType.READ_POSTS
        if (savedInstanceState != null) {
            isInLazyMode = savedInstanceState.getBoolean(IS_IN_LAZY_MODE_STATE)
            postFilter = savedInstanceState.getParcelable(POST_FILTER_STATE)
            postFragmentId = savedInstanceState.getLong(POST_FRAGMENT_ID_STATE)
        } else {
            postFilter = args?.getParcelable(EXTRA_FILTER)
            postFragmentId = System.currentTimeMillis() + Random.nextInt(1000)
        }
        mSharedPreferences.booleanLiveData(Prefs.RESUME_WHERE_I_LEFT_OFF, false).observe(viewLifecycleOwner) { enabled ->
            resumeFeedKey = if (enabled) FeedCache.key(host.accountName, "history|$readPostType") else null
        }
        postLayout = mPostLayoutSharedPreferences.getInt(layoutPreferenceKey(), defaultPostLayout())
        val adapter = PostRecyclerViewAdapter(
            host, this, mRedditDataRoomDatabase, mExecutor, mOauthRetrofit, mRedgifsRetrofit,
            mStreamableApiProvider, mShortClipOkHttpClient, mImageHostOkHttpClient, mCustomThemeWrapper,
            resources.configuration.locale, host.accessToken, host.accountName, PostType.READ_POSTS,
            postLayout, true, mSharedPreferences, mCurrentAccountSharedPreferences,
            mNsfwAndSpoilerSharedPreferences, null, mExoCreator, object : PostRecyclerViewAdapter.Callback {
                override fun typeChipClicked(filter: Int) {}
                override fun flairChipClicked(flair: String) {}
                override fun nsfwChipClicked() {}
                override fun currentlyBindItem(position: Int) {}
                override fun delayTransition() {
                    recycler?.let { TransitionManager.beginDelayedTransition(it, AutoTransition()) }
                }
            },
        )
        attachAdapter(list, adapter)
        if (savedInstanceState == null && mSharedPreferences.getBoolean(Prefs.RESUME_WHERE_I_LEFT_OFF, false)) {
            val resume = FeedResumeState()
            resume.read(args)
            FeedResumeState.clearFrom(args)
            if (resume.isPending()) {
                restoreAnchorWhenLoaded(resume.anchorFullname, resume.anchorPosition, resume.anchorOffset,
                    RESUME_REVEAL_TIMEOUT_MS, resume.galleryPages)
            }
        } else {
            val position = savedInstanceState?.getInt(RECYCLER_VIEW_POSITION_STATE) ?: 0
            if (position > 0) list.scrollToPosition(position)
        }
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE || resumeFeedKey == null) return
                recyclerView.removeCallbacks(resumeStoreRunnable)
                val since = SystemClock.uptimeMillis() - lastResumeStoreAt
                if (since >= RESUME_STORE_THROTTLE_MS) storeResumeSnapshot()
                else recyclerView.postDelayed(resumeStoreRunnable, RESUME_STORE_THROTTLE_MS - since)
            }
        })

        val filter = postFilter
        if (filter != null) {
            bindModel(filter, adapter)
        } else {
            FetchPostFilterAndConcatenatedSubredditNames.fetchPostFilter(
                mRedditDataRoomDatabase, mExecutor, mainHandler, PostFilterUsage.HISTORY_TYPE,
                PostFilterUsage.HISTORY_TYPE_USAGE_READ_POSTS,
            ) { fetched ->
                if (mAdapter !== adapter || host.isFinishing || host.isDestroyed) return@fetchPostFilter
                postFilter = fetched
                val key = AccountScope.key(host.accountName, Prefs.NSFW_BASE)
                fetched.allowNSFW = mNsfwAndSpoilerSharedPreferences.getBoolean(key, false)
                bindModel(fetched, adapter)
            }
        }
        return ui.root
    }

    private fun bindModel(filter: PostFilter, adapter: PostRecyclerViewAdapter) {
        val host = mActivity
        val factory = HistoryPostViewModel.Factory(
            mExecutor, if (host.accountName == Account.ANONYMOUS_ACCOUNT) mRetrofit else mOauthRetrofit,
            mRedditDataRoomDatabase, host.accessToken, host.accountName, mSharedPreferences, readPostType, filter, loader,
        )
        val vm = ViewModelProvider(this, factory)[HistoryPostViewModel::class.java]
        model = vm
        applyMediaOnlyPosts()
        vm.setRefreshPrewarmer(compactThumbnailPreloader)
        val owner = viewLifecycleOwner
        vm.getPosts().observe(owner) { adapter.submitData(owner.lifecycle, it) }
        bindPaging(adapter)
    }

    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.history_post_fragment, menu)
        for (i in 0 until menu.size()) Utils.setTitleWithCustomFontToMenuItem(mActivity.typeface, menu.getItem(i), null)
        lazyModeItem = menu.findItem(R.id.action_lazy_mode_history_post_fragment)
        updateLazyModeTitle()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != R.id.action_lazy_mode_history_post_fragment) return false
        if (isInLazyMode) stopLazyMode() else startLazyMode()
        return true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(IS_IN_LAZY_MODE_STATE, isInLazyMode)
        outState.putInt(RECYCLER_VIEW_POSITION_STATE, firstPosition())
        outState.putParcelable(POST_FILTER_STATE, postFilter)
        outState.putLong(POST_FRAGMENT_ID_STATE, postFragmentId)
    }

    override fun refresh() {
        info?.visibility = View.GONE
        hasPost = false
        cancelAnchorRestore()
        if (isInLazyMode) stopLazyMode()
        model?.invalidateSavedSearchCache()
        mAdapter?.refresh()
        goBackToTop()
    }

    override fun loadUserIcon(posts: List<Post>, loadIconListener: UserProfileImagesBatchLoader.LoadIconListener) {
        model?.loadAuthorIcons(posts, loadIconListener)
    }

    override fun showErrorView(message: Int) {
        if (isAdded) showErrorView(getString(message), showImage = false)
    }

    override fun layoutPreferenceKey() = Prefs.HISTORY_POST_LAYOUT_READ_POST

    override fun applyMediaOnlyPosts() {
        model?.setMediaOnly(shouldShowMediaOnlyPosts())
    }

    fun filterSaved(query: String?) {
        model?.searchSaved(query)
    }

    fun onSavedThingChanged() {
        model?.invalidateSavedSearchCache()
    }

    override fun onStop() {
        super.onStop()
        storeResumeSnapshot()
    }

    override fun onDestroyView() {
        recycler?.removeCallbacks(resumeStoreRunnable)
        model?.setRefreshPrewarmer(null)
        super.onDestroyView()
        binding = null
    }

    fun captureResumeState(out: Bundle) = captureAnchorInto(out, resumeFeedKey)

    private fun storeResumeSnapshot() {
        if (resumeFeedKey == null || !isAdded) return
        recycler?.removeCallbacks(resumeStoreRunnable)
        lastResumeStoreAt = SystemClock.uptimeMillis()
        ResumeState.capture(mActivity)
    }

    @Subscribe
    fun onChangeNColumnsEvent(event: ChangeNColumnsEvent) {
        changePostLayout(postLayout, true)
    }

    @Subscribe
    fun onChangeDefaultPostLayoutEvent(event: ChangeDefaultPostLayoutEvent) {
        if (arguments != null && mPostLayoutSharedPreferences.contains(layoutPreferenceKey())) {
            changePostLayout(event.defaultPostLayout, true)
        }
    }

    @Subscribe
    fun onChangeDefaultPostLayoutUnfoldedEvent(event: ChangeDefaultPostLayoutUnfoldedEvent) {
        if (usesUnfoldedPostLayout() && arguments != null && mPostLayoutSharedPreferences.contains(layoutPreferenceKey())) {
            changePostLayout(event.defaultPostLayoutUnfolded, true)
        }
    }

    @Subscribe
    fun onNeedForPostListFromPostRecyclerViewAdapterEvent(event: NeedForPostListFromPostFragmentEvent) {
        val adapter = mAdapter ?: return
        if (event.postFragmentTimeId != postFragmentId) return
        EventBus.getDefault().post(ProvidePostListToViewPostDetailActivityEvent(
            postFragmentId, ArrayList(adapter.snapshot().items), PostType.READ_POSTS,
            null, null, null, null, null, null, null, readPostType, postFilter, null, null, shouldShowMediaOnlyPosts(),
        ))
    }
}
