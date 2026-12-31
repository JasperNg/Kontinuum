package ml.docilealligator.infinityforreddit.subreddit

import android.os.Handler
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.json.JSONException
import org.json.JSONObject

object ParseSubredditData {
    interface ParseSubredditListingDataListener {
        fun onParseSubredditListingDataSuccess(subredditData: ArrayList<SubredditData>, after: String)
        fun onParseSubredditListingDataFail()
    }

    @JvmStatic
    fun parseSubredditDataSync(
        handler: Handler,
        response: String?,
        listener: FetchSubredditData.FetchSubredditDataListener,
    ) {
        val result = try {
            response?.let { parseSubredditDataSync(JSONObject(it).getJSONObject(JSONUtils.DATA_KEY), true) }
        } catch (e: JSONException) {
            null
        }
        handler.post {
            if (result == null) listener.onFetchSubredditDataFail(false)
            else listener.onFetchSubredditDataSuccess(result, 0)
        }
    }

    @JvmStatic
    fun parseSubredditListingDataSync(
        handler: Handler,
        response: String?,
        nsfw: Boolean,
        listener: FetchSubredditData.FetchSubredditListingDataListener,
    ) {
        try {
            val (items, after) = listing(requireNotNull(response), nsfw)
            handler.post { listener.onFetchSubredditListingDataSuccess(items, after) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handler.post(listener::onFetchSubredditListingDataFail)
        }
    }

    @JvmStatic
    fun parseSubredditListingData(
        executor: Executor,
        handler: Handler,
        response: String?,
        nsfw: Boolean,
        listener: ParseSubredditListingDataListener,
    ) {
        if (response == null) return listener.onParseSubredditListingDataFail()
        executor.deliver(handler, { listener.onParseSubredditListingDataFail() }, { (items, after) ->
            listener.onParseSubredditListingDataSuccess(items, after)
        }) { listing(response, nsfw) }
    }

    private fun listing(response: String, nsfw: Boolean): Pair<ArrayList<SubredditData>, String> {
        val data = JSONObject(response).getJSONObject(JSONUtils.DATA_KEY)
        val children = data.getJSONArray(JSONUtils.CHILDREN_KEY)
        val items = ArrayList<SubredditData>(children.length())
        for (i in 0 until children.length()) {
            val item = children.getJSONObject(i).getJSONObject(JSONUtils.DATA_KEY)
            parseSubredditDataSync(item, nsfw)?.let(items::add)
        }
        return items to data.getString(JSONUtils.AFTER_KEY)
    }

    @JvmStatic
    @Throws(JSONException::class)
    fun parseSubredditDataSync(data: JSONObject, nsfw: Boolean): SubredditData? = with(data) {
        val adult = !isNull(JSONUtils.OVER18_KEY) && getBoolean(JSONUtils.OVER18_KEY)
        if (!nsfw && adult) return null
        fun image(key: String) = if (isNull(key)) "" else getString(key)
        SubredditData(
            getString(JSONUtils.NAME_KEY), getString(JSONUtils.DISPLAY_NAME_KEY),
            image(JSONUtils.COMMUNITY_ICON_KEY).ifEmpty { image(JSONUtils.ICON_IMG_KEY) },
            image(JSONUtils.BANNER_BACKGROUND_IMAGE_KEY).ifEmpty { image(JSONUtils.BANNER_IMG_KEY) },
            getString(JSONUtils.PUBLIC_DESCRIPTION_KEY).trim(),
            Utils.modifyMarkdown(getString(JSONUtils.DESCRIPTION_KEY).trim()),
            if (isNull(JSONUtils.SUBSCRIBERS_KEY)) 0 else getInt(JSONUtils.SUBSCRIBERS_KEY),
            getLong(JSONUtils.CREATED_UTC_KEY) * 1000,
            getString(JSONUtils.SUGGESTED_COMMENT_SORT_KEY), adult,
        )
    }
}
