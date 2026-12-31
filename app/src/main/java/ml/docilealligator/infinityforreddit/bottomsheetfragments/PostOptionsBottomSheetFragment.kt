package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.*
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostDetailFragment
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostList
import ml.docilealligator.infinityforreddit.moderation.PostModerationActionHandler
import ml.docilealligator.infinityforreddit.post.*
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.utils.NewWindowUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit

class PostOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        private const val EXTRA_POST = "EP"
        private const val EXTRA_POST_LIST_POSITION = "EPLP"
        private const val EXTRA_GALLERY_INDEX = "EGI"
        private const val EXTRA_HIDE_CHANGE_FLAIR_OPTION = "EHCFO"
        private const val PENDING_DOWNLOAD = "pendingDownload"

        @JvmStatic
        fun newInstance(post: Post?, postListPosition: Int, galleryIndex: Int, hideChangeFlairOption: Boolean) =
            PostOptionsBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putParcelable(EXTRA_POST, post)
                    putInt(EXTRA_POST_LIST_POSITION, postListPosition)
                    putInt(EXTRA_GALLERY_INDEX, galleryIndex)
                    putBoolean(EXTRA_HIDE_CHANGE_FLAIR_OPTION, hideChangeFlairOption)
                }
            }

        @JvmStatic
        fun newInstance(post: Post?, postListPosition: Int, hideChangeFlairOption: Boolean) =
            newInstance(post, postListPosition, -1, hideChangeFlairOption)
    }

    @field:Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @field:Inject @field:Named("arctic_shift") lateinit var mArcticShiftRetrofit: Retrofit
    @field:Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @field:Inject lateinit var mExecutor: Executor
    @field:Inject @field:Named("post_history") lateinit var mPostHistorySharedPreferences: SharedPreferences
    @field:Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences

    private var pendingDownload: DownloadChoice? = null
    private val storagePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val choice = pendingDownload ?: return@registerForActivityResult
        pendingDownload = null
        if (view == null) return@registerForActivityResult
        if (granted) download(choice)
        else Toast.makeText(context, R.string.no_storage_permission, Toast.LENGTH_SHORT).show()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PENDING_DOWNLOAD, pendingDownload?.name)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? BaseActivity ?: return invalidSheet()
        val args = arguments ?: return invalidSheet()
        val post = args.parcel<Post>(EXTRA_POST) ?: return invalidSheet()
        (host.application as Infinity).appComponent.inject(this)
        pendingDownload = DownloadChoice.entries.firstOrNull { it.name == savedInstanceState?.getString(PENDING_DOWNLOAD) }
        val position = args.getInt(EXTRA_POST_LIST_POSITION, -1)
        val index = args.getInt(EXTRA_GALLERY_INDEX, -1)
        val hideFlair = args.getBoolean(EXTRA_HIDE_CHANGE_FLAIR_OPTION)
        return sheetView { PostOptionsSheetContent(host, post, position, index, hideFlair) }
    }

    @Composable
    private fun PostOptionsSheetContent(host: BaseActivity, post: Post, position: Int, index: Int, hideFlair: Boolean) {
        val signedIn = host.accountName != Account.ANONYMOUS_ACCOUNT
        val handler = parentFragment as? PostModerationActionHandler
        val speech = remember(host) { host.textToSpeechHelper }
        var busy by remember { mutableStateOf(false) }
        SheetList {
            when {
                post.isApproved -> heading(getString(R.string.approved_status, post.approvedBy.orEmpty()))
                post.isRemoved -> heading(getString(if (post.isSpam) R.string.post_spam_status else R.string.post_removed_status))
            }
            if (busy) item("progress", contentType = "progress") { LinearProgressIndicator() }
            if (host !is ViewPostDetailActivity) {
                action(R.string.open_in_new_window, R.drawable.ic_open_in_new_window_day_night_24dp) {
                    finishAction { openWindow(host, post, position) }
                }
            }
            if (signedIn && !post.isLocked && !post.isArchived) {
                action(R.string.comment, R.drawable.ic_comment_toolbar_24dp) {
                    finishAction { comment(host, post) }
                }
            }
            action(R.string.share, R.drawable.ic_share_day_night_24dp) { finishAction { share(post) } }
            action(if (speech.isSpeaking()) R.string.stop_reading else R.string.read_aloud, R.drawable.ic_read_aloud_day_night_24dp) {
                finishAction { if (speech.isSpeaking()) speech.stop() else speech.speak(post.readableText()) }
            }
            action(R.string.translate, R.drawable.ic_language_day_night_24dp) {
                finishAction { Utils.translateText(host, post.readableText()) }
            }
            action(R.string.copy_title, R.drawable.ic_copy_day_night_24dp) {
                finishAction { CopyTextBottomSheetFragment.showCopyDialog(host, post.title) }
            }
            action(R.string.action_add_to_post_filter, R.drawable.ic_filter_day_night_24dp) {
                finishAction {
                    startActivity(Intent(host, PostFilterPreferenceActivity::class.java)
                        .putExtra(PostFilterPreferenceActivity.EXTRA_POST, post))
                }
            }
            action(
                if (post.isHidden) R.string.action_unhide_post else R.string.action_hide_post,
                R.drawable.ic_hide_post_day_night_24dp,
                enabled = !busy,
            ) {
                if (!busy) viewLifecycleOwner.lifecycleScope.launch {
                    busy = true
                    toggleHidden(host, post, position)
                    dismissAllowingStateLoss()
                }
            }
            if (signedIn) {
                action(R.string.action_crosspost, R.drawable.ic_crosspost_24dp) {
                    finishAction {
                        startActivity(Intent(host, SubmitCrosspostActivity::class.java)
                            .putExtra(SubmitCrosspostActivity.EXTRA_POST, post))
                    }
                }
            }
            downloadActions(post, index, ::requestDownload)
            if (signedIn && post.author == host.accountName && handler != null) {
                action(
                    if (post.isSendReplies) R.string.disable_reply_notifications else R.string.enable_reply_notifications,
                    R.drawable.ic_notifications_day_night_24dp,
                ) { finishAction { handler.toggleNotification(post, position) } }
            }
            action(R.string.set_reminder, R.drawable.ic_reminder_day_night_24dp) {
                finishAction { SetReminderActivity.startReminderActivity(host, post, null) }
            }
            if (signedIn) {
                action(R.string.report, R.drawable.ic_report_day_night_24dp) {
                    finishAction {
                        startActivity(Intent(host, ReportActivity::class.java).apply {
                            putExtra(ReportActivity.EXTRA_SUBREDDIT_NAME, post.subredditName)
                            putExtra(ReportActivity.EXTRA_THING_FULLNAME, post.fullName)
                        })
                    }
                }
                if (post.isCanModPost && handler != null) {
                    action(R.string.moderation, R.drawable.ic_mod_24dp) {
                        finishAction {
                            PostModerationActionBottomSheetFragment.newInstance(post, hideFlair, position)
                                .show(parentFragmentManager, null)
                        }
                    }
                }
            }
            if (post.isRemoved || post.isAuthorDeleted || FetchRemovedPost.isRemovalPlaceholder(post.selfText)) {
                action(R.string.recover_post, R.drawable.ic_history_day_night_24dp, enabled = !busy) {
                    if (!busy) viewLifecycleOwner.lifecycleScope.launch {
                        busy = true
                        recover(host, post, position)
                        dismissAllowingStateLoss()
                    }
                }
            }
        }
    }

    private fun Post.readableText() = listOfNotNull(title, selfTextPlain).filter { it.isNotEmpty() }.joinToString("\n\n")

    private fun openWindow(host: BaseActivity, post: Post, position: Int) {
        val key = AccountScope.key(host.accountName, SharedPreferencesUtils.MARK_POSTS_AS_READ_BASE)
        val markRead = !post.isRead && mPostHistorySharedPreferences.getBoolean(key, false)
        if (markRead) {
            post.markAsRead()
            (host as? MarkPostAsReadInterface)?.markPostAsRead(post)
        }
        // Preserve row updates without linking the new window to the feed's swipe position.
        val intent = Intent(host, ViewPostDetailActivity::class.java).apply {
            putExtra(ViewPostDetailActivity.EXTRA_POST_DATA, post)
            putExtra(ViewPostDetailActivity.EXTRA_POST_LIST_POSITION, position)
        }
        startActivity(NewWindowUtils.addNewWindowFlags(intent))
        if (markRead) EventBus.getDefault().post(PostUpdateEventToPostList(post, position))
    }

    private fun comment(host: BaseActivity, post: Post) {
        startActivity(Intent(host, CommentActivity::class.java).apply {
            putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, post.fullName)
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_AUTHOR_KEY, post.author)
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_TITLE_KEY, post.title)
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, post.selfText)
            putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_KEY, post.selfTextPlain)
            putExtra(CommentActivity.EXTRA_SUBREDDIT_NAME_KEY, post.subredditName)
            putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, false)
            putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, 0)
        })
    }

    private fun share(post: Post) {
        ShareBottomSheetFragment().apply {
            arguments = Bundle().apply {
                putString(ShareBottomSheetFragment.EXTRA_POST_LINK, post.permalink)
                putParcelable(ShareBottomSheetFragment.EXTRA_POST, post)
                putInt(ShareBottomSheetFragment.EXTRA_MEDIA_TYPE, post.postType)
                val media = when (post.postType) {
                    Post.IMAGE_TYPE, Post.GIF_TYPE, Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> post.url
                    Post.VIDEO_TYPE -> post.videoDownloadUrl
                    else -> null
                }
                putString(ShareBottomSheetFragment.EXTRA_MEDIA_LINK, media)
            }
        }.show(parentFragmentManager, null)
    }

    private suspend fun toggleHidden(host: BaseActivity, post: Post, position: Int) {
        val hide = !post.isHidden
        val account = host.accountName
        val success = when {
            account == Account.ANONYMOUS_ACCOUNT -> {
                val type = ReadPostType.ANONYMOUS_HIDDEN_POSTS
                if (hide) {
                    val limit = ReadPostsUtils.GetReadPostsLimit(account, mPostHistorySharedPreferences)
                    ReadPostModification.insertReadPost(mRedditDataRoomDatabase, mExecutor, account, post.id, type, limit)
                } else {
                    ReadPostModification.deleteReadPost(mRedditDataRoomDatabase, mExecutor, account, post.id, type)
                }
                true
            }
            hide -> hidePost(mOauthRetrofit, host.accessToken, post.fullName)
            else -> unhidePost(mOauthRetrofit, host.accessToken, post.fullName)
        }
        if (success) post.isHidden = hide
        val message = when {
            hide && success -> R.string.post_hide_success
            hide -> R.string.post_hide_failed
            success -> R.string.post_unhide_success
            else -> R.string.post_unhide_failed
        }
        Toast.makeText(host, message, Toast.LENGTH_SHORT).show()
        publishUpdate(post, position)
    }

    private suspend fun recover(host: BaseActivity, post: Post, position: Int) {
        Toast.makeText(host, R.string.fetching_removed_post, Toast.LENGTH_SHORT).show()
        val archived = suspendCancellableCoroutine<FetchRemovedPost.Result?> { continuation ->
            FetchRemovedPost.fetchArchivedPost(mArcticShiftRetrofit, post.id, object : FetchRemovedPost.ArchivedPostListener {
                override fun fetchSuccess(result: FetchRemovedPost.Result) = continuation.resume(result)
                override fun fetchFailed() = continuation.resume(null)
            })
        }
        if (archived == null) {
            Toast.makeText(host, R.string.show_removed_post_failed, Toast.LENGTH_SHORT).show()
        } else {
            FetchRemovedPost.applyArchived(post, archived)
            publishUpdate(post, position)
        }
    }

    private fun publishUpdate(post: Post, position: Int) {
        EventBus.getDefault().post(PostUpdateEventToPostList(post, position))
        EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
    }

    private fun requestDownload(choice: DownloadChoice) {
        if (pendingDownload != null) return
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.M until Build.VERSION_CODES.Q) {
            pendingDownload = choice
            storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        } else {
            download(choice)
        }
    }

    private fun download(choice: DownloadChoice) {
        val post = arguments.parcel<Post>(EXTRA_POST) ?: return
        val index = arguments?.getInt(EXTRA_GALLERY_INDEX, -1) ?: -1
        finishAction { scheduleDownload(requireContext(), mSharedPreferences, post, index, choice) }
    }
}
