package ml.docilealligator.infinityforreddit.user

import android.os.Handler
import android.util.Log
import androidx.annotation.WorkerThread
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Retrofit

object FetchUserData {
    interface FetchUserDataListener {
        fun onFetchUserDataSuccess(userData: UserData)
        fun onFetchUserDataFailed()
    }

    interface FetchUserListingDataListener {
        fun onFetchUserListingDataSuccess(userData: List<UserData>, after: String?)
        fun onFetchUserListingDataFailed()
    }

    @JvmStatic
    fun fetchUserData(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        userName: String,
        listener: FetchUserDataListener,
    ) {
        fetchUserData(executor, handler, null, null, retrofit, null, userName, listener)
    }

    @JvmStatic
    fun fetchUserData(
        executor: Executor,
        handler: Handler,
        database: RedditDataRoomDatabase?,
        oauthRetrofit: Retrofit?,
        retrofit: Retrofit?,
        accessToken: String?,
        username: String,
        listener: FetchUserDataListener,
    ) {
        executor.deliver(handler, { listener.onFetchUserDataFailed() }, listener::onFetchUserDataSuccess) {
            val publicFirst = retrofit != null && (database == null || oauthRetrofit == null)
            val publicUser = if (publicFirst) {
                retrofit?.let { load(it.create(RedditAPI::class.java).getUserData(username)) }
            } else null
            val user = publicUser ?: oauthRetrofit?.let {
                load(it.create(RedditAPI::class.java).getUserDataOauth(APIUtils.getOAuthHeader(accessToken), username))
            }
            requireNotNull(user)
            database?.accountDao()?.updateAccountInfo(
                user.name, user.iconUrl, user.banner, user.totalKarma, user.isMod,
            )
            user
        }
    }

    @JvmStatic
    fun fetchUserListingData(
        executor: Executor,
        handler: Handler,
        retrofit: Retrofit,
        query: String,
        after: String?,
        sortType: SortType.Type,
        nsfw: Boolean,
        listener: FetchUserListingDataListener,
    ) {
        val api = retrofit.create(RedditAPI::class.java)
        api.searchUsers(query, after, sortType, if (nsfw) 1 else 0).enqueueSuccess(listener::onFetchUserListingDataFailed) { body ->
            executor.deliver(handler, { listener.onFetchUserListingDataFailed() }, { (items, cursor) ->
                listener.onFetchUserListingDataSuccess(items, cursor)
            }) {
                val items = ArrayList<UserData>()
                var cursor: String? = null
                if (body != "\"{}\"") {
                    val data = JSONObject(requireNotNull(body)).getJSONObject(JSONUtils.DATA_KEY)
                    cursor = data.getString(JSONUtils.AFTER_KEY)
                    val children = data.getJSONArray(JSONUtils.CHILDREN_KEY)
                    for (i in 0 until children.length()) {
                        try {
                            items.add(parseUserDataBase(children.getJSONObject(i), false))
                        } catch (e: JSONException) {
                            Log.e("FetchUserData", "Skipping invalid user", e)
                        }
                    }
                }
                // Reddit search can omit even an exact username match.
                if (after == null) {
                    load(api.getUserData(query), false)?.let { exact ->
                        items.removeAll { it.name.equals(exact.name, ignoreCase = true) }
                        items.add(0, exact)
                    }
                }
                items to cursor
            }
        }
    }

    @WorkerThread
    private fun load(call: Call<String>, fullKarma: Boolean = true): UserData? = try {
        val response = call.execute()
        if (response.isSuccessful) response.body()?.let { parseUserDataBase(JSONObject(it), fullKarma) } else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    @JvmStatic
    @WorkerThread
    @Throws(JSONException::class)
    fun parseUserDataBase(userDataJson: JSONObject, parseFullKarma: Boolean): UserData =
        with(userDataJson.getJSONObject(JSONUtils.DATA_KEY)) {
            val profile = optJSONObject(JSONUtils.SUBREDDIT_KEY)
            val links = getInt(JSONUtils.LINK_KARMA_KEY)
            val comments = getInt(JSONUtils.COMMENT_KARMA_KEY)
            UserData(
                getString(JSONUtils.NAME_KEY), getString(JSONUtils.ICON_IMG_KEY),
                profile?.getString(JSONUtils.BANNER_IMG_KEY).orEmpty(), links, comments,
                if (parseFullKarma) getInt(JSONUtils.AWARDER_KARMA_KEY) else 0,
                if (parseFullKarma) getInt(JSONUtils.AWARDEE_KARMA_KEY) else 0,
                if (parseFullKarma) getInt(JSONUtils.TOTAL_KARMA_KEY) else links + comments,
                getLong(JSONUtils.CREATED_UTC_KEY) * 1000,
                getBoolean(JSONUtils.IS_GOLD_KEY), getBoolean(JSONUtils.IS_FRIEND_KEY),
                profile != null, profile?.getBoolean(JSONUtils.OVER_18_KEY) ?: false,
                profile?.getString(JSONUtils.PUBLIC_DESCRIPTION_KEY).orEmpty(),
                profile?.getString(JSONUtils.TITLE_KEY).orEmpty(), getBoolean(JSONUtils.IS_MOD_KEY),
            )
        }
}
