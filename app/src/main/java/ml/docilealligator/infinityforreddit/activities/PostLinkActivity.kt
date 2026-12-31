package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.webkit.URLUtil
import android.widget.Toast
import androidx.activity.addCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.adapters.MarkdownBottomBarRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.apis.TitleSuggestion
import ml.docilealligator.infinityforreddit.bottomsheetfragments.AccountChooserBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.FlairBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityPostLinkBinding
import ml.docilealligator.infinityforreddit.events.SubmitTextOrLinkPostEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.subreddit.Flair
import ml.docilealligator.infinityforreddit.utils.TitleSuggestionUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import okhttp3.ResponseBody
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Call
import retrofit2.Retrofit

class PostLinkActivity : BaseActivity(),
    FlairBottomSheetFragment.FlairSelectionCallback,
    AccountChooserBottomSheetFragment.AccountChooserListener {

    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_LINK = "EL"
        const val EXTRA_TITLE = "ET"
    }

    @Inject
    @field:Named("no_oauth")
    lateinit var mRetrofit: Retrofit

    @Inject
    @field:Named("title_suggestion")
    lateinit var mTitleSuggestionRetrofit: Retrofit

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

    private lateinit var binding: ActivityPostLinkBinding
    private lateinit var form: PostForm
    private val titleApi by lazy(LazyThreadSafetyMode.NONE) {
        mTitleSuggestionRetrofit.create(TitleSuggestion::class.java)
    }
    private var titleCall: Call<ResponseBody>? = null
    private var titleJob: Job? = null

    private fun suggestTitle() {
        Toast.makeText(this, R.string.please_wait, Toast.LENGTH_SHORT).show()
        val link = binding.postLinkEditTextPostLinkActivity.text.toString().trim()
        val url = if (URLUtil.isHttpsUrl(link) || URLUtil.isHttpUrl(link)) link else "https://$link"
        val oEmbed = TitleSuggestionUtils.youTubeOEmbedUrl(url)
        titleJob?.cancel()
        titleCall?.cancel()
        val call = titleApi.get(oEmbed ?: url)
        titleCall = call
        titleJob = lifecycleScope.launch {
            val title = try {
                withContext(Dispatchers.IO) {
                    val response = call.execute()
                    response.errorBody()?.close()
                    // readTitle consumes and closes the bounded streaming response.
                    response.body()?.let { TitleSuggestionUtils.readTitle(it, oEmbed != null) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (isFinishing || call.isCanceled) return@launch
            titleCall = null
            if (title != null) {
                binding.postTitleEditTextPostLinkActivity.setText(title)
            } else {
                Toast.makeText(this@PostLinkActivity, R.string.suggest_title_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityPostLinkBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyCustomTheme()
        setSupportActionBar(binding.toolbarPostLinkActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutPostLinkActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                view.setPadding(0, 0, 0, bars.bottom)
                setMargins(binding.toolbarPostLinkActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.linearLayoutPostLinkActivity.setPadding(bars.left, 0, bars.right, 0)
                WindowInsetsCompat.CONSUMED
            }
        }

        form = PostForm(
            this, mRedditDataRoomDatabase, mRetrofit, mOauthRetrofit,
            R.id.action_send_post_link_activity, binding.root,
            binding.accountIconGifImageViewPostLinkActivity, binding.accountNameTextViewPostLinkActivity,
            binding.subredditIconGifImageViewPostLinkActivity, binding.subredditNameTextViewPostLinkActivity,
            binding.flairCustomTextViewPostLinkActivity,
            binding.spoilerCustomTextViewPostLinkActivity, binding.nsfwCustomTextViewPostLinkActivity,
        )
        form.initialize(savedInstanceState, intent.getStringExtra(EXTRA_SUBREDDIT_NAME), prefixUserFlair = false)
        if (savedInstanceState == null) {
            intent.getStringExtra(EXTRA_LINK)?.let { binding.postLinkEditTextPostLinkActivity.setText(it) }
            intent.getStringExtra(EXTRA_TITLE)?.let { binding.postTitleEditTextPostLinkActivity.setText(it) }
        }
        binding.suggestTitleButtonPostLinkActivity.setOnClickListener { suggestTitle() }
        configureEditor()
        EventBus.getDefault().register(this)
    }

    private fun configureEditor() {
        binding.accountLinearLayoutPostLinkActivity.setOnClickListener {
            AccountChooserBottomSheetFragment().show(supportFragmentManager, null)
        }
        binding.subredditRelativeLayoutPostLinkActivity.setOnClickListener { form.pickSubreddit() }
        binding.rulesButtonPostLinkActivity.setOnClickListener { form.showRules() }
        binding.receivePostReplyNotificationsLinearLayoutPostLinkActivity.setOnClickListener {
            binding.receivePostReplyNotificationsSwitchMaterialPostLinkActivity.performClick()
        }

        val markdownBar = binding.markdownBottomBarRecyclerViewPostLinkActivity
        markdownBar.layoutManager = LinearLayoutManagerBugFixed(this, LinearLayoutManager.HORIZONTAL, true)
            .setStackFromEndAndReturnCurrentObject()
        markdownBar.adapter = MarkdownBottomBarRecyclerViewAdapter(
            mCustomThemeWrapper, object : MarkdownBottomBarRecyclerViewAdapter.ItemClickListener {
                override fun onClick(item: Int) {
                    MarkdownBottomBarRecyclerViewAdapter.bindEditTextWithItemClickListener(
                        this@PostLinkActivity, binding.postContentEditTextPostLinkActivity, item,
                    )
                }

                override fun onUploadImage() = Unit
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
        !binding.postTitleEditTextPostLinkActivity.text.isNullOrEmpty() ||
            !binding.postContentEditTextPostLinkActivity.text.isNullOrEmpty() ||
            !binding.postLinkEditTextPostLinkActivity.text.isNullOrEmpty()

    private fun confirmExit(title: Int, message: Int) {
        MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.discard_dialog_button) { _, _ -> finish() }
            .setNegativeButton(R.string.no, null)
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
            binding.appbarLayoutPostLinkActivity, null, binding.toolbarPostLinkActivity,
        )
        binding.accountNameTextViewPostLinkActivity.setTextColor(primary)
        binding.subredditNameTextViewPostLinkActivity.setTextColor(secondary)
        binding.rulesButtonPostLinkActivity.setTextColor(theme.buttonTextColor)
        binding.rulesButtonPostLinkActivity.setBackgroundColor(theme.colorPrimaryLightTheme)
        binding.receivePostReplyNotificationsTextViewPostLinkActivity.setTextColor(primary)
        binding.divider1PostLinkActivity.setDividerColor(theme.dividerColor)
        binding.divider2PostLinkActivity.setDividerColor(theme.dividerColor)
        binding.flairCustomTextViewPostLinkActivity.setTextColor(primary)
        binding.postTitleEditTextPostLinkActivity.setTextColor(primary)
        binding.postTitleEditTextPostLinkActivity.setHintTextColor(secondary)
        binding.postContentEditTextPostLinkActivity.setTextColor(primary)
        binding.postContentEditTextPostLinkActivity.setHintTextColor(secondary)
        binding.suggestTitleButtonPostLinkActivity.setBackgroundColor(theme.colorPrimaryLightTheme)
        binding.suggestTitleButtonPostLinkActivity.setTextColor(theme.buttonTextColor)
        binding.postLinkEditTextPostLinkActivity.setTextColor(primary)
        binding.postLinkEditTextPostLinkActivity.setHintTextColor(secondary)
        typeface?.let {
            binding.subredditNameTextViewPostLinkActivity.typeface = it
            binding.rulesButtonPostLinkActivity.typeface = it
            binding.receivePostReplyNotificationsTextViewPostLinkActivity.typeface = it
            binding.flairCustomTextViewPostLinkActivity.typeface = it
            binding.spoilerCustomTextViewPostLinkActivity.typeface = it
            binding.nsfwCustomTextViewPostLinkActivity.typeface = it
            binding.postTitleEditTextPostLinkActivity.typeface = it
            binding.suggestTitleButtonPostLinkActivity.typeface = it
        }
        contentTypeface?.let {
            binding.postContentEditTextPostLinkActivity.typeface = it
            binding.postLinkEditTextPostLinkActivity.typeface = it
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.post_link_activity, menu)
        applyMenuItemTheme(menu)
        form.bindMenu(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> triggerBackPress()
            R.id.action_send_post_link_activity -> submitPost()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    private fun submitPost() {
        form.submit(
            binding.postTitleEditTextPostLinkActivity.text?.toString().orEmpty(),
            binding.postContentEditTextPostLinkActivity.text?.toString().orEmpty(),
            binding.receivePostReplyNotificationsSwitchMaterialPostLinkActivity.isChecked,
            PostForm.Attachment.Link(binding.postLinkEditTextPostLinkActivity.text?.toString().orEmpty()),
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        form.save(outState)
    }

    override fun flairSelected(flair: Flair) = form.selectFlair(flair)
    override fun onAccountSelected(account: Account) = form.selectAccount(account)

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitLinkPostEvent(event: SubmitTextOrLinkPostEvent) {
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
        titleJob?.cancel()
        titleCall?.cancel()
        binding.markdownBottomBarRecyclerViewPostLinkActivity.adapter = null
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, null)
        form.dispose()
        super.onDestroy()
    }
}
