package ml.docilealligator.infinityforreddit.multireddit

import android.os.Handler
import android.util.Log
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object ParseMultiReddit {
    interface ParseMultiRedditsListListener {
        fun success(multiReddits: ArrayList<MultiReddit>)
        fun failed()
    }

    interface ParseMultiRedditListener {
        fun success()
        fun failed()
    }

    @JvmStatic
    fun parseMultiRedditsList(
        executor: Executor,
        handler: Handler,
        response: String?,
        listener: ParseMultiRedditsListListener,
    ) {
        executor.deliver(handler, { listener.failed() }, listener::success) {
            val items = JSONArray(requireNotNull(response))
            val result = ArrayList<MultiReddit>(items.length())
            for (i in 0 until items.length()) {
                try {
                    result.add(parseMultiReddit(items.getJSONObject(i).getJSONObject(JSONUtils.DATA_KEY)))
                } catch (e: JSONException) {
                    Log.e("ParseMultiReddit", "Skipping invalid multireddit", e)
                }
            }
            result
        }
    }

    @JvmStatic
    fun parseAndSaveMultiReddit(
        executor: Executor,
        handler: Handler,
        response: String?,
        database: RedditDataRoomDatabase,
        listener: ParseMultiRedditListener,
    ) {
        executor.deliver(handler, { listener.failed() }, { listener.success() }) {
            val data = JSONObject(requireNotNull(response)).getJSONObject(JSONUtils.DATA_KEY)
            database.multiRedditDao().insert(parseMultiReddit(data))
        }
    }

    @JvmStatic
    fun parseSubredditsInMultiReddit(subredditsArray: JSONArray): ArrayList<ExpandedSubredditInMultiReddit> {
        val result = ArrayList<ExpandedSubredditInMultiReddit>(subredditsArray.length())
        for (i in 0 until subredditsArray.length()) {
            try {
                val item = subredditsArray.getJSONObject(i)
                val data = item.optJSONObject(JSONUtils.DATA_KEY)
                val icon = if (data == null || data.isNull(JSONUtils.COMMUNITY_ICON_KEY)) null
                    else data.getString(JSONUtils.COMMUNITY_ICON_KEY)
                result.add(ExpandedSubredditInMultiReddit(item.getString(JSONUtils.NAME_KEY), icon))
            } catch (e: JSONException) {
                Log.e("ParseMultiReddit", "Skipping invalid subreddit", e)
            }
        }
        return result
    }

    internal fun parseMultiReddit(data: JSONObject) = with(data) {
        MultiReddit(
            getString(JSONUtils.PATH_KEY), getString(JSONUtils.DISPLAY_NAME_KEY),
            getString(JSONUtils.NAME_KEY), getString(JSONUtils.DESCRIPTION_MD_KEY),
            getString(JSONUtils.COPIED_FROM_KEY), getString(JSONUtils.ICON_URL_KEY),
            getString(JSONUtils.VISIBILITY_KEY), getString(JSONUtils.OWNER_KEY),
            getInt(JSONUtils.NUM_SUBSCRIBERS_KEY), getLong(JSONUtils.CREATED_UTC_KEY),
            getBoolean(JSONUtils.OVER_18_KEY), getBoolean(JSONUtils.IS_SUBSCRIBER_KEY),
            getBoolean(JSONUtils.IS_FAVORITED_KEY), parseSubredditsInMultiReddit(getJSONArray(JSONUtils.SUBREDDITS_KEY)),
        )
    }
}
