package ml.docilealligator.infinityforreddit.thing

import android.os.Handler
import android.util.Log
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.subreddit.ParseSubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit

object FetchSubscribedThing {
    interface FetchSubscribedThingListener {
        fun onFetchSubscribedThingSuccess(
            subscribedSubredditData: ArrayList<SubscribedSubredditData>,
            subscribedUserData: ArrayList<SubscribedUserData>,
            subredditData: ArrayList<SubredditData>,
        )
        fun onFetchSubscribedThingFail()
    }

    @JvmStatic
    fun fetchSubscribedThing(
        executor: Executor,
        handler: Handler,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String,
        lastItem: String?,
        subscribedSubredditData: ArrayList<SubscribedSubredditData>,
        subscribedUserData: ArrayList<SubscribedUserData>,
        subredditData: ArrayList<SubredditData>,
        listener: FetchSubscribedThingListener,
    ) {
        executor.deliver(handler, { listener.onFetchSubscribedThingFail() }, {
            listener.onFetchSubscribedThingSuccess(subscribedSubredditData, subscribedUserData, subredditData)
        }) {
            val api = oauthRetrofit.create(RedditAPI::class.java)
            val headers = APIUtils.getOAuthHeader(accessToken)
            var cursor = lastItem
            do {
                val response = api.getSubscribedThing(cursor, headers).execute()
                check(response.isSuccessful)
                val data = JSONObject(requireNotNull(response.body())).getJSONObject(JSONUtils.DATA_KEY)
                val children = data.getJSONArray(JSONUtils.CHILDREN_KEY)
                for (i in 0 until children.length()) {
                    try {
                        val item = children.getJSONObject(i).getJSONObject(JSONUtils.DATA_KEY)
                        val name = item.getString(JSONUtils.DISPLAY_NAME_KEY)
                        val favorite = item.getBoolean(JSONUtils.USER_HAS_FAVORITED_KEY)
                        if (item.getString(JSONUtils.SUBREDDIT_TYPE_KEY) == JSONUtils.SUBREDDIT_TYPE_VALUE_USER) {
                            val icon = item.optString(JSONUtils.COMMUNITY_ICON_KEY).takeUnless { it.isEmpty() || it == "null" }
                                ?: item.optString(JSONUtils.ICON_IMG_KEY).takeUnless { it == "null" }.orEmpty()
                            if (name.length > 2) {
                                subscribedUserData.add(SubscribedUserData(name.substring(2), icon, accountName, favorite))
                            }
                        } else {
                            val sub = ParseSubredditData.parseSubredditDataSync(item, true) ?: continue
                            subscribedSubredditData.add(SubscribedSubredditData(sub.id, name, sub.iconUrl, accountName, favorite))
                            subredditData.add(sub)
                        }
                    } catch (e: JSONException) {
                        Log.e("FetchSubscribedThing", "Skipping invalid subscription", e)
                    }
                }
                val next = data.getString(JSONUtils.AFTER_KEY)
                if (next == cursor || next == "null" || next.isEmpty()) break
                cursor = next
            } while (true)
        }
    }
}
