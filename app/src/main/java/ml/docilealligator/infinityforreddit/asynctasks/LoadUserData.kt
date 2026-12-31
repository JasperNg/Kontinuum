package ml.docilealligator.infinityforreddit.asynctasks

import android.os.Handler
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.user.UserData
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

object LoadUserData {

    @JvmStatic
    fun loadUserData(
        executor: Executor,
        handler: Handler,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        userName: String,
        oauthRetrofit: Retrofit?,
        retrofit: Retrofit,
        loadUserDataAsyncTaskListener: LoadUserDataAsyncTaskListener,
    ) {
        TaskRunner.launch(executor, handler, work = { dispatcher ->
            loadUserData(redditDataRoomDatabase, accessToken, userName, oauthRetrofit, retrofit, dispatcher)
        }) { result ->
            loadUserDataAsyncTaskListener.loadUserDataSuccess(result)
        }
    }

    suspend fun loadUserData(
        redditDataRoomDatabase: RedditDataRoomDatabase,
        accessToken: String?,
        userName: String,
        oauthRetrofit: Retrofit?,
        retrofit: Retrofit,
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
    ): String? = withContext(dispatcher) {
        redditDataRoomDatabase.userDao().getUserData(userName)?.let { return@withContext it.iconUrl }
        val user = requestOrNull {
            val call = if (oauthRetrofit != null) {
                oauthRetrofit.create(RedditAPI::class.java).getUserDataOauth(APIUtils.getOAuthHeader(accessToken), userName)
            } else {
                retrofit.create(RedditAPI::class.java).getUserData(userName)
            }
            val body = call.awaitResponse().successBody() ?: return@requestOrNull null
            parseUser(JSONObject(body).getJSONObject(JSONUtils.DATA_KEY))
        } ?: return@withContext null

        redditDataRoomDatabase.accountDao().updateAccountInfo(
            user.name, user.iconUrl, user.banner, user.totalKarma, user.isMod,
        )
        InsertUserData.insertUserData(redditDataRoomDatabase, user, dispatcher)
        user.iconUrl
    }

    // A profile without a subreddit cannot be followed and has no banner or description.
    private fun parseUser(data: JSONObject): UserData {
        val profile = data.optJSONObject(JSONUtils.SUBREDDIT_KEY)
        return UserData(
            data.getString(JSONUtils.NAME_KEY),
            data.getString(JSONUtils.ICON_IMG_KEY),
            profile?.getString(JSONUtils.BANNER_IMG_KEY).orEmpty(),
            data.getInt(JSONUtils.LINK_KARMA_KEY),
            data.getInt(JSONUtils.COMMENT_KARMA_KEY),
            data.getInt(JSONUtils.AWARDER_KARMA_KEY),
            data.getInt(JSONUtils.AWARDEE_KARMA_KEY),
            data.getInt(JSONUtils.TOTAL_KARMA_KEY),
            data.getLong(JSONUtils.CREATED_UTC_KEY) * 1000,
            data.getBoolean(JSONUtils.IS_GOLD_KEY),
            data.getBoolean(JSONUtils.IS_FRIEND_KEY),
            profile != null,
            profile?.getBoolean(JSONUtils.OVER_18_KEY) ?: false,
            profile?.getString(JSONUtils.PUBLIC_DESCRIPTION_KEY).orEmpty(),
            profile?.getString(JSONUtils.TITLE_KEY).orEmpty(),
            data.getBoolean(JSONUtils.IS_MOD_KEY),
        )
    }

    fun interface LoadUserDataAsyncTaskListener {
        fun loadUserDataSuccess(iconImageUrl: String?)
    }
}
