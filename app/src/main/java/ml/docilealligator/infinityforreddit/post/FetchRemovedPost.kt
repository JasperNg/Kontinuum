package ml.docilealligator.infinityforreddit.post

import android.net.Uri
import android.text.Html
import java.util.ArrayList
import java.util.Locale
import java.util.regex.Pattern
import ml.docilealligator.infinityforreddit.apis.ArcticShiftAPI
import ml.docilealligator.infinityforreddit.asynctasks.TaskRunner
import ml.docilealligator.infinityforreddit.asynctasks.requestOrNull
import ml.docilealligator.infinityforreddit.asynctasks.successBody
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Retrofit
import retrofit2.awaitResponse

object FetchRemovedPost {

    /** A body that is exactly a [text](url) autolink — Reddit's rendering of a lone bare URL. */
    private val SOLE_MARKDOWN_LINK: Pattern = Pattern.compile("\\[[^\\]]*]\\((https?://[^)\\s]+)\\)")
    /** A body that is exactly one bare URL. */
    private val SOLE_URL: Pattern = Pattern.compile("https?://\\S+")

    @JvmStatic
    fun fetchRemovedPost(arcticShiftRetrofit: Retrofit, post: Post, listener: FetchRemovedPostListener) {
        fetchArchivedPost(arcticShiftRetrofit, post.id, object : ArchivedPostListener {
            override fun fetchSuccess(result: Result) {
                applyArchived(post, result)
                listener.fetchSuccess(post)
            }

            override fun fetchFailed() {
                listener.fetchFailed()
            }
        })
    }

    /**
     * The archive's copy of the post with this id, parsed but written onto nothing: for a caller
     * that decides later which post it goes onto -- one that may have changed in the meantime.
     */
    @JvmStatic
    fun fetchArchivedPost(arcticShiftRetrofit: Retrofit, postId: String, listener: ArchivedPostListener) {
        TaskRunner.launch(work = {
            requestOrNull {
                arcticShiftRetrofit.create(ArcticShiftAPI::class.java).getRemovedPost(postId)
                    .awaitResponse().successBody()?.let { parseResponse(it, postId) }
            }
        }) { result ->
            if (result != null) listener.fetchSuccess(result) else listener.fetchFailed()
        }
    }

    /** Rewrites `post` as the archive holds it. */
    @JvmStatic
    fun applyArchived(post: Post, result: Result) {
        if (result.title != null) {
            post.title = result.title
        }
        if (result.author != null) {
            post.author = result.author
            post.authorFlair = result.authorFlair
            post.authorFlairHTML = result.authorFlairHTML
        }
        // Only restore link flair the removal stripped: fill it in when the post
        // currently has none, but never overwrite a flair that is still present (it
        // may be the surviving original or a mod's post-removal reason flair).
        if (!result.flair.isEmpty() && post.flair.isEmpty()) {
            post.flair = result.flair
        }
        if (result.redgifsId != null) {
            // The original was a redgifs post; rebuild it as the app renders a live
            // one — a redgifs video (VIDEO_TYPE + isRedgifs, media.redgifs.com mp4) —
            // plus the recovered Reddit preview frame, so it plays (or at least shows
            // the poster when the redgifs video was itself deleted) instead of a link.
            post.postType = Post.VIDEO_TYPE
            post.setIsRedgifs(true)
            post.redgifsId = result.redgifsId
            post.videoUrl = result.redgifsVideoUrl
            post.videoDownloadUrl = result.redgifsVideoUrl
            // Restore the redgifs watch url too, so the card's domain/share match a
            // live redgifs post (the removal had rewritten url to the self permalink).
            if (result.redgifsUrl != null) {
                post.url = result.redgifsUrl
            }
            if (result.mediaPreviews != null && post.previews.isEmpty()) {
                post.previews = result.mediaPreviews
            }
            applyRecoveredBody(post, result.body)
        } else if (result.link != null) {
            // The original post was a link post; rebuild it as one so the recovered
            // destination renders as a tappable link card rather than as body text.
            post.url = result.link
            post.postType = Post.NO_PREVIEW_LINK_TYPE
            applyRecoveredBody(post, result.body)
        } else if (result.mediaUrl != null) {
            // The original post was an image/gif whose url the removal rewrote to the
            // self permalink; rebuild it as media so the picture renders rather than a
            // bare link. Only restore the preview the removal stripped — never clobber
            // one the live post somehow still has.
            post.url = result.mediaUrl
            post.postType = result.mediaPostType
            if (result.mediaPostType == Post.GIF_TYPE) {
                post.videoUrl = result.mediaUrl
            }
            if (result.mediaPreviews != null && post.previews.isEmpty()) {
                post.previews = result.mediaPreviews
            }
            if (result.mediaThumbnail != null) {
                post.thumbnailUrl = result.mediaThumbnail
            }
            applyRecoveredBody(post, result.body)
        } else if (result.body != null) {
            // The original was a self/text post; restore its body and re-type it as
            // text. A removed self post arrives typed NO_PREVIEW_LINK_TYPE — its live
            // url is the self permalink and its body is gone — which renders an empty
            // "LINK" card; setting TEXT_TYPE drops the card so it reads as plain text.
            // (getItemViewType still upgrades to the link holder if a body-link preview
            // survives, so a legitimate self-post preview is not lost.)
            if (result.isSelf) {
                post.postType = Post.TEXT_TYPE
            }
            applyRecoveredBody(post, result.body)
        }
        post.isRecovered = true
    }

    /**
     * Returns null (rather than an empty [Result]) for any unexpected payload shape so a
     * schema drift or error envelope from the archive can't be mistaken for "found but empty".
     */
    private fun parseResponse(responseBody: String, postId: String): Result? {
        try {
            val obj = JSONObject(responseBody)
            val data = obj.optJSONArray("data")
            if (data == null || data.length() == 0) {
                return null
            }
            val post = data.optJSONObject(0)
            if (post == null) {
                return null
            }

            // Reject values that are themselves a removal placeholder: when the archive only ever
            // ingested the post after Reddit scrubbed it, there is no original to recover, and
            // handing back the placeholder would masquerade as a successful recovery.
            var title = readString(post, "title")
            if (isRemovalPlaceholder(title)) {
                title = null
            }
            var body = readString(post, "selftext")
            if (isRemovalPlaceholder(body)) {
                body = null
            }
            val isSelf = readBoolean(post, "is_self")

            // When a link post's recovered body is nothing but a link (Reddit stores a bare URL the
            // author wrote as a [url](url) autolink), surface it as a link post rather than burying
            // the destination in the selftext. Only for non-self posts — a self-post whose body
            // happens to be a single link is still a text post, so leave it in the body.
            var link = if (isSelf) null else extractSoleLink(body)
            if (link != null) {
                body = null
            }

            // A media/link post loses its destination on removal — Reddit rewrites the url to the
            // self permalink — so recover the original url. Rebuild a redgifs post as its video and
            // an image/gif as real media (below) so it renders; recover any other destination as a
            // tappable link. Recover this even when a caption (body) survived: the media is the point
            // of the post, and the caption is kept and shown alongside it (previously a surviving
            // body short-circuited this block, dropping the image/video). Skip self-posts and a url
            // that merely points back at *this* post's own comments permalink, but keep a url that
            // points at a *different* thread (a genuine link post).
            var redgifsId: String? = null
            var redgifsVideoUrl: String? = null
            var redgifsUrl: String? = null
            var mediaUrl: String? = null
            var mediaPostType = -1
            var mediaPreviews: ArrayList<Post.Preview>? = null
            var mediaThumbnail: String? = null
            if (link == null && !isSelf) {
                val url = readString(post, "url")
                // Skip a url that only points back at this post itself — its own comments permalink
                // (Reddit's post-removal rewrite) or its own /gallery/<id> page — since recovering
                // that as a link yields a dead self-link.
                if (url != null && !pointsBackAtSamePost(url, postId)) {
                    val recoveredRedgifsId = if (isRedgifs(url)) ParsePost.getRedgifsId(post) else null
                    if (recoveredRedgifsId != null) {
                        // Rebuild redgifs exactly as ParsePost does for a live post: keep its watch
                        // url and restore the Reddit-hosted preview frame (external-preview.redd.it),
                        // which Reddit keeps alive after removal — even when the redgifs video itself
                        // was later deleted — so the card still shows a poster image.
                        redgifsId = recoveredRedgifsId
                        redgifsVideoUrl = ParsePost.getRedgifsVideoUrl(recoveredRedgifsId)
                        redgifsUrl = url
                        mediaPreviews = buildPreviews(post)
                    } else {
                        val recoveredType = classifyMedia(post, url)
                        if (recoveredType == Post.IMAGE_TYPE || recoveredType == Post.GIF_TYPE) {
                            // Prefer the post's own direct url as the preview: the archive
                            // preview.images[].url points at the legacy i.redditmedia.com host, which
                            // is frequently dead for old removed posts. Reuse only its width/height.
                            mediaUrl = url
                            mediaPostType = recoveredType
                            mediaPreviews = buildMediaPreviews(post, url)
                            val thumbnail = readString(post, "thumbnail")
                            if (thumbnail != null && thumbnail.startsWith("http")) {
                                mediaThumbnail = thumbnail
                            }
                        } else {
                            // Not a recognized image — recover as a tappable link (see applyArchived).
                            link = url
                        }
                    }
                }
            }

            if (title == null && body == null && link == null && mediaUrl == null &&
                    redgifsId == null) {
                return null
            }

            // Restore the original author when the poster's account was deleted (post shows
            // "[deleted]"). Keep it only when the archive holds a real username, so we never swap one
            // "[deleted]"/"[removed]" placeholder for another. Flair is only meaningful alongside a
            // recovered author, so it is parsed only in that case.
            var author = readString(post, "author")
            if (isRemovalPlaceholder(author)) {
                author = null
            }
            // Always non-null (""); only applied when the author is recovered (see applyArchived).
            val authorFlair = parseAuthorFlairText(post)
            val authorFlairHTML = parseAuthorFlairHtml(post)
            // Post's own link flair (independent of the author); "" when absent.
            val flair = parseLinkFlair(post)

            return Result(title, body, link, author, authorFlair, authorFlairHTML, flair,
                    mediaUrl, mediaPostType, mediaPreviews, mediaThumbnail, isSelf,
                    redgifsId, redgifsVideoUrl, redgifsUrl)
        } catch (e: JSONException) {
            return null
        }
    }

    /**
     * Classifies a recovered non-self post's url into a kontinuum media [Post] type, using the
     * archive's `post_hint`/`domain` plus the url's file extension. Returns
     * [Post.GIF_TYPE] for gifs, [Post.IMAGE_TYPE] for still images, or `-1` when the
     * url is not a recognized image (a real external/reddit link, recovered as a plain link instead).
     */
    private fun classifyMedia(post: JSONObject, url: String): Int {
        // Compare on the path alone: a query string (?s=…) or fragment must not defeat the extension.
        var path = url
        val query = path.indexOf('?')
        if (query >= 0) {
            path = path.substring(0, query)
        }
        val fragment = path.indexOf('#')
        if (fragment >= 0) {
            path = path.substring(0, fragment)
        }
        path = path.lowercase(Locale.ENGLISH)

        // A hosted/rich video or a video-container url (imgur .gifv/.mp4, .webm) is not displayable
        // as an image or gif — the image loader can't decode it — so let it fall through to link
        // recovery rather than rebuild a broken media post. (Rebuilding it as a playable video is out
        // of scope; the tappable link is the safe fallback, matching the old url-into-body behavior.)
        if (readBoolean(post, "is_video") ||
                path.endsWith(".gifv") || path.endsWith(".mp4") || path.endsWith(".webm")) {
            return -1
        }
        // A .gif takes the gif path (the loader animates it), not the image path where an image
        // holder may show only a static frame; check it before the image-domain heuristic below so a
        // .gif on an image host (i.redd.it/i.imgur.com) is still classified as a gif.
        if (path.endsWith(".gif")) {
            return Post.GIF_TYPE
        }
        val postHint = readString(post, "post_hint")
        val domain = readString(post, "domain")
        if ("image".equals(postHint) ||
                path.endsWith(".jpg") || path.endsWith(".jpeg") ||
                path.endsWith(".png") || path.endsWith(".webp") ||
                "i.redd.it".equals(domain, ignoreCase = true) || "i.imgur.com".equals(domain, ignoreCase = true)) {
            return Post.IMAGE_TYPE
        }
        return -1
    }

    /**
     * Builds a one-element preview list pointing at the post's own direct media `url` — the
     * reliable image even for old posts, whereas the archive's `preview` urls point at the
     * legacy `i.redditmedia.com` host that is frequently dead. The archive preview's
     * `width`/`height` are reused for aspect ratio when present, else 0/0 (the loader
     * falls back to a fixed-height layout).
     */
    private fun buildMediaPreviews(post: JSONObject, url: String): ArrayList<Post.Preview> {
        var width = 0
        var height = 0
        val preview = post.optJSONObject("preview")
        if (preview != null) {
            val images = preview.optJSONArray("images")
            val image = if (images == null || images.length() == 0) null else images.optJSONObject(0)
            val source = if (image == null) null else image.optJSONObject("source")
            if (source != null) {
                width = source.optInt("width", 0)
                height = source.optInt("height", 0)
            }
        }
        val previews = ArrayList<Post.Preview>()
        previews.add(Post.Preview(url, width, height, "", ""))
        return previews
    }

    /**
     * Rebuilds the preview list from the archive's Reddit-hosted preview
     * (external-preview.redd.it / preview.redd.it). Used for a recovered redgifs post: Reddit keeps
     * that preview frame alive after removal — even when the redgifs video itself was later deleted —
     * so the card still renders a poster image. Returns null when the archive has no usable preview.
     */
    private fun buildPreviews(post: JSONObject): ArrayList<Post.Preview>? {
        val preview = post.optJSONObject("preview")
        if (preview == null) {
            return null
        }
        val images = preview.optJSONArray("images")
        val image = if (images == null || images.length() == 0) null else images.optJSONObject(0)
        val source = if (image == null) null else image.optJSONObject("source")
        if (source == null) {
            return null
        }
        var url = source.optString("url")
        if (!url.startsWith("http")) {
            return null
        }
        // The archive stores the url html-escaped (&amp;); the image loader needs the raw url.
        url = Html.fromHtml(url, Html.FROM_HTML_MODE_LEGACY).toString()
        val width = source.optInt("width", 0)
        val height = source.optInt("height", 0)
        val previews = ArrayList<Post.Preview>()
        previews.add(Post.Preview(url, width, height, "", ""))
        return previews
    }

    /** Whether a recovered url is a redgifs watch/embed link, mirroring ParsePost's authority check. */
    private fun isRedgifs(url: String): Boolean {
        val host = Uri.parse(url).host
        return host != null && host.contains("redgifs.com")
    }

    /**
     * Whether the recovered url only points back at this same removed post — Reddit's post-removal
     * rewrite to the post's own comments permalink (`…/comments/<id>/…`), or the post's own
     * `/gallery/<id>` page. Both are the removed post itself, so recovering either as a link
     * yields a dead self-link. Matches on exact path segments (not a bare substring) so a longer id
     * that merely starts with this one — or another thread's permalink (a genuine crosspost link) —
     * can't match.
     */
    private fun pointsBackAtSamePost(url: String, postId: String): Boolean {
        val segments = Uri.parse(url).pathSegments
        for (i in 0 until segments.size - 1) {
            val segment = segments[i]
            if (("comments".equals(segment) || "gallery".equals(segment)) &&
                    segments.get(i + 1).equals(postId)) {
                return true
            }
        }
        return false
    }

    /**
     * Applies a recovered self-text/caption: the body when one survived (shown alongside a recovered
     * image/video/link), otherwise "" to clear the removal placeholder. selfTextPlain/Trimmed are
     * reset to "" as every recovery branch did before.
     */
    private fun applyRecoveredBody(post: Post, body: String?) {
        post.selfText = if (body != null) body else ""
        post.selfTextPlain = ""
        post.selfTextPlainTrimmed = ""
    }

    /**
     * Recognizes the placeholder text Reddit substitutes for removed content: the bare
     * `[removed]` / `[deleted]` left by an ordinary moderator removal or author
     * deletion, the "[ Removed by moderator ]" sentence a subreddit moderator leaves in the title
     * when the removal carries a reason, and the "[ Removed by Reddit ... ]" sentence its admins
     * leave (in both the title and the body) on a legal / content-policy takedown. Used both to
     * decide a post is removed and to reject archive copies that are themselves post-takedown
     * snapshots rather than the original.
     */
    @JvmStatic
    fun isRemovalPlaceholder(text: String?): Boolean {
        if (text == null) {
            return false
        }
        // Every placeholder opens with '[', so skip the leading padding and check that one character
        // before normalising. trim().lowercase() copies the string twice, and this runs over every
        // loaded comment body each time the post-detail menu is rebuilt; an ordinary comment now
        // costs a character compare instead of two copies of itself.
        //
        // The skip condition is trim()'s own (<= ' '), not Character.isWhitespace, because the two
        // disagree — NUL is stripped by trim but is not "whitespace" — and this has to accept
        // exactly what the normalised comparison below would have accepted.
        var start = 0
        while (start < text.length && text[start] <= ' ') {
            start++
        }
        if (start == text.length || text[start] != '[') {
            return false
        }

        val normalized = text.trim().lowercase(Locale.ENGLISH)
        return normalized.equals("[removed]") ||
                normalized.equals("[deleted]") ||
                normalized.startsWith("[ removed by reddit") ||
                normalized.startsWith("[ removed by moderator")
    }

    /**
     * If `body` consists solely of a single link — either a bare URL or the [url](url)
     * autolink Reddit generates for one — returns that URL; otherwise null.
     */
    private fun extractSoleLink(body: String?): String? {
        if (body == null) {
            return null
        }
        val trimmed = body.trim()
        val markdownLink = SOLE_MARKDOWN_LINK.matcher(trimmed)
        if (markdownLink.matches()) {
            return markdownLink.group(1)
        }
        if (SOLE_URL.matcher(trimmed).matches()) {
            return trimmed
        }
        return null
    }

    private fun readString(obj: JSONObject, key: String): String? {
        // isNull() is true for both an absent key and a JSON null; optString() alone would
        // return the literal string "null" for the latter (org.json quirk).
        if (obj.isNull(key)) {
            return null
        }
        val value = obj.optString(key)
        return if (value.trim().isEmpty()) null else value
    }

    private fun readBoolean(obj: JSONObject, key: String): Boolean {
        return obj.optBoolean(key, false)
    }

    /**
     * Rebuilds an author's flair HTML from an archive object's `author_flair_richtext` array,
     * mirroring `ParseComment`/`ParsePost`. Returns "" when there is no flair. Shared with
     * `FetchRemovedComment`.
     */
    @JvmStatic
    fun parseAuthorFlairHtml(obj: JSONObject): String {
        val builder = StringBuilder()
        val flairArray = obj.optJSONArray("author_flair_richtext")
        if (flairArray != null) {
            for (i in 0 until flairArray.length()) {
                val flairObject = flairArray.optJSONObject(i)
                if (flairObject == null) {
                    continue
                }
                val e = flairObject.optString("e", "")
                if (e.equals("text")) {
                    builder.append(Html.escapeHtml(flairObject.optString("t", "")))
                } else if (e.equals("emoji")) {
                    builder.append("<img src=\"").append(Html.escapeHtml(flairObject.optString("u", ""))).append("\">")
                }
            }
        }
        return builder.toString()
    }

    /** The plain-text author flair from an archive object, or "" when absent. */
    @JvmStatic
    fun parseAuthorFlairText(obj: JSONObject): String {
        return if (obj.isNull("author_flair_text")) "" else obj.optString("author_flair_text", "")
    }

    /**
     * Rebuilds a post's link flair from an archive object, mirroring `ParsePost`: the
     * `link_flair_richtext` array rendered to HTML when present, otherwise the plain
     * `link_flair_text`. Returns "" when the post has no flair.
     */
    private fun parseLinkFlair(obj: JSONObject): String {
        val builder = StringBuilder()
        val flairArray = obj.optJSONArray("link_flair_richtext")
        if (flairArray != null) {
            for (i in 0 until flairArray.length()) {
                val flairObject = flairArray.optJSONObject(i)
                if (flairObject == null) {
                    continue
                }
                val e = flairObject.optString("e", "")
                if (e.equals("text")) {
                    builder.append(Html.escapeHtml(flairObject.optString("t", "")))
                } else if (e.equals("emoji")) {
                    builder.append("<img src=\"").append(Html.escapeHtml(flairObject.optString("u", ""))).append("\">")
                }
            }
        }
        var flair = builder.toString()
        if (flair.isEmpty() && !obj.isNull("link_flair_text")) {
            flair = obj.optString("link_flair_text", "")
        }
        return flair
    }

    /** What the archive holds for a post, ready for [applyArchived] to write onto one. */
    class Result {
        @JvmField val title: String?
        @JvmField val body: String?
        @JvmField val link: String?
        @JvmField val author: String?
        @JvmField val authorFlair: String
        @JvmField val authorFlairHTML: String
        @JvmField val flair: String
        // Recovered image/gif: mediaUrl non-null iff the post is rebuilt as media (see applyArchived);
        // mediaPostType is then Post.IMAGE_TYPE or Post.GIF_TYPE, else -1.
        @JvmField val mediaUrl: String?
        @JvmField val mediaPostType: Int
        @JvmField val mediaPreviews: ArrayList<Post.Preview>?
        @JvmField val mediaThumbnail: String?
        // The archive's is_self: when true the original was a text post, so a recovered body is
        // re-typed TEXT_TYPE (see applyArchived) rather than left as the removed post's link type.
        @JvmField val isSelf: Boolean
        // Recovered redgifs: redgifsId non-null iff the post is rebuilt as a redgifs video (see
        // applyArchived), with redgifsVideoUrl the media.redgifs.com mp4 the app plays and redgifsUrl
        // the watch page restored as the post's url.
        @JvmField val redgifsId: String?
        @JvmField val redgifsVideoUrl: String?
        @JvmField val redgifsUrl: String?

        constructor(
            title: String?,
            body: String?,
            link: String?,
            author: String?,
            authorFlair: String,
            authorFlairHTML: String,
            flair: String,
            mediaUrl: String?,
            mediaPostType: Int,
            mediaPreviews: ArrayList<Post.Preview>?,
            mediaThumbnail: String?,
            isSelf: Boolean,
            redgifsId: String?,
            redgifsVideoUrl: String?,
            redgifsUrl: String?,
        ) {
            this.title = title
            this.body = body
            this.link = link
            this.author = author
            this.authorFlair = authorFlair
            this.authorFlairHTML = authorFlairHTML
            this.flair = flair
            this.mediaUrl = mediaUrl
            this.mediaPostType = mediaPostType
            this.mediaPreviews = mediaPreviews
            this.mediaThumbnail = mediaThumbnail
            this.isSelf = isSelf
            this.redgifsId = redgifsId
            this.redgifsVideoUrl = redgifsVideoUrl
            this.redgifsUrl = redgifsUrl
        }
    }

    interface FetchRemovedPostListener {
        fun fetchSuccess(post: Post)

        fun fetchFailed()
    }

    interface ArchivedPostListener {
        fun fetchSuccess(result: Result)

        fun fetchFailed()
    }
}
