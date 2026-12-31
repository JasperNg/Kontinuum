package ml.docilealligator.infinityforreddit.comment

import android.os.Handler
import android.util.Log
import androidx.annotation.WorkerThread
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.apis.RedditAPIKt
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.post.PostPagingSource
import ml.docilealligator.infinityforreddit.thing.RedditListingSource
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.thing.deliver
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.SavedSearchCache
import ml.docilealligator.infinityforreddit.utils.SavedThingSearchFilter
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit

class CommentDataSource(
    private val executor: Executor,
    private val handler: Handler,
    private val retrofit: Retrofit,
    private val accessToken: String?,
    private val accountName: String,
    private val username: String,
    private val sortType: SortType,
    private val areSavedComments: Boolean,
    private val areLocalSavedComments: Boolean,
    private val searchQuery: String?,
    private val savedSearchCache: SavedSearchCache<Comment>?,
    private val database: RedditDataRoomDatabase,
) : RedditListingSource<Comment>() {
    fun hasPostLiveData() = hasItems

    override fun fetch(
        cursor: String?, success: (List<Comment>, String?) -> Unit, failure: () -> Unit,
    ) {
        executor.deliver(handler, { failure() }, { page: Page -> success(page.items, page.next) }) {
            when {
                areLocalSavedComments -> local(cursor)
                areSavedComments && !searchQuery.isNullOrBlank() -> search(cursor)
                else -> remote(cursor).also {
                    if (accountName == Account.ANONYMOUS_ACCOUNT) {
                        AnonymousSavedComments.markSaved(database, accountName, it.items)
                    }
                }
            }
        }
    }

    override fun errorMessage(initial: Boolean) = if (initial) "Error parsing data" else "Error fetching data"

    private class Page(val items: List<Comment>, val next: String?)

    @WorkerThread
    private fun remote(cursor: String?): Page {
        val api = retrofit.create(RedditAPI::class.java)
        val request = when {
            areSavedComments -> api.getUserSavedCommentsOauth(
                username, PostPagingSource.USER_WHERE_SAVED, cursor, sortType.type, sortType.time,
                APIUtils.getOAuthHeader(accessToken),
            )
            accountName == Account.ANONYMOUS_ACCOUNT ->
                api.getUserComments(username, cursor, sortType.type, sortType.time)
            else -> api.getUserCommentsOauth(
                APIUtils.getOAuthHeader(accessToken), username, cursor, sortType.type, sortType.time,
            )
        }
        val items = ArrayList<Comment>()
        val data = parse(request.execute(), items, false)
        return Page(items, data.getString(JSONUtils.AFTER_KEY).normalized()?.takeUnless { it == cursor })
    }

    @WorkerThread
    private fun search(start: String?): Page {
        if (start == null) savedSearchCache?.snapshot()?.let { return filtered(it, null) }
        val all = ArrayList<Comment>()
        var cursor = start
        var pages = 0
        do {
            val page = remote(cursor)
            all.addAll(page.items)
            cursor = page.next
            pages++
        } while (cursor != null && pages < SEARCH_MAX_PAGES && !isInvalid)
        if (!isInvalid && start == null && cursor == null) savedSearchCache?.set(all)
        return filtered(all, cursor)
    }

    private fun filtered(items: List<Comment>, next: String?) =
        Page(items.filterTo(ArrayList()) { SavedThingSearchFilter.matches(it, searchQuery) }, next)

    @WorkerThread
    private fun local(cursor: String?): Page {
        val searching = !searchQuery.isNullOrBlank()
        if (searching) savedSearchCache?.snapshot()?.let { return filtered(it, null) }
        val items = ArrayList<Comment>()
        var before = if (searching) null else cursor?.toLong()
        do {
            before = loadLocalPage(before, items)
        } while (searching && before != null && !isInvalid)
        if (!searching) return Page(items, before?.toString())
        if (!isInvalid) savedSearchCache?.set(items)
        return filtered(items, null)
    }

    /** Advance by stored rows, including comments Reddit could no longer return. */
    @WorkerThread
    private fun loadLocalPage(before: Long?, out: MutableList<Comment>): Long? {
        val api = retrofit.create(RedditAPIKt::class.java)
        if (accountName == Account.ANONYMOUS_ACCOUNT) {
            val rows = database.anonymousSavedCommentDao().getPage(accountName, before)
            if (rows.isEmpty()) return null
            val refs = rows.map { CommentLookup.Ref(it.id, it.linkId) }
            parse(CommentLookup.forApi(api).loadBlocking(refs), out, true)
            return if (rows.size < 25) null else rows.last().time
        }
        val rows = database.localSavedThingDao().getPromotedCommentsSync(accountName, before)
        if (rows.isEmpty()) return null
        val refs = rows.map { CommentLookup.Ref(it.fullName.removePrefix("t1_"), it.linkId) }
        val lookup = CommentLookup.forOauthApi(api, APIUtils.getOAuthHeader(accessToken), APIUtils.useOldApiInfo())
        parse(lookup.loadBlocking(refs), out, true)
        return if (rows.size < 25) null else rows.last().time
    }

    private fun parse(response: Response<String>, out: MutableList<Comment>, saved: Boolean): JSONObject {
        check(response.isSuccessful)
        val data = JSONObject(requireNotNull(response.body())).getJSONObject(JSONUtils.DATA_KEY)
        val children = data.getJSONArray(JSONUtils.CHILDREN_KEY)
        for (i in 0 until children.length()) {
            try {
                val item = children.getJSONObject(i).getJSONObject(JSONUtils.DATA_KEY)
                val comment = ParseComment.parseSingleComment(item, 0)
                if (saved) comment.isSaved = true
                out.add(comment)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("CommentDataSource", "Skipping invalid comment", e)
            }
        }
        return data
    }

    private companion object {
        const val SEARCH_MAX_PAGES = 40
    }
}
