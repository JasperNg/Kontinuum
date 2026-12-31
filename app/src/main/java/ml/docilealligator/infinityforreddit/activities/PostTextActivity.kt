package ml.docilealligator.infinityforreddit.activities

import android.app.Activity
import android.app.job.JobScheduler
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.PersistableBundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.libRG.CustomTextView
import java.util.ArrayList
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
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.adapters.MarkdownBottomBarRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.asynctasks.FlairRequirementController
import ml.docilealligator.infinityforreddit.asynctasks.LoadSubredditIcon
import ml.docilealligator.infinityforreddit.bottomsheetfragments.AccountChooserBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FlairBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityPostTextBinding
import ml.docilealligator.infinityforreddit.events.SubmitTextOrLinkPostEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.services.SubmitPostService
import ml.docilealligator.infinityforreddit.subreddit.Flair
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.FlairUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

class PostTextActivity : BaseActivity(),
    FlairBottomSheetFragment.FlairSelectionCallback,
    UploadImageEnabledActivity,
    AccountChooserBottomSheetFragment.AccountChooserListener {

    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_CONTENT = "EC"
        private const val UPLOADED_IMAGES_STATE = "UIS"
        private const val CAPTURED_IMAGE_URI_STATE = "CIUS"
    }

    @Inject
    @field:Named("no_oauth")
    lateinit var mRetrofit: Retrofit

    @Inject
    @field:Named("oauth")
    lateinit var mOauthRetrofit: Retrofit

    @Inject
    @field:Named("upload_media")
    lateinit var mUploadMediaRetrofit: Retrofit

    @Inject
    lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase

    @Inject
    @field:Named("default")
    lateinit var mSharedPreferences: SharedPreferences

    @Inject
    @field:Named("current_account")
    lateinit var mCurrentAccountSharedPreferences: SharedPreferences

    @Inject
    lateinit var mCustomThemeWrapper: CustomThemeWrapper

    @Inject
    lateinit var mExecutor: Executor

    private lateinit var binding: ActivityPostTextBinding
    private lateinit var form: PostForm
    private lateinit var imageEditor: InlineImageEditor
    private val previewLauncher = registerForActivityResult(StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) submitPost()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityPostTextBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyCustomTheme()
        setSupportActionBar(binding.toolbarPostTextActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutPostTextActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                view.setPadding(0, 0, 0, bars.bottom)
                setMargins(binding.toolbarPostTextActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.linearLayoutPostTextActivity.setPadding(bars.left, 0, bars.right, 0)
                WindowInsetsCompat.CONSUMED
            }
        }

        form = PostForm(
            this, mRedditDataRoomDatabase, mRetrofit, mOauthRetrofit,
            R.id.action_send_post_text_activity, binding.root,
            binding.accountIconGifImageViewPostTextActivity, binding.accountNameTextViewPostTextActivity,
            binding.subredditIconGifImageViewPostTextActivity, binding.subredditNameTextViewPostTextActivity,
            binding.flairCustomTextViewPostTextActivity,
            binding.spoilerCustomTextViewPostTextActivity, binding.nsfwCustomTextViewPostTextActivity,
        )
        form.initialize(savedInstanceState, intent.getStringExtra(EXTRA_SUBREDDIT_NAME), prefixUserFlair = true)
        imageEditor = InlineImageEditor(
            this, binding.postTextContentEditTextPostTextActivity, binding.root,
            mOauthRetrofit, mUploadMediaRetrofit,
            savedInstanceState?.let {
                BundleCompat.getParcelableArrayList(it, UPLOADED_IMAGES_STATE, UploadedImage::class.java)
            } ?: arrayListOf(),
            savedInstanceState?.getString(CAPTURED_IMAGE_URI_STATE)?.let(Uri::parse),
        )
        if (savedInstanceState == null) {
            intent.getStringExtra(EXTRA_CONTENT)?.let { binding.postTextContentEditTextPostTextActivity.setText(it) }
        }
        configureEditor()
        EventBus.getDefault().register(this)
    }

    private fun configureEditor() {
        binding.accountLinearLayoutPostTextActivity.setOnClickListener {
            AccountChooserBottomSheetFragment().show(supportFragmentManager, null)
        }
        binding.subredditRelativeLayoutPostTextActivity.setOnClickListener { form.pickSubreddit() }
        binding.rulesButtonPostTextActivity.setOnClickListener { form.showRules() }
        binding.receivePostReplyNotificationsLinearLayoutPostTextActivity.setOnClickListener {
            binding.receivePostReplyNotificationsSwitchMaterialPostTextActivity.performClick()
        }

        val markdownBar = binding.markdownBottomBarRecyclerViewPostTextActivity
        markdownBar.layoutManager = LinearLayoutManagerBugFixed(this, LinearLayoutManager.HORIZONTAL, true)
            .setStackFromEndAndReturnCurrentObject()
        markdownBar.adapter = MarkdownBottomBarRecyclerViewAdapter(
            mCustomThemeWrapper, true, object : MarkdownBottomBarRecyclerViewAdapter.ItemClickListener {
                override fun onClick(item: Int) {
                    MarkdownBottomBarRecyclerViewAdapter.bindEditTextWithItemClickListener(
                        this@PostTextActivity, binding.postTextContentEditTextPostTextActivity, item,
                    )
                }

                override fun onUploadImage() = imageEditor.showImages()
            },
        )
        onBackPressedDispatcher.addCallback(this) {
            when {
                form.isPosting -> confirmExit(R.string.exit_when_submit, R.string.exit_when_submit_post_detail)
                hasDraft() -> confirmExit(R.string.discard, R.string.discard_detail)
                else -> {
                    isEnabled = false
                    triggerBackPress()
                }
            }
        }
    }

    private fun hasDraft() =
        !binding.postTitleEditTextPostTextActivity.text.isNullOrEmpty() ||
            !binding.postTextContentEditTextPostTextActivity.text.isNullOrEmpty()

    private fun confirmExit(title: Int, message: Int) {
        MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.discard_dialog_button) { _, _ -> finish() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    override fun applyCustomTheme() {
        val theme = mCustomThemeWrapper
        val primary = theme.primaryTextColor
        val secondary = theme.secondaryTextColor
        binding.root.setBackgroundColor(theme.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutPostTextActivity, null, binding.toolbarPostTextActivity,
        )
        binding.accountNameTextViewPostTextActivity.setTextColor(primary)
        binding.subredditNameTextViewPostTextActivity.setTextColor(secondary)
        binding.rulesButtonPostTextActivity.setTextColor(theme.buttonTextColor)
        binding.rulesButtonPostTextActivity.setBackgroundColor(theme.colorPrimaryLightTheme)
        binding.receivePostReplyNotificationsTextViewPostTextActivity.setTextColor(primary)
        binding.divider1PostTextActivity.setDividerColor(theme.dividerColor)
        binding.divider2PostTextActivity.setDividerColor(theme.dividerColor)
        binding.flairCustomTextViewPostTextActivity.setTextColor(primary)
        binding.postTitleEditTextPostTextActivity.setTextColor(primary)
        binding.postTitleEditTextPostTextActivity.setHintTextColor(secondary)
        binding.postTextContentEditTextPostTextActivity.setTextColor(primary)
        binding.postTextContentEditTextPostTextActivity.setHintTextColor(secondary)
        typeface?.let {
            binding.subredditNameTextViewPostTextActivity.typeface = it
            binding.rulesButtonPostTextActivity.typeface = it
            binding.receivePostReplyNotificationsTextViewPostTextActivity.typeface = it
            binding.flairCustomTextViewPostTextActivity.typeface = it
            binding.spoilerCustomTextViewPostTextActivity.typeface = it
            binding.nsfwCustomTextViewPostTextActivity.typeface = it
            binding.postTitleEditTextPostTextActivity.typeface = it
        }
        contentTypeface?.let {
            binding.postTextContentEditTextPostTextActivity.typeface = it
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.post_text_activity, menu)
        applyMenuItemTheme(menu)
        form.bindMenu(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> triggerBackPress()
            R.id.action_preview_post_text_activity -> {
                val preview = Intent(this, FullMarkdownActivity::class.java).apply {
                    putExtra(
                        FullMarkdownActivity.EXTRA_MARKDOWN,
                        binding.postTextContentEditTextPostTextActivity.text?.toString().orEmpty(),
                    )
                    putExtra(FullMarkdownActivity.EXTRA_SUBMIT, true)
                    putExtra(FullMarkdownActivity.EXTRA_SUBREDDIT_NAME, form.subreddit)
                    putExtra(FullMarkdownActivity.EXTRA_IS_POST, true)
                }
                previewLauncher.launch(preview)
            }
            R.id.action_send_post_text_activity -> submitPost()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    private fun submitPost() {
        form.submit(
            binding.postTitleEditTextPostTextActivity.text?.toString().orEmpty(),
            binding.postTextContentEditTextPostTextActivity.text?.toString().orEmpty(),
            binding.receivePostReplyNotificationsSwitchMaterialPostTextActivity.isChecked,
            PostForm.Attachment.Text(ArrayList(imageEditor.images)),
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        form.save(outState)
        outState.putParcelableArrayList(UPLOADED_IMAGES_STATE, imageEditor.images)
        outState.putString(CAPTURED_IMAGE_URI_STATE, imageEditor.captureUri?.toString())
    }

    override fun flairSelected(flair: Flair) = form.selectFlair(flair)
    override fun onAccountSelected(account: Account) = form.selectAccount(account)
    override fun uploadImage() = imageEditor.pick()
    override fun captureImage() = imageEditor.capture()
    override fun insertImageUrl(uploadedImage: UploadedImage) = imageEditor.insert(uploadedImage.imageUrlOrKey)

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitTextPostEvent(event: SubmitTextOrLinkPostEvent) {
        if (isFinishing || isDestroyed) return
        form.complete()
        val post = event.post
        if (event.postSuccess && post != null) {
            startActivity(Intent(this, ViewPostDetailActivity::class.java).apply {
                putExtra(ViewPostDetailActivity.EXTRA_POST_DATA, post)
            })
            finish()
        } else {
            form.showFailure(event.errorMessage)
        }
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        binding.markdownBottomBarRecyclerViewPostTextActivity.adapter = null
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, null)
        form.dispose()
        super.onDestroy()
    }
}

/** Shared selection, flair and submission state for the three post editors. */
internal class PostForm(
    private val activity: BaseActivity,
    private val database: RedditDataRoomDatabase,
    private val retrofit: Retrofit,
    private val oauth: Retrofit,
    sendItemId: Int,
    private val root: View,
    private val accountIcon: ImageView,
    private val accountLabel: TextView,
    private val subredditIcon: ImageView,
    private val subredditLabel: TextView,
    private val flairLabel: CustomTextView,
    private val spoilerLabel: CustomTextView,
    private val nsfwLabel: CustomTextView,
) {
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

    private val theme = activity.getCustomThemeWrapper()
    private val glide = Glide.with(activity)
    private val posting = Snackbar.make(root, R.string.posting, Snackbar.LENGTH_INDEFINITE)
    private val controller = FlairRequirementController(oauth, sendItemId, ::renderFlairLabel)
    private val subredditPicker = activity.registerForActivityResult(StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) it.data?.let(::selectSubreddit)
    }
    private var iconRequest: Job? = null
    private var iconUrl: String? = null
    private var accountLoadFinished = false
    private var isUser = false
    private var flair: Flair? = null
    private var spoiler = false
    private var nsfw = false
    private var scheduled = false
    private var account: Account? = null
    var subreddit: String? = null
        private set
    var isPosting = false
        private set

    private val destination: String?
        get() = subreddit?.let { if (isUser) "u_$it" else it }

    fun initialize(state: Bundle?, initialSubreddit: String?, prefixUserFlair: Boolean) {
        if (state != null) {
            account = BundleCompat.getParcelable(state, SELECTED_ACCOUNT_STATE, Account::class.java)
            if (state.getBoolean(SUBREDDIT_SELECTED_STATE)) {
                subreddit = state.getString(SUBREDDIT_NAME_STATE)?.takeIf { it.isNotBlank() }
            }
            iconUrl = state.getString(SUBREDDIT_ICON_STATE)
            isUser = state.getBoolean(SUBREDDIT_IS_USER_STATE)
            spoiler = state.getBoolean(IS_SPOILER_STATE)
            nsfw = state.getBoolean(IS_NSFW_STATE)
            flair = BundleCompat.getParcelable(state, FLAIR_STATE, Flair::class.java)
            if (state.getBoolean(IS_POSTING_STATE)) {
                scheduled = true
                updatePosting(true)
            }
        } else {
            subreddit = initialSubreddit?.takeIf { it.isNotBlank() }
        }

        account?.let(::displayAccount) ?: loadAccount()
        renderSubreddit()
        val name = subreddit
        if (name != null && state?.getBoolean(LOAD_SUBREDDIT_ICON_STATE) != true) {
            iconRequest = activity.lifecycleScope.launch {
                iconUrl = try {
                    LoadSubredditIcon.loadSubredditIcon(
                        database, name, activity.accessToken, activity.accountName, oauth, retrofit,
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (!activity.isFinishing) showIcon(subredditIcon, iconUrl)
            }
        }
        flairLabel.setOnClickListener {
            if (flair == null) {
                val nameForFlair = (if (prefixUserFlair) destination else subreddit)
                    ?: return@setOnClickListener
                FlairBottomSheetFragment().apply {
                    arguments = Bundle().apply {
                        putString(FlairBottomSheetFragment.EXTRA_SUBREDDIT_NAME, nameForFlair)
                    }
                }.show(activity.supportFragmentManager, null)
            } else {
                flair = null
                controller.setHasFlair(false)
                renderFlairLabel()
            }
        }
        renderFlags()
        spoilerLabel.setOnClickListener {
            spoiler = !spoiler
            renderFlags()
        }
        nsfwLabel.setOnClickListener {
            nsfw = !nsfw
            renderFlags()
        }
    }

    fun save(out: Bundle) {
        out.putParcelable(SELECTED_ACCOUNT_STATE, account)
        out.putString(SUBREDDIT_NAME_STATE, subreddit)
        out.putString(SUBREDDIT_ICON_STATE, iconUrl)
        out.putBoolean(SUBREDDIT_SELECTED_STATE, subreddit != null)
        out.putBoolean(SUBREDDIT_IS_USER_STATE, isUser)
        out.putBoolean(LOAD_SUBREDDIT_ICON_STATE, iconRequest?.isActive != true)
        // Only the system job outlives this activity. Preparation is lifecycle-bound.
        out.putBoolean(IS_POSTING_STATE, scheduled)
        out.putParcelable(FLAIR_STATE, flair)
        out.putBoolean(IS_SPOILER_STATE, spoiler)
        out.putBoolean(IS_NSFW_STATE, nsfw)
    }

    private fun loadAccount() {
        activity.lifecycleScope.launch {
            val current = try {
                withContext(Dispatchers.IO) { database.accountDao().getCurrentAccount() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            accountLoadFinished = true
            // A manual choice made while Room was reading always wins.
            if (account == null && current != null && !activity.isFinishing) {
                account = current
                displayAccount(current)
                if (current.accessToken != null && current.accessToken != activity.accessToken) refreshRequirements()
            }
        }
    }

    private fun showIcon(view: ImageView, url: String?) {
        val fallback = glide.load(R.drawable.subreddit_default_icon)
            .transform(RoundedCornersTransformation(72, 0))
        if (url.isNullOrEmpty()) {
            fallback.into(view)
        } else {
            glide.load(url).transform(RoundedCornersTransformation(72, 0)).error(fallback).into(view)
        }
    }

    private fun displayAccount(value: Account) {
        showIcon(accountIcon, value.profileImageUrl)
        accountLabel.text = value.accountName
    }

    fun selectAccount(value: Account) {
        account = value
        displayAccount(value)
        refreshRequirements()
    }

    fun pickSubreddit() {
        subredditPicker.launch(Intent(activity, SubscribedThingListingActivity::class.java).apply {
            putExtra(SubscribedThingListingActivity.EXTRA_SPECIFIED_ACCOUNT, account)
            putExtra(SubscribedThingListingActivity.EXTRA_THING_SELECTION_MODE, true)
            putExtra(
                SubscribedThingListingActivity.EXTRA_THING_SELECTION_TYPE,
                SubscribedThingListingActivity.EXTRA_THING_SELECTION_TYPE_SUBREDDIT,
            )
        })
    }

    private fun selectSubreddit(data: Intent) {
        val name = data.getStringExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_NAME)
        if (name.isNullOrBlank()) return
        iconRequest?.cancel()
        subreddit = name
        iconUrl = data.getStringExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_ICON)
        isUser = data.getIntExtra(
            SelectThingReturnKey.RETURN_EXTRA_THING_TYPE, SelectThingReturnKey.THING_TYPE.SUBREDDIT,
        ) == SelectThingReturnKey.THING_TYPE.USER
        flair = null
        renderSubreddit()
    }

    fun showRules() {
        val name = destination ?: return message(R.string.select_a_subreddit)
        activity.startActivity(Intent(activity, RulesActivity::class.java).apply {
            putExtra(RulesActivity.EXTRA_SUBREDDIT_NAME, name)
        })
    }

    private fun renderSubreddit() {
        showIcon(subredditIcon, iconUrl)
        val name = subreddit ?: return
        subredditLabel.setTextColor(theme.primaryTextColor)
        subredditLabel.text = name
        flairLabel.visibility = View.VISIBLE
        flair?.let(::selectFlair) ?: controller.setHasFlair(false)
        refreshRequirements()
    }

    private fun refreshRequirements() {
        controller.onSubredditChanged(subreddit, isUser, account?.accessToken ?: activity.accessToken)
    }

    fun selectFlair(value: Flair) {
        flair = value
        FlairUtils.setFlairText(flairLabel, value, false)
        flairLabel.setBackgroundColor(theme.flairBackgroundColor)
        flairLabel.setBorderColor(theme.flairBackgroundColor)
        flairLabel.setTextColor(theme.flairTextColor)
        controller.setHasFlair(true)
    }

    private fun renderFlairLabel() {
        if (flair != null || activity.isDestroyed) return
        val required = controller.isFlairRequired()
        flairLabel.setBackgroundColor(Color.TRANSPARENT)
        flairLabel.setText(if (required) R.string.flair_required else R.string.flair)
        flairLabel.contentDescription = null
        flairLabel.setTextColor(if (required) theme.nsfwBackgroundColor else theme.primaryTextColor)
    }

    private fun renderFlags() {
        spoilerLabel.setBackgroundColor(if (spoiler) theme.spoilerBackgroundColor else Color.TRANSPARENT)
        if (spoiler) spoilerLabel.setBorderColor(theme.spoilerBackgroundColor)
        spoilerLabel.setTextColor(if (spoiler) theme.spoilerTextColor else theme.primaryTextColor)
        nsfwLabel.setBackgroundColor(if (nsfw) theme.nsfwBackgroundColor else Color.TRANSPARENT)
        if (nsfw) nsfwLabel.setBorderColor(theme.nsfwBackgroundColor)
        nsfwLabel.setTextColor(if (nsfw) theme.nsfwTextColor else theme.primaryTextColor)
    }

    fun bindMenu(menu: Menu) = controller.setMenu(menu)

    private fun updatePosting(value: Boolean) {
        isPosting = value
        controller.setPosting(value)
        if (value) posting.show() else posting.dismiss()
    }

    sealed interface Attachment {
        class Link(val url: String) : Attachment
        class Text(val images: ArrayList<UploadedImage>) : Attachment
        class Video(val uri: Uri?) : Attachment
    }

    fun submit(title: String, content: String, notify: Boolean, attachment: Attachment) {
        if (isPosting) return
        val target = destination ?: return message(R.string.select_a_subreddit)
        if (title.isEmpty()) return message(R.string.title_required)
        if (attachment is Attachment.Link && attachment.url.isEmpty()) return message(R.string.link_required)
        if (attachment is Attachment.Video && attachment.uri == null) return message(R.string.select_an_image)
        val author = account ?: return message(
            if (accountLoadFinished) R.string.login_first else R.string.account_not_loaded_yet,
        )
        val selectedFlair = flair
        if (selectedFlair == null && controller.isFlairRequired()) return message(R.string.flair_required)
        val extras = PersistableBundle().apply {
            putString(SubmitPostService.EXTRA_SUBREDDIT_NAME, target)
            putString(SubmitPostService.EXTRA_TITLE, title)
            putString(SubmitPostService.EXTRA_CONTENT, content)
            putInt(SubmitPostService.EXTRA_IS_SPOILER, if (spoiler) 1 else 0)
            putInt(SubmitPostService.EXTRA_IS_NSFW, if (nsfw) 1 else 0)
            putInt(SubmitPostService.EXTRA_RECEIVE_POST_REPLY_NOTIFICATIONS, if (notify) 1 else 0)
        }
        updatePosting(true)
        activity.lifecycleScope.launch {
            val accepted = try {
                val job = withContext(Dispatchers.IO) {
                    extras.putString(SubmitPostService.EXTRA_ACCOUNT, author.getJSONModel())
                    selectedFlair?.let { extras.putString(SubmitPostService.EXTRA_FLAIR, it.getJSONModel()) }
                    val bytes = (title.length.toLong() + content.length) * 2 + encodeAttachment(extras, attachment)
                    SubmitPostService.constructJobInfo(activity, bytes, extras)
                }
                // Schedule on the main thread so success and saved state are updated together.
                val scheduler = activity.getSystemService(JobScheduler::class.java)
                scheduler?.schedule(job) == JobScheduler.RESULT_SUCCESS
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
                false
            }
            scheduled = accepted
            if (!accepted) {
                updatePosting(false)
                message(R.string.post_failed)
            }
        }
    }

    private fun encodeAttachment(extras: PersistableBundle, attachment: Attachment): Long {
        when (attachment) {
            is Attachment.Video -> {
                extras.putInt(SubmitPostService.EXTRA_POST_TYPE, SubmitPostService.EXTRA_POST_TYPE_VIDEO)
                extras.putString(SubmitPostService.EXTRA_MEDIA_URI, attachment.uri.toString())
                return 0L
            }
            is Attachment.Link -> {
                extras.putInt(SubmitPostService.EXTRA_POST_TYPE, SubmitPostService.EXTRA_POST_TEXT_OR_LINK)
                extras.putString(SubmitPostService.EXTRA_KIND, APIUtils.KIND_LINK)
                extras.putString(SubmitPostService.EXTRA_URL, attachment.url)
                return attachment.url.length * 2L
            }
            is Attachment.Text -> {
                extras.putInt(SubmitPostService.EXTRA_POST_TYPE, SubmitPostService.EXTRA_POST_TEXT_OR_LINK)
                extras.putString(SubmitPostService.EXTRA_KIND, APIUtils.KIND_SELF)
                if (attachment.images.isEmpty()) return 0L
                val images = UploadedImage.getArrayListJSONModel(attachment.images)
                extras.putInt(SubmitPostService.EXTRA_IS_RICHTEXT_JSON, 1)
                extras.putString(SubmitPostService.EXTRA_UPLOADED_IMAGES, images)
                return images.length * 2L
            }
        }
    }

    fun complete() {
        scheduled = false
        updatePosting(false)
    }

    fun showFailure(error: String?) {
        if (error.isNullOrEmpty()) return message(R.string.post_failed)
        val detail = error.replaceFirstChar { it.uppercase(Locale.getDefault()) }
        Snackbar.make(root, detail, Snackbar.LENGTH_SHORT).show()
    }

    fun message(resource: Int) {
        Snackbar.make(root, resource, Snackbar.LENGTH_SHORT).show()
    }

    fun dispose() {
        posting.dismiss()
    }
}
