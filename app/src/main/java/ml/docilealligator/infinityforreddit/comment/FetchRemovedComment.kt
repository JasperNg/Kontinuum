package ml.docilealligator.infinityforreddit.comment

import ml.docilealligator.infinityforreddit.apis.ArcticShiftAPI
import ml.docilealligator.infinityforreddit.post.FetchRemovedPost
import ml.docilealligator.infinityforreddit.thing.enqueueSuccess
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit

object FetchRemovedComment {
    interface FetchRemovedCommentListener {
        fun fetchSuccess(recoveredMarkdown: String, recoveredAuthor: String?, recoveredAuthorFlair: String?, recoveredAuthorFlairHTML: String?)
        fun fetchFailed()
    }

    @JvmStatic
    fun fetchRemovedComment(
        arcticShiftRetrofit: Retrofit,
        comment: Comment,
        listener: FetchRemovedCommentListener,
    ) {
        val id = comment.id ?: return listener.fetchFailed()
        arcticShiftRetrofit.create(ArcticShiftAPI::class.java).getRemovedComments(id)
            .enqueueSuccess(listener::fetchFailed) { body ->
                val result = body?.let { parseResults(it)[id] }
                if (result == null) listener.fetchFailed()
                else listener.fetchSuccess(result.body, result.author, result.authorFlair, result.authorFlairHTML)
            }
    }

    class Result(
        @JvmField val body: String,
        @JvmField val author: String?,
        @JvmField val authorFlair: String?,
        @JvmField val authorFlairHTML: String?,
    )

    @JvmStatic
    fun parseResults(responseBody: String): Map<String, Result> = try {
        parseResults(JSONObject(responseBody))
    } catch (e: JSONException) {
        emptyMap()
    }

    // Bulk recovery already parsed the envelope to check for archive throttling.
    @JvmStatic
    fun parseResults(payload: JSONObject): Map<String, Result> {
        val items = payload.optJSONArray("data") ?: return emptyMap()
        val results = HashMap<String, Result>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val id = item.text("id") ?: continue
            val body = item.text("body") ?: continue
            if (FetchRemovedPost.isRemovalPlaceholder(body)) continue
            val author = item.text("author")?.takeUnless(FetchRemovedPost::isRemovalPlaceholder)
            results[id] = Result(
                body, author,
                author?.let { FetchRemovedPost.parseAuthorFlairText(item) },
                author?.let { FetchRemovedPost.parseAuthorFlairHtml(item) },
            )
        }
        return results
    }

    private fun JSONObject.text(key: String): String? =
        if (isNull(key)) null else optString(key).takeUnless(String::isBlank)
}
