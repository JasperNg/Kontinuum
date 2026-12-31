package ml.docilealligator.infinityforreddit.activities

import android.app.job.JobScheduler
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.os.PersistableBundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.CompoundButton
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.Toolbar
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.davemorrissey.labs.subscaleview.ImageSource
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.libRG.CustomTextView
import java.util.Locale
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.FetchCrosspostableSubreddits
import ml.docilealligator.infinityforreddit.asynctasks.FlairRequirementController
import ml.docilealligator.infinityforreddit.asynctasks.LoadSubredditIcon
import ml.docilealligator.infinityforreddit.asynctasks.requestOrNull
import ml.docilealligator.infinityforreddit.bottomsheetfragments.AccountChooserBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FlairBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivitySubmitCrosspostBinding
import ml.docilealligator.infinityforreddit.events.SubmitCrosspostEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.services.SubmitPostService
import ml.docilealligator.infinityforreddit.subreddit.Flair
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.FlairUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

class SubmitCrosspostActivity : PostSubmissionActivity(
    R.menu.submit_crosspost_activity, R.id.action_send_submit_crosspost_activity,
) {
    companion object {
        const val EXTRA_POST = "EP"
    }

    @Inject @field:Named("no_oauth")
    public override lateinit var mRetrofit: Retrofit

    @Inject @field:Named("oauth")
    public override lateinit var mOauthRetrofit: Retrofit

    @Inject
    public override lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase

    @Inject @field:Named("default")
    lateinit var mSharedPreferences: SharedPreferences

    @Inject @field:Named("current_account")
    lateinit var mCurrentAccountSharedPreferences: SharedPreferences

    @Inject
    lateinit var mCustomThemeWrapper: CustomThemeWrapper

    @Inject
    lateinit var mExecutor: Executor

    private lateinit var binding: ActivitySubmitCrosspostBinding
    private lateinit var post: Post
    private var allowed: Set<String>? = null
    private var eligibilityJob: Job? = null
    private var explanationJob: Job? = null
    private var previewTarget: CustomTarget<Bitmap>? = null
    override val discardButton = R.string.yes

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        post = IntentCompat.getParcelableExtra(intent, EXTRA_POST, Post::class.java) ?: run {
            finish()
            return
        }
        binding = ActivitySubmitCrosspostBinding.inflate(layoutInflater)
        bindForm(
            Form(
                root = binding.root,
                appBar = binding.appbarLayoutSubmitCrosspostActivity,
                toolbar = binding.toolbarSubmitCrosspostActivity,
                content = binding.nestedScrollViewSubmitCrosspostActivity,
                accountRow = binding.accountLinearLayoutSubmitCrosspostActivity,
                accountIcon = binding.accountIconGifImageViewSubmitCrosspostActivity,
                accountLabel = binding.accountNameTextViewSubmitCrosspostActivity,
                destinationRow = binding.subredditNameTextViewSubmitCrosspostActivity,
                destinationIcon = binding.subredditIconGifImageViewSubmitCrosspostActivity,
                destinationLabel = binding.subredditNameTextViewSubmitCrosspostActivity,
                rules = binding.rulesButtonSubmitCrosspostActivity,
                flair = binding.flairCustomTextViewSubmitCrosspostActivity,
                spoiler = binding.spoilerCustomTextViewSubmitCrosspostActivity,
                nsfw = binding.nsfwCustomTextViewSubmitCrosspostActivity,
                repliesRow = binding.receivePostReplyNotificationsLinearLayoutSubmitCrosspostActivity,
                repliesLabel = binding.receivePostReplyNotificationsTextViewSubmitCrosspostActivity,
                replies = binding.receivePostReplyNotificationsSwitchMaterialSubmitCrosspostActivity,
                title = binding.postTitleEditTextSubmitCrosspostActivity,
            ),
            savedInstanceState,
            initialSpoiler = post.isSpoiler,
            initialNsfw = post.isNSFW,
        )
        if (savedInstanceState == null) binding.postTitleEditTextSubmitCrosspostActivity.setText(post.title)
        binding.subredditIconGifImageViewSubmitCrosspostActivity.setOnClickListener {
            binding.subredditNameTextViewSubmitCrosspostActivity.performClick()
        }
        displayPost()
        fetchCrosspostableSubreddits()
    }

    override fun applyCustomTheme() {
        super.applyCustomTheme()
        val theme = mCustomThemeWrapper
        styleContent(binding.postContentTextViewSubmitCrosspostActivity)
        binding.divider1SubmitCrosspostActivity.setBackgroundColor(theme.dividerColor)
        binding.divider2SubmitCrosspostActivity.setBackgroundColor(theme.dividerColor)
        binding.divider3SubmitCrosspostActivity.setBackgroundColor(theme.dividerColor)
        binding.divider4SubmitCrosspostActivity.setBackgroundColor(theme.dividerColor)
        binding.playButtonImageViewSubmitCrosspostActivity.apply {
            setColorFilter(theme.mediaIndicatorIconColor, PorterDuff.Mode.SRC_IN)
            backgroundTintList = ColorStateList.valueOf(theme.mediaIndicatorBackgroundColor)
        }
    }

    private fun displayPost() {
        when (post.postType) {
            Post.TEXT_TYPE, Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> {
                binding.postContentTextViewSubmitCrosspostActivity.apply {
                    visibility = View.VISIBLE
                    text = if (post.postType == Post.TEXT_TYPE) post.selfTextPlain else post.url
                }
            }
            else -> {
                val preview = post.previews.firstOrNull() ?: return
                binding.frameLayoutSubmitCrosspostActivity.visibility = View.VISIBLE
                val target = object : CustomTarget<Bitmap>() {
                    override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                        binding.imageViewSubmitCrosspostActivity.setImage(ImageSource.cachedBitmap(resource))
                    }

                    override fun onLoadCleared(placeholder: Drawable?) {
                        binding.imageViewSubmitCrosspostActivity.recycle()
                    }
                }
                previewTarget = target
                glide.asBitmap().load(preview.previewUrl).into(target)
                val indicator = when (post.postType) {
                    Post.VIDEO_TYPE, Post.GIF_TYPE -> R.drawable.ic_play_circle_36dp
                    Post.GALLERY_TYPE -> R.drawable.ic_gallery_day_night_24dp
                    else -> return
                }
                binding.playButtonImageViewSubmitCrosspostActivity.apply {
                    visibility = View.VISIBLE
                    setImageResource(indicator)
                }
            }
        }
    }

    override fun onAccountSelected(account: Account) {
        val previousToken = submissionToken
        super.onAccountSelected(account)
        if (previousToken != submissionToken) fetchCrosspostableSubreddits()
    }

    private fun fetchCrosspostableSubreddits() {
        eligibilityJob?.cancel()
        explanationJob?.cancel()
        allowed = null
        val token = submissionToken ?: return
        eligibilityJob = lifecycleScope.launch {
            allowed = FetchCrosspostableSubreddits.fetch(mOauthRetrofit, token, post.subredditName)
        }
    }

    // Allow a provisional selection while the list loads. Sending always requires a positive match.
    override fun acceptDestination(name: String, user: Boolean): Boolean {
        explanationJob?.cancel()
        val destinations = allowed ?: return true
        val key = if (user) "u_$name" else name
        if (key.lowercase(Locale.US) in destinations) return true
        if (user) {
            showBlock(R.string.crosspost_disallowed_title, getString(R.string.crosspost_user_profile_disallowed_message))
        } else {
            explainBlock(name)
        }
        return false
    }

    private fun explainBlock(name: String) {
        val token = submissionToken
        explanationJob = lifecycleScope.launch {
            // Ask Reddit for subscription state since the local subscription cache can lag.
            val subscribed = withContext(Dispatchers.IO) {
                requestOrNull {
                    val response = mOauthRetrofit.create(RedditAPI::class.java)
                        .getSubredditDataOauth(name, APIUtils.getOAuthHeader(token)).awaitResponse()
                    val body = response.body() ?: return@requestOrNull null
                    JSONObject(body).getJSONObject(JSONUtils.DATA_KEY).getBoolean("user_is_subscriber")
                }
            }
            if (subscribed == false) {
                showBlock(R.string.crosspost_not_subscribed_title, getString(R.string.crosspost_not_subscribed_message, name))
            } else {
                showBlock(R.string.crosspost_disallowed_title, getString(R.string.crosspost_disallowed_message, name))
            }
        }
    }

    private fun showBlock(title: Int, message: String) {
        if (isFinishing || isDestroyed) return
        MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.ok, null)
            .showForSubmission()
    }

    override fun submit(name: String, title: String, extras: PersistableBundle) {
        val target = subredditName ?: return
        if (allowed == null) {
            MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.crosspost_could_not_verify_title)
                .setMessage(R.string.crosspost_could_not_verify_message)
                .setPositiveButton(R.string.crosspost_retry) { _, _ -> fetchCrosspostableSubreddits() }
                .setNegativeButton(R.string.cancel, null)
                .showForSubmission()
            return
        }
        if (!acceptDestination(target, subredditIsUser)) return
        val parent = if (post.isCrosspost) {
            val id = post.crosspostParentId?.takeIf(String::isNotBlank) ?: return message(R.string.post_failed)
            "t3_$id"
        } else post.fullName
        extras.putPostFields(title, parent)
        extras.putString(SubmitPostService.EXTRA_KIND, APIUtils.KIND_CROSSPOST)
        extras.putInt(SubmitPostService.EXTRA_POST_TYPE, SubmitPostService.EXTRA_POST_TYPE_CROSSPOST)
        schedule(extras, title.length * 2L + 20_000)
    }

    override fun onDestroy() {
        previewTarget?.let { glide.clear(it) }
        previewTarget = null
        super.onDestroy()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitCrosspostEvent(event: SubmitCrosspostEvent) {
        if (!submissionFinished(event.postSuccess, event.errorMessage)) return
        event.post?.let {
            startActivity(Intent(this, ViewPostDetailActivity::class.java).putExtra(ViewPostDetailActivity.EXTRA_POST_DATA, it))
        }
        finish()
    }
}

/** Shared behavior for the four submission screens. Each concrete activity owns its binding
 * and Dagger entry point. Keep the saved-state keys compatible with the Java activities. */
abstract class PostSubmissionActivity(
    private val menuId: Int,
    private val sendId: Int,
) : BaseActivity(), FlairBottomSheetFragment.FlairSelectionCallback,
    AccountChooserBottomSheetFragment.AccountChooserListener {

    private companion object {
        const val SELECTED_ACCOUNT_STATE = "SAS"
        const val SUBREDDIT_NAME_STATE = "SNS"
        const val SUBREDDIT_ICON_STATE = "SIS"
        const val SUBREDDIT_SELECTED_STATE = "SSS"
        const val SUBREDDIT_IS_USER_STATE = "SIUS"
        const val LOAD_SUBREDDIT_ICON_STATE = "LSIS"
        const val IS_POSTING_STATE = "IPS"
        const val FLAIR_STATE = "FS"
        const val IS_SPOILER_STATE = "ISS"
        const val IS_NSFW_STATE = "INS"
    }

    protected abstract val mRetrofit: Retrofit
    protected abstract val mOauthRetrofit: Retrofit
    protected abstract val mRedditDataRoomDatabase: RedditDataRoomDatabase

    protected class Form(
        val root: View,
        val appBar: AppBarLayout,
        val toolbar: Toolbar,
        val content: View,
        val accountRow: View,
        val accountIcon: ImageView,
        val accountLabel: TextView,
        val destinationRow: View,
        val destinationIcon: ImageView,
        val destinationLabel: TextView,
        val rules: TextView,
        val flair: CustomTextView,
        val spoiler: CustomTextView,
        val nsfw: CustomTextView,
        val repliesRow: View,
        val repliesLabel: TextView,
        val replies: CompoundButton,
        val title: EditText,
    )

    private lateinit var form: Form
    private lateinit var flairController: FlairRequirementController
    private lateinit var postingBar: Snackbar
    private var activeDialog: AlertDialog? = null
    protected val glide by lazy(LazyThreadSafetyMode.NONE) { Glide.with(this) }
    private var iconJob: Job? = null
    private var iconUrl: String? = null
    private var accountLoadFinished = false
    private var selectedAccount: Account? = null
    private var posting = false
    private var preparing = false
    protected val busy get() = posting || preparing
    protected val submissionToken get() = selectedAccount?.accessToken ?: accessToken
    protected var subredditName: String? = null
        private set
    protected var subredditIsUser = false
        private set
    protected var flair: Flair? = null
        private set
    protected var isSpoiler = false
        private set
    protected var isNSFW = false
        private set
    protected val sendReplies get() = form.replies.isChecked
    protected val submitType get() = if (subredditIsUser) "profile" else "subreddit"
    private val destination get() = subredditName?.let { if (subredditIsUser) "u_$it" else it }

    private val chooseDestination = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode != RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        val name = data.getStringExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_NAME)
        if (name.isNullOrBlank()) return@registerForActivityResult
        val user = data.getIntExtra(
            SelectThingReturnKey.RETURN_EXTRA_THING_TYPE, SelectThingReturnKey.THING_TYPE.SUBREDDIT,
        ) == SelectThingReturnKey.THING_TYPE.USER
        if (!acceptDestination(name, user)) return@registerForActivityResult

        iconJob?.cancel()
        subredditName = name
        subredditIsUser = user
        iconUrl = data.getStringExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_ICON)
        flair = null
        displayDestination()
    }

    protected open fun acceptDestination(name: String, user: Boolean) = true

    protected fun bindForm(
        views: Form,
        state: Bundle?,
        initialSubreddit: String? = null,
        initialSpoiler: Boolean = false,
        initialNsfw: Boolean = false,
    ) {
        form = views
        setContentView(views.root)
        applyCustomTheme()
        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(views.appBar)
            ViewCompat.setOnApplyWindowInsetsListener(views.root) { root, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                root.setPadding(0, 0, 0, bars.bottom)
                setMargins(views.toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                views.content.setPadding(bars.left, 0, bars.right, 0)
                WindowInsetsCompat.CONSUMED
            }
        }
        setSupportActionBar(views.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        postingBar = Snackbar.make(views.root, R.string.posting, Snackbar.LENGTH_INDEFINITE)
        flairController = FlairRequirementController(mOauthRetrofit, sendId) {
            if (!isDestroyed && !isFinishing && flair == null) displayFlair()
        }

        if (state != null) {
            selectedAccount = BundleCompat.getParcelable(state, SELECTED_ACCOUNT_STATE, Account::class.java)
            subredditName = state.getString(SUBREDDIT_NAME_STATE)?.takeIf {
                state.getBoolean(SUBREDDIT_SELECTED_STATE) && it.isNotBlank()
            }
            subredditIsUser = state.getBoolean(SUBREDDIT_IS_USER_STATE)
            iconUrl = state.getString(SUBREDDIT_ICON_STATE)
            flair = BundleCompat.getParcelable(state, FLAIR_STATE, Flair::class.java)
            isSpoiler = state.getBoolean(IS_SPOILER_STATE)
            isNSFW = state.getBoolean(IS_NSFW_STATE)
            posting = state.getBoolean(IS_POSTING_STATE)
        } else {
            subredditName = initialSubreddit?.takeIf(String::isNotBlank)
            isSpoiler = initialSpoiler
            isNSFW = initialNsfw
        }
        displayDestination()
        if (state?.getBoolean(LOAD_SUBREDDIT_ICON_STATE) != true) subredditName?.let(::loadIcon)
        selectedAccount?.let(::displayAccount) ?: loadAccount()
        displayFlags()
        updatePostingBar()
        bindActions()
        EventBus.getDefault().register(this)
    }

    private fun bindActions() {
        form.accountRow.setOnClickListener {
            AccountChooserBottomSheetFragment().show(supportFragmentManager, null)
        }
        form.destinationRow.setOnClickListener {
            chooseDestination.launch(Intent(this, SubscribedThingListingActivity::class.java).apply {
                putExtra(SubscribedThingListingActivity.EXTRA_SPECIFIED_ACCOUNT, selectedAccount)
                putExtra(SubscribedThingListingActivity.EXTRA_THING_SELECTION_MODE, true)
                putExtra(
                    SubscribedThingListingActivity.EXTRA_THING_SELECTION_TYPE,
                    SubscribedThingListingActivity.EXTRA_THING_SELECTION_TYPE_SUBREDDIT,
                )
            })
        }
        form.rules.setOnClickListener {
            val name = destination ?: return@setOnClickListener message(R.string.select_a_subreddit)
            startActivity(Intent(this, RulesActivity::class.java).putExtra(RulesActivity.EXTRA_SUBREDDIT_NAME, name))
        }
        form.flair.setOnClickListener {
            if (flair != null) {
                flair = null
                flairController.setHasFlair(false)
                displayFlair()
            } else {
                val name = destination ?: return@setOnClickListener
                FlairBottomSheetFragment().apply {
                    arguments = bundleOf(FlairBottomSheetFragment.EXTRA_SUBREDDIT_NAME to name)
                }.show(supportFragmentManager, null)
            }
        }
        form.spoiler.setOnClickListener {
            isSpoiler = !isSpoiler
            displayFlags()
        }
        form.nsfw.setOnClickListener {
            isNSFW = !isNSFW
            displayFlags()
        }
        form.repliesRow.setOnClickListener { form.replies.performClick() }
        onBackPressedDispatcher.addCallback(this) {
            if (!busy && form.title.text.isNullOrEmpty() && !hasDraftContent()) {
                isEnabled = false
                triggerBackPress()
                return@addCallback
            }
            MaterialAlertDialogBuilder(this@PostSubmissionActivity, R.style.MaterialAlertDialogTheme)
                .setTitle(if (busy) R.string.exit_when_submit else R.string.discard)
                .setMessage(if (busy) R.string.exit_when_submit_post_detail else R.string.discard_detail)
                .setPositiveButton(discardButton) { _, _ -> finish() }
                .setNegativeButton(R.string.no, null)
                .showForSubmission()
        }
    }

    protected fun MaterialAlertDialogBuilder.showForSubmission() {
        if (isFinishing || isDestroyed || activeDialog?.isShowing == true) return
        activeDialog = show().apply {
            setOnDismissListener { if (activeDialog === it) activeDialog = null }
        }
    }

    protected open val discardButton = R.string.discard_dialog_button
    protected open fun hasDraftContent() = false

    private fun loadAccount() {
        lifecycleScope.launch {
            val account = withContext(Dispatchers.IO) {
                requestOrNull { mRedditDataRoomDatabase.accountDao().getCurrentAccount() }
            }
            accountLoadFinished = true
            // An explicit choice wins over an earlier database read.
            if (account != null && selectedAccount == null && !isFinishing) onAccountSelected(account)
        }
    }

    override fun onAccountSelected(account: Account) {
        val previousToken = submissionToken
        selectedAccount = account
        displayAccount(account)
        if (previousToken != submissionToken) {
            flairController.onSubredditChanged(subredditName, subredditIsUser, submissionToken)
        }
    }

    private fun displayAccount(account: Account) {
        form.accountLabel.text = account.accountName
        displayIcon(form.accountIcon, account.profileImageUrl)
    }

    private fun displayIcon(view: ImageView, url: String?) {
        val corners = RoundedCornersTransformation(72, 0)
        glide.load(url).transform(corners)
            .error(glide.load(R.drawable.subreddit_default_icon).transform(corners))
            .into(view)
    }

    private fun loadIcon(name: String) {
        iconJob = lifecycleScope.launch {
            iconUrl = requestOrNull {
                LoadSubredditIcon.loadSubredditIcon(
                    mRedditDataRoomDatabase, name, accessToken, accountName, mOauthRetrofit, mRetrofit,
                )
            }
            if (!isFinishing) displayIcon(form.destinationIcon, iconUrl)
        }
    }

    private fun displayDestination() {
        displayIcon(form.destinationIcon, iconUrl)
        subredditName?.let {
            form.destinationLabel.setTextColor(getCustomThemeWrapper().primaryTextColor)
            form.destinationLabel.text = it
            form.flair.visibility = View.VISIBLE
        }
        flairController.setHasFlair(flair != null)
        flairController.onSubredditChanged(subredditName, subredditIsUser, submissionToken)
        if (flair != null) displayFlair()
    }

    override fun flairSelected(flair: Flair) {
        this.flair = flair
        flairController.setHasFlair(true)
        displayFlair()
    }

    private fun displayFlair() {
        val theme = getCustomThemeWrapper()
        val current = flair
        if (current == null) {
            val required = flairController.isFlairRequired()
            form.flair.setText(if (required) R.string.flair_required else R.string.flair)
            form.flair.contentDescription = null
            form.flair.setBackgroundColor(Color.TRANSPARENT)
            form.flair.setTextColor(if (required) theme.nsfwBackgroundColor else theme.primaryTextColor)
        } else {
            FlairUtils.setFlairText(form.flair, current, false)
            form.flair.setBackgroundColor(theme.flairBackgroundColor)
            form.flair.setBorderColor(theme.flairBackgroundColor)
            form.flair.setTextColor(theme.flairTextColor)
        }
    }

    private fun displayFlags() {
        val theme = getCustomThemeWrapper()
        form.spoiler.setBackgroundColor(if (isSpoiler) theme.spoilerBackgroundColor else Color.TRANSPARENT)
        form.spoiler.setBorderColor(theme.spoilerBackgroundColor)
        form.spoiler.setTextColor(if (isSpoiler) theme.spoilerTextColor else theme.primaryTextColor)
        form.nsfw.setBackgroundColor(if (isNSFW) theme.nsfwBackgroundColor else Color.TRANSPARENT)
        form.nsfw.setBorderColor(theme.nsfwBackgroundColor)
        form.nsfw.setTextColor(if (isNSFW) theme.nsfwTextColor else theme.primaryTextColor)
    }

    override fun applyCustomTheme() {
        val theme = getCustomThemeWrapper()
        form.root.setBackgroundColor(theme.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(form.appBar, null, form.toolbar)
        form.accountLabel.setTextColor(theme.primaryTextColor)
        form.destinationLabel.setTextColor(theme.secondaryTextColor)
        form.rules.setTextColor(theme.buttonTextColor)
        form.rules.setBackgroundColor(theme.colorPrimaryLightTheme)
        form.repliesLabel.setTextColor(theme.primaryTextColor)
        form.title.setTextColor(theme.primaryTextColor)
        form.title.setHintTextColor(theme.secondaryTextColor)
        typeface?.let { font ->
            form.destinationLabel.typeface = font
            form.rules.typeface = font
            form.repliesLabel.typeface = font
            form.flair.typeface = font
            form.spoiler.typeface = font
            form.nsfw.typeface = font
            form.title.typeface = font
        }
    }

    protected fun styleContent(view: TextView) {
        view.setTextColor(getCustomThemeWrapper().primaryTextColor)
        view.setHintTextColor(getCustomThemeWrapper().secondaryTextColor)
        contentTypeface?.let { view.typeface = it }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        if (!::flairController.isInitialized) return false
        menuInflater.inflate(menuId, menu)
        applyMenuItemTheme(menu)
        flairController.setMenu(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> triggerBackPress()
            sendId -> submitPost()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    protected fun submitPost() {
        if (busy) return
        val name = destination ?: return message(R.string.select_a_subreddit)
        val title = form.title.text?.toString().orEmpty()
        if (title.isBlank()) return message(R.string.title_required)
        if (flair == null && flairController.isFlairRequired()) return message(R.string.flair_required)
        val account = selectedAccount
            ?: return message(if (accountLoadFinished) R.string.login_first else R.string.account_not_loaded_yet)
        val extras = PersistableBundle().apply {
            putString(SubmitPostService.EXTRA_ACCOUNT, account.getJSONModel())
            putString(SubmitPostService.EXTRA_SUBREDDIT_NAME, name)
        }
        submit(name, title, extras)
    }

    protected abstract fun submit(name: String, title: String, extras: PersistableBundle)

    protected fun PersistableBundle.putPostFields(title: String, content: String) {
        putString(SubmitPostService.EXTRA_TITLE, title)
        putString(SubmitPostService.EXTRA_CONTENT, content)
        flair?.let { putString(SubmitPostService.EXTRA_FLAIR, it.getJSONModel()) }
        putInt(SubmitPostService.EXTRA_IS_SPOILER, if (isSpoiler) 1 else 0)
        putInt(SubmitPostService.EXTRA_IS_NSFW, if (isNSFW) 1 else 0)
        putInt(SubmitPostService.EXTRA_RECEIVE_POST_REPLY_NOTIFICATIONS, if (sendReplies) 1 else 0)
    }

    protected fun setPreparingSubmission(value: Boolean) {
        preparing = value
        updatePostingBar()
    }

    protected fun schedule(extras: PersistableBundle, estimatedBytes: Long) {
        val scheduled = requestOrNull {
            val job = SubmitPostService.constructJobInfo(this, estimatedBytes, extras)
            getSystemService(JobScheduler::class.java)?.schedule(job)
        }
        posting = scheduled == JobScheduler.RESULT_SUCCESS
        preparing = false
        updatePostingBar()
        if (!posting) message(R.string.post_failed)
    }

    private fun updatePostingBar() {
        flairController.setPosting(busy)
        if (busy) postingBar.show() else postingBar.dismiss()
    }

    protected fun submissionFinished(success: Boolean, error: String?): Boolean {
        if (!posting || isFinishing || isDestroyed) return false
        posting = false
        updatePostingBar()
        if (!success) {
            val text = error?.takeIf(String::isNotEmpty)
                ?.replaceFirstChar { it.uppercase(Locale.getDefault()) } ?: getString(R.string.post_failed)
            Snackbar.make(form.root, text, Snackbar.LENGTH_SHORT).show()
        }
        return success
    }

    protected fun message(id: Int, duration: Int = Snackbar.LENGTH_SHORT) {
        Snackbar.make(form.root, id, duration).show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(SELECTED_ACCOUNT_STATE, selectedAccount)
        outState.putString(SUBREDDIT_NAME_STATE, subredditName)
        outState.putString(SUBREDDIT_ICON_STATE, iconUrl)
        outState.putBoolean(SUBREDDIT_SELECTED_STATE, subredditName != null)
        outState.putBoolean(SUBREDDIT_IS_USER_STATE, subredditIsUser)
        outState.putBoolean(LOAD_SUBREDDIT_ICON_STATE, iconJob?.isActive != true)
        // Preparation is lifecycle-bound. Only a scheduled job survives recreation.
        outState.putBoolean(IS_POSTING_STATE, posting)
        outState.putParcelable(FLAIR_STATE, flair)
        outState.putBoolean(IS_SPOILER_STATE, isSpoiler)
        outState.putBoolean(IS_NSFW_STATE, isNSFW)
    }

    override fun onDestroy() {
        activeDialog?.dismiss()
        activeDialog = null
        if (::postingBar.isInitialized) {
            EventBus.getDefault().unregister(this)
            postingBar.dismiss()
            ViewCompat.setOnApplyWindowInsetsListener(form.root, null)
        }
        super.onDestroy()
    }
}
