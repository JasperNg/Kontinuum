package ml.docilealligator.infinityforreddit.video

import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import androidx.annotation.OptIn
import androidx.annotation.WorkerThread
import androidx.media3.common.util.UnstableApi
import java.util.concurrent.Executor
import javax.inject.Provider
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.ViewVideoActivity
import ml.docilealligator.infinityforreddit.apis.StreamableAPI
import ml.docilealligator.infinityforreddit.apis.VReddIt
import ml.docilealligator.infinityforreddit.extensions.getFileNameFromUrlString
import ml.docilealligator.infinityforreddit.post.FetchPost
import ml.docilealligator.infinityforreddit.post.FetchShortClipVideo
import ml.docilealligator.infinityforreddit.post.FetchStreamableVideo
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.thing.FetchRedgifsVideoLinks
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit

@OptIn(UnstableApi::class)
object VideoLinkFetcher {
    private val postPath = Regex("""/(?:r|user)/\w+/comments/\w+/?\w+/?""")

    @JvmStatic
    fun fetchVideoLink(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        vReddItRetrofit: Retrofit,
        redgifsRetrofit: Retrofit,
        streamableApiProvider: Provider<StreamableAPI>,
        currentAccountSharedPreferences: SharedPreferences,
        videoType: Int,
        redgifsId: String?,
        vRedditItUrl: String?,
        shortCode: String?,
        fetchVideoLinkListener: FetchVideoLinkListener,
    ) {
        when (videoType) {
            ViewVideoActivity.VIDEO_TYPE_STREAMABLE -> FetchStreamableVideo.fetchStreamableVideo(
                executor, handler, streamableApiProvider, shortCode, fetchVideoLinkListener,
            )
            ViewVideoActivity.VIDEO_TYPE_REDGIFS -> FetchRedgifsVideoLinks.fetchRedgifsVideoLinks(
                executor, handler, redgifsRetrofit, currentAccountSharedPreferences,
                redgifsId, fetchVideoLinkListener,
            )
            ViewVideoActivity.VIDEO_TYPE_V_REDD_IT -> loadVReddItVideo(
                executor, handler, retrofit, vReddItRetrofit, redgifsRetrofit, streamableApiProvider,
                currentAccountSharedPreferences, vRedditItUrl, fetchVideoLinkListener,
            )
        }
    }

    @JvmStatic
    @WorkerThread
    fun fetchVideoLinkSync(
        redgifsRetrofit: Retrofit,
        streamableApiProvider: Provider<StreamableAPI>,
        shortClipOkHttpClient: OkHttpClient,
        currentAccountSharedPreferences: SharedPreferences,
        videoType: Int,
        redgifsId: String?,
        shortCode: String?,
        shortClipHost: String?,
        shortClipId: String?,
        shortClipPageUrl: String?,
    ): String? {
        return when (videoType) {
            ViewVideoActivity.VIDEO_TYPE_SHORT_CLIP -> {
                if (shortClipHost == null || shortClipId == null) return null
                val host = try {
                    ShortClipHostUtils.Host.valueOf(shortClipHost)
                } catch (_: IllegalArgumentException) {
                    return null
                }
                FetchShortClipVideo.fetchShortClipVideoSync(shortClipOkHttpClient, host, shortClipId, shortClipPageUrl)
            }
            ViewVideoActivity.VIDEO_TYPE_STREAMABLE ->
                FetchStreamableVideo.fetchStreamableVideoSync(streamableApiProvider, shortCode)?.mp4?.url
            ViewVideoActivity.VIDEO_TYPE_REDGIFS -> FetchRedgifsVideoLinks.fetchRedgifsVideoLinkSync(
                redgifsRetrofit, currentAccountSharedPreferences, redgifsId,
            )
            else -> null
        }
    }

    @JvmStatic
    fun loadVReddItVideo(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        mVReddItRetrofit: Retrofit,
        redgifsRetrofit: Retrofit,
        streamableApiProvider: Provider<StreamableAPI>,
        currentAccountSharedPreferences: SharedPreferences,
        vRedditItUrl: String?,
        fetchVideoLinkListener: FetchVideoLinkListener,
    ) {
        val listener = fetchVideoLinkListener
        val redirectError = R.string.error_fetching_v_redd_it_video_cannot_get_redirect_url
        if (vRedditItUrl.isNullOrBlank()) {
            listener.failed(redirectError)
            return
        }

        val postListener = object : FetchPost.FetchPostListener {
            override fun fetchPostSuccess(post: Post) {
                listener.onFetchVideoFallbackDirectUrlSuccess(post.videoFallBackDirectUrl)
                when {
                    post.isRedgifs -> {
                        val id = post.redgifsId?.substringBefore('-')
                        listener.onChangeFileName("Redgifs-$id.mp4")
                        FetchRedgifsVideoLinks.fetchRedgifsVideoLinks(
                            executor, handler, redgifsRetrofit, currentAccountSharedPreferences, id, listener,
                        )
                    }
                    post.isStreamable -> {
                        val code = post.streamableShortCode
                        listener.onChangeFileName("Streamable-$code.mp4")
                        FetchStreamableVideo.fetchStreamableVideo(executor, handler, streamableApiProvider, code, listener)
                    }
                    post.isImgur -> {
                        val url = post.videoDownloadUrl
                        val name = if (url == null) "Imgur.mp4" else "Imgur-${url.getFileNameFromUrlString()}"
                        listener.onFetchImgurVideoLinkSuccess(post.videoUrl, url, name)
                    }
                    post.videoUrl != null -> listener.onFetchRedditVideoLinkSuccess(
                        post, "${post.subredditName}-${post.id}.mp4",
                    )
                    else -> listener.failed(R.string.error_fetching_v_redd_it_video_cannot_get_video_url)
                }
            }

            override fun fetchPostFailed() {
                listener.failed(R.string.error_fetching_v_redd_it_video_cannot_get_post)
            }
        }

        val call = mVReddItRetrofit.create(VReddIt::class.java).getRedirectUrl(vRedditItUrl)
        call.enqueue(object : Callback<String> {
            override fun onResponse(call: Call<String>, response: Response<String>) {
                if (!response.isSuccessful) return listener.failed(redirectError)
                val uri = Uri.parse(response.raw().request.url.toString())
                val segments = uri.pathSegments
                val postId = segments.getOrNull(segments.lastIndexOf("comments") + 1)
                if (uri.path?.matches(postPath) != true || postId.isNullOrBlank()) {
                    return listener.failed(R.string.error_fetching_v_redd_it_video_cannot_get_post_id)
                }
                FetchPost.fetchPost(executor, handler, retrofit, postId, null, Account.ANONYMOUS_ACCOUNT, postListener)
            }

            override fun onFailure(call: Call<String>, t: Throwable) {
                listener.failed(redirectError)
            }
        })
    }
}
