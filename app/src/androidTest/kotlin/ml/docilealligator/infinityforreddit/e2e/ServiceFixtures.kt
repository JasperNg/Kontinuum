package ml.docilealligator.infinityforreddit.e2e

import android.util.Base64
import androidx.test.platform.app.InstrumentationRegistry
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.IMAGE
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.SUBREDDIT
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.listing
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.thing
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import okio.Buffer
import org.json.JSONObject

internal fun messages(username: String, folder: String): JSONObject {
    val sent = folder == "sent"
    fun message(reply: Boolean) = thing(if (reply) "t1" else "t4", obj(
        "id" to if (reply) "def101" else "msg101", "name" to if (reply) "t1_def101" else "t4_msg101",
        "subject" to if (reply) "post reply" else "Hello from Ada", "body" to "How is your project going?",
        "author" to if (sent) username else "Ada", "dest" to if (sent) "Ada" else username,
        "subreddit" to SUBREDDIT, "subreddit_name_prefixed" to "r/$SUBREDDIT",
        "link_title" to RedditFixtures.ANONYMOUS_TITLE, "created_utc" to RedditFixtures.CREATED,
        "parent_id" to if (reply) "t3_abc101" else null, "distinguished" to null, "score" to 2,
        "context" to if (reply) "/r/Kotlin/comments/abc101/discussion/def101/" else "",
        "was_comment" to reply, "new" to !sent, "replies" to "",
    ))
    return if (sent || folder == "messages") listing(message(false)) else listing(message(true), message(false))
}

internal fun modMail(key: String?): JSONObject {
    val time = "2026-01-01T00:00:00.000000+00:00"
    val owner = obj("id" to "kotlin", "displayName" to SUBREDDIT, "display_name" to SUBREDDIT,
        "name" to SUBREDDIT, "icon" to IMAGE, "communityIcon" to IMAGE, "subscribers" to 4200,
        "keyColor" to "#3366FF", "primaryColor" to "#3366FF", "lastUpdated" to time)
    if (key == "subreddits") return obj("subreddits" to obj("kotlin" to owner))
    val id = key ?: "mail1"
    val author = obj("name" to "Ada", "id" to "ada", "isMod" to false, "isParticipant" to true)
    val conversation = obj("id" to id, "subject" to "Question about the rules", "state" to 0,
        "owner" to owner, "participant" to author, "authors" to array(author),
        "isRepliable" to true, "isInternal" to false, "isHighlighted" to false, "numMessages" to 1,
        "lastUpdated" to time, "lastUnread" to time, "lastUserUpdate" to time,
        "objIds" to array(obj("key" to "messages", "id" to "msg1")))
    val message = obj("id" to "msg1", "author" to author, "date" to time,
        "body" to "<p>Can I post a tutorial?</p>", "bodyMarkdown" to "Can I post a tutorial?", "isInternal" to false)
    return obj("conversationIds" to array(id), "conversations" to obj(id to conversation),
        "conversation" to conversation, "messages" to obj("msg1" to message), "modActions" to obj(), "user" to obj())
}

private const val VIDEO = "https://v.redd.it/abc105/DASH_480.mp4"
private const val RELEASES = "/repos/JasperNg/Kontinuum/releases"
private const val APK = "Kontinuum-99.0.0-arm64-v8a.apk"
private val apkBytes = "PK\u0003\u0004Kontinuum test download".toByteArray()
private val pixel = Base64.decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
    Base64.DEFAULT,
)

private fun binary(type: String, bytes: ByteArray) = MockResponse.Builder()
    .setHeader("Content-Type", type).body(Buffer().write(bytes)).build()

internal fun otherHostResponse(request: RecordedRequest, username: String): MockResponse? {
    val path = request.url.encodedPath.trimEnd('/')
    val host = request.originalHost
    if (request.headers["X-E2E-WebView"] == "true") {
        return MockResponse.Builder().setHeader("Content-Type", "text/html; charset=utf-8")
            .body("<html><title>Kontinuum</title><body>Offline test page</body></html>").build()
    }
    if (host == "127.0.0.1" && path.startsWith("/themes")) {
        val name = request.url.queryParameter("name") ?: "Ocean"
        val metadata = obj("id" to 1, "username" to username, "name" to name, "primary_color" to "#0336FF")
        return when (path) {
            "/themes" -> {
                val page = request.url.queryParameter("page")?.toIntOrNull() ?: 1
                json(obj("page" to page, "data" to if (page == 1) array(metadata) else array()))
            }
            "/themes/theme" -> json(CustomThemeWrapper.getIndigo(InstrumentationRegistry.getInstrumentation().targetContext)
                .apply { this.name = name }.getJSONModel())
            else -> json(metadata)
        }
    }
    if (host == "api.github.com" && (path == RELEASES || path == "$RELEASES/latest")) {
        val asset = obj("name" to APK, "size" to apkBytes.size,
            "browser_download_url" to "https://github.com/JasperNg/Kontinuum/releases/download/v99.0.0/$APK")
        val release = obj("id" to 99, "tag_name" to "v99.0.0", "name" to "Kontinuum 99.0.0",
            "html_url" to "https://github.com/JasperNg/Kontinuum/releases/tag/v99.0.0",
            "body" to "Offline update", "draft" to false, "prerelease" to false,
            "published_at" to "2026-01-01T00:00:00Z", "assets" to array(asset))
        return json(if (path == RELEASES) array(release) else release)
    }
    if (path.endsWith(".apk")) return binary("application/vnd.android.package-archive", apkBytes)
    if (host in setOf("i.redd.it", "preview.redd.it", "external-preview.redd.it", "i.imgur.com") ||
        path.substringAfterLast('.').lowercase() in setOf("png", "jpg", "jpeg", "webp", "gif") ||
        request.headers["Accept"]?.startsWith("image/") == true) return binary("image/png", pixel)
    return when (host) {
        "127.0.0.1" -> json(obj("access_token" to "fake_token"))
        "api.redgifs.com" -> if (path.endsWith("/temporary")) json(obj("token" to "fake_redgifs"))
            else json(obj("gif" to obj("urls" to obj("hd" to VIDEO, "sd" to VIDEO, "thumbnail" to IMAGE))))
        "api.imgur.com" -> {
            val image = obj("id" to "img1", "type" to "image/png", "link" to IMAGE, "title" to "Sunrise")
            val data = if ("/image/" in path) image else obj("images" to array(image))
            json(obj("success" to true, "status" to 200, "data" to data))
        }
        "api.streamable.com" -> json(obj("title" to "A short clip", "files" to obj(
            "mp4" to obj("url" to VIDEO, "width" to 640, "height" to 480))))
        "arctic-shift.photon-reddit.com" -> json(obj("data" to array(
            (if ("comments" in path) RedditFixtures.comment() else RedditFixtures.post()).getJSONObject("data"))))
        "reddit-uploaded-media.s3-accelerate.amazonaws.com", "reddit-uploaded-video.s3-accelerate.amazonaws.com" ->
            MockResponse.Builder().body("<PostResponse><Location>$IMAGE</Location></PostResponse>").build()
        else -> null
    }
}
