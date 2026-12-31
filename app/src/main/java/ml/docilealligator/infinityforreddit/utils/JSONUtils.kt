package ml.docilealligator.infinityforreddit.utils

import android.util.Log
import java.util.HashMap
import ml.docilealligator.infinityforreddit.post.FailedRedditMedia
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import org.json.JSONException
import org.json.JSONObject

/** Created by alex on 2/25/18. */
object JSONUtils {
    const val KIND_KEY = "kind"
    const val KIND_VALUE_MORE = "more"
    const val DATA_KEY = "data"
    const val IS_SUSPENDED_KEY = "is_suspended"
    const val IS_BLOCKED_KEY = "is_blocked"
    const val AFTER_KEY = "after"
    const val CHILDREN_KEY = "children"
    const val COUNT_KEY = "count"
    const val TITLE_KEY = "title"
    const val NAME_KEY = "name"
    const val SUBREDDIT_NAME_PREFIX_KEY = "subreddit_name_prefixed"
    const val SELFTEXT_KEY = "selftext"
    const val SELFTEXT_HTML_KEY = "selftext_html"
    const val AUTHOR_KEY = "author"
    const val AUTHOR_FLAIR_RICHTEXT_KEY = "author_flair_richtext"
    const val AUTHOR_FLAIR_TEXT_KEY = "author_flair_text"
    const val E_KEY = "e"
    const val T_KEY = "t"
    const val U_KEY = "u"
    const val LINK_KEY = "link"
    const val LINK_AUTHOR_KEY = "link_author"
    const val LINK_FLAIR_TEXT_KEY = "link_flair_text"
    const val LINK_FLAIR_RICHTEXT_KEY = "link_flair_richtext"
    const val SCORE_KEY = "score"
    const val LIKES_KEY = "likes"
    const val NSFW_KEY = "over_18"
    const val PERMALINK_KEY = "permalink"
    const val CREATED_UTC_KEY = "created_utc"
    const val PREVIEW_KEY = "preview"
    const val IMAGES_KEY = "images"
    const val WIDTH_KEY = "width"
    const val HEIGHT_KEY = "height"
    const val SOURCE_KEY = "source"
    const val URL_KEY = "url"
    const val DOMAIN_KEY = "domain"
    const val MEDIA_KEY = "media"
    const val REDDIT_VIDEO_KEY = "reddit_video"
    const val HLS_URL_KEY = "hls_url"
    const val FALLBACK_URL_KEY = "fallback_url"
    const val IS_VIDEO_KEY = "is_video"
    const val CROSSPOST_PARENT_LIST = "crosspost_parent_list"
    const val REDDIT_VIDEO_PREVIEW_KEY = "reddit_video_preview"
    const val STICKIED_KEY = "stickied"
    const val BODY_KEY = "body"
    const val BODY_HTML_KEY = "body_html"
    const val COLLAPSED_KEY = "collapsed"
    const val IS_SUBMITTER_KEY = "is_submitter"
    const val REPLIES_KEY = "replies"
    const val DEPTH_KEY = "depth"
    const val ID_KEY = "id"
    const val SCORE_HIDDEN_KEY = "score_hidden"
    const val SUBREDDIT_KEY = "subreddit"
    const val BANNER_IMG_KEY = "banner_img"
    const val BANNER_BACKGROUND_IMAGE_KEY = "banner_background_image"
    const val ICON_IMG_KEY = "icon_img"
    const val ICON_URL_KEY = "icon_url"
    const val COMMUNITY_ICON_KEY = "community_icon"
    const val LINK_KARMA_KEY = "link_karma"
    const val COMMENT_KARMA_KEY = "comment_karma"
    const val DISPLAY_NAME_KEY = "display_name"
    const val SUBREDDIT_TYPE_KEY = "subreddit_type"
    const val SUBREDDIT_TYPE_VALUE_USER = "user"
    const val SUBSCRIBERS_KEY = "subscribers"
    const val PUBLIC_DESCRIPTION_KEY = "public_description"
    const val ACTIVE_USER_COUNT_KEY = "active_user_count"
    const val IS_GOLD_KEY = "is_gold"
    const val IS_FRIEND_KEY = "is_friend"
    const val JSON_KEY = "json"
    const val PARENT_ID_KEY = "parent_id"
    const val LINK_ID_KEY = "link_id"
    const val LINK_TITLE_KEY = "link_title"
    const val ERRORS_KEY = "errors"
    const val ARGS_KEY = "args"
    const val FIELDS_KEY = "fields"
    const val VALUE_KEY = "value"
    const val TEXT_KEY = "text"
    const val SPOILER_KEY = "spoiler"
    const val RULES_KEY = "rules"
    const val SHORT_NAME_KEY = "short_name"
    const val DESCRIPTION_KEY = "description"
    const val DESCRIPTION_HTML_KEY = "description_html"
    const val DESCRIPTION_MD_KEY = "description_md"
    const val ARCHIVED_KEY = "archived"
    const val LOCKED_KEY = "locked"
    const val SAVED_KEY = "saved"
    const val REMOVED_KEY = "removed"
    const val REMOVED_BY_CATEGORY_KEY = "removed_by_category"
    const val TEXT_EDITABLE_KEY = "text_editable"
    const val SUBJECT_KEY = "subject"
    const val CONTEXT_KEY = "context"
    const val EDITED_KEY = "edited"
    const val DISTINGUISHED_KEY = "distinguished"
    const val WAS_COMMENT_KEY = "was_comment"
    const val NEW_KEY = "new"
    const val NUM_COMMENTS_KEY = "num_comments"
    const val HIDDEN_KEY = "hidden"
    const val USER_HAS_FAVORITED_KEY = "user_has_favorited"
    const val RESOLUTIONS_KEY = "resolutions"
    const val NUM_SUBSCRIBERS_KEY = "num_subscribers"
    const val COPIED_FROM_KEY = "copied_from"
    const val VISIBILITY_KEY = "visibility"
    const val OVER_18_KEY = "over_18"
    const val OWNER_KEY = "owner"
    const val IS_SUBSCRIBER_KEY = "is_subscriber"
    const val IS_FAVORITED_KEY = "is_favorited"
    const val SUBREDDITS_KEY = "subreddits"
    const val PATH_KEY = "path"
    const val RESIZED_ICONS_KEY = "resized_icons"
    const val GFY_ITEM_KEY = "gfyItem"
    const val MP4_URL_KEY = "mp4Url"
    const val TYPE_KEY = "type"
    const val MP4_KEY = "mp4"
    const val THINGS_KEY = "things"
    const val MEDIA_METADATA_KEY = "media_metadata"
    const val GALLERY_DATA_KEY = "gallery_data"
    const val ITEMS_KEY = "items"
    const val M_KEY = "m"
    const val MEDIA_ID_KEY = "media_id"
    const val S_KEY = "s"
    const val X_KEY = "x"
    const val Y_KEY = "y"
    const val DEST_KEY = "dest"
    const val GIF_KEY = "gif"
    const val MAX_EMOJIS_KEY = "max_emojis"
    const val RICHTEXT_KEY = "richtext"
    const val SUGGESTED_COMMENT_SORT_KEY = "suggested_comment_sort"
    const val OVER18_KEY = "over18"
    const val TOTAL_KARMA_KEY = "total_karma"
    const val AWARDER_KARMA_KEY = "awarder_karma"
    const val AWARDEE_KARMA_KEY = "awardee_karma"
    const val CONTENT_URLS_KEY = "content_urls"
    const val WEBM_KEY = "webm"
    const val WEBM_URL_KEY = "webmUrl"
    const val UPVOTE_RATIO_KEY = "upvote_ratio"
    const val NEXT_CURSOR_KEY = "next_cursor"
    const val POST_KEY = "post"
    const val STYLES_KEY = "styles"
    const val AUTHOR_INFO_KEY = "authorInfo"
    const val VOTE_STATE_KEY = "voteState"
    const val UPVOTE_RATIO_CAMEL_CASE_KEY = "upvoteRatio"
    const val OUTBOUND_LINK_KEY = "outboundLink"
    const val IS_NSFW_KEY = "isNsfw"
    const val IS_LOCKED_KEY = "isLocked"
    const val IS_ARCHIVED_KEY = "isArchived"
    const val IS_SPOILER = "isSpoiler"
    const val SUGGESTED_COMMENT_SORT_CAMEL_CASE_KEY = "suggestedCommentSort"
    const val LIVE_COMMENTS_WEBSOCKET_KEY = "liveCommentsWebsocket"
    const val ICON_KEY = "icon"
    const val STREAM_KEY = "stream"
    const val STREAM_ID_KEY = "stream_id"
    const val THUMBNAIL_KEY = "thumbnail"
    const val IS_DELETED_KEY = "is_deleted"
    const val THUMBNAIL_WIDTH_KEY = "thumbnail_width"
    const val THUMBNAIL_HEIGHT_KEY = "thumbnail_height"
    const val PUBLISH_AT_KEY = "publish_at"
    const val STATE_KEY = "state"
    const val UPVOTES_KEY = "upvotes"
    const val DOWNVOTES_KEY = "downvotes"
    const val UNIQUE_WATCHERS_KEY = "unique_watchers"
    const val CONTINUOUS_WATCHERS_KEY = "continuous_watchers"
    const val TOTAL_CONTINUOUS_WATCHERS_KEY = "total_continuous_watchers"
    const val CHAT_DISABLED_KEY = "chat_disabled"
    const val BROADCAST_TIME_KEY = "broadcast_time"
    const val ESTIMATED_REMAINING_TIME_KEY = "estimated_remaining_time"
    const val PAYLOAD_KEY = "payload"
    const val AUTHOR_ICON_IMAGE = "author_icon_img"
    const val ASSET_KEY = "asset"
    const val ASSET_ID_KEY = "asset_id"
    const val TRENDING_SEARCHES_KEY = "trending_searches"
    const val QUERY_STRING_KEY = "query_string"
    const val DISPLAY_STRING_KEY = "display_string"
    const val RESULTS_KEY = "results"
    const val CONTENT_MD_KEY = "content_md"
    const val CAPTION_KEY = "caption"
    const val CAPTION_URL_KEY = "outbound_url"
    const val FILES_KEY = "files"
    const val MP4_MOBILE_KEY = "mp4-mobile"
    const val STATUS_KEY = "status"
    const val URLS_KEY = "urls"
    const val HD_KEY = "hd"
    const val SUGGESTED_SORT_KEY = "suggested_sort"
    const val P_KEY = "p"
    const val VARIANTS_KEY = "variants"
    const val PAGE_KEY = "page"
    const val SEND_REPLIES_KEY = "send_replies"
    const val PROFILE_IMG_KEY = "profile_img"
    const val AUTHOR_FULLNAME_KEY = "author_fullname"
    const val IS_MOD_KEY = "is_mod"
    const val CAN_MOD_POST_KEY = "can_mod_post"
    const val APPROVED_KEY = "approved"
    const val APPROVED_AT_UTC_KEY = "approved_at_utc"
    const val APPROVED_BY_KEY = "approved_by"
    const val SPAM_KEY = "spam"
    const val O_EMBED_KEY = "oembed"
    const val THUMBNAIL_URL_KEY = "thumbnail_url"
    const val VIDEO_DOWNLOAD_URL = "videoDownloadUrl"
    const val EXPLANATION_KEY = "explanation"
    const val SR_DETAIL_KEY = "sr_detail"
    const val CONVERSATIONS_KEY = "conversations"
    const val VIEWER_ID_KEY = "viewerId"
    const val CONVERSATION_IDS_KEY = "conversationIds"
    const val OBJ_IDS_KEY = "objIds"
    const val MESSAGES_KEY = "messages"
    const val CONVERSATION_KEY = "conversation"
    const val USER_KEY = "user"
    const val MOD_ACTIONS_KEY = "modActions"

    @JvmStatic
    fun parseMediaMetadata(data: JSONObject): MutableMap<String, MediaMetadata>? {
        try {
            if (data.has(JSONUtils.MEDIA_METADATA_KEY)) {
                val mediaMetadataMap = HashMap<String, MediaMetadata>()
                val mediaMetadataJSON = data.getJSONObject(JSONUtils.MEDIA_METADATA_KEY)
                // Only read for entries the listing reports as failed; see FailedRedditMedia.
                val thumbnailUrl = data.optString(JSONUtils.THUMBNAIL_KEY)
                val failedExtension =
                    FailedRedditMedia.extension(
                        thumbnailUrl,
                        FailedRedditMedia.thumbnailMediaId(thumbnailUrl, mediaMetadataJSON),
                    )
                for (k in mediaMetadataJSON.keys()) {
                    try {
                        val media = mediaMetadataJSON.getJSONObject(k)

                        // An image leased with a filepath (see FailedRedditMedia): the listing says
                        // "failed" and the body says "Processing img <id>...", but the file is on
                        // i.redd.it. Kept, the placeholder below becomes that image.
                        if (FailedRedditMedia.isReportedFailed(media)) {
                            mediaMetadataMap.put(
                                k,
                                FailedRedditMedia.mediaMetadata(k, failedExtension),
                            )
                            continue
                        }

                        // Handle giphy entries with "invalid" status by constructing direct Giphy
                        // URLs
                        if (
                            media.has(STATUS_KEY) && "invalid".equals(media.getString(STATUS_KEY))
                        ) {
                            if (k.startsWith("giphy|")) {
                                val giphyMetadata = createGiphyFallbackMetadata(k)
                                if (giphyMetadata != null) {
                                    mediaMetadataMap.put(k, giphyMetadata)
                                }
                            }
                            continue
                        }

                        val e = media.getString(JSONUtils.E_KEY)

                        val originalItemJSON = media.getJSONObject(JSONUtils.S_KEY)
                        var originalItem: MediaMetadata.MediaItem
                        if (e.equals("Image", ignoreCase = true)) {
                            originalItem =
                                MediaMetadata.MediaItem(
                                    originalItemJSON.getInt(JSONUtils.X_KEY),
                                    originalItemJSON.getInt(JSONUtils.Y_KEY),
                                    originalItemJSON.getString(JSONUtils.U_KEY),
                                )
                        } else {
                            if (originalItemJSON.has(JSONUtils.MP4_KEY)) {
                                originalItem =
                                    MediaMetadata.MediaItem(
                                        originalItemJSON.getInt(JSONUtils.X_KEY),
                                        originalItemJSON.getInt(JSONUtils.Y_KEY),
                                        originalItemJSON.getString(JSONUtils.GIF_KEY),
                                        originalItemJSON.getString(JSONUtils.MP4_KEY),
                                    )
                            } else {
                                originalItem =
                                    MediaMetadata.MediaItem(
                                        originalItemJSON.getInt(JSONUtils.X_KEY),
                                        originalItemJSON.getInt(JSONUtils.Y_KEY),
                                        originalItemJSON.getString(JSONUtils.GIF_KEY),
                                    )
                            }
                        }

                        // Resolutions are optional. A broken preview must not lose the original.
                        val downscales = media.optJSONArray(JSONUtils.P_KEY)
                        val preview = if (downscales != null && downscales.length() > 0) {
                            downscales.optJSONObject(minOf(3, downscales.length() - 1))
                        } else null
                        val downscaledItem = preview?.let {
                            val url = it.opt(JSONUtils.U_KEY) as? String
                            val x = it.optInt(JSONUtils.X_KEY, -1)
                            val y = it.optInt(JSONUtils.Y_KEY, -1)
                            if (url.isNullOrBlank() || x < 0 || y < 0) null else MediaMetadata.MediaItem(x, y, url)
                        } ?: originalItem

                        val id = media.getString(JSONUtils.ID_KEY)
                        mediaMetadataMap.put(id, MediaMetadata(id, e, originalItem, downscaledItem))
                    } catch (e: JSONException) {
                        Log.e("JSONUtils", "parseMediaMetadata failed", e)
                    }
                }
                return mediaMetadataMap
            }
        } catch (e: JSONException) {
            Log.e("JSONUtils", "parseMediaMetadata failed", e)
        }

        return null
    }

    /**
     * Creates a fallback MediaMetadata for giphy entries with "invalid" status. Extracts the giphy
     * ID from the key (format: "giphy|{id}" or "giphy|{id}|downsized") and constructs direct Giphy
     * URLs.
     *
     * @param key The media_metadata key (e.g., "giphy|abc123|downsized")
     * @return A MediaMetadata with direct Giphy URLs, or null if the key format is invalid
     */
    @JvmStatic
    private fun createGiphyFallbackMetadata(key: String): MediaMetadata? {
        // Key format: "giphy|{id}" or "giphy|{id}|downsized"
        val parts = key.split('|')
        if (parts.size < 2) {
            return null
        }

        val giphyId = parts[1].takeIf { it.isNotBlank() } ?: return null
        val gifUrl = "https://media.giphy.com/media/" + giphyId + "/giphy.gif"
        val mp4Url = "https://media.giphy.com/media/" + giphyId + "/giphy.mp4"

        // Use reasonable default dimensions (will be adjusted when loaded)
        val originalItem = MediaMetadata.MediaItem(480, 480, gifUrl, mp4Url)
        return MediaMetadata(key, "AnimatedImage", originalItem, originalItem)
    }
}
