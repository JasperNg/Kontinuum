package ml.docilealligator.infinityforreddit.activities

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.PersistableBundle
import android.provider.MediaStore
import android.view.View
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.io.IOException
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.adapters.MarkdownBottomBarRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.asynctasks.requestOrNull
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityPostImageBinding
import ml.docilealligator.infinityforreddit.events.SubmitImagePostEvent
import ml.docilealligator.infinityforreddit.events.SubmitVideoOrGifPostEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.services.SubmitPostService
import ml.docilealligator.infinityforreddit.utils.CameraCapturePermissionHelper
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

class PostImageActivity : PostSubmissionActivity(
    R.menu.post_image_activity, R.id.action_send_post_image_activity,
) {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        private const val IMAGE_URI_STATE = "IUS"
        private const val CAPTURE_URI_STATE = "CIUS"
        private const val GIF_STATE = "isGif"
    }

    @Inject @field:Named("no_oauth")
    public override lateinit var mRetrofit: Retrofit

    @Inject @field:Named("oauth")
    public override lateinit var mOauthRetrofit: Retrofit

    @Inject @field:Named("upload_media")
    lateinit var mUploadMediaRetrofit: Retrofit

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

    private lateinit var binding: ActivityPostImageBinding
    private lateinit var picker: PostImagePicker
    private var imageUri: Uri? = null
    private var isGif = false

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityPostImageBinding.inflate(layoutInflater)
        bindForm(
            Form(
                root = binding.root,
                appBar = binding.appbarLayoutPostImageActivity,
                toolbar = binding.toolbarPostImageActivity,
                content = binding.linearLayoutPostImageActivity,
                accountRow = binding.accountLinearLayoutPostImageActivity,
                accountIcon = binding.accountIconGifImageViewPostImageActivity,
                accountLabel = binding.accountNameTextViewPostImageActivity,
                destinationRow = binding.subredditRelativeLayoutPostImageActivity,
                destinationIcon = binding.subredditIconGifImageViewPostImageActivity,
                destinationLabel = binding.subredditNameTextViewPostImageActivity,
                rules = binding.rulesButtonPostImageActivity,
                flair = binding.flairCustomTextViewPostImageActivity,
                spoiler = binding.spoilerCustomTextViewPostImageActivity,
                nsfw = binding.nsfwCustomTextViewPostImageActivity,
                repliesRow = binding.receivePostReplyNotificationsLinearLayoutPostImageActivity,
                repliesLabel = binding.receivePostReplyNotificationsTextViewPostImageActivity,
                replies = binding.receivePostReplyNotificationsSwitchMaterialPostImageActivity,
                title = binding.postTitleEditTextPostImageActivity,
            ),
            savedInstanceState,
            initialSubreddit = intent.getStringExtra(EXTRA_SUBREDDIT_NAME),
        )
        picker = PostImagePicker(this, { message(it) }) { uri, _ -> showImage(uri) }
        picker.pendingCapture = savedInstanceState?.getString(CAPTURE_URI_STATE)?.let(Uri::parse)
        isGif = savedInstanceState?.getBoolean(GIF_STATE) == true
        val initial = if (savedInstanceState == null) {
            intent.data
        } else {
            savedInstanceState.getString(IMAGE_URI_STATE)?.let(Uri::parse)
        }
        initial?.takeUnless { it == Uri.EMPTY }?.let(::showImage)

        binding.captureFabPostImageActivity.setOnClickListener { picker.capture() }
        binding.selectFromLibraryFabPostImageActivity.setOnClickListener { picker.select() }
        binding.selectAgainTextViewPostImageActivity.setOnClickListener {
            if (busy) return@setOnClickListener
            imageUri = null
            binding.selectAgainTextViewPostImageActivity.visibility = View.GONE
            glide.clear(binding.imageViewPostImageActivity)
            binding.imageViewPostImageActivity.visibility = View.GONE
            binding.selectImageConstraintLayoutPostImageActivity.visibility = View.VISIBLE
        }
        bindMarkdownBar(binding.markdownBottomBarRecyclerViewPostImageActivity, binding.postContentEditTextPostImageActivity)
    }

    override fun applyCustomTheme() {
        super.applyCustomTheme()
        val theme = mCustomThemeWrapper
        styleContent(binding.postContentEditTextPostImageActivity)
        binding.divider1PostImageActivity.setDividerColor(theme.dividerColor)
        binding.divider2PostImageActivity.setDividerColor(theme.dividerColor)
        applyFABTheme(binding.captureFabPostImageActivity)
        applyFABTheme(binding.selectFromLibraryFabPostImageActivity)
        binding.selectAgainTextViewPostImageActivity.setTextColor(theme.colorAccent)
        typeface?.let { binding.selectAgainTextViewPostImageActivity.typeface = it }
    }

    private fun showImage(uri: Uri) {
        imageUri = uri
        binding.selectImageConstraintLayoutPostImageActivity.visibility = View.GONE
        binding.imageViewPostImageActivity.visibility = View.VISIBLE
        binding.selectAgainTextViewPostImageActivity.visibility = View.VISIBLE
        glide.load(uri).into(binding.imageViewPostImageActivity)
    }

    override fun hasDraftContent() =
        imageUri != null || !binding.postContentEditTextPostImageActivity.text.isNullOrEmpty()

    override fun submit(name: String, title: String, extras: PersistableBundle) {
        val uri = imageUri ?: return message(R.string.select_an_image)
        val content = binding.postContentEditTextPostImageActivity.text?.toString().orEmpty()
        extras.putPostFields(title, content)
        extras.putString(SubmitPostService.EXTRA_MEDIA_URI, uri.toString())

        setPreparingSubmission(true)
        lifecycleScope.launch {
            val gif = try {
                withContext(Dispatchers.IO) {
                    contentResolver.getType(uri)?.contains("gif", ignoreCase = true) == true ||
                        uri.toString().endsWith(".gif", ignoreCase = true)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                setPreparingSubmission(false)
                return@launch message(R.string.error_getting_image)
            }
            if (isFinishing) return@launch
            isGif = gif
            extras.putInt(
                SubmitPostService.EXTRA_POST_TYPE,
                if (gif) SubmitPostService.EXTRA_POST_TYPE_VIDEO else SubmitPostService.EXTRA_POST_TYPE_IMAGE,
            )
            schedule(extras, (title.length + content.length) * 2L)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(IMAGE_URI_STATE, imageUri?.toString())
        outState.putString(CAPTURE_URI_STATE, picker.pendingCapture?.toString())
        outState.putBoolean(GIF_STATE, isGif)
    }

    private fun openProfile() {
        startActivity(Intent(this, ViewUserDetailActivity::class.java).apply {
            putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, accountName)
        })
        finish()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitImagePostEvent(event: SubmitImagePostEvent) {
        if (!isGif && submissionFinished(event.postSuccess, event.errorMessage)) {
            imageUri?.let { deleteCaptures(listOf(it)) }
            openProfile()
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitGifPostEvent(event: SubmitVideoOrGifPostEvent) {
        val error = if (event.errorProcessingVideoOrGif) getString(R.string.error_processing_image) else event.errorMessage
        if (isGif && submissionFinished(event.postSuccess, error)) openProfile()
    }
}

/** Register all three launchers in a stable order before STARTED so Android can redeliver
 * results after recreation. Only a camera output created here belongs to the picker. */
internal class PostImagePicker(
    private val activity: BaseActivity,
    private val reportError: (Int) -> Unit,
    private val onImage: (Uri, captured: Boolean) -> Unit,
) {
    var pendingCapture: Uri? = null
    private var creatingOutput = false
    private val pick = activity.registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            if (uri == null || uri == Uri.EMPTY) reportError(R.string.error_getting_image)
            else onImage(uri, false)
        }
    }
    private val camera = activity.registerForActivityResult(StartActivityForResult()) { result ->
        val uri = pendingCapture
        pendingCapture = null
        if (result.resultCode != Activity.RESULT_OK) {
            uri?.let { activity.deleteCaptures(listOf(it)) }
        } else if (uri == null) {
            reportError(R.string.error_getting_image)
        } else {
            onImage(uri, true)
        }
    }
    private val permission = CameraCapturePermissionHelper(activity, ::createOutput) {
        reportError(R.string.camera_permission_required_capture)
    }

    fun capture() = permission.launch()

    fun select() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
        try {
            pick.launch(Intent.createChooser(intent, activity.getString(R.string.select_from_gallery)))
        } catch (_: ActivityNotFoundException) {
            reportError(R.string.error_getting_image)
        } catch (_: SecurityException) {
            reportError(R.string.error_getting_image)
        }
    }

    private fun createOutput() {
        if (creatingOutput || pendingCapture != null) return
        creatingOutput = true
        activity.lifecycleScope.launch {
            var output: File? = null
            try {
                val uri = withContext(Dispatchers.IO) {
                    val directory = activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                        ?: throw IOException("No pictures directory")
                    val file = File.createTempFile("captured_image", ".jpg", directory)
                    output = file
                    FileProvider.getUriForFile(activity, activity.packageName + ".provider", file)
                }
                if (activity.isFinishing || activity.isDestroyed) return@launch
                pendingCapture = uri
                camera.launch(Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    putExtra(MediaStore.EXTRA_OUTPUT, uri)
                    addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                })
                output = null // The camera result now owns the file.
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                pendingCapture = null
                reportError(when (e) {
                    is ActivityNotFoundException -> R.string.no_camera_available
                    is SecurityException -> R.string.camera_permission_required_capture
                    else -> R.string.error_creating_temp_file
                })
            } finally {
                creatingOutput = false
                output?.let { file ->
                    withContext(NonCancellable + Dispatchers.IO) { requestOrNull { file.delete() } }
                }
            }
        }
    }
}

internal fun BaseActivity.deleteCaptures(uris: List<Uri>) {
    val context = applicationContext
    lifecycleScope.launch {
        // Successful submission finishes the activity immediately. Finish this bounded cleanup.
        withContext(NonCancellable + Dispatchers.IO) {
            uris.forEach { Utils.deleteCapturedImageFileQuietly(context, it) }
        }
    }
}

internal fun BaseActivity.bindMarkdownBar(
    bar: RecyclerView,
    editor: EditText,
    upload: (() -> Unit)? = null,
) {
    bar.layoutManager = LinearLayoutManagerBugFixed(this, LinearLayoutManager.HORIZONTAL, true)
        .setStackFromEndAndReturnCurrentObject()
    bar.adapter = MarkdownBottomBarRecyclerViewAdapter(
        getCustomThemeWrapper(), upload != null, object : MarkdownBottomBarRecyclerViewAdapter.ItemClickListener {
            override fun onClick(item: Int) {
                MarkdownBottomBarRecyclerViewAdapter.bindEditTextWithItemClickListener(
                    this@bindMarkdownBar, editor, item,
                )
            }

            override fun onUploadImage() {
                upload?.invoke()
            }
        },
    )
}
