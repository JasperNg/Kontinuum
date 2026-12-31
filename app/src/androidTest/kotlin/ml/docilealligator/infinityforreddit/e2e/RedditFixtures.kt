package ml.docilealligator.infinityforreddit.e2e

import org.json.JSONArray
import org.json.JSONObject

internal fun obj(vararg values: Pair<String, Any?>) = JSONObject().apply {
    values.forEach { (key, value) -> put(key, value ?: JSONObject.NULL) }
}

internal fun array(vararg values: Any) = JSONArray(values.toList())

/** Each call builds fresh objects so a test can mutate a fixture without affecting other requests. */
object RedditFixtures {
    const val SUBREDDIT = "Kotlin"
    const val IMAGE = "https://i.redd.it/kotlin.png"
    const val ANONYMOUS_TITLE = "A tour of Kotlin"
    const val HOME_TITLE = "New from your subscriptions"
    const val CREATED = 1767225600L
    private val titles = linkedMapOf(
        "abc101" to ANONYMOUS_TITLE, "abc102" to "Kotlin reference",
        "abc103" to "Sunrise photo", "abc104" to "Two views of the lake",
        "abc105" to "A short clip", "abc106" to "Shared from Android",
        "abc107" to "Mature discussion", "abc108" to "The final chapter",
    )

    fun thing(kind: String, data: JSONObject) = obj("kind" to kind, "data" to data)

    fun listing(vararg children: JSONObject, after: String? = null) = thing("Listing", obj(
        "after" to after, "before" to null, "dist" to children.size, "children" to JSONArray(children.toList()),
    ))

    fun feed(subreddit: String = SUBREDDIT, home: Boolean = false): JSONObject =
        listing(*titles.map { (id, title) ->
            post(id, if (home && id == "abc101") HOME_TITLE else title, subreddit)
        }.toTypedArray())

    fun post(id: String = "abc101", title: String = titles[id] ?: ANONYMOUS_TITLE, subreddit: String = SUBREDDIT): JSONObject {
        val path = "/r/$subreddit/comments/$id/discussion/"
        val self = id !in listOf("abc102", "abc103", "abc104", "abc105", "abc106")
        val url = when (id) {
            "abc102" -> "https://kotlinlang.org/docs/"
            "abc103" -> IMAGE
            "abc104" -> "https://www.reddit.com/gallery/$id"
            "abc105" -> "https://v.redd.it/$id"
            "abc106" -> "https://www.reddit.com/r/Android/comments/abc103/photo/"
            else -> "https://www.reddit.com$path"
        }
        val data = obj(
            "id" to id, "name" to "t3_$id", "title" to title, "subreddit" to subreddit,
            "subreddit_name_prefixed" to "r/$subreddit", "subreddit_id" to "t5_kotlin",
            "sr_detail" to obj("community_icon" to IMAGE), "author" to "Ada", "author_fullname" to "t2_ada",
            "created_utc" to CREATED, "distinguished" to null, "score" to 42, "num_comments" to 2,
            "upvote_ratio" to 0.96, "likes" to null, "hidden" to false, "spoiler" to (id == "abc108"),
            "over_18" to (id == "abc107"), "stickied" to false, "archived" to false, "locked" to false,
            "saved" to false, "send_replies" to true, "can_mod_post" to true, "permalink" to path,
            "is_self" to self, "is_video" to (id == "abc105"), "url" to url,
            "domain" to if (self) "self.$subreddit" else url.substringAfter("://").substringBefore('/'),
            "thumbnail" to if (self) "self" else IMAGE,
            "selftext" to if (self) "Welcome to **r/$subreddit**." else "",
            "selftext_html" to if (self) "<p>Welcome to <strong>r/$subreddit</strong>.</p>" else "",
        )
        if (!self) {
            val source = obj("url" to "https://preview.redd.it/$id.png", "width" to 640, "height" to 480)
            data.put("preview", obj("images" to array(obj("source" to source, "resolutions" to array()))))
        }
        when (id) {
            "abc104" -> {
                val metadata = JSONObject()
                val items = JSONArray()
                for (mediaId in listOf("lake1", "lake2")) {
                    val src = obj("x" to 640, "y" to 480, "u" to "https://i.redd.it/$mediaId.png")
                    items.put(obj("media_id" to mediaId))
                    metadata.put(mediaId, obj("status" to "valid", "e" to "Image", "m" to "image/png",
                        "id" to mediaId, "s" to src, "p" to array(src)))
                }
                data.put("is_gallery", true).put("gallery_data", obj("items" to items)).put("media_metadata", metadata)
            }
            "abc105" -> data.put("media", obj("reddit_video" to obj(
                "hls_url" to "$url/HLSPlaylist.m3u8", "fallback_url" to "$url/DASH_480.mp4",
                "height" to 480, "width" to 640, "duration" to 3, "is_gif" to false,
            )))
            "abc106" -> data.put("crosspost_parent", "t3_abc103")
                .put("crosspost_parent_list", array(post("abc103", subreddit = "Android").getJSONObject("data")))
        }
        return thing("t3", data)
    }

    fun comment(postId: String = "abc101", id: String = "def101", body: String = "Thanks for the example!") =
        thing("t1", obj(
            "id" to id, "name" to "t1_$id", "author" to "Grace", "author_fullname" to "t2_grace",
            "subreddit" to SUBREDDIT, "subreddit_name_prefixed" to "r/$SUBREDDIT", "created_utc" to CREATED,
            "body" to body, "body_html" to "<p>$body</p>", "link_id" to "t3_$postId", "link_author" to "Ada",
            "link_title" to (titles[postId] ?: ANONYMOUS_TITLE), "parent_id" to "t3_$postId",
            "permalink" to "/r/$SUBREDDIT/comments/$postId/discussion/$id/", "likes" to null,
            "score" to 7, "is_submitter" to false, "distinguished" to null, "depth" to 0,
            "collapsed" to false, "score_hidden" to false, "saved" to false, "send_replies" to true,
            "locked" to false, "can_mod_post" to true, "replies" to "", "edited" to false,
        ))

    fun detail(id: String) = array(listing(post(id)), listing(comment(id), thing("more", obj(
        "id" to "def102", "name" to "t1_def102", "parent_id" to "t3_$id", "count" to 1,
        "children" to array("def102"), "depth" to 0,
    ))))

    fun subreddit(name: String = SUBREDDIT) = thing("t5", obj(
        "id" to name.lowercase(), "name" to "t5_${name.lowercase()}", "display_name" to name,
        "display_name_prefixed" to "r/$name", "title" to "$name community", "url" to "/r/$name/",
        "public_description" to "Discuss $name", "description" to "Welcome to r/$name",
        "community_icon" to IMAGE, "icon_img" to IMAGE, "banner_img" to IMAGE, "banner_background_image" to IMAGE,
        "subscribers" to 4200, "active_user_count" to 21, "created_utc" to CREATED,
        "over18" to false, "over_18" to false, "subreddit_type" to "public", "suggested_comment_sort" to "best",
        "user_is_subscriber" to (name == SUBREDDIT), "user_is_moderator" to true, "user_has_favorited" to false,
        "submission_type" to "any", "allow_images" to true, "allow_videos" to true, "allow_polls" to true,
    ))

    fun user(name: String = "TestUser", karma: Int = 1234, mod: Boolean = true) = obj(
        "id" to name.lowercase(), "name" to name, "icon_img" to IMAGE, "profile_img" to IMAGE, "created_utc" to CREATED,
        "subreddit" to subreddit("u_$name").getJSONObject("data").put("subreddit_type", "user"),
        "is_mod" to mod, "is_friend" to false, "is_gold" to false, "has_mail" to true, "inbox_count" to 1,
        "link_karma" to karma / 2, "comment_karma" to karma - karma / 2, "total_karma" to karma,
        "awarder_karma" to 0, "awardee_karma" to 0, "over_18" to true,
    )

    fun multi(owner: String, name: String = "tech") = thing("LabeledMulti", obj(
        "name" to name, "display_name" to name, "path" to "/user/$owner/m/$name", "owner" to owner,
        "description_md" to "Technology news", "copied_from" to null, "icon_url" to IMAGE,
        "visibility" to "public", "num_subscribers" to 23, "created_utc" to CREATED,
        "over_18" to false, "is_subscriber" to true, "is_favorited" to false,
        "subreddits" to array(obj("name" to SUBREDDIT, "data" to subreddit().getJSONObject("data"))),
    ))
}
