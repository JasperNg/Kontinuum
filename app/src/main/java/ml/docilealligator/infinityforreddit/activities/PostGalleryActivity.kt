package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.os.PersistableBundle
import android.view.View
import androidx.core.os.BundleCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.snackbar.Snackbar
import com.google.gson.Gson
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.adapters.RedditGallerySubmissionRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.adapters.RedditGallerySubmissionRecyclerViewAdapter.RedditGalleryImageInfo
import ml.docilealligator.infinityforreddit.bottomsheetfragments.SelectOrCaptureImageBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityPostGalleryBinding
import ml.docilealligator.infinityforreddit.events.SubmitGalleryPostEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.post.RedditGalleryPayload
import ml.docilealligator.infinityforreddit.services.SubmitPostService
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.viewmodels.PostGalleryViewModel
import ml.docilealligator.infinityforreddit.viewmodels.UploadOutcome
import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode
import retrofit2.Retrofit

class PostGalleryActivity : PostSubmissionActivity(
    R.menu.post_gallery_activity, R.id.action_send_post_gallery_activity,
) {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        private const val GALLERY_STATE = "RGIIS"
        private const val IMAGE_URI_STATE = "IUS"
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

    private lateinit var binding: ActivityPostGalleryBinding
    private lateinit var picker: PostImagePicker
    private lateinit var adapter: RedditGallerySubmissionRecyclerViewAdapter
    private lateinit var uploads: PostGalleryViewModel

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityPostGalleryBinding.inflate(layoutInflater)
        bindForm(
            Form(
                root = binding.root,
                appBar = binding.appbarLayoutPostGalleryActivity,
                toolbar = binding.toolbarPostGalleryActivity,
                content = binding.linearLayoutPostGalleryActivity,
                accountRow = binding.accountLinearLayoutPostGalleryActivity,
                accountIcon = binding.accountIconGifImageViewPostGalleryActivity,
                accountLabel = binding.accountNameTextViewPostGalleryActivity,
                destinationRow = binding.subredditRelativeLayoutPostGalleryActivity,
                destinationIcon = binding.subredditIconGifImageViewPostGalleryActivity,
                destinationLabel = binding.subredditNameTextViewPostGalleryActivity,
                rules = binding.rulesButtonPostGalleryActivity,
                flair = binding.flairCustomTextViewPostGalleryActivity,
                spoiler = binding.spoilerCustomTextViewPostGalleryActivity,
                nsfw = binding.nsfwCustomTextViewPostGalleryActivity,
                repliesRow = binding.receivePostReplyNotificationsLinearLayoutPostGalleryActivity,
                repliesLabel = binding.receivePostReplyNotificationsTextViewPostGalleryActivity,
                replies = binding.receivePostReplyNotificationsSwitchMaterialPostGalleryActivity,
                title = binding.postTitleEditTextPostGalleryActivity,
            ),
            savedInstanceState,
            initialSubreddit = intent.getStringExtra(EXTRA_SUBREDDIT_NAME),
        )
        uploads = ViewModelProvider(
            this,
            PostGalleryViewModel.provideFactory(
                mExecutor, mOauthRetrofit, mUploadMediaRetrofit, applicationContext.contentResolver,
            ),
        )[PostGalleryViewModel::class.java]
        picker = PostImagePicker(this, { message(it) }) { uri, _ ->
            val id = adapter.addImage(uri.toString())
            // The ViewModel updates LiveData here and runs the upload on its own executor.
            uploads.uploadImage(uri, id, submissionToken)
        }
        picker.pendingCapture = savedInstanceState?.getString(IMAGE_URI_STATE)?.let(Uri::parse)
        setupGallery(savedInstanceState)
        bindMarkdownBar(binding.markdownBottomBarRecyclerViewPostGalleryActivity, binding.postContentEditTextPostGalleryActivity)
    }

    override fun applyCustomTheme() {
        super.applyCustomTheme()
        val theme = mCustomThemeWrapper
        styleContent(binding.postContentEditTextPostGalleryActivity)
        binding.divider1PostGalleryActivity.setDividerColor(theme.dividerColor)
        binding.divider2PostGalleryActivity.setDividerColor(theme.dividerColor)
    }

    private fun setupGallery(state: Bundle?) {
        adapter = RedditGallerySubmissionRecyclerViewAdapter(this, mCustomThemeWrapper) {
            if (uploads.isUploading.value == true) {
                message(R.string.please_wait_image_is_uploading)
            } else if (!busy) {
                SelectOrCaptureImageBottomSheetFragment().show(supportFragmentManager, null)
            }
        }
        val grid = binding.imagesRecyclerViewPostGalleryActivity
        grid.adapter = adapter
        val wide = resources.getBoolean(R.bool.isTablet) ||
            resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        (grid.layoutManager as? GridLayoutManager)?.spanCount = if (wide) 3 else 2
        val spacing = Utils.convertDpToPixel(16f, this).toInt()
        grid.addItemDecoration(object : RecyclerView.ItemDecoration() {
            override fun getItemOffsets(
                outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State,
            ) {
                outRect.set(spacing / 2, 0, spacing / 2, spacing)
            }
        })

        val applied = mutableSetOf<String>()
        if (state != null) {
            val restored = BundleCompat.getParcelableArrayList(state, GALLERY_STATE, RedditGalleryImageInfo::class.java)
                ?: arrayListOf()
            adapter.setRedditGalleryImageInfoList(restored)
            // On rotation the retained ViewModel owns both in-flight work and completed results.
            // Only process death leaves a pending item without either.
            val lostUploads = uploads.isUploading.value != true && uploads.uploadOutcomes.value.isNullOrEmpty()
            for (image in restored) {
                if (image.payload != null) {
                    // Replaying a success would replace the caption and URL with empty strings.
                    applied.add(image.id)
                } else if (lostUploads) {
                    uploads.uploadImage(Uri.parse(image.imageUrlString), image.id, submissionToken)
                }
            }
        }
        uploads.uploadOutcomes.observe(this) { outcomes ->
            for (outcome in outcomes) {
                if (!applied.add(outcome.id)) continue
                when (outcome) {
                    is UploadOutcome.Uploaded -> adapter.setImageAsUploaded(outcome.id, outcome.mediaId)
                    is UploadOutcome.Failed -> adapter.removeFailedToUploadImage(outcome.id)
                }
            }
        }
        uploads.uploadFailed.observe(this) { message(R.string.upload_image_failed, Snackbar.LENGTH_LONG) }
    }

    fun selectImage() = picker.select()

    fun captureImage() = picker.capture()

    fun setCaptionAndUrl(position: Int, caption: String?, url: String?) {
        adapter.setCaptionAndUrl(position, caption, url)
    }

    override fun hasDraftContent() = !binding.postContentEditTextPostGalleryActivity.text.isNullOrEmpty() ||
        adapter.getRedditGalleryImageInfoList().isNotEmpty()

    override fun submit(name: String, title: String, extras: PersistableBundle) {
        val images = adapter.getRedditGalleryImageInfoList()
        if (images.isEmpty()) return message(R.string.select_an_image)
        val items = images.mapTo(ArrayList(images.size)) {
            it.payload ?: return message(R.string.please_wait_image_is_uploading, Snackbar.LENGTH_LONG)
        }
        val payload = RedditGalleryPayload(
            name, submitType, title, binding.postContentEditTextPostGalleryActivity.text?.toString().orEmpty(),
            isSpoiler, isNSFW, sendReplies, flair, items,
        )
        val json = Gson().toJson(payload)
        extras.putInt(SubmitPostService.EXTRA_POST_TYPE, SubmitPostService.EXTRA_POST_TYPE_GALLERY)
        extras.putString(SubmitPostService.EXTRA_REDDIT_GALLERY_PAYLOAD, json)
        schedule(extras, json.length * 2L)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(IMAGE_URI_STATE, picker.pendingCapture?.toString())
        outState.putParcelableArrayList(GALLERY_STATE, adapter.getRedditGalleryImageInfoList())
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onAccountSwitchEvent(event: SwitchAccountEvent) {
        finish()
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onSubmitGalleryPostEvent(event: SubmitGalleryPostEvent) {
        if (!submissionFinished(event.postSuccess, event.errorMessage)) return
        deleteCaptures(adapter.getRedditGalleryImageInfoList().map { Uri.parse(it.imageUrlString) })
        event.postUrl?.takeIf(String::isNotBlank)?.let {
            startActivity(Intent(this, LinkResolverActivity::class.java).setData(Uri.parse(it)))
        }
        finish()
    }
}
