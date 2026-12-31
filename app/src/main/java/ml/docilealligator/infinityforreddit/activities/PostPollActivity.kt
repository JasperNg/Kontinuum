package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.os.BundleCompat
import androidx.lifecycle.lifecycleScope
import com.google.android.material.snackbar.Snackbar
import com.google.gson.Gson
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
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UploadedImagesBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityPostPollBinding
import ml.docilealligator.infinityforreddit.events.SubmitPollPostEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.markdown.RichTextJSONConverter
import ml.docilealligator.infinityforreddit.post.PollPayload
import ml.docilealligator.infinityforreddit.services.SubmitPostService
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import ml.docilealligator.infinityforreddit.utils.MediaUploadException
import ml.docilealligator.infinityforreddit.utils.UploadImageUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import org.json.JSONException
import retrofit2.Retrofit

class PostPollActivity : PostSubmissionActivity(
    R.menu.post_poll_activity, R.id.action_send_post_poll_activity,
), UploadImageEnabledActivity {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        private const val UPLOADED_IMAGES_STATE = "UIS"
        private const val CAPTURE_URI_STATE = "CIUS"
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

    private lateinit var binding: ActivityPostPollBinding
    private lateinit var picker: PostImagePicker
    private val uploadedImages = arrayListOf<UploadedImage>()
    private var pendingUploads = 0
    private val options by lazy(LazyThreadSafetyMode.NONE) {
        with(binding) {
            listOf(
                option1TextInputLayoutPostPollActivity to option1TextInputLayoutEditTextPostPollActivity,
                option2TextInputLayoutPostPollActivity to option2TextInputLayoutEditTextPostPollActivity,
                option3TextInputLayoutPostPollActivity to option3TextInputLayoutEditTextPostPollActivity,
                option4TextInputLayoutPostPollActivity to option4TextInputLayoutEditTextPostPollActivity,
                option5TextInputLayoutPostPollActivity to option5TextInputLayoutEditTextPostPollActivity,
                option6TextInputLayoutPostPollActivity to option6TextInputLayoutEditTextPostPollActivity,
            )
        }
    }
    private val preview = registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) submitPost()
    }

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityPostPollBinding.inflate(layoutInflater)
        bindForm(
            Form(
                root = binding.root,
                appBar = binding.appbarLayoutPostPollActivity,
                toolbar = binding.toolbarPostPollActivity,
                content = binding.linearLayoutPostPollActivity,
                accountRow = binding.accountLinearLayoutPostPollActivity,
                accountIcon = binding.accountIconGifImageViewPostPollActivity,
                accountLabel = binding.accountNameTextViewPostPollActivity,
                destinationRow = binding.subredditRelativeLayoutPostPollActivity,
                destinationIcon = binding.subredditIconGifImageViewPostPollActivity,
                destinationLabel = binding.subredditNameTextViewPostPollActivity,
                rules = binding.rulesButtonPostPollActivity,
                flair = binding.flairCustomTextViewPostPollActivity,
                spoiler = binding.spoilerCustomTextViewPostPollActivity,
                nsfw = binding.nsfwCustomTextViewPostPollActivity,
                repliesRow = binding.receivePostReplyNotificationsLinearLayoutPostPollActivity,
                repliesLabel = binding.receivePostReplyNotificationsTextViewPostPollActivity,
                replies = binding.receivePostReplyNotificationsSwitchMaterialPostPollActivity,
                title = binding.postTitleEditTextPostPollActivity,
            ),
            savedInstanceState,
            initialSubreddit = intent.getStringExtra(EXTRA_SUBREDDIT_NAME),
        )
        picker = PostImagePicker(this, { Toast.makeText(this, it, Toast.LENGTH_SHORT).show() }, ::upload)
        if (savedInstanceState != null) {
            picker.pendingCapture = savedInstanceState.getString(CAPTURE_URI_STATE)?.let(Uri::parse)
            BundleCompat.getParcelableArrayList(savedInstanceState, UPLOADED_IMAGES_STATE, UploadedImage::class.java)
                ?.let(uploadedImages::addAll)
        }

        val slider = binding.votingLengthSliderPostPollActivity
        updateDuration(slider.value)
        slider.addOnChangeListener { _, value, _ -> updateDuration(value) }
        bindMarkdownBar(binding.markdownBottomBarRecyclerViewPostPollActivity, binding.postContentEditTextPostPollActivity) {
            Utils.hideKeyboard(this)
            UploadedImagesBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putParcelableArrayList(UploadedImagesBottomSheetFragment.EXTRA_UPLOADED_IMAGES, uploadedImages)
                }
            }.show(supportFragmentManager, null)
        }
    }

    override fun applyCustomTheme() {
        super.applyCustomTheme()
        val theme = mCustomThemeWrapper
        styleContent(binding.postContentEditTextPostPollActivity)
        binding.divider1PostPollActivity.setDividerColor(theme.dividerColor)
        binding.divider2PostPollActivity.setDividerColor(theme.dividerColor)
        binding.divider3PostPollActivity.setDividerColor(theme.dividerColor)
        binding.votingLengthTextViewPostPollActivity.setTextColor(theme.secondaryTextColor)
        val color = theme.primaryTextColor
        val tint = ColorStateList.valueOf(color)
        for ((layout, editor) in options) {
            layout.boxStrokeColor = color
            layout.defaultHintTextColor = tint
            editor.setTextColor(color)
            typeface?.let { editor.typeface = it }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                layout.cursorColor = tint
            } else {
                Utils.setCursorDrawableColor(editor, color)
            }
        }
    }

    private fun updateDuration(value: Float) {
        binding.votingLengthTextViewPostPollActivity.text = getString(R.string.voting_length, value.toInt())
    }

    override fun hasDraftContent() = !binding.postContentEditTextPostPollActivity.text.isNullOrEmpty() ||
        options.any { !it.second.text.isNullOrEmpty() } || uploadedImages.isNotEmpty() || pendingUploads > 0

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != R.id.action_preview_post_poll_activity) return super.onOptionsItemSelected(item)
        preview.launch(Intent(this, FullMarkdownActivity::class.java).apply {
            putExtra(FullMarkdownActivity.EXTRA_MARKDOWN, binding.postContentEditTextPostPollActivity.text?.toString().orEmpty())
            putExtra(FullMarkdownActivity.EXTRA_SUBMIT, true)
            putExtra(FullMarkdownActivity.EXTRA_SUBREDDIT_NAME, subredditName)
            putExtra(FullMarkdownActivity.EXTRA_IS_POST, true)
        })
        return true
    }

    override fun submit(name: String, title: String, extras: PersistableBundle) {
        if (pendingUploads > 0) return message(R.string.please_wait_image_is_uploading)
        val answers = options.mapNotNull { (_, editor) -> editor.text?.toString()?.takeIf(String::isNotBlank) }
        if (answers.size < 2) return message(R.string.two_options_required)

        val content = binding.postContentEditTextPostPollActivity.text?.toString()?.takeIf(String::isNotEmpty)
        val richText = if (content != null && uploadedImages.isNotEmpty()) {
            try {
                RichTextJSONConverter().constructRichTextJSON(this, content, uploadedImages)
            } catch (_: JSONException) {
                return message(R.string.convert_to_richtext_json_failed)
            }
        } else null
        val payload = PollPayload(
            name, title, answers.toTypedArray(), binding.votingLengthSliderPostPollActivity.value.toInt(),
            isNSFW, isSpoiler, flair, richText, if (richText == null) content else null, sendReplies, submitType,
        )
        val json = Gson().toJson(payload)
        extras.putInt(SubmitPostService.EXTRA_POST_TYPE, SubmitPostService.EXTRA_POST_TYPE_POLL)
        extras.putString(SubmitPostService.EXTRA_POLL_PAYLOAD, json)
        schedule(extras, json.length * 2L)
    }

    override fun uploadImage() = picker.select()

    override fun captureImage() = picker.capture()

    private fun upload(uri: Uri, captured: Boolean) {
        val token = submissionToken
        val app = applicationContext
        Toast.makeText(app, R.string.uploading_image, Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            pendingUploads++
            val image = try {
                withContext(Dispatchers.IO) {
                    val key = UploadImageUtils.uploadImage(
                        mOauthRetrofit, mUploadMediaRetrofit, app.contentResolver, token, uri, true,
                    )
                    UploadedImage(Utils.getFileName(app, uri) ?: key, key)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val error = if (e is MediaUploadException) R.string.upload_image_failed else R.string.error_processing_image
                Toast.makeText(app, error, Toast.LENGTH_LONG).show()
                return@launch
            } finally {
                if (captured) withContext(NonCancellable + Dispatchers.IO) {
                    Utils.deleteCapturedImageFileQuietly(app, uri)
                }
                pendingUploads--
            }
            if (isFinishing || isDestroyed) return@launch
            uploadedImages.add(image)
            insertImageUrl(image)
            message(R.string.upload_image_success, Snackbar.LENGTH_LONG)
        }
    }

    override fun insertImageUrl(uploadedImage: UploadedImage) {
        val editor = binding.postContentEditTextPostPollActivity
        val text = editor.text ?: return
        val start = editor.selectionStart.coerceIn(0, text.length)
        val end = editor.selectionEnd.coerceIn(0, text.length)
        val first = minOf(start, end)
        val prefix = if (first > 0 && text[first - 1] != '\n') "\n" else ""
        text.replace(first, maxOf(start, end), "$prefix![](${uploadedImage.imageUrlOrKey})\n")
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(UPLOADED_IMAGES_STATE, uploadedImages)
        outState.putString(CAPTURE_URI_STATE, picker.pendingCapture?.toString())
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitPollPostEvent(event: SubmitPollPostEvent) {
        if (!submissionFinished(event.postSuccess, event.errorMessage)) return
        event.postUrl?.takeIf(String::isNotBlank)?.let {
            startActivity(Intent(this, LinkResolverActivity::class.java).setData(Uri.parse(it)))
        }
        finish()
    }
}
