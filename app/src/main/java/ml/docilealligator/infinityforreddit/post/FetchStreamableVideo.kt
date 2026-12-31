package ml.docilealligator.infinityforreddit.post

import android.os.Handler
import androidx.annotation.WorkerThread
import java.util.concurrent.Executor
import javax.inject.Provider
import ml.docilealligator.infinityforreddit.apis.StreamableAPI
import ml.docilealligator.infinityforreddit.asynctasks.TaskRunner
import ml.docilealligator.infinityforreddit.asynctasks.requestOrNull
import ml.docilealligator.infinityforreddit.asynctasks.successBody
import ml.docilealligator.infinityforreddit.thing.StreamableVideo
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.video.FetchVideoLinkListener
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Call
import retrofit2.awaitResponse

object FetchStreamableVideo {
    @JvmStatic
    fun fetchStreamableVideo(
        executor: Executor,
        handler: Handler,
        streamableApiProvider: Provider<StreamableAPI>,
        videoUrl: String?,
        fetchVideoLinkListener: FetchVideoLinkListener,
    ) {
        TaskRunner.launch(executor, handler, work = {
            fetchStreamableVideoSync(streamableApiProvider, videoUrl)
        }) { video -> deliver(video, fetchVideoLinkListener) }
    }

    @WorkerThread
    @JvmStatic
    fun fetchStreamableVideoSync(streamableApiProvider: Provider<StreamableAPI>, videoUrl: String?): StreamableVideo? {
        if (videoUrl.isNullOrBlank()) return null
        return requestOrNull { parse(streamableApiProvider.get().getStreamableData(videoUrl).execute().successBody()) }
    }

    @JvmStatic
    fun fetchStreamableVideoInRecyclerViewAdapter(
        executor: Executor,
        handler: Handler,
        streamableCall: Call<String>,
        fetchVideoLinkListener: FetchVideoLinkListener,
    ) {
        TaskRunner.launch(executor, handler, work = {
            requestOrNull { parse(streamableCall.awaitResponse().successBody()) }
        }) { video -> deliver(video, fetchVideoLinkListener) }
    }

    private fun deliver(video: StreamableVideo?, listener: FetchVideoLinkListener) {
        if (video == null) listener.failed(null) else listener.onFetchStreamableVideoLinkSuccess(video)
    }

    private fun parse(body: String?): StreamableVideo? {
        val json = JSONObject(body ?: return null)
        val title = json.getString(JSONUtils.TITLE_KEY)
        val files = json.getJSONObject(JSONUtils.FILES_KEY)
        val mp4 = files.optJSONObject(JSONUtils.MP4_KEY)?.let(::parseMedia)
        val mobile = files.optJSONObject(JSONUtils.MP4_MOBILE_KEY)?.let(::parseMedia)
        if (mp4 == null && mobile == null) return null
        return StreamableVideo(title, mp4, mobile)
    }

    private fun parseMedia(jsonObject: JSONObject): StreamableVideo.Media? {
        try {
            return StreamableVideo.Media(
                    jsonObject.getString(JSONUtils.URL_KEY),
                    jsonObject.getInt(JSONUtils.WIDTH_KEY),
                    jsonObject.getInt(JSONUtils.HEIGHT_KEY))
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }
}
