package ml.docilealligator.infinityforreddit.user

import android.os.Handler
import android.util.Log
import androidx.annotation.WorkerThread
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import org.json.JSONObject
import retrofit2.Retrofit

class UserProfileImagesBatchLoader(
    private val executor: Executor,
    private val handler: Handler,
    private val database: RedditDataRoomDatabase,
    private val retrofit: Retrofit,
    private val oauthRetrofit: Retrofit,
) {
    fun interface LoadIconListener {
        fun loadIconSuccess(subredditOrUserName: String, iconUrl: String?)
    }

    private val lock = Any()
    private val images = HashMap<String, String>()
    private val queue = LinkedHashMap<String, String?>()
    private val listeners = HashMap<String, LoadIconListener>()
    private var loading = false

    fun loadAuthorImagesInPosts(accessToken: String?, posts: List<Post>, listener: LoadIconListener) {
        load(accessToken, posts, listener, { it.authorFullname }, { it.author })
    }

    fun loadAuthorImagesInComments(accessToken: String?, comments: List<Comment>, listener: LoadIconListener) {
        load(accessToken, comments, listener, { it.authorFullName }, { it.author })
    }

    private inline fun <T> load(
        token: String?, items: List<T>, listener: LoadIconListener,
        fullName: (T) -> String?, username: (T) -> String?,
    ) {
        // Only the first author is requested. The rest of the batch warms the cache.
        val first = items.firstNotNullOfOrNull { fullName(it)?.takeIf(String::isNotEmpty) } ?: return
        val cached = synchronized(lock) {
            images[first] ?: run {
                listeners[first] = listener
                for (item in items) {
                    val id = fullName(item)
                    if (!id.isNullOrEmpty() && id !in images) queue[id] = username(item) ?: queue[id]
                }
                if (loading) return
                loading = true
                null
            }
        }
        if (cached != null) listener.loadIconSuccess(first, cached)
        else executor.execute { drain(token) }
    }

    @WorkerThread
    private fun drain(token: String?) {
        while (true) {
            val batch = synchronized(lock) {
                if (queue.isEmpty()) {
                    loading = false
                    return
                }
                val entries = queue.entries.iterator()
                val pending = LinkedHashMap<String, String?>()
                while (entries.hasNext() && pending.size < BATCH_SIZE) {
                    val entry = entries.next()
                    pending[entry.key] = entry.value
                    entries.remove()
                }
                pending
            }
            try {
                // Room indexes by username, while the API and UI use t2_ fullnames.
                for ((id, username) in batch) {
                    if (username == null || synchronized(lock) { id !in listeners }) continue
                    val user = database.userDao().getUserData(username) ?: continue
                    complete(id, user.iconUrl, true)
                }
                val ids = synchronized(lock) { batch.keys.filterNot { it in images } }
                if (ids.isEmpty()) continue
                val names = ids.joinToString(",")
                val response = if (token == null) {
                    retrofit.create(RedditAPI::class.java).loadPartialUserData(names)
                } else {
                    oauthRetrofit.create(RedditAPI::class.java)
                        .loadPartialUserDataOauth(names, APIUtils.getOAuthHeader(token))
                }.execute()
                check(response.isSuccessful)
                val data = JSONObject(requireNotNull(response.body()))
                for (id in ids) {
                    val url = data.optJSONObject(id)?.optString(JSONUtils.PROFILE_IMG_KEY)
                        ?.takeUnless { it == "null" }?.replace("&amp;", "&")
                    complete(id, url, url != null)
                }
            } catch (e: CancellationException) {
                synchronized(lock) { loading = false }
                throw e
            } catch (e: Exception) {
                Log.e("UserProfileImages", "Could not load avatar batch", e)
                for (id in batch.keys) complete(id, null, true)
            }
        }
    }

    private fun complete(id: String, url: String?, cache: Boolean) {
        val listener = synchronized(lock) {
            if (cache) images.putIfAbsent(id, url.orEmpty())
            queue.remove(id)
            listeners.remove(id)
        }
        if (listener != null) handler.post { listener.loadIconSuccess(id, url) }
    }

    companion object {
        const val BATCH_SIZE = 100
    }
}
