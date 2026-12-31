package ml.docilealligator.infinityforreddit.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.WorkerThread
import java.io.File
import java.util.ArrayList
import java.util.concurrent.Executors
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.post.ParsePost
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Hard-TTL cache for the Profile "Saved" tab (server-side saved posts). Kontinuum has no per-post
 * offline body store to reuse (unlike Slide's `OfflineSubreddit`) and [Post] has no JSON
 * serializer, so bodies are cached as the raw `/saved` listing JSON in the app cache dir and
 * rebuilt through the existing [ParsePost.parsePostsSync] on load. A small per-(account, category)
 * index plus freshness metadata lives in this class's own [SharedPreferences].
 *
 * Within [SAVED_CACHE_TTL_MS] the cached list is served with no network call; past it the caller
 * refetches. In-app save/unsave and account switches call [invalidate]. The cache is keyed by
 * username so one account never sees another's saved items even before invalidation.
 */
object SavedPostCache {
    /** How long a cached saved list is trusted before a refetch is required. */
    const val SAVED_CACHE_TTL_MS: Long = 30 * 60 * 1000L // 30 minutes

    private const val PREFS = "saved_post_cache"
    private const val CACHE_SUBDIR = "saved_post_cache"
    private const val SUFFIX_TIME = ".t" // cachedAt, millis (long)
    private const val SUFFIX_COMPLETE = ".c" // whole saved list captured (boolean)

    private val WRITE_EXECUTOR = Executors.newSingleThreadExecutor()

    // Bumped synchronously by invalidate() so a freshness check right after it returns false even
    // before the background prefs clear has run -- an entry stamped before this instant is stale.
    // Process-lifetime only; after a restart the persisted (cleared) timestamp governs.
    @Volatile private var lastInvalidatedAt: Long = 0L

    @JvmStatic
    private fun prefs(): SharedPreferences? {
        val c = Infinity.getAppContext()
        return (if (c == null) null else c.getSharedPreferences(PREFS, Context.MODE_PRIVATE))
    }

    @JvmStatic
    private fun key(username: String?, category: String?): String =
        username.orEmpty() + "|" + category.orEmpty()

    @JvmStatic
    private fun cacheFile(context: Context, key: String): File {
        val dir = File(context.cacheDir, CACHE_SUBDIR)
        return File(dir, sanitize(key) + ".json")
    }

    private val unsafeFilenameChars = Regex("[^a-zA-Z0-9_]")

    @JvmStatic
    private fun sanitize(key: String): String {
        // Keep the name readable but filesystem-safe; the hash disambiguates otherwise-equal names.
        return key.replace(unsafeFilenameChars, "_") + "_" + Integer.toHexString(key.hashCode())
    }

    /** Result of a successful [load]. */
    class Cached {
        @JvmField val posts: ArrayList<Post>
        @JvmField val cachedAt: Long
        @JvmField val complete: Boolean

        constructor(posts: ArrayList<Post>, cachedAt: Long, complete: Boolean) {
            this.posts = posts
            this.cachedAt = cachedAt
            this.complete = complete
        }
    }

    /** True if a cache entry for this key exists and is still within the TTL. */
    @JvmStatic
    fun isFresh(username: String?, category: String?): Boolean {
        val prefs = prefs()
        if (prefs == null) {
            return false
        }
        val t: Long = prefs.getLong(key(username, category) + SUFFIX_TIME, 0L)
        return t > 0 &&
            t > lastInvalidatedAt &&
            (System.currentTimeMillis() - t) < SAVED_CACHE_TTL_MS
    }

    /**
     * Rebuild the cached saved list. Reads the cache file, so it MUST be called off the main
     * thread. Returns `null` on a miss -- including when the body file is gone (the OS can clear
     * the cache dir), so a partial list is never mistaken for the complete one. The current
     * `postFilter` is re-applied on load, so filter changes need no invalidation.
     */
    @WorkerThread
    @JvmStatic
    fun load(
        username: String?,
        category: String?,
        postFilter: PostFilter,
        readPostsList: ReadPostsListInterface?,
    ): Cached? {
        val context = Infinity.getAppContext()
        val prefs = prefs()
        if (context == null || prefs == null) {
            return null
        }
        val k = key(username, category)
        val t: Long = prefs.getLong(k + SUFFIX_TIME, 0L)
        if (t <= 0) {
            return null
        }
        val complete = prefs.getBoolean(k + SUFFIX_COMPLETE, false)

        val file = cacheFile(context, k)
        if (!file.exists()) {
            return null // the body file is missing -> treat the whole cache as a miss
        }
        val json = readTextFromFile(file)
        if (json == null || json.isEmpty()) {
            return null
        }
        val parsed = ParsePost.parsePostsSync(json, -1, postFilter, readPostsList)
        if (parsed == null) {
            return null
        }
        val posts = ArrayList<Post>(parsed.size)
        for (p in parsed) {
            p.isSaved = true
            posts.add(p)
        }
        return Cached(posts, t, complete)
    }

    /**
     * Persist `children` (the ordered, unfiltered t3 listing children) as the saved cache for this
     * key, stamping "now". Both the JSON serialization and the file write run on a background
     * executor, so this is safe (and cheap) to call from the main thread or the paging thread.
     * `complete` records whether the entire saved list was captured (required before search /
     * instant-open trust the cache).
     */
    @JvmStatic
    fun store(username: String?, category: String?, children: JSONArray?, complete: Boolean) {
        if (children == null) {
            return
        }
        val k = key(username, category)
        // Stamp the moment the snapshot was taken, not when the background write lands, so that an
        // invalidate() racing this store correctly wins: a cachedAt captured before the invalidate
        // is
        // < lastInvalidatedAt, so isFresh() rejects it (see the guard there). The source stops
        // mutating
        // `children` once it calls store() (walk done / nextKey null), so serializing off-thread is
        // safe.
        val cachedAt: Long = System.currentTimeMillis()
        WRITE_EXECUTOR.execute { writeNow(k, children, complete, cachedAt) }
    }

    @WorkerThread
    @JvmStatic
    private fun writeNow(k: String, children: JSONArray, complete: Boolean, cachedAt: Long) {
        val context = Infinity.getAppContext()
        val prefs = prefs()
        if (context == null || prefs == null) {
            return
        }
        var body: String
        try {
            val data = JSONObject()
            data.put(JSONUtils.CHILDREN_KEY, children)
            data.put(JSONUtils.AFTER_KEY, JSONObject.NULL)
            val listing = JSONObject()
            listing.put(JSONUtils.DATA_KEY, data)
            body = listing.toString()
        } catch (e: JSONException) {
            return
        }
        val dir = File(context.cacheDir, CACHE_SUBDIR)
        if (!dir.exists() && !dir.mkdirs()) {
            return
        }
        if (!writeTextToFile(body, cacheFile(context, k))) {
            return
        }
        prefs
            .edit()
            .putBoolean(k + SUFFIX_COMPLETE, complete)
            .putLong(k + SUFFIX_TIME, cachedAt)
            .apply()
    }

    @WorkerThread
    @JvmStatic
    private fun readTextFromFile(file: File): String? {
        return try {
            file.readText()
        } catch (_: java.io.IOException) {
            null
        }
    }

    @WorkerThread
    @JvmStatic
    private fun writeTextToFile(text: String, file: File): Boolean {
        try {
            java.io
                .OutputStreamWriter(
                    java.io.FileOutputStream(file),
                    java.nio.charset.StandardCharsets.UTF_8,
                )
                .use { writer ->
                    writer.write(text)
                    return true
                }
        } catch (e: java.io.IOException) {
            return false
        }
    }

    /**
     * Drop every cached saved index and its body files. Safe to call from any thread, including the
     * main thread: only a volatile timestamp is set synchronously (which makes [isFresh] return
     * false immediately), while the prefs clear and file deletion are done off-thread.
     */
    @JvmStatic
    fun invalidate() {
        lastInvalidatedAt = System.currentTimeMillis()
        WRITE_EXECUTOR.execute {
            val prefs = prefs()
            if (prefs != null) {
                prefs.edit().clear().apply()
            }
            val context = Infinity.getAppContext()
            if (context == null) {
                return@execute
            }
            val dir = File(context.cacheDir, CACHE_SUBDIR)
            val files = dir.listFiles()
            if (files != null) {
                for (f in files) {
                    //noinspection ResultOfMethodCallIgnored
                    f.delete()
                }
            }
        }
    }
}
