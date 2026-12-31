package ml.docilealligator.infinityforreddit.thing

import android.content.Context
import android.widget.Toast
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object VoteThing {
    interface VoteThingListener {
        fun onVoteThingSuccess(position: Int)
        fun onVoteThingFail(position: Int)
    }

    interface VoteThingWithoutPositionListener {
        fun onVoteThingSuccess()
        fun onVoteThingFail()
    }

    @JvmStatic
    fun voteThing(
        context: Context,
        retrofit: Retrofit,
        accessToken: String?,
        listener: VoteThingListener,
        fullName: String,
        point: String,
        position: Int,
    ) {
        vote(context.applicationContext, retrofit, accessToken, fullName, point) { success ->
            if (success) listener.onVoteThingSuccess(position) else listener.onVoteThingFail(position)
        }
    }

    @JvmStatic
    fun voteThing(
        context: Context,
        retrofit: Retrofit,
        accessToken: String?,
        listener: VoteThingWithoutPositionListener,
        fullName: String,
        point: String,
    ) {
        vote(context.applicationContext, retrofit, accessToken, fullName, point) { success ->
            if (success) listener.onVoteThingSuccess() else listener.onVoteThingFail()
        }
    }

    private fun vote(
        context: Context, retrofit: Retrofit, token: String?, fullName: String, point: String,
        result: (Boolean) -> Unit,
    ) {
        val params = mapOf(APIUtils.DIR_KEY to point, APIUtils.ID_KEY to fullName, APIUtils.RANK_KEY to APIUtils.RANK)
        retrofit.create(RedditAPI::class.java).voteThing(APIUtils.getOAuthHeader(token), params)
            .enqueueResult({ error ->
                result(false)
                Toast.makeText(context, "Network error Body: ${error.message}", Toast.LENGTH_LONG).show()
            }) { response ->
                result(response.isSuccessful)
                if (!response.isSuccessful) {
                    Toast.makeText(context, "Code ${response.code()} Body: ${response.body()}", Toast.LENGTH_LONG).show()
                }
            }
    }
}
