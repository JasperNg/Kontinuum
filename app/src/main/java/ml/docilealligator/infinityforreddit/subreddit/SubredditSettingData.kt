package ml.docilealligator.infinityforreddit.subreddit

import com.google.gson.annotations.SerializedName

data class SubredditSettingData(
    @SerializedName("default_set") var isDefaultSet: Boolean = false,
    @SerializedName("toxicity_threshold_chat_level") var toxicityThresholdChatLevel: Int = 0,
    @SerializedName("crowd_control_chat_level") var crowdControlChatLevel: Int = 0,
    @SerializedName("restrict_posting") var isRestrictPosting: Boolean = false,
    @SerializedName("public_description") var publicDescription: String = "",
    @SerializedName("subreddit_id") var subredditId: String = "",
    @SerializedName("allow_images") var isAllowImages: Boolean = false,
    @SerializedName("free_form_reports") var isFreeFormReports: Boolean = false,
    @SerializedName("domain") var domain: String? = null,
    @SerializedName("show_media") var isShowMedia: Boolean = false,
    @SerializedName("wiki_edit_age") var wikiEditAge: Int = 0,
    @SerializedName("submit_text") var submitText: String = "",
    @SerializedName("allow_polls") var isAllowPolls: Boolean = false,
    @SerializedName("title") var title: String = "",
    @SerializedName("collapse_deleted_comments") var isCollapseDeletedComments: Boolean = false,
    @SerializedName("wikimode") private var rawWikiMode: String? = null,
    @SerializedName("should_archive_posts") var isShouldArchivePosts: Boolean = false,
    @SerializedName("allow_videos") var isAllowVideos: Boolean = false,
    @SerializedName("allow_galleries") var isAllowGalleries: Boolean = false,
    @SerializedName("crowd_control_level") var crowdControlLevel: Int = 0,
    @SerializedName("crowd_control_mode") var isCrowdControlMode: Boolean = false,
    @SerializedName("welcome_message_enabled") var isWelcomeMessageEnabled: Boolean = false,
    @SerializedName("welcome_message_text") var welcomeMessageText: String? = null,
    @SerializedName("over_18") var isOver18: Boolean = false,
    @SerializedName("suggested_comment_sort") var suggestedCommentSort: String = "",
    @SerializedName("disable_contributor_requests") var isDisableContributorRequests: Boolean = false,
    @SerializedName("original_content_tag_enabled") var isOriginalContentTagEnabled: Boolean = false,
    @SerializedName("description") var description: String = "",
    @SerializedName("submit_link_label") var submitLinkLabel: String = "",
    @SerializedName("spoilers_enabled") var isSpoilersEnabled: Boolean = false,
    @SerializedName("allow_post_crossposts") var isAllowPostCrossPosts: Boolean = false,
    @SerializedName("spam_comments") var spamComments: String = "",
    @SerializedName("public_traffic") var isPublicTraffic: Boolean = false,
    @SerializedName("restrict_commenting") var isRestrictCommenting: Boolean = false,
    @SerializedName("new_pinned_post_pns_enabled") var isNewPinnedPostPnsEnabled: Boolean = false,
    @SerializedName("submit_text_label") var submitTextLabel: String = "",
    @SerializedName("all_original_content") var isAllOriginalContent: Boolean = false,
    @SerializedName("spam_selfposts") var spamSelfPosts: String = "",
    @SerializedName("key_color") var keyColor: String = "",
    @SerializedName("language") var language: String = "",
    @SerializedName("wiki_edit_karma") var wikiEditKarma: Int = 0,
    @SerializedName("hide_ads") var isHideAds: Boolean = false,
    @SerializedName("prediction_leaderboard_entry_type") var predictionLeaderboardEntryType: Int = 0,
    @SerializedName("header_hover_text") var headerHoverText: String = "",
    @SerializedName("allow_chat_post_creation") var isAllowChatPostCreation: Boolean = false,
    @SerializedName("allow_prediction_contributors") var isAllowPredictionContributors: Boolean = false,
    @SerializedName("allow_discovery") var isAllowDiscovery: Boolean = false,
    @SerializedName("accept_followers") var isAcceptFollowers: Boolean = false,
    @SerializedName("exclude_banned_modqueue") var isExcludeBannedModQueue: Boolean = false,
    @SerializedName("allow_predictions_tournament") var isAllowPredictionsTournament: Boolean = false,
    @SerializedName("show_media_preview") var isShowMediaPreview: Boolean = false,
    @SerializedName("comment_score_hide_mins") var commentScoreHideMins: Int = 0,
    @SerializedName("subreddit_type") var subredditType: String = "",
    @SerializedName("spam_links") var spamLinks: String = "",
    @SerializedName("allow_predictions") var isAllowPredictions: Boolean = false,
    @SerializedName("user_flair_pns_enabled") var isUserFlairPnsEnabled: Boolean = false,
    @SerializedName("content_options") var contentOptions: String = "",
) {
    // The API occasionally returns an explicit null.
    var wikiMode: String
        get() = rawWikiMode ?: WIKIMODE_DISABLED
        set(value) { rawWikiMode = value }

    companion object {
        const val WIKIMODE_ANYONE = "anyone"
        const val WIKIMODE_DISABLED = "disabled"
        const val WIKIMODE_MODONLY = "modonly"
    }
}
