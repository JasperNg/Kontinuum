package ml.docilealligator.infinityforreddit.localsaved

import android.content.Context
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.utils.APIUtils
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit

/** Keeps signed-in saves recoverable if Reddit silently drops them from the saved listing. */
object LocalSaved {
    private const val MAX_RECONCILE_PAGES = 10
    private val reconciling = AtomicBoolean()
    private val localExecutor = Executors.newSingleThreadExecutor()

    @JvmStatic
    fun isEnabledForAccount(accountName: String?) = !Account.isAnonymous(accountName)

    private fun database(context: Context) = (context.applicationContext as Infinity).mRedditDataRoomDatabase

    @JvmStatic
    fun onSaved(
        context: Context,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String?,
        fullName: String?,
        linkId: String?,
    ) = onSaved(database(context), localExecutor, oauthRetrofit, accessToken, accountName, fullName, linkId)

    @JvmStatic
    fun onUnsaved(context: Context, accountName: String?, fullName: String?) =
        onUnsaved(database(context), localExecutor, accountName, fullName)

    @JvmStatic
    fun reconcile(context: Context, oauthRetrofit: Retrofit, accessToken: String?, accountName: String?) =
        reconcile(database(context), oauthRetrofit, accessToken, accountName)

    @JvmStatic
    fun onSaved(
        db: RedditDataRoomDatabase,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String?,
        fullName: String?,
    ) = onSaved(db, localExecutor, oauthRetrofit, accessToken, accountName, fullName)

    @JvmStatic
    fun onUnsaved(db: RedditDataRoomDatabase, accountName: String?, fullName: String?) =
        onUnsaved(db, localExecutor, accountName, fullName)

    /** A comment also needs its parent post ID so it can be fetched through its focused thread. */
    @JvmStatic
    @JvmOverloads
    fun onSaved(
        db: RedditDataRoomDatabase,
        executor: Executor,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String?,
        fullName: String?,
        linkId: String? = null,
    ) {
        if (accountName == null || !isEnabledForAccount(accountName) || fullName.isNullOrEmpty()) return
        executor.execute {
            val thing = LocalSavedThing(accountName, fullName, LocalSavedState.PENDING, System.currentTimeMillis())
            thing.linkId = linkId?.takeIf { it.isNotEmpty() }
            db.localSavedThingDao().insert(thing)
            reconcile(db, oauthRetrofit, accessToken, accountName)
        }
    }

    @JvmStatic
    fun onUnsaved(db: RedditDataRoomDatabase, executor: Executor, accountName: String?, fullName: String?) {
        if (accountName == null || !isEnabledForAccount(accountName) || fullName.isNullOrEmpty()) return
        executor.execute { db.localSavedThingDao().delete(accountName, fullName) }
    }

    /** Run at most one network walk at a time, away from the shared executor. */
    @JvmStatic
    fun reconcile(db: RedditDataRoomDatabase, oauthRetrofit: Retrofit, accessToken: String?, accountName: String?) {
        if (accountName == null || !isEnabledForAccount(accountName)) return
        if (!reconciling.compareAndSet(false, true)) return
        localExecutor.execute {
            try {
                reconcileInternal(db, oauthRetrofit, accessToken, accountName)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The next save or refresh will retry without treating a failed walk as an empty listing.
            } finally {
                reconciling.set(false)
            }
        }
    }

    private fun reconcileInternal(
        db: RedditDataRoomDatabase,
        oauthRetrofit: Retrofit,
        accessToken: String?,
        accountName: String,
    ) {
        val dao = db.localSavedThingDao()
        val pending = dao.getByState(accountName, LocalSavedState.PENDING)
        val promoted = dao.getByState(accountName, LocalSavedState.PROMOTED)
        if (pending.isEmpty() && promoted.isEmpty()) return

        val missing = pending.mapTo(hashSetOf()) { it.fullName }
        promoted.mapTo(missing) { it.fullName }
        val api = oauthRetrofit.create(RedditAPI::class.java)
        var after: String? = null
        for (page in 0 until MAX_RECONCILE_PAGES) {
            val response = api.getSavedThingsForReconcileOauth(
                APIUtils.getOAuthHeader(accessToken), accountName, "saved", after
            ).execute()
            if (!response.isSuccessful) return
            after = checkPage(response.body() ?: return, missing)
            if (missing.isEmpty() || after == null) break
        }

        // Never promote unseen saves when the page cap truncated the listing.
        db.runInTransaction {
            for (item in pending) {
                if (item.fullName !in missing) {
                    dao.delete(accountName, item.fullName)
                } else if (after == null) {
                    dao.setState(accountName, item.fullName, LocalSavedState.PROMOTED)
                }
            }
            for (item in promoted) {
                if (item.fullName !in missing) dao.delete(accountName, item.fullName)
            }
        }
    }

    /** A malformed page must abort reconciliation before any marker changes. */
    private fun checkPage(body: String, missing: MutableSet<String>): String? {
        val data = JSONObject(body).getJSONObject("data")
        val children = data.getJSONArray("children")
        for (i in 0 until children.length()) {
            val child = children.getJSONObject(i).getJSONObject("data")
            val name = child.opt("name") as? String
            if (name.isNullOrBlank()) throw JSONException("Missing saved item name")
            missing.remove(name)
        }
        return when (val token = data.get("after")) {
            JSONObject.NULL -> null
            is String -> token.ifEmpty { null }
            else -> throw JSONException("Invalid saved listing cursor")
        }
    }
}
