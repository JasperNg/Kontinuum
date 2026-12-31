package ml.docilealligator.infinityforreddit.post

import android.net.Uri
import android.os.Handler
import android.text.Html
import android.util.Log
import androidx.annotation.WorkerThread
import java.util.ArrayList
import java.util.LinkedHashSet
import java.util.concurrent.Executor
import java.util.regex.Matcher
import java.util.regex.Pattern
import ml.docilealligator.infinityforreddit.asynctasks.TaskRunner
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.readpost.ReadPostsListInterface
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.utils.ImageHostUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.MlbUrlUtils
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/**
 * Created by alex on 3/21/18.
 */

object ParsePost {
    private val SPOILER_PATTERN = Pattern.compile(">!.+!<")

    @WorkerThread
    @JvmStatic
    fun parsePostsSync(
        response: String?,
        nPosts: Int,
        postFilter: PostFilter?,
        readPostsList: ReadPostsListInterface?,
    ): LinkedHashSet<Post>? {
        if (response == null) {
            return null
        }
        try {
            return parsePostsSync(JSONObject(response), nPosts, postFilter, readPostsList)
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }

    // Overload taking an already-parsed listing so a caller that also needs the raw JSON (e.g. the
    // Saved cache) doesn't have to parse the response body a second time.
    @JvmStatic
    fun parsePostsSync(
        jsonResponse: JSONObject?,
        nPosts: Int,
        postFilter: PostFilter?,
        readPostsList: ReadPostsListInterface?,
    ): LinkedHashSet<Post>? {
        if (jsonResponse == null) {
            return null
        }
        val newPosts = LinkedHashSet<Post>()
        try {
            val allPostsData = jsonResponse.getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY)

            //Posts listing
            val numberOfPosts = if ((nPosts < 0 || nPosts > allPostsData.length())) allPostsData.length() else nPosts

            val newPostsIds = ArrayList<String>()
            for (i in 0 until numberOfPosts) {
                try {
                    val child = allPostsData.optJSONObject(i) ?: continue
                    if (child.optString(JSONUtils.KIND_KEY) != "t3") continue
                    val data = child.optJSONObject(JSONUtils.DATA_KEY) ?: continue
                    val post = parseBasicData(data)
                    if (PostFilter.isPostAllowed(post, postFilter)) {
                        newPosts.add(post)
                        newPostsIds.add(post.id)
                    }
                } catch (e: JSONException) {
                    Log.e("ParsePost", "parsePostsSync failed", e)
                }
            }

            if (readPostsList != null) {
                val readPostsIds = readPostsList.getReadPostsIdsByIds(newPostsIds)
                for (post in newPosts) {
                    if (readPostsIds.contains(post.id)) {
                        post.markAsRead()
                    }
                }
            }

            return newPosts
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }

    @JvmStatic
    fun getLastItem(response: String?): String? {
        if (response == null) {
            return null
        }
        try {
            return getLastItem(JSONObject(response))
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }

    @JvmStatic
    fun getLastItem(response: JSONObject?): String? {
        if (response == null) {
            return null
        }
        try {
            val jsonObject = response.getJSONObject(JSONUtils.DATA_KEY)
            return if (jsonObject.isNull(JSONUtils.AFTER_KEY)) null else jsonObject.getString(JSONUtils.AFTER_KEY)
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }

    // The /duplicates/{id} endpoint returns a two-element array: index 0 is the original post and
    // index 1 is the listing of other submissions of the same URL. Pull element 1 and parse it as a
    // normal posts listing.
    @JvmStatic
    fun parseDuplicatePostsSync(
        response: String?,
        postFilter: PostFilter?,
        readPostsList: ReadPostsListInterface?,
    ): LinkedHashSet<Post>? {
        if (response.isNullOrBlank()) return null
        try {
            val duplicatesListing = JSONArray(response).getJSONObject(1).toString()
            return parsePostsSync(duplicatesListing, -1, postFilter, readPostsList)
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }

    @JvmStatic
    fun getDuplicatesLastItem(response: String?): String? {
        if (response.isNullOrBlank()) return null
        try {
            val jsonObject = JSONArray(response).getJSONObject(1).getJSONObject(JSONUtils.DATA_KEY)
            return if (jsonObject.isNull(JSONUtils.AFTER_KEY)) null else jsonObject.getString(JSONUtils.AFTER_KEY)
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }

    @JvmStatic
    fun parsePost(
        executor: Executor,
        handler: Handler,
        response: String?,
        parsePostListener: ParsePostListener,
    ) {
        TaskRunner.launch(executor, handler, work = { parsePostSync(response) }) { post ->
            if (post != null) parsePostListener.onParsePostSuccess(post) else parsePostListener.onParsePostFail()
        }
    }

    @WorkerThread
    @JvmStatic
    fun parsePostSync(response: String?): Post? {
        if (response.isNullOrBlank()) return null
        try {
            val allData = JSONArray(response).getJSONObject(0).getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY)
            if (allData.length() == 0) {
                return null
            }
            val data = allData.getJSONObject(0).getJSONObject(JSONUtils.DATA_KEY)
            return parseBasicData(data)
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }

    @WorkerThread
    @JvmStatic
    @Throws(JSONException::class)
    fun parseBasicData(data: JSONObject): Post = parseBasicData(data, 0)

    private fun parseBasicData(data: JSONObject, depth: Int): Post {
        if (depth > 32) throw JSONException("Too many nested crossposts")
        val id = data.getString(JSONUtils.ID_KEY)
        val fullName = data.getString(JSONUtils.NAME_KEY)
        val subredditName = data.getString(JSONUtils.SUBREDDIT_KEY)
        val subredditNamePrefixed = data.getString(JSONUtils.SUBREDDIT_NAME_PREFIX_KEY)
        val subredditIconUrl = data.optJSONObject(JSONUtils.SR_DETAIL_KEY)?.let { detail ->
            (detail.opt(JSONUtils.COMMUNITY_ICON_KEY) as? String).orEmpty().ifEmpty {
                (detail.opt(JSONUtils.ICON_IMG_KEY) as? String).orEmpty()
            }
        }
        val author = data.getString(JSONUtils.AUTHOR_KEY)
        val authorFullname = if (data.has(JSONUtils.AUTHOR_FULLNAME_KEY)) data.getString(JSONUtils.AUTHOR_FULLNAME_KEY) else ""
        val authorFlairHTMLBuilder = StringBuilder()
        if (data.has(JSONUtils.AUTHOR_FLAIR_RICHTEXT_KEY)) {
            val flairArray = data.getJSONArray(JSONUtils.AUTHOR_FLAIR_RICHTEXT_KEY)
            for (i in 0 until flairArray.length()) {
                val flairObject = flairArray.getJSONObject(i)
                val e = flairObject.getString(JSONUtils.E_KEY)
                if (e.equals("text")) {
                    authorFlairHTMLBuilder.append(Html.escapeHtml(flairObject.getString(JSONUtils.T_KEY)))
                } else if (e.equals("emoji")) {
                    authorFlairHTMLBuilder.append("<img src=\"").append(Html.escapeHtml(flairObject.getString(JSONUtils.U_KEY))).append("\">")
                }
            }
        }
        val authorFlair = if (data.isNull(JSONUtils.AUTHOR_FLAIR_TEXT_KEY)) "" else data.getString(JSONUtils.AUTHOR_FLAIR_TEXT_KEY)
        val distinguished = data.getString(JSONUtils.DISTINGUISHED_KEY)
        val suggestedSort = if (data.has(JSONUtils.SUGGESTED_SORT_KEY)) data.getString(JSONUtils.SUGGESTED_SORT_KEY) else null
        val postTime = data.getLong(JSONUtils.CREATED_UTC_KEY) * 1000
        val title = data.getString(JSONUtils.TITLE_KEY)
        var score = data.getInt(JSONUtils.SCORE_KEY)
        var voteType: Int
        val nComments = data.getInt(JSONUtils.NUM_COMMENTS_KEY)
        val upvoteRatio = (data.getDouble(JSONUtils.UPVOTE_RATIO_KEY) * 100).toInt()
        val hidden = data.getBoolean(JSONUtils.HIDDEN_KEY)
        val spoiler = data.getBoolean(JSONUtils.SPOILER_KEY)
        val nsfw = data.getBoolean(JSONUtils.NSFW_KEY)
        val stickied = data.getBoolean(JSONUtils.STICKIED_KEY)
        val archived = data.getBoolean(JSONUtils.ARCHIVED_KEY)
        val locked = data.getBoolean(JSONUtils.LOCKED_KEY)
        val saved = data.getBoolean(JSONUtils.SAVED_KEY)
        val sendReplies = data.getBoolean(JSONUtils.SEND_REPLIES_KEY)
        val deleted = !data.isNull(JSONUtils.REMOVED_BY_CATEGORY_KEY) && data.getString(JSONUtils.REMOVED_BY_CATEGORY_KEY).equals("deleted")
        val removed = !data.isNull(JSONUtils.REMOVED_BY_CATEGORY_KEY) && data.getString(JSONUtils.REMOVED_BY_CATEGORY_KEY).equals("moderator")
        val canModPost = data.getBoolean(JSONUtils.CAN_MOD_POST_KEY)
        val approved = data.has(JSONUtils.APPROVED_KEY) && data.getBoolean(JSONUtils.APPROVED_KEY)
        val approvedAtUTC = if (data.has(JSONUtils.APPROVED_AT_UTC_KEY)) (if (data.isNull(JSONUtils.APPROVED_AT_UTC_KEY)) 0 else data.getLong(JSONUtils.APPROVED_AT_UTC_KEY) * 1000) else 0
        val approvedBy = if (data.has(JSONUtils.APPROVED_BY_KEY)) data.getString(JSONUtils.APPROVED_BY_KEY) else null
        val spam = data.has(JSONUtils.SPAM_KEY) && data.getBoolean(JSONUtils.SPAM_KEY)

        val postFlairHTMLBuilder = StringBuilder()
        var flair = ""
        if (data.has(JSONUtils.LINK_FLAIR_RICHTEXT_KEY)) {
            val flairArray = data.getJSONArray(JSONUtils.LINK_FLAIR_RICHTEXT_KEY)
            for (i in 0 until flairArray.length()) {
                val flairObject = flairArray.getJSONObject(i)
                val e = flairObject.getString(JSONUtils.E_KEY)
                if (e.equals("text")) {
                    postFlairHTMLBuilder.append(Html.escapeHtml(flairObject.getString(JSONUtils.T_KEY)))
                } else if (e.equals("emoji")) {
                    postFlairHTMLBuilder.append("<img src=\"").append(Html.escapeHtml(flairObject.getString(JSONUtils.U_KEY))).append("\">")
                }
            }
            flair = postFlairHTMLBuilder.toString()
        }

        if (flair.equals("") && data.has(JSONUtils.LINK_FLAIR_TEXT_KEY) && !data.isNull(JSONUtils.LINK_FLAIR_TEXT_KEY)) {
            flair = data.getString(JSONUtils.LINK_FLAIR_TEXT_KEY)
        }

        if (data.isNull(JSONUtils.LIKES_KEY)) {
            voteType = 0
        } else {
            voteType = if (data.getBoolean(JSONUtils.LIKES_KEY)) 1 else -1
            score -= voteType
        }

        val permalink = Html.fromHtml(data.getString(JSONUtils.PERMALINK_KEY)).toString()
        var thumbnailUrl = if (data.isNull(JSONUtils.THUMBNAIL_KEY)) "" else data.getString(JSONUtils.THUMBNAIL_KEY)
        // Read here, before the crosspost branch below reassigns `data` to the parent post: an edit
        // belongs to this post, not to the post it crossposts. Reddit sends `false` (-> 0) when the
        // post was never edited and the edit time in seconds otherwise.
        val editedTimeMillis = data.optLong(JSONUtils.EDITED_KEY) * 1000
        val previews = ArrayList<Post.Preview>()

        // A link post that points at another Reddit post carries that post's image as a preview, but
        // served from the external-preview host. That host isn't reliably loadable here, while the
        // canonical preview.redd.it host (the same signed asset, used by the linked post itself) is.
        // Rewrite only for reddit links so genuine external-link previews (news sites, etc.) keep
        // their external-preview URLs. See the r/bestof -> r/MadeMeSmile case.
        val linkDomain = data.optString(JSONUtils.DOMAIN_KEY, "")
        val linksToReddit = linkDomain.equals("reddit.com") || linkDomain.endsWith(".reddit.com")

        appendPreviews(data, previews, linksToReddit)

        var mediaMetadataMap = JSONUtils.parseMediaMetadata(data)

        val parentData = data.optJSONArray(JSONUtils.CROSSPOST_PARENT_LIST)?.optJSONObject(0)
        if (parentData != null) {

            // If the parent embeds its own media inline in the body (e.g. a self/text post with
            // images), inherit its media_metadata so the crosspost renders those images inline just
            // like the parent does, and drop the Reddit-generated preview — which would otherwise
            // show only a blurry duplicate of the same image above the body. See issue #317.
            val parentMediaMetadataMap = JSONUtils.parseMediaMetadata(parentData)
            val parentEmbedsInlineMedia = parentMediaMetadataMap != null && !parentMediaMetadataMap.isEmpty()
            if (parentEmbedsInlineMedia) {
                mediaMetadataMap = parentMediaMetadataMap
                previews.clear()
                parentData.remove(JSONUtils.PREVIEW_KEY)
            }

            if (!parentEmbedsInlineMedia && previews.isEmpty()) {
                appendPreviews(parentData, previews, false)
            }

            // Use parent thumbnail if current post doesn't have a valid thumbnail — but not when the
            // parent embeds its media inline: the body shows it, and the small thumbnail would only
            // be upscaled into a blurry duplicate above the body (issue #317).
            val parentThumbnailUrl = if (parentData.isNull(JSONUtils.THUMBNAIL_KEY)) "" else parentData.getString(JSONUtils.THUMBNAIL_KEY)

            if (!parentEmbedsInlineMedia &&
                (thumbnailUrl == null || thumbnailUrl.isEmpty() || thumbnailUrl.equals("self") || thumbnailUrl.equals("default")) &&
                parentThumbnailUrl != null && !parentThumbnailUrl.isEmpty() && !parentThumbnailUrl.equals("self") && !parentThumbnailUrl.equals("default")) {
                thumbnailUrl = parentThumbnailUrl
            }

            val crosspostParent = parseBasicData(parentData, depth + 1)
            val post = parseData(parentData, permalink, id, fullName, subredditName, subredditNamePrefixed,
                    subredditIconUrl, author, authorFullname, authorFlair, authorFlairHTMLBuilder.toString(),
                    postTime, title, previews, mediaMetadataMap,
                    score, voteType, nComments, upvoteRatio, flair, hidden, spoiler, nsfw, stickied,
                    archived, locked, saved, sendReplies, deleted, removed, true, canModPost, approved,
                    approvedAtUTC, approvedBy, spam, distinguished, suggestedSort, thumbnailUrl)
            post.crosspostParentId = crosspostParent.id
            post.editedTimeMillis = editedTimeMillis

            return post
        } else {
            val post = parseData(data, permalink, id, fullName, subredditName, subredditNamePrefixed,
                    subredditIconUrl, author, authorFullname, authorFlair, authorFlairHTMLBuilder.toString(),
                    postTime, title, previews, mediaMetadataMap,
                    score, voteType, nComments, upvoteRatio, flair, hidden,
                    spoiler, nsfw, stickied, archived, locked, saved, sendReplies, deleted, removed, false,
                    canModPost, approved, approvedAtUTC, approvedBy, spam, distinguished, suggestedSort,
                    thumbnailUrl)
            post.editedTimeMillis = editedTimeMillis

            return post
        }
    }

    // A missing source or a bad resolution should not discard the post or its other previews.
    private fun appendPreviews(data: JSONObject, previews: ArrayList<Post.Preview>, linksToReddit: Boolean) {
        val image = data.optJSONObject(JSONUtils.PREVIEW_KEY)
            ?.optJSONArray(JSONUtils.IMAGES_KEY)?.optJSONObject(0) ?: return
        fun append(item: JSONObject) {
            val url = item.opt(JSONUtils.URL_KEY) as? String ?: return
            val width = item.optInt(JSONUtils.WIDTH_KEY, -1)
            val height = item.optInt(JSONUtils.HEIGHT_KEY, -1)
            if (url.isNotBlank() && width >= 0 && height >= 0) {
                previews.add(Post.Preview(normalizeRedditPreviewHost(url, linksToReddit), width, height, "", ""))
            }
        }
        image.optJSONObject(JSONUtils.SOURCE_KEY)?.let { append(it) }
        val resolutions = image.optJSONArray(JSONUtils.RESOLUTIONS_KEY) ?: return
        for (i in 0 until resolutions.length()) {
            resolutions.optJSONObject(i)?.let { append(it) }
        }
    }
    private fun normalizeRedditPreviewHost(url: String, linksToReddit: Boolean): String {
        if (linksToReddit) {
            return url.replace("://external-preview.redd.it/", "://preview.redd.it/")
        }
        return url
    }

    private fun JSONObject.videoOrNull(key: String): JSONObject? = optJSONObject(key)?.takeIf {
        !(it.opt(JSONUtils.HLS_URL_KEY) as? String).isNullOrBlank() &&
            !(it.opt(JSONUtils.FALLBACK_URL_KEY) as? String).isNullOrBlank()
    }

    private fun parseData(
        data: JSONObject,
        permalink: String,
        id: String,
        fullName: String,
        subredditName: String,
        subredditNamePrefixed: String,
        subredditIconUrl: String?,
        author: String,
        authorFullname: String?,
        authorFlair: String,
        authorFlairHTML: String,
        postTimeMillis: Long,
        title: String,
        previews: ArrayList<Post.Preview>,
        initialMediaMetadata: MutableMap<String, MediaMetadata>?,
        score: Int,
        voteType: Int,
        nComments: Int,
        upvoteRatio: Int,
        flair: String,
        hidden: Boolean,
        spoiler: Boolean,
        nsfw: Boolean,
        stickied: Boolean,
        archived: Boolean,
        locked: Boolean,
        saved: Boolean,
        sendReplies: Boolean,
        deleted: Boolean,
        removed: Boolean,
        isCrosspost: Boolean,
        canModPost: Boolean,
        approved: Boolean,
        approvedAtUTC: Long,
        approvedBy: String?,
        spam: Boolean,
        distinguished: String,
        suggestedSort: String?,
        thumbnailUrl: String,
    ): Post {
        // All media paths share the same identity, vote, moderation and crosspost fields.
        fun createPost(type: Int, link: String? = null): Post {
            val result = Post(
                id, fullName, subredditName, subredditNamePrefixed, author, authorFullname,
                authorFlair, authorFlairHTML, postTimeMillis, title, permalink, score, type,
                voteType, nComments, upvoteRatio, flair, hidden, spoiler, nsfw, stickied,
                archived, locked, saved, sendReplies, isCrosspost, canModPost, approved,
                approvedAtUTC, approvedBy, removed, spam, distinguished, suggestedSort,
            )
            result.url = link
            return result
        }

        var mediaMetadataMap = initialMediaMetadata
        var post: Post
        // Working copy: the deleted-gallery demotion below clears the thumbnail, and this is what
        // gets assigned to the post at the end of the method.
        var resolvedThumbnailUrl = thumbnailUrl

        val video = if (data.optBoolean(JSONUtils.IS_VIDEO_KEY)) {
            data.optJSONObject(JSONUtils.MEDIA_KEY)?.videoOrNull(JSONUtils.REDDIT_VIDEO_KEY)
        } else null
        val preview = data.optJSONObject(JSONUtils.PREVIEW_KEY)
        val videoPreview = preview?.optJSONObject(JSONUtils.REDDIT_VIDEO_PREVIEW_KEY)?.takeIf {
            !(it.opt(JSONUtils.FALLBACK_URL_KEY) as? String).isNullOrBlank()
        }
        val hasPreview = preview != null && (previews.isNotEmpty() || videoPreview != null)
        var url = Html.fromHtml(data.getString(JSONUtils.URL_KEY)).toString()
        val uri = Uri.parse(url)
        var path = uri.path
        if (path == null) {
            path = ""
        }

        if (!hasPreview && previews.isEmpty()) {
            if (url.contains(permalink)) {
                //Text post
                post = createPost(Post.TEXT_TYPE)
            } else {
                if (path.endsWith(".jpg") || path.endsWith(".png") || path.endsWith(".jpeg")) {
                    //Image post
                    post = createPost(Post.IMAGE_TYPE, url)

                    if (previews.isEmpty()) {
                        if ("i.redgifs.com".equals(uri.authority)) {
                            //No preview link (Not able to load redgifs image)
                            post.postType = Post.NO_PREVIEW_LINK_TYPE
                        } else {
                            previews.add(Post.Preview(url, 0, 0, "", ""))
                        }
                    } else if ("i.redgifs.com".equals(uri.authority)) {
                        post.url = previews.get(previews.size - 1).previewUrl
                    }

                    post.previews = previews
                } else {
                    if (video != null) {
                        val redditVideoObject = video
                        val postType = Post.VIDEO_TYPE
                        val videoUrl = Html.fromHtml(redditVideoObject.getString(JSONUtils.HLS_URL_KEY)).toString()
                        val videoDownloadUrl = redditVideoObject.getString(JSONUtils.FALLBACK_URL_KEY)

                        post = createPost(postType)

                        post.videoUrl = videoUrl
                        post.videoDownloadUrl = videoDownloadUrl
                    } else {
                        //No preview link post
                        post = createPost(Post.NO_PREVIEW_LINK_TYPE, url)
                        if (data.isNull(JSONUtils.SELFTEXT_KEY)) {
                            post.selfText = ""
                        } else {
                            val result = Utils.parseRedditImagesBlock(
                                            Utils.modifyMarkdown(
                                                    Utils.trimTrailingWhitespace(
                                                            data.getString(JSONUtils.SELFTEXT_KEY)
                                                    )
                                            ),
                                            mediaMetadataMap
                                    )
                            post.selfText = result.parsedMarkdown
                            mediaMetadataMap = result.mediaMetadataMap
                        }

                        applyExternalVideoHost(post, data, url, uri, path, true)
                    }
                }
            }
        } else {
            if (video != null) {
                val redditVideoObject = video
                val postType = Post.VIDEO_TYPE
                val videoUrl = Html.fromHtml(redditVideoObject.getString(JSONUtils.HLS_URL_KEY)).toString()
                val videoDownloadUrl = redditVideoObject.getString(JSONUtils.FALLBACK_URL_KEY)

                post = createPost(postType)

                post.previews = previews
                post.videoUrl = videoUrl
                post.videoDownloadUrl = videoDownloadUrl
            } else if (hasPreview) {
                if (videoPreview != null) {
                    val postType = Post.VIDEO_TYPE
                    val authority = uri.authority

                    // The hls stream inside REDDIT_VIDEO_PREVIEW_KEY can sometimes lack an audio track
                    if (authority != null && authority.contains("imgur.com") && (path.endsWith(".gifv") || path.endsWith(".mp4"))) {
                        if (path.endsWith(".gifv")) {
                            url = url.substring(0, url.length - 5) + ".mp4"
                        }

                        post = createPost(postType)
                        post.previews = previews
                        post.videoUrl = url
                        post.videoDownloadUrl = url
                        post.setIsImgur(true)
                    } else {
                        //Gif video post (HLS) and maybe Redgifs

                        val videoDownloadUrl = videoPreview.getString(JSONUtils.FALLBACK_URL_KEY)
                        val hls = (videoPreview.opt(JSONUtils.HLS_URL_KEY) as? String)?.takeIf { it.isNotBlank() }
                        val videoUrl = Html.fromHtml(hls ?: videoDownloadUrl).toString()

                        post = createPost(postType)
                        post.previews = previews
                        post.videoUrl = videoUrl
                        post.videoDownloadUrl = videoDownloadUrl
                    }
                    post.videoFallBackDirectUrl = Html.fromHtml(videoPreview.getString(JSONUtils.FALLBACK_URL_KEY)).toString()
                } else {
                    if (path.endsWith(".jpg") || path.endsWith(".png") || path.endsWith(".jpeg")) {
                        //Image post
                        post = createPost(Post.IMAGE_TYPE, url)

                        if (previews.isEmpty()) {
                            if ("i.redgifs.com".equals(uri.authority)) {
                                //No preview link (Not able to load redgifs image)
                                post.postType = Post.NO_PREVIEW_LINK_TYPE
                            } else {
                                previews.add(Post.Preview(url, 0, 0, "", ""))
                            }
                        } else if ("i.redgifs.com".equals(uri.authority)) {
                            post.url = previews.get(previews.size - 1).previewUrl
                        }
                        post.previews = previews
                    } else if (path.endsWith(".gif")) {
                        //Gif post
                        post = createPost(Post.GIF_TYPE, url)

                        post.previews = previews
                        post.videoUrl = url

                        val source = preview?.optJSONArray(JSONUtils.IMAGES_KEY)?.optJSONObject(0)
                            ?.optJSONObject(JSONUtils.VARIANTS_KEY)?.optJSONObject(JSONUtils.MP4_KEY)
                            ?.optJSONObject(JSONUtils.SOURCE_KEY)
                        val mp4Variant = source?.opt(JSONUtils.URL_KEY) as? String
                        if (!mp4Variant.isNullOrEmpty()) post.mp4Variant = mp4Variant
                    } else if (uri.authority?.contains("imgur.com") == true && (path.endsWith(".gifv") || path.endsWith(".mp4"))) {
                        // Imgur gifv/mp4
                        val postType = Post.VIDEO_TYPE

                        if (url.endsWith("gifv")) {
                            url = url.substring(0, url.length - 5) + ".mp4"
                        }

                        post = createPost(postType, url)
                        post.previews = previews
                        post.videoUrl = url
                        post.videoDownloadUrl = url
                        post.setIsImgur(true)
                    } else if (path.endsWith(".mp4")) {
                        //Video post
                        post = createPost(Post.VIDEO_TYPE, url)
                        post.previews = previews
                        post.videoUrl = url
                        post.videoDownloadUrl = url
                    } else {
                        if (url.contains(permalink)) {
                            //Text post but with a preview
                            post = createPost(Post.TEXT_TYPE)

                            //Need attention
                            post.previews = previews
                        } else {
                            //Link post
                            post = createPost(Post.LINK_TYPE, url)

                            if (data.isNull(JSONUtils.SELFTEXT_KEY)) {
                                post.selfText = ""
                            } else {
                                val result = Utils.parseRedditImagesBlock(
                                                Utils.modifyMarkdown(
                                                        Utils.trimTrailingWhitespace(
                                                                data.getString(JSONUtils.SELFTEXT_KEY)
                                                        )
                                                ),
                                                mediaMetadataMap
                                        )
                                post.selfText = result.parsedMarkdown
                                mediaMetadataMap = result.mediaMetadataMap
                            }

                            post.previews = previews

                            applyExternalVideoHost(post, data, url, uri, path, false)
                        }
                    }
                }
            } else {
                if (path.endsWith(".jpg") || path.endsWith(".png") || path.endsWith(".jpeg")) {
                    //Image post
                    post = createPost(Post.IMAGE_TYPE, url)

                    if (previews.isEmpty()) {
                        if ("i.redgifs.com".equals(uri.authority)) {
                            //No preview link (Not able to load redgifs image)
                            post.postType = Post.NO_PREVIEW_LINK_TYPE
                        } else {
                            previews.add(Post.Preview(url, 0, 0, "", ""))
                        }
                    } else if ("i.redgifs.com".equals(uri.authority)) {
                        post.url = previews.get(previews.size - 1).previewUrl
                    }
                    post.previews = previews
                } else if (path.endsWith(".mp4")) {
                    //Video post
                    post = createPost(Post.VIDEO_TYPE, url)
                    post.previews = previews
                    post.videoUrl = url
                    post.videoDownloadUrl = url
                } else {
                    //CP No Preview Link post
                    post = createPost(Post.NO_PREVIEW_LINK_TYPE, url)
                    //Need attention
                    if (data.isNull(JSONUtils.SELFTEXT_KEY)) {
                        post.selfText = ""
                    } else {
                        val result = Utils.parseRedditImagesBlock(
                                        Utils.modifyMarkdown(
                                                Utils.trimTrailingWhitespace(
                                                        data.getString(JSONUtils.SELFTEXT_KEY)
                                                )
                                        ),
                                        mediaMetadataMap
                                )
                        post.selfText = result.parsedMarkdown
                        mediaMetadataMap = result.mediaMetadataMap
                    }

                    applyExternalVideoHost(post, data, url, uri, path, false)
                }
            }
        }

        if (post.postType == Post.VIDEO_TYPE) {
            applyExternalVideoHost(post, data, url, uri, path, false)
        } else if (post.postType == Post.LINK_TYPE || post.postType == Post.NO_PREVIEW_LINK_TYPE) {
            if (!data.isNull(JSONUtils.GALLERY_DATA_KEY)) {
                try {
                    val galleryIdsArray = data.getJSONObject(JSONUtils.GALLERY_DATA_KEY).getJSONArray(JSONUtils.ITEMS_KEY)
                    val galleryObject = data.getJSONObject(JSONUtils.MEDIA_METADATA_KEY)
                    val gallery = ArrayList<Post.Gallery>()
                    // Only read for items the listing reports as failed; see FailedRedditMedia.
                    val thumbnailMediaId = FailedRedditMedia.thumbnailMediaId(thumbnailUrl, galleryIdsArray)
                    val failedItemExtension = FailedRedditMedia.extension(thumbnailUrl, thumbnailMediaId)
                    for (i in 0 until galleryIdsArray.length()) {
                        val galleryItem = galleryIdsArray.getJSONObject(i)
                        val galleryId = galleryItem.getString(JSONUtils.MEDIA_ID_KEY)
                        var galleryItemCaption = ""
                        var galleryItemCaptionUrl = ""
                        if (galleryItem.has(JSONUtils.CAPTION_KEY)) {
                            galleryItemCaption = galleryItem.getString(JSONUtils.CAPTION_KEY).trim()
                        }

                        if (galleryItem.has(JSONUtils.CAPTION_URL_KEY)) {
                            galleryItemCaptionUrl = galleryItem.getString(JSONUtils.CAPTION_URL_KEY).trim()
                        }

                        // A deleted image keeps its `gallery_data` entry but loses its
                        // `media_metadata` one. getJSONObject would throw on the first such item and
                        // the catch below would discard the whole list, so a gallery that lost one
                        // image lost the ones it still had -- and now gets demoted to a text post
                        // with no images at all. Skip the missing item and keep the survivors; only
                        // a gallery with nothing left reaches the demotion.
                        val singleGalleryObject = galleryObject.optJSONObject(galleryId)
                        if (singleGalleryObject == null) {
                            continue
                        }
                        // An entry can also be present without the `m` and `s` keys the lines below
                        // need. "failed" is the shape Reddit's listing gives an image leased with a
                        // filepath (other API clients, and Kontinuum's own older galleries), though
                        // the images are fine and served from i.redd.it: build those from the media
                        // id (FailedRedditMedia). Skip any other such entry exactly like a missing
                        // one -- reading it would throw and cost the gallery its good images too.
                        val mimeType = singleGalleryObject.optString(JSONUtils.M_KEY)
                        val sourceObject = singleGalleryObject.optJSONObject(JSONUtils.S_KEY)
                        if (mimeType.isEmpty() || sourceObject == null) {
                            if (!FailedRedditMedia.isReportedFailed(singleGalleryObject) ||
                                    galleryItem.optBoolean(JSONUtils.IS_DELETED_KEY)) {
                                continue
                            }
                            val failedMimeType = "image/" + failedItemExtension
                            val failedItemUrl = FailedRedditMedia.sourceUrl(galleryId, failedItemExtension)
                            if (previews.isEmpty() && Post.Gallery.isStillImage(failedMimeType)) {
                                // The thumbnail is the only size the listing gives, and only for its
                                // own item and when it is not a crop; 0x0 is the cards' "size unknown".
                                val sizeKnown = galleryId.equals(thumbnailMediaId) &&
                                        FailedRedditMedia.thumbnailIsUncropped(thumbnailUrl)
                                previews.add(Post.Preview(failedItemUrl,
                                        if (sizeKnown) data.optInt(JSONUtils.THUMBNAIL_WIDTH_KEY) else 0,
                                        if (sizeKnown) data.optInt(JSONUtils.THUMBNAIL_HEIGHT_KEY) else 0,
                                        galleryItemCaption, galleryItemCaptionUrl))
                            }
                            // No fallback: the url already is the i.redd.it original the fallback
                            // would otherwise name, and downloads prefer the fallback when one is set.
                            gallery.add(Post.Gallery(failedMimeType, failedItemUrl, "",
                                    subredditName + "-" + galleryId + "." + failedItemExtension,
                                    galleryItemCaption, galleryItemCaptionUrl))
                            continue
                        }
                        var galleryItemUrl: String
                        if (Post.Gallery.isStillImage(mimeType)) {
                            galleryItemUrl = sourceObject.optString(JSONUtils.U_KEY)
                        } else if (mimeType.contains("gif")) {
                            galleryItemUrl = sourceObject.optString(JSONUtils.GIF_KEY)
                        } else {
                            galleryItemUrl = sourceObject.optString(JSONUtils.MP4_KEY)
                        }
                        // A type this code reads wrongly lands on a key the source does not have.
                        // Skip that one item: a throw here would reach the catch below with the
                        // list half built, and the post would be demoted to text with no images.
                        if (galleryItemUrl.isEmpty()) {
                            continue
                        }

                        if (previews.isEmpty() && Post.Gallery.isStillImage(mimeType)) {
                            previews.add(Post.Preview(galleryItemUrl, sourceObject.getInt(JSONUtils.X_KEY),
                                    sourceObject.getInt(JSONUtils.Y_KEY), galleryItemCaption, galleryItemCaptionUrl))
                        }

                        val postGalleryItem = Post.Gallery(mimeType, galleryItemUrl, "", subredditName + "-" + galleryId + "." + mimeType.substring(mimeType.lastIndexOf("/") + 1), galleryItemCaption, galleryItemCaptionUrl)

                        // For issue #558
                        // Construct a fallback image url
                        if (Post.Gallery.isStillImage(mimeType)) {
                            postGalleryItem.setFallbackUrl("https://i.redd.it/" + galleryId + "." +  mimeType.substring(mimeType.lastIndexOf("/") + 1))
                            postGalleryItem.setHasFallback(true)
                        }

                        // Pick a resolution-bounded preview (Reddit caps `p` at 1080 wide) for
                        // inline feed/post-detail rendering. This avoids decoding the full-size
                        // source (often several thousand px) into a bitmap on every bind, which
                        // keeps the result in Glide's memory cache far longer. For GIFs/videos the
                        // `p` previews are static stills, which is what the feed shows until gif
                        // autoplay picks that tile — only then is the source (often tens of MB)
                        // loaded, for that one tile. The full-screen media view is unaffected: it
                        // always loads `url` (the source) directly, never feedPreviewUrl.
                        //
                        // The largest is only the default. All of them are kept, with the source's
                        // size, so a tile wider than 1080px can pick something that covers it --
                        // see GalleryTileStill.
                        if (singleGalleryObject.has(JSONUtils.P_KEY)) {
                            val previewsArray = singleGalleryObject.getJSONArray(JSONUtils.P_KEY)
                            var bestPreviewUrl: String? = null
                            var bestPreviewWidth = -1
                            val downscales = ArrayList<Post.Preview>()
                            for (p in 0 until previewsArray.length()) {
                                val previewObject = previewsArray.getJSONObject(p)
                                if (previewObject.has(JSONUtils.U_KEY) && previewObject.has(JSONUtils.X_KEY)) {
                                    val previewWidth = previewObject.getInt(JSONUtils.X_KEY)
                                    val previewUrl = previewObject.getString(JSONUtils.U_KEY)
                                    downscales.add(Post.Preview(previewUrl, previewWidth,
                                            previewObject.optInt(JSONUtils.Y_KEY), "", ""))
                                    if (previewWidth > bestPreviewWidth) {
                                        bestPreviewWidth = previewWidth
                                        bestPreviewUrl = previewUrl
                                    }
                                }
                            }
                            postGalleryItem.feedPreviewUrl = bestPreviewUrl
                            postGalleryItem.downscales = downscales
                        }
                        postGalleryItem.sourceWidth = sourceObject.optInt(JSONUtils.X_KEY)
                        postGalleryItem.sourceHeight = sourceObject.optInt(JSONUtils.Y_KEY)

                        gallery.add(postGalleryItem)
                    }

                    if (gallery.isNotEmpty()) {
                        post.postType = Post.GALLERY_TYPE
                        post.setGallery(gallery)
                        post.previews = previews
                    }
                } catch (e: JSONException) {
                    /*
                    https://www.reddit.com/r/Leathercraft/comments/1qo3jrv/one_year_of_patina/.json?raw_json=1

                    "gallery_data": {
"items": [
{
"media_id": "2ik58hyditfg1",
"id": 849724223
},
{
"media_id": "1a9oi91fitfg1",
"id": 849724224
}
]
}
                     */
                    Log.e("ParsePost", "parseData failed", e)
                }

                // The gallery did not survive: its `gallery_data` items resolve to nothing in
                // `media_metadata`, which is what Reddit leaves behind once the images are deleted.
                // Left in the link family the post is labelled LINK and offers to open its own
                // `https://www.reddit.com/gallery/<id>` url -- a page that is this post. It is not
                // really a text post either, but with no images left that is the closest honest
                // type, and it is the one the self-referential `url.contains(permalink)` tests
                // above would already have picked if a gallery url contained its permalink. Null
                // the url to match how those branches build a text post. This has to run after the
                // upgrade attempt, never before it: a healthy gallery reaches here as a link type
                // too, and demoting early would cost it its gallery.
                if (post.postType == Post.LINK_TYPE || post.postType == Post.NO_PREVIEW_LINK_TYPE) {
                    post.postType = Post.TEXT_TYPE
                    post.url = null
                    // Drop the thumbnail with it. It is a 140px remnant of images Reddit no longer
                    // serves, and both the feed and the post detail will synthesise a full-width
                    // preview out of any thumbnail they are handed -- the blurry upscale this
                    // demotion exists to remove. Without this the upscale only disappears for a
                    // post whose body happens to embed its own media, which is the rarer case:
                    // once the images are gone `media_metadata` holds inline-body entries only, so
                    // a deleted gallery with a plain text body has none and keeps the blurry
                    // header. Cleared on the local because the tail of this method assigns
                    // `post.setThumbnailUrl(...)` last and would put it straight back.
                    resolvedThumbnailUrl = ""
                }
            } else if (post.postType == Post.LINK_TYPE) {
                applyExternalVideoHost(post, data, url, uri, path, false)
                if (post.postType == Post.LINK_TYPE) {
                    applyExternalImageHost(post, uri, url)
                }
            }
        }

        if (post.postType != Post.LINK_TYPE && post.postType != Post.NO_PREVIEW_LINK_TYPE) {
            if (data.isNull(JSONUtils.SELFTEXT_KEY)) {
                post.selfText = ""
            } else {
                val result = Utils.parseRedditImagesBlock(
                        Utils.modifyMarkdown(
                                Utils.trimTrailingWhitespace(
                                        data.getString(JSONUtils.SELFTEXT_KEY)
                                )
                        ),
                        mediaMetadataMap
                )
                val selfText = result.parsedMarkdown
                mediaMetadataMap = result.mediaMetadataMap
                post.selfText = selfText

                var inlineBodyImageId: String? = null
                if (post.postType == Post.TEXT_TYPE) {
                    inlineBodyImageId = applyInlineBodyImagePreview(post, selfText, mediaMetadataMap)
                }

                if (data.isNull(JSONUtils.SELFTEXT_HTML_KEY)) {
                    post.selfTextPlainTrimmed = ""
                } else {
                    val selfTextPlain = Utils.trimTrailingWhitespace(
                            Html.fromHtml(data.getString(JSONUtils.SELFTEXT_HTML_KEY))).toString()
                    post.selfTextPlain = selfTextPlain

                    var spoilerInBody = false
                    if (!selfText.equals("")) {
                        spoilerInBody = SPOILER_PATTERN.matcher(selfText).region(0, minOf(selfText.length, 400)).find()
                    }

                    if (spoilerInBody) {
                        post.selfTextPlainTrimmed = ""
                    } else {
                        post.selfTextPlainTrimmed = snippet(selfTextPlain, mediaMetadataMap)
                        if (inlineBodyImageId != null) {
                            applyInlineImageSnippetSplit(post, selfTextPlain, inlineBodyImageId,
                                    mediaMetadataMap)
                        }
                    }
                }
            }
        }

        post.thumbnailUrl = resolvedThumbnailUrl
        post.mediaMetadataMap = mediaMetadataMap
        post.subredditIconUrl = subredditIconUrl
        return post
    }

    /**
     * An image the body embeds from `preview.redd.it` or `i.redd.it`, as
     * [Utils.parseRedditImagesBlock] leaves it: markdown image syntax around the URL, whose
     * `(\w+)` id is the key `media_metadata` describes it under. A bare URL the author
     * typed has been rewritten into this form by the time this runs, and only for an id
     * `media_metadata` carries -- the same ids the body renders inline.
     */
    private val INLINE_BODY_IMAGE_PATTERN: Pattern = Pattern.compile(
            "!\\[[^\\]]*]\\((https://(?:preview|i)\\.redd\\.it/(\\w+)\\.(?:jpg|jpeg|png)[^)\\s]*)\\)")

    /**
     * Any Reddit-hosted image or gif URL, in the plain selftext where no markdown survives -- or the
     * "Processing img &lt;id&gt;..." Reddit writes there instead for an image it reports as failed,
     * which [FailedRedditMedia] turns back into the image. Read the id with
     * [inlineMediaId].
     */
    private val INLINE_MEDIA_URL_PATTERN: Pattern = Pattern.compile(
            "https://(?:preview|i)\\.redd\\.it/(\\w+)\\.(?:jpg|jpeg|png|gif)(?:\\?\\S*)?|Processing img (\\w+)\\.{3}")

    /** The media id an [INLINE_MEDIA_URL_PATTERN] match names, from whichever form matched. */
    private fun inlineMediaId(matcher: Matcher): String? {
        val id = matcher.group(1)
        return if (id != null) id else matcher.group(2)
    }

    /** A run of blank lines, left where a stripped URL had a paragraph to itself. */
    private val BLANK_LINE_RUN_PATTERN: Pattern = Pattern.compile("\\n[ \\t]*(?:\\n[ \\t]*){2,}")

    /**
     * Gives a text post Reddit built no `preview` for the first image its body embeds, at the
     * sizes `media_metadata` lists for it, and records where in the body that image sits.
     *
     * Reddit derives a text post's `preview` from the first link in the body, not from the
     * images uploaded into it, so a post that leads with an uploaded image (the markdown editor
     * writes one as a bare `preview.redd.it` URL) can arrive with `media_metadata` and
     * no `preview` at all. With nothing in `previews` the feed drew such a post as
     * plain text, its image reduced to a URL in the snippet, while reddit.com's feed shows the
     * image. A post that does have a `preview` keeps it, and is not marked as showing an
     * inline body image -- Reddit's preview is a separate image that the body does not render.
     *
     * The post detail is unaffected either way: it renders the image inline from the body and,
     * because the post embeds inline media, never stacks a preview above it (issue #317).
     *
     * @return the `media_metadata` id of the image the card will show, or `null` when
     *         this post gets no preview out of its body. The snippet is split around that image,
     *         so the caller needs to know which one it was.
     */
    private fun applyInlineBodyImagePreview(
        post: Post,
        selfText: String,
        mediaMetadataMap: Map<String, MediaMetadata>?,
    ): String? {
        if (!post.previews.isEmpty() || mediaMetadataMap == null || mediaMetadataMap.isEmpty()) {
            return null
        }

        val matcher = INLINE_BODY_IMAGE_PATTERN.matcher(selfText)
        while (matcher.find()) {
            val id = matcher.group(2)
            val mediaMetadata = if (id == null) null else mediaMetadataMap[id]
            if (mediaMetadata == null || !"Image".equals(mediaMetadata.e, ignoreCase = true)) {
                continue
            }

            // Largest first, like a parsed `preview` block, so the feed's size selection applies.
            val previews = ArrayList<Post.Preview>()
            val original = mediaMetadata.original
            previews.add(Post.Preview(original.url, original.x, original.y, "", ""))
            val downscaled = mediaMetadata.downscaled
            if (downscaled !== original) {
                previews.add(Post.Preview(downscaled.url, downscaled.x, downscaled.y, "", ""))
            }

            post.previews = previews
            post.isInlineBodyImagePreview = true
            return id
        }

        return null
    }

    /**
     * Splits the feed snippet around the image the card shows, so the card reads in the body's own
     * order: the words that come before that image go above it and the words that follow it go
     * below, the way the post detail renders them and the way reddit.com does.
     *
     * The split is made on the plain text before anything is cleaned out of it, because the
     * image arrives there as the bare URL the author typed -- the same URL [snippet] then
     * removes from each half. A body whose image was written as `[caption](url)` carries no
     * URL in its plain text at all (the anchor renders as its caption), so nothing is found and
     * both halves are left unset; the card then shows the whole snippet above the image, which is
     * what it did before this existed.
     */
    private fun applyInlineImageSnippetSplit(
        post: Post,
        selfTextPlain: String,
        imageId: String,
        mediaMetadataMap: Map<String, MediaMetadata>?,
    ) {
        val matcher = INLINE_MEDIA_URL_PATTERN.matcher(selfTextPlain)
        while (matcher.find()) {
            if (imageId.equals(inlineMediaId(matcher))) {
                post.selfTextPlainTrimmedBeforeInlineImage =
                        snippet(selfTextPlain.substring(0, matcher.start()), mediaMetadataMap)
                post.selfTextPlainTrimmedAfterInlineImage =
                        snippet(selfTextPlain.substring(matcher.end()), mediaMetadataMap)
                return
            }
        }
    }

    /**
     * A feed snippet: the plain body without the URLs of the media it renders inline, with the
     * blank lines those URLs left behind closed up, and cut to the 250 characters a card has room
     * for.
     */
    private fun snippet(selfTextPlain: String, mediaMetadataMap: Map<String, MediaMetadata>?): String {
        // The feed snippet is plain text, so an image the body embeds arrives in it as the bare URL
        // the author typed -- a line of `preview.redd.it/...?s=<signature>` among the words,
        // crowding out the little room a card has. The card draws that image; the URL is what the
        // reader already sees.
        var kept = withoutInlineMediaUrls(selfTextPlain, mediaMetadataMap)
        // A URL on a line of its own leaves the blank line above it and the one below it touching.
        kept = BLANK_LINE_RUN_PATTERN.matcher(kept).replaceAll("\n\n").trim()
        return if (kept.length > 250) kept.substring(0, 250) else kept
    }

    /**
     * `selfTextPlain` without the URLs of the media the body renders inline -- the ones
     * `media_metadata` describes. Everything else, including a link to an image this post
     * does not host, is left alone: only media the reader is already being shown is dropped.
     */
    private fun withoutInlineMediaUrls(selfTextPlain: String, mediaMetadataMap: Map<String, MediaMetadata>?): String {
        if (selfTextPlain.isEmpty() || mediaMetadataMap == null || mediaMetadataMap.isEmpty()) {
            return selfTextPlain
        }

        val matcher = INLINE_MEDIA_URL_PATTERN.matcher(selfTextPlain)
        val kept = StringBuilder(selfTextPlain.length)
        var copied = -1
        while (matcher.find()) {
            val id = inlineMediaId(matcher)
            if (id == null || !mediaMetadataMap.containsKey(id)) {
                continue
            }
            kept.append(selfTextPlain, Math.max(copied, 0), matcher.start())
            copied = matcher.end()
        }
        if (copied < 0) {
            return selfTextPlain
        }

        kept.append(selfTextPlain, copied, selfTextPlain.length)
        return kept.toString()
    }

    /**
     * Promotes a link post to [Post.VIDEO_TYPE] when its URL is one this app can play, and
     * records whatever the player will need to resolve it later.
     *
     * Five parse paths reach this: the no-preview link, the link with a preview, the crosspost,
     * the late pass over a post that already came out as video, and the late upgrade from
     * `LINK_TYPE`. They used to hold five copies of the same host chain, which drifted -- a
     * host added to only some of them classified differently depending on which listing shape the
     * post arrived in. One copy now, so a new host is one edit.
     *
     * `allowTumblr` exists because the tumblr arm only ever ran on the no-preview path. A
     * tumblr .mp4 that has a preview is already caught by the generic .mp4 branch above, and
     * running the arm on every path would change how those render.
     *
     * [Post.setVideoUrl] is left pointing at the share page for hosts that need a network
     * round trip to find their MP4. The post's own `url` is never rewritten, so copy link,
     * open in browser and share keep naming the page the poster linked.
     */
    private fun applyExternalVideoHost(
        post: Post,
        data: JSONObject,
        url: String,
        uri: Uri,
        path: String,
        allowTumblr: Boolean,
    ) {
        val authority: String?
        try {
            authority = uri.authority
        } catch (e: IllegalArgumentException) {
            // Uri parses lazily, so a malformed URL throws on the first accessor rather than at
            // Uri.parse(). Only the already-video path used to guard this; all five want it.
            Log.d("ParsePost", "applyExternalVideoHost: ignoring IllegalArgumentException", e)
            return
        }

        if (authority == null) {
            return
        }

        if (authority.contains("redgifs.com")) {
            val redgifsId = getRedgifsId(data)
            if (redgifsId != null) {
                post.postType = Post.VIDEO_TYPE
                post.setIsRedgifs(true)
                post.videoUrl = getRedgifsVideoUrl(redgifsId)
                post.videoDownloadUrl = post.videoUrl
                post.redgifsId = redgifsId
            }
            return
        }

        if (authority.equals("streamable.com")) {
            post.postType = Post.VIDEO_TYPE
            post.setIsStreamable(true)
            post.videoUrl = url
            post.streamableShortCode = Uri.parse(url).lastPathSegment
            return
        }

        if (allowTumblr && authority.contains("tumblr.com") && path.endsWith(".mp4")) {
            post.postType = Post.VIDEO_TYPE
            post.setIsTumblr(true)
            post.videoUrl = url
            return
        }

        if (ShortClipHostUtils.inlinePlaybackEnabled) {
            val shortClipHost = ShortClipHostUtils.hostOf(uri)
            if (shortClipHost != null) {
                val clipId = ShortClipHostUtils.clipIdOf(shortClipHost, uri)
                if (clipId != null) {
                    post.postType = Post.VIDEO_TYPE
                    post.shortClipHost = shortClipHost
                    post.shortClipId = clipId
                    post.videoUrl = url
                    return
                }
            }
        }

        if (MlbUrlUtils.isMlbClip(uri)) {
            // Already a direct MP4, so there is nothing to resolve. This arm exists because Reddit
            // generates no preview for these links, and the generic .mp4 promotion above only runs
            // on the branch for posts that have one -- so r/baseball highlights arrived as link
            // cards.
            post.postType = Post.VIDEO_TYPE
            post.setIsMlbClip(true)
            post.videoUrl = url
            post.videoDownloadUrl = url
        }
    }

    /**
     * Promotes a link post whose URL is an image host's landing page to an image post.
     *
     * Reddit types `imgchest.com/p/<id>` and `imgbb.com/<id>` as
     * `post_hint: link`, correctly — the URL is an HTML page, and the image is on a separate
     * CDN host. It does still generate a preview for them, which is what the promoted image card
     * draws; the caller only reaches here on the [Post.LINK_TYPE] arm, so a post Reddit gave
     * no preview stays a link rather than becoming an image card with an empty slot.
     *
     * The post's own `url` is deliberately not rewritten, for the same reason as the clip
     * hosts: copy link, open in browser and share should keep naming the page the poster linked.
     * Finding the images behind it needs a network round trip, so that is left to
     * [FetchImageHostMedia], which runs when the album is opened rather than when the feed is
     * bound — the card already has Reddit's preview to draw, so nothing here needs the real
     * images. There is consequently no point at which a post could be demoted back to a link:
     * a failed scrape surfaces as the album viewer's retry view, and a failed download as a
     * download error.
     */
    private fun applyExternalImageHost(post: Post, uri: Uri, url: String) {
        val imageHost = ImageHostUtils.hostOf(uri)
        if (imageHost == null) {
            return
        }

        val albumId = ImageHostUtils.albumIdOf(imageHost, uri)
        if (albumId == null) {
            return
        }

        post.imageHost = imageHost
        post.imageHostId = albumId

        // A gallery post, not an image post, because that is what it is: the card has to swipe, and
        // the one that does is already built.
        //
        // The preview is what decides whether it can be one at all, and that decision must not
        // depend on the album cache below: a post promoted only once its album happened to be
        // cached would render as a link card on one refresh and a gallery card on the next, which
        // is exactly the redraw this feature exists to remove.
        val cover = if (post.previews.isEmpty()) null else post.previews[0]
        if (cover == null) {
            return
        }

        // An album already read this session comes back whole rather than being seeded with its
        // cover and scraped a second time. Every screen re-parses the post -- a feed refresh, a
        // vote, the detail screen refetching it by id on a resume -- and a re-parse that dropped
        // back to the single cover tile is what made a carousel the user had swiped snap to image
        // one, stop being swipeable until the page had been read again, and report settling on
        // tile zero, which overwrote the page they were on.
        val resolved = FetchImageHostMedia.cachedGallery(
                url, post.subredditName, post.id)
        if (resolved != null) {
            post.setResolvedImageHostGallery(resolved)
        } else {
            // Not read yet. How many images it holds cannot be known here -- the URL names the
            // album, not its contents, and finding out means reading the page -- so the gallery is
            // seeded with the cover Reddit previewed for us and the rest is filled in when the row
            // resolves it. See Post#setResolvedImageHostGallery.
            val seed = ArrayList<Post.Gallery>(1)
            seed.add(Post.Gallery("image/jpg", cover.previewUrl, cover.previewUrl,
                    post.subredditName + "-" + post.id + ".jpg", "", ""))
            post.setGallery(seed)
        }
        post.postType = Post.GALLERY_TYPE
    }

    // Package-private so FetchRemovedPost can rebuild a recovered redgifs post the same way a live
    // one is parsed (VIDEO_TYPE + isRedgifs, media.redgifs.com/<id>.mp4).
    @JvmStatic
    fun getRedgifsId(data: JSONObject): String? {
        try {
            var redgifsId = data.getJSONObject(JSONUtils.MEDIA_KEY).getJSONObject(JSONUtils.O_EMBED_KEY).getString(JSONUtils.THUMBNAIL_URL_KEY)
            redgifsId = redgifsId.substring(redgifsId.lastIndexOf("/") + 1)
            val dashIndex = redgifsId.lastIndexOf("-")
            if (dashIndex >= 0) {
                return redgifsId.substring(0, dashIndex)
            }

            return null
        } catch (e: JSONException) {
            e.printStackTrace()
            return null
        }
    }

    @JvmStatic
    fun getRedgifsVideoUrl(redgifsId: String): String {
        return "https://media.redgifs.com/" + redgifsId + ".mp4"
    }

    interface ParsePostsListingListener {
        fun onParsePostsListingSuccess(newPostData: LinkedHashSet<Post>, lastItem: String)
        fun onParsePostsListingFail()
    }

    interface ParsePostListener {
        fun onParsePostSuccess(post: Post)
        fun onParsePostFail()
    }
}
