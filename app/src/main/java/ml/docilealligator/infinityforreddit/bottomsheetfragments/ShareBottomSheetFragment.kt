package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.lifecycle.lifecycleScope
import java.util.Locale
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.comment.FetchComment
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.sharePostAsScreenshot
import ml.docilealligator.infinityforreddit.utils.sharePostWithCommentsAsScreenshot
import retrofit2.Retrofit

class ShareBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_POST_LINK = "EPL"
        const val EXTRA_MEDIA_LINK = "EML"
        const val EXTRA_MEDIA_TYPE = "EMT"
        const val EXTRA_POST = "EP"
        const val EXTRA_COMMENTS = "EC"
    }

    @field:Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @field:Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @field:Inject lateinit var mExecutor: Executor

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? BaseActivity ?: return invalidSheet()
        val args = arguments ?: return invalidSheet()
        val link = args.getString(EXTRA_POST_LINK) ?: return invalidSheet()
        (host.application as Infinity).appComponent.inject(this)
        val prefs = host.defaultSharedPreferences
        val postLink = RedditLinkUtils.applyShareDomain(prefs, link)
        val mediaLink = RedditLinkUtils.applyShareDomainOrNull(prefs, args.getString(EXTRA_MEDIA_LINK))
        val post = args.parcel<Post>(EXTRA_POST)
        val comments = args.parcels<Comment>(EXTRA_COMMENTS)
        val type = args.getInt(EXTRA_MEDIA_TYPE)
        return sheetView { ShareSheetContent(host, postLink, mediaLink, type, post, comments) }
    }

    @Composable
    private fun ShareSheetContent(
        host: BaseActivity,
        postLink: String,
        mediaLink: String?,
        type: Int,
        post: Post?,
        comments: List<Comment>?,
    ) {
        var loading by remember { mutableStateOf(false) }
        SheetList {
            linkActions(host, postLink, R.string.share_post_link, R.string.copy_post_link, R.drawable.ic_link_day_night_24dp)
            if (post != null) {
                action(R.string.share_as_image, R.drawable.ic_image_day_night_24dp) {
                    finishAction { shareImage(host, post, null) }
                }
                action(R.string.share_with_comments, R.drawable.ic_comment_grey_24dp, enabled = !loading) {
                    if (!loading) viewLifecycleOwner.lifecycleScope.launch {
                        loading = true
                        val thread = comments?.takeIf { it.isNotEmpty() } ?: fetchComments(host, post)
                        loading = false
                        if (thread == null) {
                            Toast.makeText(host, R.string.error_loading_comments_for_share, Toast.LENGTH_SHORT).show()
                        } else {
                            finishAction { shareImage(host, post, thread) }
                        }
                    }
                }
                if (loading) item("loading", contentType = "progress") { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            }
            if (mediaLink != null) {
                when (type) {
                    Post.IMAGE_TYPE -> linkActions(host, mediaLink, R.string.share_image_link, R.string.copy_image_link, R.drawable.ic_image_day_night_24dp)
                    Post.GIF_TYPE -> {
                        linkActions(host, mediaLink, R.string.share_gif_link, R.string.copy_gif_link, R.drawable.ic_image_day_night_24dp)
                        post?.mp4Variant?.let { videoActions(host, it) }
                    }
                    Post.VIDEO_TYPE -> videoActions(host, mediaLink)
                    else -> linkActions(host, mediaLink, R.string.share_link, R.string.copy_link, R.drawable.ic_link_day_night_24dp)
                }
            }
        }
    }

    private fun LazyListScope.videoActions(host: BaseActivity, url: String) {
        linkActions(host, url, R.string.share_video_link, R.string.copy_video_link, R.drawable.ic_video_day_night_24dp)
    }

    private fun LazyListScope.linkActions(host: BaseActivity, url: String, share: Int, copy: Int, icon: Int) {
        item(key = "url-$share", contentType = "url") {
            Text(url, Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.primary)
        }
        action(share, icon) { finishAction { host.shareLink(url) } }
        action(copy, R.drawable.ic_copy_day_night_24dp) { finishAction { host.copyLink(url) } }
    }

    private suspend fun fetchComments(host: BaseActivity, post: Post): List<Comment>? =
        suspendCancellableCoroutine { continuation ->
            val retrofit = if (host.accountName == Account.ANONYMOUS_ACCOUNT) mRetrofit else mOauthRetrofit
            FetchComment.fetchComments(
                mExecutor, Handler(Looper.getMainLooper()), retrofit, host.accessToken, host.accountName,
                post.id, null, SortType.Type.BEST, null, false, CommentFilter(),
                object : FetchComment.FetchCommentListener {
                    override fun onFetchCommentSuccess(
                        expandedComments: ArrayList<Comment>, parentId: String?, children: ArrayList<String>,
                    ) = continuation.resume(expandedComments)

                    override fun onFetchCommentFailed() = continuation.resume(null)
                },
            )
        }
}

internal fun shareImage(host: BaseActivity, post: Post, comments: List<Comment>?) {
    val prefs = host.defaultSharedPreferences
    val locale = ConfigurationCompat.getLocales(host.resources.configuration)[0] ?: Locale.getDefault()
    val format = prefs.getString(SharedPreferencesUtils.TIME_FORMAT_KEY, null) ?: SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE
    val strategy = SaveMemoryCenterInisdeDownsampleStrategy(
        SharedPreferencesUtils.getInt(prefs, SharedPreferencesUtils.POST_FEED_MAX_RESOLUTION, "5000000")
    )
    if (comments == null) {
        sharePostAsScreenshot(host, post, host.customThemeWrapper, locale, format, strategy)
    } else {
        sharePostWithCommentsAsScreenshot(host, post, comments, host.customThemeWrapper, locale, format, strategy)
    }
}
