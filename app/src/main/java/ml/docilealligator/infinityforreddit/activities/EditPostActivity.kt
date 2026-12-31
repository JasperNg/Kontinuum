package ml.docilealligator.infinityforreddit.activities

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.Toast
import androidx.activity.addCallback
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.io.File
import java.io.IOException
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.adapters.MarkdownBottomBarRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UploadedImagesBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.databinding.ActivityEditPostBinding
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import ml.docilealligator.infinityforreddit.utils.CameraCapturePermissionHelper
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.viewmodels.EditPostActivityViewModel
import ml.docilealligator.infinityforreddit.viewmodels.EditPostResult
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

class EditPostActivity : BaseActivity(), UploadImageEnabledActivity {
    companion object {
        const val EXTRA_TITLE = "ET"
        const val EXTRA_CONTENT = "EC"
        const val EXTRA_FULLNAME = "EF"
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        private const val PICK_IMAGE_REQUEST_CODE = 100
        private const val CAPTURE_IMAGE_REQUEST_CODE = 200
        private const val MARKDOWN_PREVIEW_REQUEST_CODE = 300
        private const val UPLOADED_IMAGES_STATE = "UIS"
        private const val CAPTURED_IMAGE_URI_STATE = "CIUS"
    }

    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @Named("upload_media") lateinit var mUploadMediaRetrofit: Retrofit
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivityEditPostBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    private lateinit var images: EditorImages
    private lateinit var fullName: String
    private lateinit var original: String
    private val editor get() = binding.postContentEditTextEditPostActivity
    private lateinit var editPostViewModel: EditPostActivityViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityEditPostBinding.inflate(layoutInflater)
        setContentView(binding.root)
        images = EditorImages(this, PICK_IMAGE_REQUEST_CODE, CAPTURE_IMAGE_REQUEST_CODE)
        EventBus.getDefault().register(this)
        applyCustomTheme()

        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutEditPostActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                setMargins(binding.toolbarEditPostActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.root.setPadding(0, 0, 0, bars.bottom)
                binding.linearLayoutEditPostActivity.setPadding(bars.left, 0, bars.right, 0)
                WindowInsetsCompat.CONSUMED
            }
        }
        setSupportActionBar(binding.toolbarEditPostActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        fullName = intent.getStringExtra(EXTRA_FULLNAME) ?: return finish()
        original = intent.getStringExtra(EXTRA_CONTENT).orEmpty()
        binding.postTitleTextViewEditPostActivity.text = intent.getStringExtra(EXTRA_TITLE)
        editor.setText(original)
        savedInstanceState?.getParcelableArrayList<UploadedImage>(UPLOADED_IMAGES_STATE)?.let { images.uploaded = it }
        images.capturedUri = savedInstanceState?.getParcelable(CAPTURED_IMAGE_URI_STATE)

        val factory = EditPostActivityViewModel.provideFactory(mOauthRetrofit)
        editPostViewModel = ViewModelProvider(this, factory)[EditPostActivityViewModel::class.java]
        editPostViewModel.editResult.observe(this) { result ->
            when (result) {
                is EditPostResult.Success -> {
                    Toast.makeText(this, R.string.edit_success, Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK, Intent())
                    finish()
                }
                is EditPostResult.Failure -> Snackbar.make(
                    binding.root, result.message ?: getString(R.string.post_failed), Snackbar.LENGTH_SHORT
                ).show()
            }
        }

        val listener = object : MarkdownBottomBarRecyclerViewAdapter.ItemClickListener {
            override fun onClick(item: Int) {
                MarkdownBottomBarRecyclerViewAdapter.bindEditTextWithItemClickListener(this@EditPostActivity, editor, item)
            }

            override fun onUploadImage() = images.show()
        }
        binding.markdownBottomBarRecyclerViewEditPostActivity.apply {
            layoutManager = LinearLayoutManagerBugFixed(this@EditPostActivity, LinearLayoutManager.HORIZONTAL, true)
                .setStackFromEndAndReturnCurrentObject()
            adapter = MarkdownBottomBarRecyclerViewAdapter(mCustomThemeWrapper, listener)
        }
        editor.requestFocus()
        Utils.showKeyboard(this, mHandler, editor)
        onBackPressedDispatcher.addCallback(this) {
            val content = editor.text.toString()
            when {
                editPostViewModel.isSubmitting.value == true ->
                    prompt(R.string.exit_when_submit, R.string.exit_when_edit_post_detail)
                content == original -> {
                    isEnabled = false
                    triggerBackPress()
                }
                else -> prompt(R.string.discard, R.string.discard_detail)
            }
        }
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutEditPostActivity, null, binding.toolbarEditPostActivity
        )
        binding.postTitleTextViewEditPostActivity.setTextColor(mCustomThemeWrapper.postTitleColor)
        binding.dividerEditPostActivity.setBackgroundColor(mCustomThemeWrapper.postTitleColor)
        titleTypeface?.let { binding.postTitleTextViewEditPostActivity.typeface = it }
        editor.setTextColor(mCustomThemeWrapper.postContentColor)
        contentTypeface?.let { editor.typeface = it }
    }

    override fun onPause() {
        super.onPause()
        Utils.hideKeyboard(this)
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.edit_post_activity, menu)
        applyMenuItemTheme(menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        when (item.itemId) {
            R.id.action_preview_edit_post_activity -> {
                val preview = Intent(this, FullMarkdownActivity::class.java)
                    .putExtra(FullMarkdownActivity.EXTRA_MARKDOWN, editor.text.toString())
                    .putExtra(FullMarkdownActivity.EXTRA_SUBMIT, true)
                    .putExtra(FullMarkdownActivity.EXTRA_IS_POST, true)
                    .putExtra(FullMarkdownActivity.EXTRA_SUBREDDIT_NAME, intent.getStringExtra(EXTRA_SUBREDDIT_NAME))
                startActivityForResult(preview, MARKDOWN_PREVIEW_REQUEST_CODE)
            }
            R.id.action_send_edit_post_activity -> submit()
            android.R.id.home -> triggerBackPress()
            else -> return false
        }
        return true
    }

    private fun submit() {
        if (editPostViewModel.isSubmitting.value == true) return
        Snackbar.make(binding.root, R.string.posting, Snackbar.LENGTH_SHORT).show()
        val content = editor.text.toString()
        editPostViewModel.editPost(accessToken, fullName, content)
    }

    private fun prompt(title: Int, message: Int) {
        MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.discard_dialog_button) { _, _ -> finish() }
            .setNegativeButton(R.string.no, null)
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
        editor.insertMarkdown("[${uploadedImage.imageName}](${uploadedImage.imageUrlOrKey})", ownLine = false)
    }
}

/** The two editors share camera ownership and upload handling across configuration changes. */
internal class EditorImages(
    private val activity: BaseActivity,
    private val pickRequest: Int,
    private val captureRequest: Int,
) {
    var uploaded = arrayListOf<UploadedImage>()
    var capturedUri: Uri? = null
    private val camera = CameraCapturePermissionHelper(activity, ::capture) {
        toast(R.string.camera_permission_required_capture)
    }

    fun pick() {
        val intent = Intent(Intent.ACTION_GET_CONTENT).setType("image/*")
        activity.startActivityForResult(
            Intent.createChooser(intent, activity.getString(R.string.select_from_gallery)), pickRequest
        )
    }

    fun requestCamera() = camera.launch()

    private fun capture() {
        activity.lifecycleScope.launch {
            val uri = try {
                withContext(Dispatchers.IO) {
                    val directory = activity.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
                    val file = File.createTempFile("captured_image", ".jpg", directory)
                    FileProvider.getUriForFile(activity, activity.packageName + ".provider", file)
                }
            } catch (_: IOException) {
                toast(R.string.error_creating_temp_file)
                return@launch
            } catch (_: IllegalArgumentException) {
                toast(R.string.error_creating_temp_file)
                return@launch
            }
            capturedUri = uri
            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                .putExtra(MediaStore.EXTRA_OUTPUT, uri)
                .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            try {
                activity.startActivityForResult(intent, captureRequest)
            } catch (_: ActivityNotFoundException) {
                discard()
                toast(R.string.no_camera_available)
            } catch (_: SecurityException) {
                discard()
                toast(R.string.camera_permission_required_capture)
            }
        }
    }

    private fun toast(message: Int) = Toast.makeText(activity, message, Toast.LENGTH_SHORT).show()

    private fun discard() {
        val uri = capturedUri ?: return
        capturedUri = null
        activity.lifecycleScope.launch(Dispatchers.IO) { Utils.deleteContentUriFileQuietly(activity, uri) }
    }

    fun handleResult(request: Int, result: Int, data: Intent?, upload: (Uri, Boolean) -> Unit) {
        if (request != pickRequest && request != captureRequest) return
        val captured = request == captureRequest
        if (result != Activity.RESULT_OK) {
            if (captured) discard()
            return
        }
        val uri = if (captured) capturedUri else data?.data
        if (uri == null) {
            Toast.makeText(activity, R.string.error_getting_image, Toast.LENGTH_LONG).show()
            return
        }
        upload(uri, captured)
        if (captured) capturedUri = null // The uploader now owns the temporary file.
    }

    fun show() {
        Utils.hideKeyboard(activity)
        val fragment = UploadedImagesBottomSheetFragment()
        fragment.arguments = Bundle().apply {
            putParcelableArrayList(UploadedImagesBottomSheetFragment.EXTRA_UPLOADED_IMAGES, uploaded)
        }
        fragment.show(activity.supportFragmentManager, fragment.tag)
    }
}

internal fun EditText.insertMarkdown(markdown: String, ownLine: Boolean) {
    val editable = text ?: return
    val start = minOf(selectionStart, selectionEnd).coerceIn(0, editable.length)
    val end = maxOf(selectionStart, selectionEnd).coerceIn(start, editable.length)
    val prefix = if (ownLine && start > 0 && editable[start - 1] != '\n') "\n" else ""
    editable.replace(start, end, prefix + markdown + if (ownLine) "\n" else "")
}
