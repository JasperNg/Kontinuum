package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.addCallback
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.giphy.sdk.core.models.Media
import com.giphy.sdk.ui.GPHContentType
import com.giphy.sdk.ui.Giphy
import com.giphy.sdk.ui.views.GiphyDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.adapters.MarkdownBottomBarRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityEditCommentBinding
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.markdown.RichTextJSONConverter
import ml.docilealligator.infinityforreddit.repositories.EditCommentActivityRepository
import ml.docilealligator.infinityforreddit.thing.GiphyGif
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.viewmodels.EditCommentActivityViewModel
import ml.docilealligator.infinityforreddit.viewmodels.EditCommentResult
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import org.json.JSONException
import retrofit2.Retrofit

class EditCommentActivity : BaseActivity(), UploadImageEnabledActivity, GiphyDialogFragment.GifSelectionListener {
    companion object {
        const val EXTRA_CONTENT = "EC"
        const val EXTRA_FULLNAME = "EF"
        const val EXTRA_MEDIA_METADATA_LIST = "EMML"
        const val EXTRA_POSITION = "EP"
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val RETURN_EXTRA_EDITED_COMMENT = "REEC"
        const val RETURN_EXTRA_EDITED_COMMENT_CONTENT = "REECC"
        const val RETURN_EXTRA_EDITED_COMMENT_POSITION = "REECP"
        private const val PICK_IMAGE_REQUEST_CODE = 100
        private const val CAPTURE_IMAGE_REQUEST_CODE = 200
        private const val MARKDOWN_PREVIEW_REQUEST_CODE = 300
        private const val UPLOADED_IMAGES_STATE = "UIS"
        private const val GIPHY_GIF_STATE = "GGS"
        private const val CAPTURED_IMAGE_URI_STATE = "CIUS"
    }

    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @Named("upload_media") lateinit var mUploadMediaRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivityEditCommentBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    private lateinit var images: EditorImages
    private lateinit var fullName: String
    private lateinit var original: String
    private val editor get() = binding.commentEditTextEditCommentActivity
    lateinit var editCommentActivityViewModel: EditCommentActivityViewModel
    private var giphyGif: GiphyGif? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityEditCommentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        images = EditorImages(this, PICK_IMAGE_REQUEST_CODE, CAPTURE_IMAGE_REQUEST_CODE)
        EventBus.getDefault().register(this)
        applyCustomTheme()

        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutEditCommentActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                setMargins(binding.toolbarEditCommentActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.root.setPadding(0, 0, 0, bars.bottom)
                binding.linearLayoutEditCommentActivity.setPadding(bars.left, 0, bars.right, 0)
                WindowInsetsCompat.CONSUMED
            }
        }
        setSupportActionBar(binding.toolbarEditCommentActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        fullName = intent.getStringExtra(EXTRA_FULLNAME) ?: return finish()
        original = intent.getStringExtra(EXTRA_CONTENT).orEmpty()
        val metadata = intent.getParcelableArrayListExtra<MediaMetadata>(EXTRA_MEDIA_METADATA_LIST)
        if (!metadata.isNullOrEmpty()) {
            val content = StringBuilder(original)
            for (item in metadata) {
                val url = item.original.url
                val index = content.indexOf(url)
                if (index < 0) continue
                val replacement = if (index > 0 && content[index - 1] == '(') item.id else "![](${item.id})"
                content.replace(index, index + url.length, replacement)
                images.uploaded.add(UploadedImage(item.id, item.id))
            }
            original = content.toString()
        }
        giphyGif = savedInstanceState?.getParcelable(GIPHY_GIF_STATE)
        Giphy.configure(this, APIUtils.getGiphyApiKey(this))
        editor.setText(original)
        savedInstanceState?.getParcelableArrayList<UploadedImage>(UPLOADED_IMAGES_STATE)?.let { images.uploaded = it }
        images.capturedUri = savedInstanceState?.getParcelable(CAPTURED_IMAGE_URI_STATE)

        val factory = EditCommentActivityViewModel.provideFactory(
            EditCommentActivityRepository(mRedditDataRoomDatabase.commentDraftDao()), mExecutor, mOauthRetrofit
        )
        editCommentActivityViewModel = ViewModelProvider(this, factory)[EditCommentActivityViewModel::class.java]
        editCommentActivityViewModel.editResult.observe(this) { result ->
            when (result) {
                is EditCommentResult.Success -> {
                    Toast.makeText(this, R.string.edit_success, Toast.LENGTH_SHORT).show()
                    val data = Intent().putExtra(RETURN_EXTRA_EDITED_COMMENT_POSITION, intent.getIntExtra(EXTRA_POSITION, 0))
                    if (result.comment != null) {
                        data.putExtra(RETURN_EXTRA_EDITED_COMMENT, result.comment)
                    } else {
                        data.putExtra(RETURN_EXTRA_EDITED_COMMENT_CONTENT, Utils.modifyMarkdown(result.editedContent))
                    }
                    setResult(RESULT_OK, data)
                    editCommentActivityViewModel.deleteCommentDraft(fullName) { finish() }
                }
                is EditCommentResult.Failure -> Snackbar.make(
                    binding.root, result.message ?: getString(R.string.post_failed), Snackbar.LENGTH_SHORT
                ).show()
            }
        }
        if (savedInstanceState == null) {
            editCommentActivityViewModel.getCommentDraft(fullName).observe(this) { draft ->
                draft?.content?.takeIf { it.isNotEmpty() }?.let { editor.setText(it) }
            }
        }

        val listener = object : MarkdownBottomBarRecyclerViewAdapter.ItemClickListener {
            override fun onClick(item: Int) {
                MarkdownBottomBarRecyclerViewAdapter.bindEditTextWithItemClickListener(this@EditCommentActivity, editor, item)
            }

            override fun onUploadImage() = images.show()

            override fun onSelectGiphyGif() {
                GiphyDialogFragment.newInstance().show(supportFragmentManager, "giphy_dialog")
            }
        }
        binding.markdownBottomBarRecyclerViewEditCommentActivity.apply {
            layoutManager = LinearLayoutManagerBugFixed(this@EditCommentActivity, LinearLayoutManager.HORIZONTAL, true)
                .setStackFromEndAndReturnCurrentObject()
            adapter = MarkdownBottomBarRecyclerViewAdapter(mCustomThemeWrapper, true, true, listener)
        }
        editor.requestFocus()
        Utils.showKeyboard(this, mHandler, editor)
        onBackPressedDispatcher.addCallback(this) {
            val content = editor.text.toString()
            when {
                editCommentActivityViewModel.isSubmitting.value == true ->
                    prompt(R.string.exit_when_submit, R.string.exit_when_edit_comment_detail)
                content.isEmpty() || content == original -> {
                    editCommentActivityViewModel.deleteCommentDraft(fullName) {
                        isEnabled = false
                        triggerBackPress()
                    }
                }
                else -> prompt(R.string.save_comment_draft, R.string.save_comment_draft_detail, true)
            }
        }
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutEditCommentActivity, null, binding.toolbarEditCommentActivity
        )
        editor.setTextColor(mCustomThemeWrapper.commentColor)
        contentTypeface?.let { editor.typeface = it }
    }

    override fun onPause() {
        super.onPause()
        Utils.hideKeyboard(this)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.edit_comment_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_preview_edit_comment_activity -> {
                val preview = Intent(this, FullMarkdownActivity::class.java)
                    .putExtra(FullMarkdownActivity.EXTRA_MARKDOWN, editor.text.toString())
                    .putExtra(FullMarkdownActivity.EXTRA_SUBMIT, true)
                    .putExtra(FullMarkdownActivity.EXTRA_SUBREDDIT_NAME, intent.getStringExtra(EXTRA_SUBREDDIT_NAME))
                startActivityForResult(preview, MARKDOWN_PREVIEW_REQUEST_CODE)
            }
            R.id.action_send_edit_comment_activity -> submit()
            android.R.id.home -> triggerBackPress()
            else -> return false
        }
        return true
    }

    private fun submit() {
        if (editCommentActivityViewModel.isSubmitting.value == true) return
        Snackbar.make(binding.root, R.string.posting, Snackbar.LENGTH_SHORT).show()
        val content = editor.text.toString()
        val params = mutableMapOf(APIUtils.API_TYPE_KEY to APIUtils.API_TYPE_JSON, APIUtils.THING_ID_KEY to fullName)
        if (images.uploaded.isEmpty() && giphyGif == null) {
            params[APIUtils.TEXT_KEY] = content
        } else {
            try {
                params[APIUtils.RICHTEXT_JSON_KEY] = RichTextJSONConverter()
                    .constructRichTextJSON(this, content, images.uploaded, giphyGif)
                params[APIUtils.TEXT_KEY] = ""
            } catch (_: JSONException) {
                Snackbar.make(binding.root, R.string.convert_to_richtext_json_failed, Snackbar.LENGTH_SHORT).show()
                return
            }
        }
        editCommentActivityViewModel.editComment(accessToken, params, content)
    }

    private fun prompt(title: Int, message: Int, saveDraft: Boolean = false) {
        MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.yes) { _, _ ->
                if (saveDraft) {
                    editCommentActivityViewModel.saveCommentDraft(fullName, editor.text.toString()) { finish() }
                } else finish()
            }
            .setNegativeButton(R.string.no) { _, _ -> if (saveDraft) finish() }
            .setNeutralButton(R.string.cancel, null)
            .show()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == MARKDOWN_PREVIEW_REQUEST_CODE && resultCode == RESULT_OK) submit()
        images.handleResult(requestCode, resultCode, data) { uri, captured ->
            Utils.uploadImageToReddit(
                this, mExecutor, mOauthRetrofit, mUploadMediaRetrofit, accessToken,
                editor, binding.root, uri, images.uploaded, captured
            )
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(UPLOADED_IMAGES_STATE, images.uploaded)
        outState.putParcelable(GIPHY_GIF_STATE, giphyGif)
        outState.putParcelable(CAPTURED_IMAGE_URI_STATE, images.capturedUri)
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) = finish()

    override fun uploadImage() = images.pick()
    override fun captureImage() = images.requestCamera()

    override fun insertImageUrl(uploadedImage: UploadedImage) {
        editor.insertMarkdown("![](${uploadedImage.imageUrlOrKey})", ownLine = true)
    }

    override fun didSearchTerm(s: String) = Unit

    override fun onGifSelected(media: Media, s: String?, gphContentType: GPHContentType) {
        val gif = GiphyGif(media.id, true)
        giphyGif = gif
        editor.insertMarkdown("![gif](${gif.id})", ownLine = true)
    }

    override fun onDismissed(gphContentType: GPHContentType) = Unit
}
