package ml.docilealligator.infinityforreddit.e2e

import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.SUBREDDIT
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.comment
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.feed
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.listing
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.multi
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.post
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.subreddit
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.thing
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures.user
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.RecordedRequest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.json.JSONObject
import org.junit.Assert.assertTrue

fun json(body: Any, code: Int = 200): MockResponse = MockResponse.Builder()
    .code(code).setHeader("Content-Type", "application/json; charset=utf-8").body(body.toString()).build()

val RecordedRequest.originalHost: String? get() = headers["X-Original-Host"]

class FakeRedditDispatcher : Dispatcher() {
    private val requests = ConcurrentLinkedQueue<RecordedRequest>()
    private val overrides = CopyOnWriteArrayList<(RecordedRequest) -> MockResponse?>()
    @Volatile internal var profile = user()
    @Volatile var subscriptions = listOf(SUBREDDIT)

    fun recordedRequests() = requests.toList()

    fun assertRequestMade(method: String, pathContains: String) {
        assertTrue("Expected $method *$pathContains*. Received $requests",
            requests.any { it.method.equals(method, true) && it.target.contains(pathContains) })
    }

    /** Newest override wins. Return null to fall through to the next override or the defaults. */
    fun overrideRoute(route: (RecordedRequest) -> MockResponse?) {
        overrides.add(0, route)
    }

    fun on(method: String, path: String, host: String? = null, respond: (RecordedRequest) -> MockResponse) {
        overrideRoute {
            if (it.method.equals(method, true) && it.url.encodedPath == path &&
                (host == null || host == it.originalHost)) respond(it) else null
        }
    }

    override fun dispatch(request: RecordedRequest): MockResponse {
        requests.add(request)
        overrides.forEach { route -> route(request)?.let { return it } }
        val username = profile.getString("name")
        otherHostResponse(request, username)?.let { return it }
        val url = request.url
        val path = url.encodedPath.trimEnd('/').removeSuffix(".json")
        val parts = path.trim('/').split('/')
        val last = parts.last()
        val name = url.pathSegments.getOrNull(1) ?: SUBREDDIT
        val sub = if (parts.first() == "r" && name.lowercase() !in setOf("all", "popular")) {
            name.substringBefore('+')
        } else SUBREDDIT
        if (!url.queryParameter("after").isNullOrEmpty() && request.method == "GET") {
            return if (path == "/api/mod/conversations") json(obj("conversationIds" to array(),
                "conversations" to obj(), "messages" to obj())) else json(listing())
        }
        val result = when {
            path == "/api/v1/access_token" -> obj("access_token" to "fake_token", "refresh_token" to "fake_refresh",
                "token_type" to "bearer", "expires_in" to 3600, "scope" to "*")
            path == "/api/v1/me" -> profile
            path == "/api/v1/me/prefs" -> obj("over_18" to true, "show_trending" to true, "lang" to "en")
            path.startsWith("/comments/") && parts.getOrNull(2) == "placeholder" && parts.size >= 4 ->
                array(listing(post(parts[1])), listing(comment(parts[1], parts[3], "Another answer")))
            path.startsWith("/comments/") -> RedditFixtures.detail(parts[1])
            path.startsWith("/duplicates/") -> array(listing(post(parts[1])), feed())
            path == "/api/info" -> listing(*url.queryParameter("id").orEmpty().split(',').map {
                if (it.startsWith("t1_")) comment(id = it.drop(3)) else post(it.removePrefix("t3_").ifBlank { "abc101" })
            }.toTypedArray())
            path.startsWith("/api/mod/conversations") -> modMail(parts.getOrNull(3))
            path.startsWith("/api/multi/") -> multiResponse(request, username, path)
            path.startsWith("/message/") -> messages(username, last)
            path == "/subreddits/mine/subscriber" -> listing(*subscriptions.map { subreddit(it) }.toTypedArray())
            path.startsWith("/subreddits/") || path == "/api/subreddit_autocomplete_v2" ||
                path == "/api/crosspostable_subreddits" -> listing(subreddit(), subreddit("Android"))
            path == "/users/search" -> listing(thing("t2", user("Ada")), thing("t2", user("Grace")))
            path.startsWith("/user/") && last == "about" ->
                thing("t2", if (name == username) profile else user(name))
            path.startsWith("/user/") && (last == "comments" || url.queryParameter("type") == "comments") ->
                listing(comment())
            path.startsWith("/user/") && last == "overview" -> listing(post(), comment())
            path.startsWith("/user/") && last in setOf("submitted", "saved", "hidden", "downvoted", "upvoted", "gilded") ->
                feed()
            path.endsWith("/about") || path.endsWith("/about/edit") -> subreddit(sub)
            path.endsWith("/about/rules") -> obj("rules" to array(obj("short_name" to "Be kind",
                "description" to "Respect other readers.", "kind" to "all", "priority" to 0)), "site_rules" to array())
            "/wiki/" in path -> thing("wikipage", obj("content_md" to "# $sub wiki\nWelcome to the community."))
            last in setOf("user_flair_v2", "link_flair_v2") -> array(obj("id" to "flair1",
                "text" to "Discussion", "text_editable" to true, "max_emojis" to 2, "type" to "text",
                "background_color" to "#3366FF", "text_color" to "light", "mod_only" to false, "richtext" to array()))
            path == "/api/trending_searches_v1" -> obj("trending_searches" to array("Kotlin", "Android"))
            path == "/api/user_data_by_account_ids" -> obj("t2_ada" to user("Ada"), "t2_grace" to user("Grace"))
            path.endsWith("/post_requirements") -> obj("title_text_min_length" to 1, "title_text_max_length" to 300)
            path == "/api/media/asset" -> obj("args" to obj("action" to "//reddit-uploaded-media.s3-accelerate.amazonaws.com",
                "fields" to array()), "asset" to obj("asset_id" to "asset1", "asset_url" to RedditFixtures.IMAGE))
            path in setOf("/api/comment", "/api/editusertext", "/api/morechildren") -> {
                val form = request.form()
                val parent = form.queryParameter("link_id") ?: form.queryParameter("thing_id") ?: "t3_abc101"
                val more = last == "morechildren"
                val child = comment(parent.removePrefix("t3_"), if (more) "def102" else "def103",
                    form.queryParameter("text") ?: "Another answer")
                success(obj("things" to array(child)))
            }
            path in setOf("/api/submit", "/api/submit_poll_post", "/api/submit_gallery_post") ->
                success(obj("id" to "abc201", "name" to "t3_abc201", "url" to "https://www.reddit.com/comments/abc201/"))
            request.method != "GET" && "/api/" in path -> success()
            last in setOf("hot", "best", "new", "top", "rising", "controversial", "random", "search") ||
                path.isEmpty() || (parts.first() == "r" && parts.size == 2) ||
                (parts.first() == "user" && parts.getOrNull(2) == "m") -> feed(sub, home = parts.size == 1 && last != "search")
            else -> return json(obj("error" to 404, "message" to "No fixture for $path"), 404)
        }
        return json(result)
    }

    private fun success(data: JSONObject = JSONObject()) =
        obj("json" to obj("errors" to array(), "data" to data), "errors" to array(), "data" to data)

    private fun RecordedRequest.form() =
        "http://localhost/".toHttpUrl().newBuilder().encodedQuery(body?.utf8()).build()

    private fun multiResponse(request: RecordedRequest, username: String, path: String): Any {
        if (request.method == "DELETE") return success()
        if (path == "/api/multi/mine") return array(multi(username))
        if (path.startsWith("/api/multi/user/") && "/m/" !in path) return array(multi(path.substringAfterLast('/')))
        val form = request.form()
        val target = request.url.queryParameter("multipath") ?: form.queryParameter("multipath")
            ?: form.queryParameter("to") ?: path
        val owner = target.substringAfter("/user/", username).substringBefore('/')
        val name = target.substringAfter("/m/", "tech").substringBefore('/')
        return multi(owner, name)
    }
}
