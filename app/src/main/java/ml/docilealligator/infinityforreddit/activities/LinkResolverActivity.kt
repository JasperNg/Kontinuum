package ml.docilealligator.infinityforreddit.activities

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsService
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.util.UnstableApi
import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import okhttp3.Response
import retrofit2.Retrofit

@OptIn(UnstableApi::class)
class LinkResolverActivity : AppCompatActivity() {
    companion object {
        const val EXTRA_MESSAGE_FULLNAME = "ENF"
        const val EXTRA_NEW_ACCOUNT_NAME = "ENAN"
        const val EXTRA_IS_NSFW = "EIN"
        const val EXTRA_SUBREDDIT_NAME = "ESN_LRA"
        const val EXTRA_POST_TITLE_KEY = "ET_LRA"

        private const val MAX_REDIRECTS = 5
        private const val MAX_URL_LENGTH = 65_536
        private const val LISTING_SORT = "(/(best|hot|new|rising|top|controversial))?"
        private val subreddit = Regex("/[rR]/[\\w.-]+$LISTING_SORT/?")
        private val combined = Regex("/[rR]/\\w++(?:\\+\\w++)*+\\+?$LISTING_SORT/?")
        private val user = Regex("/(u|U|user)/[\\w-]+(/(overview|submitted|posts|comments|saved|hidden|upvoted|downvoted|gilded|awards))?/?")
        private val multi = Regex("/((u|U|user)/[\\w-]+|me)/m/[\\w-]+$LISTING_SORT/?")
        private val subSearch = Regex("/[rR]/[\\w.-]+/search/?")
        private val userSearch = Regex("/(u|U|user)/[\\w-]+/search/?")
        private val multiSearch = Regex("/((u|U|user)/[\\w-]+|me)/m/[\\w-]+/search/?")
        private val share = Regex("/(r/[\\w.-]+|u/[\\w-]+)/s/[\\w-]+")
        private val post = Regex("/(r/[\\w.-]+|(u|U|user)/[\\w-]+)/comments/\\w++(?:/\\w+)?/?")
        private val comment = Regex("/(r|u|U|user)/[\\w.-]+/comments/\\w++/[\\w-]+/\\w+/?")
        private val shortPost = Regex("/[\\w-]+")
        private val reddIt = Regex("/\\w+/?")
        private val comments = Regex("/comments/\\w++(?:/[\\w-]++)*+/?")
        private val gallery = Regex("/gallery/\\w+/?")
        private val wiki = Regex("/[rR]/[\\w.-]+/(wiki|w)(?:/[\\w-]++)*+")
        private val sidebar = Regex("/[rR]/[\\w.-]+/about/sidebar")
        private val redgifs = Regex("/watch/[\\w-]+")
        private val streamable = Regex("/(?:s/)?\\w+/?")
        private val imageExtensions = listOf(".jpg", ".jpeg", ".png", ".gif")

        private fun String.domain(name: String) = this == name || endsWith(".$name")

        private fun parse(url: String?): Link? {
            if (url.isNullOrBlank() || url.length > MAX_URL_LENGTH || url.any { it.isISOControl() }) return null
            val uri = Uri.parse(url)
            if (!uri.isHierarchical || uri.userInfo != null) return null
            val http = url.toHttpUrlOrNull() ?: return null
            if (!http.host.equals(uri.host, ignoreCase = true)) return null
            val path = uri.path?.removeSuffix("/") ?: return null
            if (path.any { it.isISOControl() } || path.contains('\\')) return null
            return Link(uri, http.host, path)
        }

        /** Share links resolve to posts or comments. This predicate never needs a network request. */
        @JvmStatic
        fun opensPostDetail(url: String?): Boolean {
            val link = try {
                parse(url) ?: return false
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
                return false
            }
            if (link.isImage || link.path.endsWith(".mp4")) return false
            if (link.host == "redd.it") return reddIt.matches(link.path)
            if (!link.host.domain("reddit.com") || link.host == "sh.reddit.com") return false
            if (link.path == "/report" || link.path == "/media" || link.isSearch) return false
            return link.postTarget() != null || share.matches(link.path)
        }
    }

    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private data class PostTarget(val id: String, val commentId: String? = null)

    private class Link(val uri: Uri, val host: String, val path: String) {
        val isImage get() = imageExtensions.any { path.endsWith(it) }
        val isReddit get() = host.domain("reddit.com") || host.domain("redd.it") ||
            host.domain("reddit.app") || host == "reddit.app.link"
        val isSearch get() = host.domain("reddit.com") && (
            path == "/search" || path == "/search/" || subSearch.matches(path) ||
                userSearch.matches(path) || multiSearch.matches(path)
            )

        // Match and extract from the same decoded path. An encoded slash otherwise changes the
        // number of segments seen by a regex without changing Uri.pathSegments.
        val segments by lazy { path.split('/').filter(String::isNotEmpty) }
        fun segment(index: Int) = segments.getOrNull(index)
        fun param(key: String) = uri.getQueryParameter(key)

        fun postTarget(): PostTarget? = when {
            post.matches(path) -> segment(3)?.let { PostTarget(it) }
            shortPost.matches(path) -> segment(0)?.let { PostTarget(it) }
            comment.matches(path) -> segment(3)?.let { PostTarget(it, segment(5)) }
            comments.matches(path) || gallery.matches(path) ->
                segment(1)?.let { PostTarget(it, if (segments.size == 4) segment(3) else null) }
            host == "redd.it" && reddIt.matches(path) -> segment(0)?.let { PostTarget(it) }
            else -> null
        }
    }

    private val currentAccount: String
        get() = mCurrentAccountSharedPreferences.getString(SharedPreferencesUtils.ACCOUNT_NAME, "").orEmpty()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (application as Infinity).appComponent.inject(this)
        lifecycleScope.launch {
            try {
                val link = incomingLink()
                if (link == null) invalidLink() else resolve(link)
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
                // Exported activity: both the incoming parcel and outgoing intent may be invalid.
                invalidLink()
            } finally {
                if (!isDestroyed && !isChangingConfigurations) finish()
            }
        }
    }

    private fun invalidLink() {
        Toast.makeText(this, R.string.invalid_link, Toast.LENGTH_SHORT).show()
    }

    private fun incomingLink(): Link? {
        val source = intent ?: return null
        val data = source.data ?: return parse(source.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString())
        val raw = data.toString()
        if (raw.isBlank()) return null
        return when {
            data.scheme != null -> parse(raw)
            data.host != null -> parse("https:$raw")
            else -> parse("https://www.reddit.com/" + raw.removePrefix("/"))
        }
    }

    private suspend fun resolve(link: Link, depth: Int = 0) {
        val uri = link.uri
        val host = link.host
        val path = link.path
        when {
            link.isImage -> {
                val file = uri.lastPathSegment?.substringAfterLast('/') ?: return invalidLink()
                showImage(uri.toString(), file, gif = path.endsWith(".gif"))
            }
            path.endsWith(".mp4") -> showDirectVideo(uri, ViewVideoActivity.VIDEO_TYPE_DIRECT)
            host == "sh.reddit.com" -> fallback(uri)
            host == "reddit-uploaded-media.s3-accelerate.amazonaws.com" -> {
                val id = path.substringAfterLast('/').takeIf { it.isNotBlank() } ?: return fallback(uri)
                showImage(uri.toString(), "$id.jpg", includeTitle = false)
            }
            host == "v.redd.it" -> showVideo(ViewVideoActivity.VIDEO_TYPE_V_REDD_IT) {
                putExtra(ViewVideoActivity.EXTRA_V_REDD_IT_URL, uri.toString())
            }
            host == "reddit.app.link" && path.isEmpty() -> redirect(link, link.param("\$og_redirect"), depth)
            link.isReddit -> resolveReddit(link, depth)
            host == "click.redditmail.com" && path.startsWith("/CL0/") ->
                redirect(link, path.removePrefix("/CL0/"), depth)
            host.domain("redgifs.com") && redgifs.matches(path) -> showVideo(ViewVideoActivity.VIDEO_TYPE_REDGIFS) {
                putExtra(ViewVideoActivity.EXTRA_REDGIFS_ID, path.substringAfterLast('/'))
                putExtra(ViewVideoActivity.EXTRA_IS_NSFW, true)
            }
            host.domain("imgur.com") -> resolveImgur(link)
            host.domain("google.com") && path.startsWith("/amp/s/amp.reddit.com/") ->
                redirect(link, "https://" + path.removePrefix("/amp/s/"), depth)
            host == "streamable.com" && streamable.matches(path) -> showVideo(ViewVideoActivity.VIDEO_TYPE_STREAMABLE) {
                putExtra(ViewVideoActivity.EXTRA_STREAMABLE_SHORT_CODE, link.segments.lastOrNull())
            }
            else -> {
                val clipHost = if (ShortClipHostUtils.inlinePlaybackEnabled) ShortClipHostUtils.hostOf(uri) else null
                val id = clipHost?.let { ShortClipHostUtils.clipIdOf(it, uri) }
                if (clipHost == null || id.isNullOrBlank()) return fallback(uri)
                showVideo(ViewVideoActivity.VIDEO_TYPE_SHORT_CLIP) {
                    putExtra(ViewVideoActivity.EXTRA_SHORT_CLIP_HOST, clipHost.name)
                    putExtra(ViewVideoActivity.EXTRA_SHORT_CLIP_ID, id)
                    putExtra(ViewVideoActivity.EXTRA_SHORT_CLIP_PAGE_URL, uri.toString())
                }
            }
        }
    }

    private suspend fun redirect(source: Link, url: String?, depth: Int) {
        val target = parse(url)
        if (target == null || target.uri == source.uri || depth >= MAX_REDIRECTS ||
            (share.matches(source.path) && share.matches(target.path))
        ) return fallback(source.uri)
        resolve(target, depth + 1)
    }

    private suspend fun resolveReddit(link: Link, depth: Int) {
        val path = link.path
        val uri = link.uri
        when {
            path.isEmpty() -> startActivity(Intent(this, MainActivity::class.java))
            path == "/report" -> openInWebView(uri)
            path == "/media" -> {
                val image = parse(link.param("url")) ?: return fallback(uri)
                val file = image.path.substringAfterLast('/').substringBeforeLast('.')
                if (file.isBlank()) return fallback(uri)
                showImage(image.uri.toString(), file)
            }
            link.isSearch -> search(link)
            multi.matches(path) -> {
                val scope = multiScope(link) ?: return fallback(uri)
                val sort = link.segment(if (link.segment(0) == "me") 3 else 4)
                startActivity(Intent(this, ViewMultiRedditDetailActivity::class.java).apply {
                    putExtra(ViewMultiRedditDetailActivity.EXTRA_MULTIREDDIT_PATH, scope.path)
                    putSort(link, sort, ViewMultiRedditDetailActivity.EXTRA_INITIAL_SORT_TYPE,
                        ViewMultiRedditDetailActivity.EXTRA_INITIAL_SORT_TIME)
                })
            }
            share.matches(path) -> {
                if (depth >= MAX_REDIRECTS) return fallback(uri)
                redirect(link, followShare(uri), depth)
            }
            wiki.matches(path) -> {
                val name = link.segment(1) ?: return fallback(uri)
                val page = if (link.segments.size == 3) "index" else link.segments.drop(3).joinToString("/", prefix = "/")
                startActivity(Intent(this, WikiActivity::class.java).apply {
                    putExtra(WikiActivity.EXTRA_SUBREDDIT_NAME, name)
                    putExtra(WikiActivity.EXTRA_WIKI_PATH, page)
                })
            }
            subreddit.matches(path) || combined.matches(path) || sidebar.matches(path) -> {
                val name = link.segment(1) ?: return fallback(uri)
                startActivity(Intent(this, ViewSubredditDetailActivity::class.java).apply {
                    putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, name)
                    if (sidebar.matches(path)) {
                        putExtra(ViewSubredditDetailActivity.EXTRA_VIEW_SIDEBAR, true)
                    } else {
                        putExtra(ViewSubredditDetailActivity.EXTRA_MESSAGE_FULLNAME, intent.getStringExtra(EXTRA_MESSAGE_FULLNAME))
                        putExtra(ViewSubredditDetailActivity.EXTRA_NEW_ACCOUNT_NAME, intent.getStringExtra(EXTRA_NEW_ACCOUNT_NAME))
                        putSort(link, link.segment(2), ViewSubredditDetailActivity.EXTRA_INITIAL_SORT_TYPE,
                            ViewSubredditDetailActivity.EXTRA_INITIAL_SORT_TIME)
                    }
                })
            }
            user.matches(path) -> openProfile(link, link.segment(1) ?: return fallback(uri))
            link.segments.size == 3 && link.segment(0) == "mail" && link.segment(1) == "perma" ->
                ModMailSingleConversationActivity.startModMailSingleConversationActivity(this, link.segment(2) ?: return fallback(uri))
            else -> {
                val target = link.postTarget() ?: return fallback(uri)
                startActivity(Intent(this, ViewPostDetailActivity::class.java).apply {
                    putExtra(ViewPostDetailActivity.EXTRA_POST_ID, target.id)
                    target.commentId?.let { putExtra(ViewPostDetailActivity.EXTRA_SINGLE_COMMENT_ID, it) }
                    putExtra(ViewPostDetailActivity.EXTRA_MESSAGE_FULLNAME, intent.getStringExtra(EXTRA_MESSAGE_FULLNAME))
                    putExtra(ViewPostDetailActivity.EXTRA_NEW_ACCOUNT_NAME, intent.getStringExtra(EXTRA_NEW_ACCOUNT_NAME))
                })
            }
        }
    }

    private fun openProfile(link: Link, name: String) {
        val where = link.segment(2)
        val account = currentAccount
        val self = account.isNotEmpty() && (account.equals(name, true) || name.equals("me", true))
        if (self && (where == "upvoted" || where == "downvoted" || where == "hidden")) {
            startActivity(Intent(this, AccountPostsActivity::class.java).putExtra(AccountPostsActivity.EXTRA_USER_WHERE, where))
            return
        }
        startActivity(Intent(this, ViewUserDetailActivity::class.java).apply {
            putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, name)
            putExtra(ViewUserDetailActivity.EXTRA_MESSAGE_FULLNAME, intent.getStringExtra(EXTRA_MESSAGE_FULLNAME))
            putExtra(ViewUserDetailActivity.EXTRA_NEW_ACCOUNT_NAME, intent.getStringExtra(EXTRA_NEW_ACCOUNT_NAME))
            if (where == "comments") putExtra(ViewUserDetailActivity.EXTRA_INITIAL_TAB, ViewUserDetailActivity.TAB_COMMENTS)
            putSort(link, link.param("sort"), ViewUserDetailActivity.EXTRA_INITIAL_SORT_TYPE,
                ViewUserDetailActivity.EXTRA_INITIAL_SORT_TIME)
        })
    }

    private fun multiScope(link: Link): MultiReddit? {
        val me = link.segment(0) == "me"
        val owner = if (me) currentAccount.takeIf { it.isNotBlank() && it != Account.ANONYMOUS_ACCOUNT } else link.segment(1)
        if (owner == null) return null
        val name = link.segment(if (me) 2 else 3) ?: return null
        return MultiReddit(
            "/user/$owner/m/$name", name, name, null, null, null, null, owner, 0, 0, false, false, false,
        )
    }

    private suspend fun search(link: Link) {
        val restrict = when (link.param("restrict_sr")?.lowercase()) {
            "on", "1", "true", "yes" -> true
            else -> false
        }
        var name: String? = null
        var scope: MultiReddit? = null
        var type = SelectThingReturnKey.THING_TYPE.SUBREDDIT
        when {
            subSearch.matches(link.path) && restrict -> name = link.segment(1)
            userSearch.matches(link.path) -> {
                name = link.segment(1)
                type = SelectThingReturnKey.THING_TYPE.USER
            }
            multiSearch.matches(link.path) -> {
                val target = multiScope(link) ?: return fallback(link.uri)
                if (restrict) {
                    scope = target
                    type = SelectThingReturnKey.THING_TYPE.MULTIREDDIT
                }
            }
        }

        // Form encoding uses '+' for a space. Decode once so %2B remains a literal plus.
        val query = link.uri.encodedQuery?.splitToSequence('&')
            ?.firstOrNull { it.startsWith("q=") }
            ?.let { Uri.decode(it.removePrefix("q=").replace("+", "%20")) }
        if (query.isNullOrBlank()) {
            startActivity(Intent(this, SearchActivity::class.java).apply {
                putExtra(SearchActivity.EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME, name)
                putExtra(SearchActivity.EXTRA_SEARCH_IN_MULTIREDDIT, scope)
                putExtra(SearchActivity.EXTRA_SEARCH_IN_THING_TYPE, type)
            })
            return
        }
        startActivity(Intent(this, SearchResultActivity::class.java).apply {
            putExtra(SearchResultActivity.EXTRA_QUERY, query)
            putExtra(SearchResultActivity.EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME, name)
            putExtra(SearchResultActivity.EXTRA_SEARCH_IN_MULTIREDDIT, scope)
            putExtra(SearchResultActivity.EXTRA_SEARCH_IN_THING_TYPE, type)
            putSort(link, link.param("sort"), SearchResultActivity.EXTRA_INITIAL_SORT_TYPE,
                SearchResultActivity.EXTRA_INITIAL_SORT_TIME, search = true)
            val tab = when (link.param("type")) {
                "link", "posts" -> SearchResultActivity.TAB_POSTS
                "sr", "communities" -> SearchResultActivity.TAB_SUBREDDITS
                "user", "users" -> SearchResultActivity.TAB_USERS
                else -> null
            }
            if (tab != null) putExtra(SearchResultActivity.EXTRA_INITIAL_TAB, tab)
        })
    }

    private fun Intent.putSort(link: Link, value: String?, typeKey: String, timeKey: String, search: Boolean = false) {
        val type = SortType.Type.entries.firstOrNull { it.value == value } ?: return
        if (search) {
            when (type) {
                SortType.Type.RELEVANCE, SortType.Type.HOT, SortType.Type.TOP,
                SortType.Type.NEW, SortType.Type.COMMENTS -> Unit
                else -> return
            }
        }
        putExtra(typeKey, type.name)
        if (search || type == SortType.Type.TOP || type == SortType.Type.CONTROVERSIAL) {
            val time = link.param("t")
            putExtra(timeKey, (SortType.Time.entries.firstOrNull { it.value == time } ?: SortType.Time.ALL).name)
        }
    }

    private suspend fun followShare(uri: Uri): String? = suspendCancellableCoroutine { continuation ->
        val call = mRetrofit.callFactory().newCall(Request.Builder().url(uri.toString()).build())
        continuation.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = continuation.resume(null)

            override fun onResponse(call: Call, response: Response) {
                val finalUrl = response.use { it.request.url.toString() }
                continuation.resume(finalUrl)
            }
        })
    }

    private fun showImage(url: String, file: String, gif: Boolean = false, includeTitle: Boolean = true) {
        val key = if (gif) ViewImageOrGifActivity.EXTRA_GIF_URL_KEY else ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY
        startActivity(Intent(this, ViewImageOrGifActivity::class.java).apply {
            putExtra(key, url)
            putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, file)
            if (includeTitle) putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, file)
        })
    }

    private fun showVideo(type: Int, configure: Intent.() -> Unit) {
        startActivity(Intent(this, ViewVideoActivity::class.java).apply {
            putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, type)
            configure()
        })
    }

    private fun showDirectVideo(uri: Uri, type: Int) = showVideo(type) {
        data = uri
        putExtra(ViewVideoActivity.EXTRA_IS_NSFW, intent.getBooleanExtra(EXTRA_IS_NSFW, false))
    }

    private suspend fun resolveImgur(link: Link) {
        val segments = link.uri.pathSegments
        val kind = when {
            segments.size == 1 -> ViewImgurMediaActivity.IMGUR_TYPE_IMAGE
            segments.size == 2 -> when (segments.firstOrNull()?.lowercase()) {
                "gallery" -> ViewImgurMediaActivity.IMGUR_TYPE_GALLERY
                "album", "a" -> ViewImgurMediaActivity.IMGUR_TYPE_ALBUM
                else -> null
            }
            else -> null
        }
        if (kind != null) {
            val segment = segments.lastOrNull()?.takeIf { it.isNotBlank() } ?: return fallback(link.uri)
            val id = segment.substringAfterLast('-').ifEmpty { segment }
            startActivity(Intent(this, ViewImgurMediaActivity::class.java).apply {
                putExtra(ViewImgurMediaActivity.EXTRA_IMGUR_TYPE, kind)
                putExtra(ViewImgurMediaActivity.EXTRA_IMGUR_ID, id)
                putExtra(ViewImgurMediaActivity.EXTRA_SUBREDDIT_NAME, intent.getStringExtra(EXTRA_SUBREDDIT_NAME))
                putExtra(ViewImgurMediaActivity.EXTRA_IS_NSFW, intent.getBooleanExtra(EXTRA_IS_NSFW, false))
                putExtra(ViewImgurMediaActivity.EXTRA_POST_TITLE_KEY, intent.getStringExtra(EXTRA_POST_TITLE_KEY))
            })
        } else if (link.path.endsWith(".gifv")) {
            val video = link.uri.buildUpon().path(link.path.removeSuffix(".gifv") + ".mp4").build()
            showDirectVideo(video, ViewVideoActivity.VIDEO_TYPE_IMGUR)
        } else {
            fallback(link.uri)
        }
    }

    private suspend fun fallback(original: Uri) {
        val link = parse(RedditLinkUtils.applyBrowserDomain(mSharedPreferences, original.toString())) ?: return invalidLink()
        val uri = link.uri
        // Avoid re-entering this exported activity through its own VIEW filters.
        if (link.isReddit || link.host == "click.redditmail.com" ||
            (link.host == "www.google.com" && link.path.startsWith("/amp/s/amp.reddit.com/"))
        ) return openCustomTab(uri, allowBrowser = false)

        val handlerKey = AccountScope.key(currentAccount, SharedPreferencesUtils.LINK_HANDLER_BASE)
        when (SharedPreferencesUtils.getInt(mSharedPreferences, handlerKey, "0")) {
            0 -> openBrowser(uri, allowCustomTab = true)
            1 -> openCustomTab(uri, allowBrowser = true)
            3 -> openCustomTab(uri, allowBrowser = false, ephemeral = true)
            4 -> {
                val key = AccountScope.key(currentAccount, SharedPreferencesUtils.SPECIFIC_BROWSER_PACKAGE_BASE)
                val pkg = mSharedPreferences.getString(key, null)
                if (pkg.isNullOrBlank() || pkg == packageName || !launchBrowser(uri, pkg)) {
                    openBrowser(uri, allowCustomTab = true)
                }
            }
            else -> openInWebView(uri)
        }
    }

    private fun launchBrowser(uri: Uri, pkg: String? = null): Boolean = try {
        startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(pkg))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    private suspend fun openBrowser(uri: Uri, allowCustomTab: Boolean) {
        if (launchBrowser(uri)) return
        if (allowCustomTab) openCustomTab(uri, allowBrowser = false) else openInWebView(uri)
    }

    private fun customTabsProvider(ephemeral: Boolean): String? {
        val service = Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION)
        if (ephemeral) {
            val key = AccountScope.key(currentAccount, SharedPreferencesUtils.EPHEMERAL_CUSTOM_TAB_PACKAGE_BASE)
            val preferred = mSharedPreferences.getString(key, null)
            if (!preferred.isNullOrBlank() && CustomTabsClient.isEphemeralBrowsingSupported(this, preferred)) {
                return preferred
            }
            // A generic http query may only return the default browser on Android 11+.
            return packageManager.queryIntentServices(service, 0).asSequence()
                .mapNotNull { it.serviceInfo?.packageName }
                .firstOrNull { CustomTabsClient.isEphemeralBrowsingSupported(this, it) }
        }
        val browser = Intent(Intent.ACTION_VIEW, Uri.fromParts("http", "", null)).addCategory(Intent.CATEGORY_BROWSABLE)
        return packageManager.queryIntentActivities(browser, 0).asSequence()
            .mapNotNull { it.activityInfo?.packageName }
            .firstOrNull { packageManager.resolveService(service.setPackage(it), 0) != null }
    }

    private suspend fun openCustomTab(uri: Uri, allowBrowser: Boolean, ephemeral: Boolean = false) {
        val provider = withContext(Dispatchers.IO) { customTabsProvider(ephemeral) }
        if (provider != null) {
            val colors = CustomTabColorSchemeParams.Builder().setToolbarColor(mCustomThemeWrapper.colorPrimary).build()
            val builder = CustomTabsIntent.Builder()
                .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                .setDefaultColorSchemeParams(colors)
            if (ephemeral) builder.setEphemeralBrowsingEnabled(true)
            val tab = builder.build()
            tab.intent.setPackage(provider)
            try {
                tab.launchUrl(this, uri)
                return
            } catch (_: ActivityNotFoundException) {
                // The provider may have been removed after discovery.
            }
        }
        if (allowBrowser) openBrowser(uri, allowCustomTab = false) else openInWebView(uri)
    }

    private fun openInWebView(uri: Uri) {
        startActivity(Intent(this, WebViewActivity::class.java).setData(uri))
    }
}
