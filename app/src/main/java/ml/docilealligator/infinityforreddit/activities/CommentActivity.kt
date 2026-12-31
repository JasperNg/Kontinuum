package ml.docilealligator.infinityforreddit.activities

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.text.Spanned
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.content.FileProvider
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.giphy.sdk.core.models.Media
import com.giphy.sdk.ui.GPHContentType
import com.giphy.sdk.ui.Giphy
import com.giphy.sdk.ui.views.GiphyDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import java.io.File
import java.io.IOException
import java.util.ArrayList
import java.util.concurrent.Executor
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Named
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.adapters.MarkdownBottomBarRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.bottomsheetfragments.AccountChooserBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CopyTextBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.GiphyGifInfoBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UploadedImagesBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityCommentBinding
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.emote.EmotePlugin
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifPlugin
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.network.AnyAccountAccessTokenAuthenticator
import ml.docilealligator.infinityforreddit.repositories.CommentActivityRepository
import ml.docilealligator.infinityforreddit.thing.GiphyGif
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.CameraCapturePermissionHelper
import ml.docilealligator.infinityforreddit.utils.MediaUploadException
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.UploadImageUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.viewmodels.CommentActivityViewModel
import ml.docilealligator.infinityforreddit.viewmodels.SendCommentResult
import okhttp3.ConnectionPool
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

class CommentActivity : BaseActivity(),
    UploadImageEnabledActivity,
    AccountChooserBottomSheetFragment.AccountChooserListener,
    GiphyDialogFragment.GifSelectionListener {

    companion object {
        const val EXTRA_COMMENT_PARENT_AUTHOR_KEY = "ECPAK"
        const val EXTRA_COMMENT_PARENT_TITLE_KEY = "ECPTK"
        const val EXTRA_COMMENT_PARENT_BODY_KEY = "ECPBK"
        const val EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY = "ECPBMK"
        const val EXTRA_PARENT_FULLNAME_KEY = "EPFK"
        const val EXTRA_PARENT_DEPTH_KEY = "EPDK"
        const val EXTRA_PARENT_POSITION_KEY = "EPPK"
        const val EXTRA_SUBREDDIT_NAME_KEY = "ESNK"
        const val EXTRA_IS_REPLYING_KEY = "EIRK"
        const val RETURN_EXTRA_COMMENT_DATA_KEY = "RECDK"
        const val WRITE_COMMENT_REQUEST_CODE = 1
        private const val SELECTED_ACCOUNT_STATE = "SAS"
        private const val UPLOADED_IMAGES_STATE = "UIS"
        private const val GIPHY_GIF_STATE = "GGS"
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

    lateinit var commentActivityViewModel: CommentActivityViewModel
    private lateinit var binding: ActivityCommentBinding
    private lateinit var imageEditor: InlineImageEditor
    private val previewLauncher = registerForActivityResult(StartActivityForResult()) {
        if (it.resultCode == RESULT_OK) sendComment()
    }
    private lateinit var parentFullname: String
    private var parentDepth = 0
    private var parentPosition = 0
    private var isReplying = false
    private var selectedAccount: Account? = null
    private var giphyGif: GiphyGif? = null
    private var sendItem: MenuItem? = null
    private var sendingSnackbar: Snackbar? = null
    private var isSubmitting = false
    private var emotePlugin: EmotePlugin? = null
    private var imageAndGifEntry: ImageAndGifEntry? = null
    // The comment face repository holds its listener weakly.
    private var parentCommentFaces: CommentFaces? = null
    private val keyboardHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityCommentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val fullname = intent.getStringExtra(EXTRA_PARENT_FULLNAME_KEY)
        if (fullname.isNullOrBlank() || accountName == Account.ANONYMOUS_ACCOUNT) {
            finish()
            return
        }
        parentFullname = fullname
        isReplying = intent.getBooleanExtra(EXTRA_IS_REPLYING_KEY, false)
        parentDepth = intent.getIntExtra(EXTRA_PARENT_DEPTH_KEY, 0)
        parentPosition = intent.getIntExtra(EXTRA_PARENT_POSITION_KEY, 0)
        applyCustomTheme()
        if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.commentAppbarLayout)
        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                view.setPadding(0, 0, 0, bars.bottom)
                setMargins(binding.commentToolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.linearLayoutCommentActivity.setPadding(bars.left, 0, bars.right, 0)
                WindowInsetsCompat.CONSUMED
            }
        }
        if (isReplying) binding.commentToolbar.setTitle(R.string.comment_activity_label_is_replying)
        setSupportActionBar(binding.commentToolbar)
        showParent()
        imageEditor = InlineImageEditor(
            this, binding.commentCommentEditText, binding.root, mOauthRetrofit, mUploadMediaRetrofit,
            savedInstanceState?.let {
                BundleCompat.getParcelableArrayList(it, UPLOADED_IMAGES_STATE, UploadedImage::class.java)
            } ?: arrayListOf(),
            savedInstanceState?.let { BundleCompat.getParcelable(it, CAPTURED_IMAGE_URI_STATE, Uri::class.java) },
        )
        giphyGif = savedInstanceState?.let {
            BundleCompat.getParcelable(it, GIPHY_GIF_STATE, GiphyGif::class.java)
        }
        val restoredAccount = savedInstanceState?.let {
            BundleCompat.getParcelable(it, SELECTED_ACCOUNT_STATE, Account::class.java)
        }
        if (restoredAccount != null) onAccountSelected(restoredAccount) else loadCurrentAccount()

        configureEditor()
        Giphy.configure(this, APIUtils.getGiphyApiKey(this))
        observeSubmission(savedInstanceState == null)
        EventBus.getDefault().register(this)
    }

    private fun showParent() {
        val author = intent.getStringExtra(EXTRA_COMMENT_PARENT_AUTHOR_KEY)
        if (!author.isNullOrEmpty()) {
            val showPrefix = mSharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_USER_PREFIX, false)
            binding.commentParentAuthorTextView.apply {
                visibility = View.VISIBLE
                text = if (showPrefix) "u/$author" else author
                if (author != "[deleted]") {
                    setOnLongClickListener {
                        copyText(author)
                        true
                    }
                }
            }
        }
        val title = intent.getStringExtra(EXTRA_COMMENT_PARENT_TITLE_KEY)
        if (!title.isNullOrEmpty()) {
            binding.commentParentTitleTextView.apply {
                visibility = View.VISIBLE
                text = title
                setOnLongClickListener {
                    Utils.hideKeyboard(this@CommentActivity)
                    CopyTextBottomSheetFragment.show(supportFragmentManager, title, null)
                    true
                }
            }
        }
        val markdown = intent.getStringExtra(EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY)
        if (!markdown.isNullOrEmpty()) renderParentMarkdown(markdown)
    }

    private fun renderParentMarkdown(markdown: String) {
        val raw = intent.getStringExtra(EXTRA_COMMENT_PARENT_BODY_KEY)
        val subreddit = intent.getStringExtra(EXTRA_SUBREDDIT_NAME_KEY)
        val color = if (isReplying) mCustomThemeWrapper.commentColor else mCustomThemeWrapper.postContentColor
        fun copyBody() {
            Utils.hideKeyboard(this)
            CopyTextBottomSheetFragment.show(supportFragmentManager, raw, markdown)
        }

        val plugin = object : AbstractMarkwonPlugin() {
            override fun beforeSetText(textView: TextView, markdown: Spanned) {
                contentTypeface?.let { textView.typeface = it }
                textView.setTextColor(color)
                textView.setOnLongClickListener {
                    if (textView.selectionStart == -1 && textView.selectionEnd == -1) copyBody()
                    true
                }
            }

            override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                builder.linkResolver { _, link ->
                    startActivity(Intent(this@CommentActivity, LinkResolverActivity::class.java).setData(Uri.parse(link)))
                }
            }

            override fun configureTheme(builder: MarkwonTheme.Builder) {
                builder.linkColor(mCustomThemeWrapper.linkColor)
            }
        }
        val mediaType = SharedPreferencesUtils.EMBEDDED_MEDIA_ALL
        // As in the original reply composer, parent previews do not open another viewer.
        val emotes = EmotePlugin.create(this, mediaType) { }
        emotePlugin = emotes
        val images = ImageAndGifEntry(this, Glide.with(this), mediaType) { _, _, _, _ -> }
        imageAndGifEntry = images
        val context = if (isReplying) CommentFaceContext.COMMENT else CommentFaceContext.POST
        val faces = CommentFaces.create(this, mediaType)
        parentCommentFaces = faces
        faces.prefetch(subreddit)
        val processor = EmoteCloseBracketInlineProcessor()
        val markwon = MarkdownUtils.createFullRedditMarkwon(
            this, plugin, processor, emotes, faces.plugin, ImageAndGifPlugin(), color, color or Color.BLACK, null,
        )
        val adapter = MarkdownUtils.createCustomTablesAndImagesAdapter(this, images)
        adapter.setOnLongClickListener {
            copyBody()
            true
        }
        binding.commentContentMarkdownView.apply {
            visibility = View.VISIBLE
            isNestedScrollingEnabled = false
            layoutManager = LinearLayoutManagerBugFixed(this@CommentActivity)
            this.adapter = adapter
        }
        fun render() {
            processor.setCommentFaceLookup(faces.lookup(subreddit, context))
            adapter.setMarkdown(markwon, markdown)
            adapter.notifyDataSetChanged()
        }
        render()
        faces.observe(this) { loaded ->
            if (loaded.equals(subreddit, ignoreCase = true) && CommentFaces.mayContainFace(markdown)) render()
        }
    }

    private fun configureEditor() {
        val bar = binding.commentMarkdownBottomBarRecyclerView
        bar.layoutManager = LinearLayoutManagerBugFixed(this, LinearLayoutManager.HORIZONTAL, true)
            .setStackFromEndAndReturnCurrentObject()
        bar.adapter = MarkdownBottomBarRecyclerViewAdapter(
            mCustomThemeWrapper, true, true,
            object : MarkdownBottomBarRecyclerViewAdapter.ItemClickListener {
                override fun onClick(item: Int) {
                    MarkdownBottomBarRecyclerViewAdapter.bindEditTextWithItemClickListener(
                        this@CommentActivity, binding.commentCommentEditText, item,
                    )
                }

                override fun onUploadImage() = imageEditor.showImages()

                override fun onSelectGiphyGif() {
                    GiphyGifInfoBottomSheetFragment().show(supportFragmentManager, null)
                }
            },
        )
        binding.commentAccountLinearLayout.setOnClickListener {
            AccountChooserBottomSheetFragment().show(supportFragmentManager, null)
        }
        binding.commentCommentEditText.requestFocus()
        Utils.showKeyboard(this, keyboardHandler, binding.commentCommentEditText)
        onBackPressedDispatcher.addCallback(this) {
            when {
                isSubmitting -> confirmExit(R.string.exit_when_submit, R.string.exit_when_edit_comment_detail, false)
                binding.commentCommentEditText.text.isNullOrEmpty() -> {
                    commentActivityViewModel.deleteCommentDraft(parentFullname) {
                        if (!isDestroyed) {
                            isEnabled = false
                            triggerBackPress()
                        }
                    }
                }
                else -> confirmExit(R.string.save_comment_draft, R.string.save_comment_draft_detail, true)
            }
        }
    }

    private fun loadCurrentAccount() {
        lifecycleScope.launch {
            val account = try {
                withContext(Dispatchers.IO) { mRedditDataRoomDatabase.accountDao().getCurrentAccount() }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (account != null && selectedAccount == null && !isFinishing) onAccountSelected(account)
        }
    }

    override fun onAccountSelected(account: Account) {
        selectedAccount = account
        val glide = Glide.with(this)
        glide.load(account.profileImageUrl)
            .transform(RoundedCornersTransformation(72, 0))
            .error(glide.load(R.drawable.subreddit_default_icon).transform(RoundedCornersTransformation(72, 0)))
            .into(binding.commentAccountIconGifImageView)
        binding.commentAccountNameTextView.text = account.accountName
    }

    private fun observeSubmission(loadDraft: Boolean) {
        val factory = CommentActivityViewModel.provideFactory(
            CommentActivityRepository(mRedditDataRoomDatabase.commentDraftDao()), mExecutor, applicationContext,
        )
        commentActivityViewModel = ViewModelProvider(this, factory)[CommentActivityViewModel::class.java]
        // Sending and its one-shot result belong to the ViewModel across rotations.
        commentActivityViewModel.isSubmitting.observe(this) { submitting ->
            isSubmitting = submitting == true
            updateSendItem()
            if (isSubmitting) {
                sendingSnackbar = Snackbar.make(binding.root, R.string.sending_comment, Snackbar.LENGTH_INDEFINITE)
                sendingSnackbar?.show()
            } else {
                sendingSnackbar?.dismiss()
                sendingSnackbar = null
            }
        }
        commentActivityViewModel.sendResult.observe(this) { result ->
            when (result) {
                is SendCommentResult.Success -> {
                    Toast.makeText(this, R.string.send_comment_success, Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK, Intent().apply {
                        putExtra(RETURN_EXTRA_COMMENT_DATA_KEY, result.comment)
                        putExtra(EXTRA_PARENT_FULLNAME_KEY, parentFullname)
                        if (isReplying) putExtra(EXTRA_PARENT_POSITION_KEY, parentPosition)
                    })
                    commentActivityViewModel.deleteCommentDraft(parentFullname) { finish() }
                }
                is SendCommentResult.Failure -> {
                    val message = result.message?.takeIf { it.isNotEmpty() } ?: getString(R.string.send_comment_failed)
                    Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
                }
            }
        }
        if (loadDraft) {
            commentActivityViewModel.getCommentDraft(parentFullname).observe(this) { draft ->
                if (draft != null) binding.commentCommentEditText.setText(draft.content)
            }
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.comment_activity, menu)
        applyMenuItemTheme(menu)
        sendItem = menu.findItem(R.id.action_send_comment_activity)
        updateSendItem()
        return true
    }

    private fun updateSendItem() {
        sendItem?.isEnabled = !isSubmitting
        sendItem?.icon?.alpha = if (isSubmitting) 130 else 255
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            android.R.id.home -> triggerBackPress()
            R.id.action_preview_comment_activity -> {
                val preview = Intent(this, FullMarkdownActivity::class.java).apply {
                    putExtra(FullMarkdownActivity.EXTRA_MARKDOWN, binding.commentCommentEditText.text.toString())
                    putExtra(FullMarkdownActivity.EXTRA_SUBMIT, true)
                    putExtra(FullMarkdownActivity.EXTRA_SUBREDDIT_NAME, intent.getStringExtra(EXTRA_SUBREDDIT_NAME_KEY))
                }
                previewLauncher.launch(preview)
            }
            R.id.action_send_comment_activity -> sendComment()
            else -> return super.onOptionsItemSelected(item)
        }
        return true
    }

    fun sendComment() {
        if (isSubmitting || !::commentActivityViewModel.isInitialized) return
        val markdown = binding.commentCommentEditText.text?.toString().orEmpty()
        if (markdown.isEmpty()) {
            Snackbar.make(binding.root, R.string.comment_content_required, Snackbar.LENGTH_SHORT).show()
            return
        }
        val account = selectedAccount
        if (account == null) {
            Snackbar.make(binding.root, R.string.account_not_loaded_yet, Snackbar.LENGTH_SHORT).show()
            return
        }
        val authenticator = AnyAccountAccessTokenAuthenticator(
            APIUtils.getClientId(applicationContext), mRetrofit, mRedditDataRoomDatabase,
            account, mCurrentAccountSharedPreferences,
        )
        val client = NetworkModule.clientBuilder()
            .authenticator(authenticator)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(0, 1, TimeUnit.NANOSECONDS))
            .build()
        commentActivityViewModel.sendComment(
            mOauthRetrofit.newBuilder().client(client).build(), account, markdown, parentFullname,
            parentDepth, imageEditor.images.toList(), giphyGif,
        )
    }

    private fun confirmExit(title: Int, message: Int, canSaveDraft: Boolean) {
        MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.yes) { _, _ ->
                if (canSaveDraft) {
                    val content = binding.commentCommentEditText.text.toString()
                    commentActivityViewModel.saveCommentDraft(parentFullname, content) { finish() }
                } else {
                    finish()
                }
            }
            .setNegativeButton(R.string.no) { _, _ -> if (canSaveDraft) finish() }
            .setNeutralButton(R.string.cancel, null)
            .show()
    }

    override fun uploadImage() = imageEditor.pick()
    override fun captureImage() = imageEditor.capture()
    override fun insertImageUrl(uploadedImage: UploadedImage) = imageEditor.insert(uploadedImage.imageUrlOrKey)

    override fun didSearchTerm(term: String) = Unit

    override fun onGifSelected(media: Media, searchTerm: String?, selectedContentType: GPHContentType) {
        val gif = GiphyGif(media.id, true)
        giphyGif = gif
        imageEditor.insert(gif.id, "gif")
    }

    override fun onDismissed(selectedContentType: GPHContentType) = Unit

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!::imageEditor.isInitialized) return
        outState.putParcelable(SELECTED_ACCOUNT_STATE, selectedAccount)
        outState.putParcelableArrayList(UPLOADED_IMAGES_STATE, imageEditor.images)
        outState.putParcelable(GIPHY_GIF_STATE, giphyGif)
        outState.putParcelable(CAPTURED_IMAGE_URI_STATE, imageEditor.captureUri)
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onChangeNetworkStatusEvent(event: ChangeNetworkStatusEvent) {
        val mode = mSharedPreferences.getString(
            SharedPreferencesUtils.DATA_SAVING_MODE, SharedPreferencesUtils.DATA_SAVING_MODE_OFF,
        )
        if (mode == SharedPreferencesUtils.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA) {
            val cellular = event.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR
            emotePlugin?.setDataSavingMode(cellular)
            imageAndGifEntry?.setDataSavingMode(cellular)
        }
    }

    override fun applyCustomTheme() {
        val theme = mCustomThemeWrapper
        binding.root.setBackgroundColor(theme.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.commentAppbarLayout, null, binding.commentToolbar,
        )
        binding.commentParentTitleTextView.setTextColor(theme.postTitleColor)
        binding.commentDivider.setBackgroundColor(theme.dividerColor)
        binding.commentCommentEditText.setTextColor(theme.commentColor)
        binding.commentCommentEditText.setHintTextColor(theme.secondaryTextColor)
        binding.commentAccountNameTextView.setTextColor(theme.primaryTextColor)
        binding.commentParentAuthorTextView.setTextColor(theme.username)
        typeface?.let {
            binding.commentCommentEditText.typeface = it
            binding.commentParentAuthorTextView.typeface = it
        }
        titleTypeface?.let { binding.commentParentTitleTextView.typeface = it }
    }

    override fun onPause() {
        super.onPause()
        Utils.hideKeyboard(this)
    }

    override fun onDestroy() {
        val bus = EventBus.getDefault()
        if (bus.isRegistered(this)) bus.unregister(this)
        keyboardHandler.removeCallbacksAndMessages(null)
        sendingSnackbar?.dismiss()
        sendItem = null
        binding.commentContentMarkdownView.adapter = null
        binding.commentMarkdownBottomBarRecyclerView.adapter = null
        ViewCompat.setOnApplyWindowInsetsListener(binding.root, null)
        super.onDestroy()
    }
}

/** Camera output belongs to this editor until the result is handed to the upload coroutine. */
internal class InlineImageEditor(
    private val activity: BaseActivity,
    private val editor: EditText,
    private val root: View,
    private val oauth: Retrofit,
    private val uploadMedia: Retrofit,
    val images: ArrayList<UploadedImage>,
    initialCapture: Uri?,
) {
    var captureUri = initialCapture
        private set
    private val picker = activity.registerForActivityResult(StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) upload(it.data?.data)
    }
    private val cameraLauncher = activity.registerForActivityResult(StartActivityForResult()) {
        onCaptureResult(it.resultCode == Activity.RESULT_OK)
    }
    private var preparingCapture = false
    private val camera = CameraCapturePermissionHelper(
        activity, ::launchCamera, { toast(R.string.camera_permission_required_capture) },
    )

    fun showImages() {
        Utils.hideKeyboard(activity)
        UploadedImagesBottomSheetFragment().apply {
            arguments = Bundle().apply {
                putParcelableArrayList(UploadedImagesBottomSheetFragment.EXTRA_UPLOADED_IMAGES, images)
            }
        }.show(activity.supportFragmentManager, null)
    }

    fun pick() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
        val chooser = Intent.createChooser(intent, activity.getString(R.string.select_from_gallery))
        picker.launch(chooser)
    }

    fun capture() = camera.launch()

    private fun launchCamera() {
        if (preparingCapture || captureUri != null) return
        preparingCapture = true
        activity.lifecycleScope.launch {
            var file: File? = null
            try {
                val uri = withContext(Dispatchers.IO) {
                    val directory = activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                        ?: throw IOException("Pictures directory unavailable")
                    val output = File.createTempFile("captured_image", ".jpg", directory)
                    file = output
                    FileProvider.getUriForFile(activity, activity.packageName + ".provider", output)
                }
                if (activity.isFinishing || activity.supportFragmentManager.isStateSaved) return@launch
                val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    putExtra(MediaStore.EXTRA_OUTPUT, uri)
                    addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                cameraLauncher.launch(intent)
                captureUri = uri
                file = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: ActivityNotFoundException) {
                toast(R.string.no_camera_available)
            } catch (_: SecurityException) {
                toast(R.string.camera_permission_required_capture)
            } catch (_: IOException) {
                toast(R.string.error_creating_temp_file)
            } catch (_: IllegalArgumentException) {
                toast(R.string.error_creating_temp_file)
            } finally {
                preparingCapture = false
                // Covers cancellation while returning from IO and failed camera launches.
                file?.let { output ->
                    withContext(NonCancellable + Dispatchers.IO) {
                        try {
                            output.delete()
                        } catch (_: SecurityException) {
                            // The directory can become inaccessible after removable storage is ejected.
                        }
                    }
                }
            }
        }
    }

    private fun onCaptureResult(success: Boolean) {
        val uri = captureUri
        captureUri = null
        if (success) {
            upload(uri, captured = true)
        } else if (uri != null) {
            activity.lifecycleScope.launch {
                withContext(NonCancellable + Dispatchers.IO) {
                    Utils.deleteCapturedImageFileQuietly(activity.applicationContext, uri)
                }
            }
        }
    }

    private fun upload(uri: Uri?, captured: Boolean = false) {
        if (uri == null || uri == Uri.EMPTY) {
            toast(R.string.error_getting_image, Toast.LENGTH_LONG)
            return
        }
        toast(R.string.uploading_image)
        val app = activity.applicationContext
        val token = activity.accessToken
        activity.lifecycleScope.launch {
            val image = try {
                withContext(Dispatchers.IO) {
                    val key = UploadImageUtils.uploadImage(
                        oauth, uploadMedia, app.contentResolver, token, uri, getImageKey = true,
                    )
                    UploadedImage(Utils.getFileName(app, uri) ?: key, key)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val message = if (e is MediaUploadException) {
                    R.string.upload_image_failed
                } else {
                    R.string.error_processing_image
                }
                toast(message, Toast.LENGTH_LONG)
                return@launch
            } finally {
                if (captured) {
                    withContext(NonCancellable + Dispatchers.IO) {
                        Utils.deleteCapturedImageFileQuietly(app, uri)
                    }
                }
            }
            if (activity.isFinishing || activity.isDestroyed) return@launch
            images.add(image)
            insert(image.imageUrlOrKey)
            Snackbar.make(root, R.string.upload_image_success, Snackbar.LENGTH_LONG).show()
        }
    }

    fun insert(key: String, alt: String = "") {
        val text = editor.text ?: return
        val start = editor.selectionStart.coerceIn(0, text.length)
        val end = editor.selectionEnd.coerceIn(0, text.length)
        val first = minOf(start, end)
        val prefix = if (first > 0 && text[first - 1] != '\n') "\n" else ""
        text.replace(first, maxOf(start, end), "$prefix![$alt]($key)\n")
    }

    private fun toast(message: Int, duration: Int = Toast.LENGTH_SHORT) {
        Toast.makeText(activity, message, duration).show()
    }
}
