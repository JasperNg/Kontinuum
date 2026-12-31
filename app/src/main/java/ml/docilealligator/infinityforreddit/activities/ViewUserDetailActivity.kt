package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.database.sqlite.SQLiteException
import android.graphics.PorterDuff
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.Toolbar
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.ViewGroupCompat
import androidx.core.view.doOnLayout
import androidx.fragment.app.Fragment
import androidx.lifecycle.Observer
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.bumptech.glide.Glide
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.RecyclerViewContentScrollingInterface
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountManagement
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.AddSubredditOrUserToMultiReddit
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CopyTextBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FABMoreOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.KarmaInfoBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostLayoutBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SortTimeBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UserThingSortTypeBottomSheetFragment
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.NavigationWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityViewUserDetailBinding
import ml.docilealligator.infinityforreddit.databinding.DialogEditUserTagBinding
import ml.docilealligator.infinityforreddit.events.ChangeNSFWEvent
import ml.docilealligator.infinityforreddit.events.GoBackToMainPageEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.events.UserTagChangedEvent
import ml.docilealligator.infinityforreddit.fragments.CommentsListingFragment
import ml.docilealligator.infinityforreddit.fragments.PostFragment
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.message.ReadMessage
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.recentlyvisited.RecordRecentlyVisited
import ml.docilealligator.infinityforreddit.resume.FeedResumeState
import ml.docilealligator.infinityforreddit.resume.Restorable
import ml.docilealligator.infinityforreddit.resume.ResumeLaunchExtras
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.thing.DeleteThing
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.SortTypeSelectionCallback
import ml.docilealligator.infinityforreddit.user.BlockUser
import ml.docilealligator.infinityforreddit.user.FetchUserData
import ml.docilealligator.infinityforreddit.user.UserData
import ml.docilealligator.infinityforreddit.user.UserFollowing
import ml.docilealligator.infinityforreddit.user.UserMark
import ml.docilealligator.infinityforreddit.user.UserMarks
import ml.docilealligator.infinityforreddit.user.UserSaving
import ml.docilealligator.infinityforreddit.user.UserTags
import ml.docilealligator.infinityforreddit.user.UserViewModel
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Prefs
import ml.docilealligator.infinityforreddit.utils.UserMarkIcon
import ml.docilealligator.infinityforreddit.utils.UserTagChip
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.awaitResponse

class ViewUserDetailActivity : BaseActivity(),
    SortTypeSelectionCallback,
    PostTypeBottomSheetFragment.PostTypeSelectionCallback,
    PostLayoutBottomSheetFragment.PostLayoutSelectionCallback,
    ActivityToolbarInterface,
    FABMoreOptionsBottomSheetFragment.FABOptionSelectionCallback,
    MarkPostAsReadInterface,
    RecyclerViewContentScrollingInterface,
    Restorable,
    ResumeLaunchExtras {

    companion object {
        const val EXTRA_USER_NAME_KEY = "EUNK"
        private const val STATE_RESUME_TAB = "RTB"
        const val EXTRA_MESSAGE_FULLNAME = "ENF"
        const val EXTRA_NEW_ACCOUNT_NAME = "ENAN"
        const val EXTRA_INITIAL_SORT_TYPE = "EIST"
        const val EXTRA_INITIAL_SORT_TIME = "EISTM"
        const val EXTRA_INITIAL_TAB = "EIT"
        const val TAB_POSTS = 0
        const val TAB_COMMENTS = 1
        const val EDIT_COMMENT_REQUEST_CODE = 300
        private const val FETCH_USER_INFO_STATE = "FSIS"
        private const val MESSAGE_FULLNAME_STATE = "MFS"
        private const val NEW_ACCOUNT_NAME_STATE = "NANS"
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("sort_type") lateinit var mSortTypeSharedPreferences: SharedPreferences
    @Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @Inject @field:Named("recently_visited") lateinit var mRecentlyVisitedSharedPreferences: SharedPreferences
    @Inject @field:Named("post_layout") lateinit var mPostLayoutSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject @field:Named("bottom_app_bar") lateinit var mBottomAppBarSharedPreference: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var userViewModel: UserViewModel
    private lateinit var binding: ActivityViewUserDetailBinding
    private lateinit var navigation: DetailNavigation
    private lateinit var header: DetailHeader
    private val pager get() = binding.viewPagerViewUserDetailActivity
    private val tabs get() = binding.tabLayoutViewUserDetailActivity
    private val toolbarView get() = binding.toolbarViewUserDetailActivity
    private val appBar get() = binding.appbarLayoutViewUserDetail
    private val chip get() = binding.subscribeUserChipViewUserDetailActivity
    private val posts get() = supportFragmentManager.findFragmentByTag("f0") as? PostFragment
    private val comments get() = supportFragmentManager.findFragmentByTag("f1") as? CommentsListingFragment
    private var mediator: TabLayoutMediator? = null
    private val resumeFeed = FeedResumeState()
    private var resumePage = -1
    private var username = ""
    private var initialSortType: String? = null
    private var initialSortTime: String? = null
    private var messageFullname: String? = null
    private var newAccountName: String? = null
    private var recordedVisit = false
    private var fetched = false
    private var fetchJob: Job? = null
    private var dialog: AlertDialog? = null
    private var initialTab = TAB_POSTS
    private var lastAppliedTab = -1
    private var userFullName = ""
    private var userMark: UserMark? = null
    private var following: Boolean? = null
    private var followPending = false
    private val restoreTab = Runnable { applyTab(pager.currentItem) }

    private val selectMulti = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data ?: return@registerForActivityResult
        val token = accessToken ?: return@registerForActivityResult
        val multi = IntentCompat.getParcelableExtra(data, SelectThingReturnKey.RETRUN_EXTRA_MULTIREDDIT, MultiReddit::class.java)
            ?: return@registerForActivityResult
        lifecycleScope.launch {
            val error = AddSubredditOrUserToMultiReddit.addSubredditOrUserToMultiReddit(
                mOauthRetrofit, token, multi.path, "u_$username",
            )
            val message = if (error == null) {
                R.string.add_subreddit_or_user_to_multireddit_success
            } else {
                R.string.add_subreddit_or_user_to_multireddit_failed
            }
            Toast.makeText(this@ViewUserDetailActivity, getString(message, username, multi.displayName), Toast.LENGTH_LONG).show()
        }
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setTransparentStatusBarAfterToolbarCollapsed()
        super.onCreate(savedInstanceState)
        binding = ActivityViewUserDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Room matches case-insensitively, but trailing keyboard whitespace prevents a match.
        username = intent.getStringExtra(EXTRA_USER_NAME_KEY)?.trim().orEmpty()
        if (username.isEmpty()) {
            finish()
            return
        }
        if (username.equals("me", ignoreCase = true)) username = accountName

        // Restore the offset after inflation and the recorded page before building the adapter.
        trackAppBarOffsetForResume(appBar)
        claimResumeState()
        navigation = DetailNavigation(
            this, binding.fabViewUserDetailActivity, mBottomAppBarSharedPreference,
            mNsfwAndSpoilerSharedPreferences, mRetrofit, mOauthRetrofit, mExecutor,
            ::refresh, ::showSortOptions, ::search, ::onLongPress,
        ) { posts }
        header = DetailHeader(
            this, binding.root, appBar, toolbarView, binding.toolbarConstraintLayoutViewUserDetailActivity,
            tabs, pager, navigation.views, binding.descriptionTextViewViewUserDetailActivity,
        ) { collapsed ->
            if (isChangeStatusBarIconColor) {
                // Use the full system UI flags computed by BaseActivity.
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility =
                    if (collapsed) systemVisibilityToolbarCollapsed else systemVisibilityToolbarExpanded
            }
        }
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        mViewPager2 = pager
        initialSortType = intent.getStringExtra(EXTRA_INITIAL_SORT_TYPE)
        initialSortTime = intent.getStringExtra(EXTRA_INITIAL_SORT_TIME)
        if (savedInstanceState == null) {
            messageFullname = intent.getStringExtra(EXTRA_MESSAGE_FULLNAME)
            newAccountName = intent.getStringExtra(EXTRA_NEW_ACCOUNT_NAME)
            initialTab = intent.getIntExtra(EXTRA_INITIAL_TAB, TAB_POSTS)
        } else {
            fetched = savedInstanceState.getBoolean(FETCH_USER_INFO_STATE)
            messageFullname = savedInstanceState.getString(MESSAGE_FULLNAME_STATE)
            newAccountName = savedInstanceState.getString(NEW_ACCOUNT_NAME_STATE)
        }

        userFullName = "u/$username"
        showUserName()
        toolbarView.title = userFullName
        // Visibility is synchronous, including while the network and Room are still loading.
        updateRibbonVisibility()
        setSupportActionBar(toolbarView)
        setToolbarGoToTop(toolbarView)
        initializeAccount(savedInstanceState != null)
    }

    private fun initializeAccount(restoring: Boolean) {
        val target = newAccountName?.takeIf { it.isNotBlank() }
        if (target == null || (accountName != Account.ANONYMOUS_ACCOUNT && accountName == target)) {
            bindAccount(restoring)
            return
        }
        AccountManagement.switchAccount(
            mRedditDataRoomDatabase, mCurrentAccountSharedPreferences, mExecutor, mHandler, target,
        ) { account ->
            if (isDestroyed || isFinishing) return@switchAccount
            newAccountName = null
            accessToken = account.accessToken
            accountName = account.accountName
            EventBus.getDefault().post(SwitchAccountEvent(javaClass.name))
            Toast.makeText(this, R.string.account_switched, Toast.LENGTH_SHORT).show()
            bindAccount(restoring)
        }
    }

    private fun bindAccount(restoring: Boolean) {
        // Consume the message before starting the request so rotation cannot decrement twice.
        messageFullname?.let { fullname ->
            messageFullname = null
            val prefs = mCurrentAccountSharedPreferences
            accessToken?.let { token ->
                ReadMessage.readMessage(mOauthRetrofit, token, fullname, object : ReadMessage.ReadMessageListener {
                    override fun readSuccess() = InboxCount.decrement(prefs)
                    override fun readFailed() = Unit
                })
            }
        }
        navigation.bind(::setOtherActivitiesFabContentDescription)
        initializePager(restoring)
        bindHeader()
        if (!fetched) fetchInfo()
    }

    override fun applyCustomTheme() {
        val theme = mCustomThemeWrapper
        val collapsing = binding.collapsingToolbarLayoutViewUserDetailActivity
        binding.root.setBackgroundColor(theme.backgroundColor)
        appBar.doOnLayout {
            collapsing.scrimVisibleHeightTrigger = toolbarView.height + tabs.height + header.topInset * 2
        }
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appBar, collapsing, toolbarView, false)
        applyAppBarScrollFlagsIfApplicable(collapsing, tabs)
        applyTabLayoutTheme(tabs)
        navigation.views.applyCustomTheme(theme.bottomAppBarIconColor, theme.bottomAppBarBackgroundColor)
        applyFABTheme(navigation.views.floatingActionButton)
        binding.toolbarConstraintLayoutViewUserDetailActivity.setBackgroundColor(theme.tabLayoutWithExpandedCollapsingToolbarTabBackground)
        chip.setTextColor(theme.chipTextColor)
        val name = binding.userNameTextViewViewUserDetailActivity
        name.setTextColor(theme.username)
        binding.saveUserImageViewViewUserDetailActivity.setColorFilter(theme.primaryIconColor, PorterDuff.Mode.SRC_IN)
        val details = listOf(
            binding.karmaTextViewViewUserDetailActivity,
            binding.cakedayTextViewViewUserDetailActivity,
            binding.descriptionTextViewViewUserDetailActivity,
        )
        details.forEach { it.setTextColor(theme.primaryTextColor) }
        typeface?.let { font ->
            name.typeface = font
            chip.typeface = font
            details.forEach { it.typeface = font }
        }
    }

    private fun fetchInfo() {
        fetchJob?.cancel()
        fetched = false
        val token = accessToken
        fetchJob = lifecycleScope.launch {
            fetched = withContext(Dispatchers.IO) {
                // Prefer the public profile. Some users can only be resolved through OAuth.
                val user = loadUser(mRetrofit.create(RedditAPI::class.java).getUserData(username))
                    ?: loadUser(mOauthRetrofit.create(RedditAPI::class.java).getUserDataOauth(APIUtils.getOAuthHeader(token), username))
                    ?: return@withContext false
                try {
                    mRedditDataRoomDatabase.userDao().insert(user)
                    true
                } catch (e: SQLiteException) {
                    false
                }
            }
            if (!fetched) header.message(R.string.cannot_fetch_user_info, ::fetchInfo)
        }
    }

    private suspend fun loadUser(call: Call<String>): UserData? = try {
        call.awaitResponse().body()?.let { FetchUserData.parseUserDataBase(JSONObject(it), true) }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private fun bindHeader() {
        userViewModel = ViewModelProvider(this, UserViewModel.Factory(mRedditDataRoomDatabase, username))[UserViewModel::class.java]
        bindUserActions()
        val date = SimpleDateFormat("MMM d, yyyy", resources.configuration.locales[0] ?: Locale.getDefault())
        userViewModel.userLiveData.observe(this, Observer<UserData?> { data ->
            renderFollowChip(data)
            if (data == null) return@Observer
            if (!recordedVisit) {
                recordedVisit = true
                RecordRecentlyVisited.recordUser(
                    mExecutor, mRedditDataRoomDatabase, mRecentlyVisitedSharedPreferences, accountName, data.name, data.iconUrl,
                )
            }
            bindImages(data)
            userFullName = "u/${data.name}"
            showUserName()
            supportActionBar?.title = userFullName
            binding.karmaTextViewViewUserDetailActivity.text =
                getString(R.string.karma_info_user_detail, data.totalKarma, data.linkKarma, data.commentKarma)
            binding.cakedayTextViewViewUserDetailActivity.text = getString(R.string.cakeday_info, date.format(data.cakeday))
            header.showDescription(data.description)
        })
        binding.karmaTextViewViewUserDetailActivity.setOnClickListener {
            val data = userViewModel.userLiveData.value ?: return@setOnClickListener
            KarmaInfoBottomSheetFragment.newInstance(
                data.linkKarma, data.commentKarma, data.awarderKarma, data.awardeeKarma,
            ).show(supportFragmentManager, null)
        }
    }

    private fun bindImages(data: UserData) {
        val glide = Glide.with(this)
        val banner = binding.bannerImageViewViewUserDetailActivity
        if (data.banner.isEmpty()) {
            glide.clear(banner)
            banner.setOnClickListener(null)
        } else {
            glide.load(data.banner).into(banner)
            banner.setOnClickListener { header.showImage(data.banner, username, "banner") }
        }
        val icon = binding.iconGifImageViewViewUserDetailActivity
        val corners = RoundedCornersTransformation(216, 0)
        val fallback = glide.load(R.drawable.subreddit_default_icon).transform(corners)
        if (data.iconUrl.isEmpty()) {
            fallback.into(icon)
            icon.setOnClickListener(null)
            return
        }
        if (mSharedPreferences.getBoolean(Prefs.DISABLE_PROFILE_AVATAR_ANIMATION, false)) {
            glide.asBitmap().load(data.iconUrl).transform(corners)
                .error(glide.asBitmap().load(R.drawable.subreddit_default_icon).transform(corners)).into(icon)
        } else {
            glide.load(data.iconUrl).transform(corners).error(fallback).into(icon)
        }
        icon.setOnClickListener { header.showImage(data.iconUrl, username, "icon") }
    }

    private fun showUserName() {
        val theme = mCustomThemeWrapper
        val marked = UserMarkIcon.appendTo(this, userFullName, userMark, theme.username)
        binding.userNameTextViewViewUserDetailActivity.text =
            UserTagChip.appendTo(this, marked, username, theme.flairBackgroundColor, theme.flairTextColor)
    }

    private fun updateRibbonVisibility() {
        binding.saveUserImageViewViewUserDetailActivity.visibility =
            if (username.equals(accountName, ignoreCase = true)) View.GONE else View.VISIBLE
    }

    private fun bindUserActions() {
        updateRibbonVisibility()
        val ribbon = binding.saveUserImageViewViewUserDetailActivity
        var saved = false
        ribbon.setOnClickListener {
            if (saved) {
                UserSaving.unsaveUser(mExecutor, mHandler, mRedditDataRoomDatabase, accountName, username) {}
            } else {
                val user = userViewModel.userLiveData.value
                UserSaving.saveUser(
                    mExecutor, mHandler, mRedditDataRoomDatabase, accountName, user?.name ?: username, user?.iconUrl,
                ) {}
            }
        }
        chip.setOnClickListener {
            val current = following ?: return@setOnClickListener
            if (!followPending) changeFollowing(!current)
        }
        // A single account-scoped row holds independent saved, followed and favourite flags.
        mRedditDataRoomDatabase.subscribedUserDao().getSubscribedUserLiveData(username, accountName)
            .observe(this, Observer<SubscribedUserData?> { row ->
                saved = row?.isSaved == true
                ribbon.setImageResource(if (saved) R.drawable.ic_bookmark_day_night_24dp else R.drawable.ic_bookmark_border_day_night_24dp)
                ribbon.contentDescription = getString(if (saved) R.string.unsave_user else R.string.save_user)
                following = row?.isFollowed == true
                renderFollowChip(userViewModel.userLiveData.value)
                val mark = UserMarks.markOf(row)
                if (mark != userMark) {
                    userMark = mark
                    showUserName()
                }
            })
    }

    private fun renderFollowChip(data: UserData?) {
        val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
        val followed = following == true
        chip.visibility = when {
            // Anonymous users can still unfollow deleted accounts.
            data == null -> if (anonymous && followed) View.VISIBLE else View.INVISIBLE
            anonymous || data.isCanBeFollowed -> View.VISIBLE
            // Keep the ribbon on the same line even when following is unavailable.
            else -> View.INVISIBLE
        }
        chip.setText(if (followed) R.string.unfollow else R.string.follow)
        chip.chipBackgroundColor = ColorStateList.valueOf(
            if (followed) mCustomThemeWrapper.subscribed else mCustomThemeWrapper.unsubscribed,
        )
    }

    private fun changeFollowing(follow: Boolean) {
        followPending = true
        val listener = object : UserFollowing.UserFollowingListener {
            override fun onUserFollowingSuccess() {
                if (isFinishing || isDestroyed) return
                following = follow
                followPending = false
                renderFollowChip(userViewModel.userLiveData.value)
                header.message(if (follow) R.string.followed else R.string.unfollowed)
            }

            override fun onUserFollowingFail() {
                followPending = false
                header.message(if (follow) R.string.follow_failed else R.string.unfollow_failed)
            }
        }
        val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
        when {
            anonymous && follow -> UserFollowing.anonymousFollowUser(
                mExecutor, mHandler, mRetrofit, username, mRedditDataRoomDatabase, listener,
            )
            anonymous -> UserFollowing.anonymousUnfollowUser(
                mExecutor, mHandler, username, mRedditDataRoomDatabase, listener,
            )
            follow -> UserFollowing.followUser(
                mExecutor, mHandler, mOauthRetrofit, mRetrofit, accessToken, username, accountName, mRedditDataRoomDatabase, listener,
            )
            else -> UserFollowing.unfollowUser(
                mExecutor, mHandler, mOauthRetrofit, mRetrofit, accessToken, username, accountName, mRedditDataRoomDatabase, listener,
            )
        }
    }

    @Subscribe
    fun onUserTagChangedEvent(event: UserTagChangedEvent) {
        showUserName()
        invalidateOptionsMenu()
    }

    private fun showUserTagDialog() {
        val editor = DialogEditUserTagBinding.inflate(layoutInflater)
        val input = editor.textInputEditTextEditUserTagDialog
        val currentTag = UserTags.get(username)
        if (currentTag != null) {
            input.setText(currentTag)
            // The length filter may have shortened a tag imported from backup.
            input.setSelection(input.length())
        }
        fun save() = UserTags.set(username, input.text?.toString().orEmpty())
        val builder = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(getString(R.string.tag_user_dialog_title, username))
            .setView(editor.root)
            .setPositiveButton(R.string.set_user_tag) { _, _ -> save() }
            .setNegativeButton(R.string.cancel, null)
            .setOnDismissListener { Utils.hideKeyboard(this) }
        if (currentTag != null) {
            builder.setNeutralButton(R.string.remove_user_tag) { _, _ -> UserTags.remove(username) }
        }
        dialog = builder.show()
        input.requestFocus()
        Utils.showKeyboard(this, mHandler, input)
        input.setOnEditorActionListener { _, action, _ ->
            if (action != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            save()
            dialog?.dismiss()
            true
        }
    }

    fun toggleSaveComment(comment: Comment, position: Int) {
        comments?.toggleSaveComment(comment, position)
    }

    fun toggleReplyNotifications(comment: Comment, position: Int) {
        comments?.toggleReplyNotifications(comment, position) ?: toastResult(R.string.cannot_find_comment)
    }

    private fun toastResult(message: Int) {
        if (!isDestroyed && !isFinishing) Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    fun deleteComment(fullName: String) {
        val token = accessToken ?: return
        dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(R.string.delete_this_comment)
            .setMessage(R.string.are_you_sure)
            .setPositiveButton(R.string.delete) { _, _ ->
                DeleteThing.delete(mOauthRetrofit, fullName, token, object : DeleteThing.DeleteThingListener {
                    override fun deleteSuccess() = toastResult(R.string.delete_post_success)
                    override fun deleteFailed() = toastResult(R.string.delete_post_failed)
                })
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun blockUser() {
        val token = accessToken ?: return
        dialog = MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(R.string.block_user)
            .setMessage(R.string.are_you_sure)
            .setPositiveButton(R.string.yes) { _, _ ->
                BlockUser.blockUser(mOauthRetrofit, token, username, object : BlockUser.BlockUserListener {
                    override fun success() = toastResult(R.string.block_user_success)
                    override fun failed() = toastResult(R.string.block_user_failed)
                })
            }
            .setNegativeButton(R.string.no, null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || requestCode != EDIT_COMMENT_REQUEST_CODE || data == null) return
        val position = data.getIntExtra(EditCommentActivity.RETURN_EXTRA_EDITED_COMMENT_POSITION, -1)
        if (position < 0) return
        val edited = IntentCompat.getParcelableExtra(data, EditCommentActivity.RETURN_EXTRA_EDITED_COMMENT, Comment::class.java)
        if (edited != null) {
            comments?.editComment(edited, position)
        } else {
            data.getStringExtra(EditCommentActivity.RETURN_EXTRA_EDITED_COMMENT_CONTENT)?.let { comments?.editComment(it, position) }
        }
    }

    private val pageCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            applyTab(position)
            ResumeState.noteStateChanged(this@ViewUserDetailActivity)
        }
    }

    private fun applyTab(position: Int) {
        if (lastAppliedTab == position) return
        lastAppliedTab = position
        if (position == 0) unlockSwipeRightToGoBack() else lockSwipeRightToGoBack()
        navigation.show(onTabChange = true)
        displaySortType()
    }

    private fun initializePager(restoring: Boolean) {
        pager.adapter = SectionsPagerAdapter()
        pager.isUserInputEnabled = !mSharedPreferences.getBoolean(Prefs.DISABLE_SWIPING_BETWEEN_TABS, false)
        mediator = TabLayoutMediator(tabs, pager) { tab, position ->
            tab.setText(if (position == 0) R.string.posts else R.string.comments)
        }.also { it.attach() }
        // Select a fresh deep link before registering the callback to avoid a transient Posts tab.
        when {
            initialTab == TAB_COMMENTS -> pager.setCurrentItem(TAB_COMMENTS, false)
            resumePage >= 0 -> pager.setCurrentItem(resumePage, false)
        }
        pager.registerOnPageChangeCallback(pageCallback)
        if (initialTab == TAB_COMMENTS) applyTab(initialTab)
        // Restored ViewPager2 positions need not dispatch onPageSelected.
        if (restoring) pager.post(restoreTab)
        fixViewPager2Sensitivity(pager)
    }

    private inner class SectionsPagerAdapter : FragmentStateAdapter(this@ViewUserDetailActivity) {
        override fun getItemCount() = 2

        override fun createFragment(position: Int): Fragment {
            val args = Bundle()
            if (position == 0) {
                args.putInt(PostFragment.EXTRA_POST_TYPE, PostType.USER)
                args.putString(PostFragment.EXTRA_USER_NAME, username)
                args.putString(PostFragment.EXTRA_USER_WHERE, PostPagingSource.USER_WHERE_SUBMITTED)
                if (initialTab != TAB_COMMENTS) applySort(args, PostFragment.EXTRA_INITIAL_SORT_TYPE, PostFragment.EXTRA_INITIAL_SORT_TIME)
                // Only the recorded tab can consume the one-shot feed anchor.
                if (resumePage == TAB_POSTS) resumeFeed.applyTo(args)
                return PostFragment().apply { arguments = args }
            }
            args.putString(CommentsListingFragment.EXTRA_USERNAME, username)
            args.putBoolean(CommentsListingFragment.EXTRA_ARE_SAVED_COMMENTS, false)
            if (resumePage == TAB_COMMENTS) resumeFeed.applyTo(args)
            if (initialTab == TAB_COMMENTS) {
                applySort(args, CommentsListingFragment.EXTRA_INITIAL_SORT_TYPE, CommentsListingFragment.EXTRA_INITIAL_SORT_TIME)
            }
            return CommentsListingFragment().apply { arguments = args }
        }

        private fun applySort(args: Bundle, typeKey: String, timeKey: String) {
            val type = initialSortType ?: return
            args.putString(typeKey, type)
            initialSortTime?.let { args.putString(timeKey, it) }
        }
    }

    override fun resumeLaunchExtras(): Bundle? = intent.extras?.let { extras ->
        Bundle(extras).apply {
            remove(EXTRA_INITIAL_TAB)
            remove(EXTRA_MESSAGE_FULLNAME)
            remove(EXTRA_NEW_ACCOUNT_NAME)
        }
    }

    override fun saveResumeState(out: Bundle) {
        if (!::binding.isInitialized || pager.adapter == null) return
        // A page without its feed position would overwrite a more complete resume record.
        val captured = if (pager.currentItem == TAB_POSTS) {
            posts?.captureResumeState(out)
        } else {
            comments?.captureResumeState(out)
        }
        if (captured != true) return
        out.putInt(STATE_RESUME_TAB, pager.currentItem)
        saveResumeAppBarOffset(out)
    }

    override fun restoreResumeState(state: Bundle) {
        resumePage = state.getInt(STATE_RESUME_TAB, -1)
        resumeFeed.read(state)
        restoreResumeAppBarOffset(state, appBar, pager)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(FETCH_USER_INFO_STATE, fetched)
        outState.putString(MESSAGE_FULLNAME_STATE, messageFullname)
        outState.putString(NEW_ACCOUNT_NAME_STATE, newAccountName)
    }

    override fun onDestroy() {
        if (::navigation.isInitialized) {
            EventBus.getDefault().unregister(this)
            pager.removeCallbacks(restoreTab)
            pager.unregisterOnPageChangeCallback(pageCallback)
            mediator?.detach()
            mediator = null
            pager.adapter = null
            header.detach()
            navigation.detach()
            dialog?.dismiss()
        }
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        (::binding.isInitialized && pager.currentItem == 0 && posts?.handleKeyDown(keyCode) == true) ||
            super.onKeyDown(keyCode, event)

    private fun refresh() {
        if (pager.currentItem == TAB_POSTS) posts?.refresh() else comments?.refresh()
    }

    override fun onLongPress() {
        if (pager.currentItem == 0) posts?.goBackToTop() else comments?.goBackToTop()
    }

    private fun currentSort() = if (pager.currentItem == 0) posts?.getSortType() else comments?.getSortType()

    private fun showSortOptions() {
        val sort = currentSort() ?: return
        UserThingSortTypeBottomSheetFragment.getNewInstance(sort).show(supportFragmentManager, null)
    }

    override fun displaySortType() {
        currentSort()?.let { Utils.displaySortTypeInToolbar(it, toolbarView) }
    }

    override fun sortTypeSelected(sortType: SortType) {
        if (pager.currentItem == TAB_COMMENTS) {
            val fragment = comments ?: return
            val editor = mSortTypeSharedPreferences.edit().putString(Prefs.SORT_TYPE_USER_COMMENT, sortType.type.name)
            sortType.time?.let { editor.putString(Prefs.SORT_TIME_USER_COMMENT, it.name) }
            editor.apply()
            fragment.changeSortType(sortType)
        } else {
            posts?.changeSortType(sortType) ?: return
        }
        Utils.displaySortTypeInToolbar(sortType, toolbarView)
    }

    override fun sortTypeSelected(sortType: String) {
        SortTimeBottomSheetFragment().apply {
            arguments = Bundle().apply { putString(SortTimeBottomSheetFragment.EXTRA_SORT_TYPE, sortType) }
        }.show(supportFragmentManager, null)
    }

    override fun postLayoutSelected(postLayout: Int) {
        if (pager.currentItem == 0) posts?.changePostLayout(postLayout)
    }

    override fun fabOptionSelected(option: Int) = navigation.selectFabOption(option)

    override fun contentScrollUp() = navigation.show()

    override fun contentScrollDown() = navigation.hide()

    override fun lockSwipeRightToGoBack() {
        mSliderPanel?.lock()
    }

    override fun unlockSwipeRightToGoBack() {
        mSliderPanel?.unlock()
    }

    override fun markPostAsRead(post: Post) {
        val limit = ReadPostsUtils.GetReadPostsLimit(accountName, mPostHistorySharedPreferences)
        ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, accountName, post.id, ReadPostType.READ_POSTS, limit)
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        if (event.excludeActivityClassName != javaClass.name) finish()
    }

    @Subscribe
    fun onChangeNSFWEvent(changeNSFWEvent: ChangeNSFWEvent) {
        if (pager.currentItem == 0) posts?.changeNSFW(changeNSFWEvent.nsfw)
    }

    @Subscribe
    fun goBackToMainPageEvent(event: GoBackToMainPageEvent) {
        finish()
    }

    override fun postTypeSelected(postType: Int) {
        val destination = when (postType) {
            PostTypeBottomSheetFragment.TYPE_TEXT -> Intent(this, PostTextActivity::class.java)
            PostTypeBottomSheetFragment.TYPE_LINK -> Intent(this, PostLinkActivity::class.java)
            PostTypeBottomSheetFragment.TYPE_IMAGE -> Intent(this, PostImageActivity::class.java)
            PostTypeBottomSheetFragment.TYPE_VIDEO -> Intent(this, PostVideoActivity::class.java)
            PostTypeBottomSheetFragment.TYPE_GALLERY -> Intent(this, PostGalleryActivity::class.java)
            PostTypeBottomSheetFragment.TYPE_POLL -> Intent(this, PostPollActivity::class.java)
            else -> return
        }
        startActivity(destination)
    }

    private fun search() {
        startActivity(Intent(this, SearchActivity::class.java).apply {
            putExtra(SearchActivity.EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME, username)
            putExtra(SearchActivity.EXTRA_SEARCH_IN_THING_TYPE, SelectThingReturnKey.THING_TYPE.USER)
        })
    }

    private fun share() {
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, RedditLinkUtils.applyShareDomain(mSharedPreferences, APIUtils.API_BASE_URI + "/user/" + username))
        }
        if (share.resolveActivity(packageManager) != null) {
            startActivity(Intent.createChooser(share, getString(R.string.share)))
        } else {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    private inline fun signedIn(action: () -> Unit) {
        if (accountName == Account.ANONYMOUS_ACCOUNT) {
            Toast.makeText(this, R.string.login_first, Toast.LENGTH_SHORT).show()
        } else {
            action()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.view_user_detail_activity, menu)
        if (username == accountName) {
            menu.findItem(R.id.action_send_private_message_view_user_detail_activity)?.isVisible = false
            menu.findItem(R.id.action_report_view_user_detail_activity)?.isVisible = false
            menu.findItem(R.id.action_tag_user_view_user_detail_activity)?.isVisible = false
            menu.findItem(R.id.action_block_user_view_user_detail_activity)?.isVisible = false
        } else {
            menu.findItem(R.id.action_tag_user_view_user_detail_activity)?.setTitle(
                if (UserTags.isTagged(username)) R.string.action_edit_user_tag else R.string.action_tag_user,
            )
            menu.findItem(R.id.action_edit_profile_view_user_detail_activity)?.isVisible = false
        }
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> finish()
            R.id.action_sort_view_user_detail_activity -> showSortOptions()
            R.id.action_search_view_user_detail_activity -> search()
            R.id.action_refresh_view_user_detail_activity -> {
                refresh()
                fetchInfo()
            }
            R.id.action_change_post_layout_view_user_detail_activity -> PostLayoutBottomSheetFragment().show(supportFragmentManager, null)
            R.id.action_share_view_user_detail_activity -> share()
            R.id.action_add_to_multireddit_view_user_detail_activity -> signedIn {
                selectMulti.launch(Intent(this, SubscribedThingListingActivity::class.java).apply {
                    putExtra(SubscribedThingListingActivity.EXTRA_THING_SELECTION_MODE, true)
                    putExtra(
                        SubscribedThingListingActivity.EXTRA_THING_SELECTION_TYPE,
                        SubscribedThingListingActivity.EXTRA_THING_SELECTION_TYPE_MULTIREDDIT,
                    )
                })
            }
            R.id.action_add_to_post_filter_view_user_detail_activity ->
                startActivity(Intent(this, PostFilterPreferenceActivity::class.java)
                    .putExtra(PostFilterPreferenceActivity.EXTRA_USER_NAME, username))
            R.id.action_send_private_message_view_user_detail_activity -> signedIn {
                startActivity(Intent(this, SendPrivateMessageActivity::class.java)
                    .putExtra(SendPrivateMessageActivity.EXTRA_RECIPIENT_USERNAME, username))
            }
            R.id.action_report_view_user_detail_activity -> {
                val url = "https://www.reddithelp.com/en/categories/rules-reporting/account-and-community-restrictions/" +
                    "what-should-i-do-if-i-see-something-i"
                startActivity(Intent(this, LinkResolverActivity::class.java).setData(Uri.parse(url)))
            }
            R.id.action_tag_user_view_user_detail_activity -> showUserTagDialog()
            R.id.action_block_user_view_user_detail_activity -> signedIn { blockUser() }
            R.id.action_edit_profile_view_user_detail_activity -> startActivity(Intent(this, EditProfileActivity::class.java))
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }
}

/** Shared insets, collapsing toolbar colours and Markdown behaviour for both detail headers. */
internal class DetailHeader(
    private val host: BaseActivity,
    private val root: ViewGroup,
    private val appBar: AppBarLayout,
    private val toolbar: Toolbar,
    private val content: View,
    private val tabs: TabLayout,
    private val pager: ViewPager2,
    private val navigation: NavigationWrapper,
    private val description: TextView,
    private val onCollapse: (Boolean) -> Unit,
) {
    private val theme = host.customThemeWrapper
    private val immersive = host.isImmersiveInterfaceRespectForcedEdgeToEdge
    var topInset = 0
        private set

    private val offsetListener = object : AppBarStateChangeListener() {
        override fun onStateChanged(appBarLayout: AppBarLayout, state: State) {
            if (state == State.IDLE) return
            val collapsed = state == State.COLLAPSED
            onCollapse(collapsed)
            val text = if (collapsed) {
                theme.tabLayoutWithCollapsedCollapsingToolbarTextColor
            } else {
                theme.tabLayoutWithExpandedCollapsingToolbarTextColor
            }
            tabs.setTabTextColors(text, text)
            tabs.setSelectedTabIndicatorColor(
                if (collapsed) theme.tabLayoutWithCollapsedCollapsingToolbarTabIndicator
                else theme.tabLayoutWithExpandedCollapsingToolbarTabIndicator,
            )
            tabs.setBackgroundColor(
                if (collapsed) theme.tabLayoutWithCollapsedCollapsingToolbarTabBackground
                else theme.tabLayoutWithExpandedCollapsingToolbarTabBackground,
            )
        }
    }

    init {
        if (immersive) installInsets()
        appBar.addOnOffsetChangedListener(offsetListener)
    }

    @Suppress("DEPRECATION") // Match the edge-to-edge window flags used in BaseActivity.
    private fun installInsets() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            host.window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            host.window.setDecorFitsSystemWindows(false)
        } else {
            host.window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
        }
        val padding = Utils.convertDpToPixel(16f, host).toInt()
        ViewGroupCompat.installCompatInsetsDispatch(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = Utils.getInsets(insets, false, host.isForcedImmersiveInterface)
            topInset = bars.top
            val rail = navigation.navigationRailView
            val ignore = BaseActivity.IGNORE_MARGIN
            if (rail?.visibility == View.VISIBLE) {
                rail.fitsSystemWindows = false
                rail.setPadding(0, 0, 0, bars.bottom)
                BaseActivity.setMargins(rail, bars.left, ignore, ignore, ignore)
                pager.setPadding(0, 0, bars.right, 0)
            } else if (rail == null && navigation.bottomAppBar?.visibility == View.VISIBLE) {
                BaseActivity.setMargins(navigation.floatingActionButton, ignore, ignore, ignore, bars.bottom)
            } else {
                BaseActivity.setMargins(navigation.floatingActionButton, ignore, ignore, padding + bars.right, padding + bars.bottom)
                if (rail != null) pager.setPadding(bars.left, 0, bars.right, 0)
            }
            content.setPadding(padding + bars.left, content.paddingTop, padding + bars.right, content.paddingBottom)
            navigation.linearLayoutBottomAppBar?.apply {
                setPadding(paddingLeft, paddingTop, paddingRight, bars.bottom)
            }
            BaseActivity.setMargins(toolbar, bars.left, bars.top, bars.right, ignore)
            tabs.setPadding(bars.left, 0, bars.right, 0)
            insets
        }
    }

    private val markwon by lazy(LazyThreadSafetyMode.NONE) {
        val plugin = object : AbstractMarkwonPlugin() {
            override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                builder.linkResolver { _, link ->
                    host.startActivity(Intent(host, LinkResolverActivity::class.java).setData(Uri.parse(link)))
                }
            }

            override fun configureTheme(builder: MarkwonTheme.Builder) {
                builder.linkColor(theme.linkColor)
            }
        }
        MarkdownUtils.createDescriptionMarkwon(host, plugin) { _, url ->
            UrlMenuBottomSheetFragment.newInstance(url).show(host.supportFragmentManager, null)
            true
        }
    }

    fun showDescription(markdown: String) {
        description.visibility = if (markdown.isEmpty()) View.GONE else View.VISIBLE
        if (markdown.isEmpty()) return
        markwon.setMarkdown(description, markdown)
        description.setOnLongClickListener {
            if (description.selectionStart != -1 || description.selectionEnd != -1) return@setOnLongClickListener false
            CopyTextBottomSheetFragment.show(host.supportFragmentManager, markdown, null)
            true
        }
    }

    fun showImage(url: String, name: String, type: String) {
        host.startActivity(Intent(host, ViewImageOrGifActivity::class.java).apply {
            putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, url)
            putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, "$name-$type.jpg")
            putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, name)
        })
    }

    fun message(resId: Int, retry: (() -> Unit)? = null) {
        if (host.isDestroyed || host.isFinishing) return
        if (immersive) {
            Toast.makeText(host, resId, Toast.LENGTH_SHORT).show()
        } else {
            val snackbar = Snackbar.make(root, resId, Snackbar.LENGTH_SHORT)
            if (retry != null) snackbar.setAction(R.string.retry) { retry() }
            snackbar.show()
        }
    }

    fun detach() {
        appBar.removeOnOffsetChangedListener(offsetListener)
        if (immersive) ViewCompat.setOnApplyWindowInsetsListener(root, null)
    }
}
