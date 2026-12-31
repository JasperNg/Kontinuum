package ml.docilealligator.infinityforreddit.utils

import android.content.SharedPreferences
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme

object CustomThemeSharedPreferencesUtils {
    const val LIGHT = 0
    const val DARK = 1
    const val AMOLED = 2
    const val LIGHT_THEME_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.light_theme"
    const val DARK_THEME_SHARED_PREFERENCES_FILE = "ml.docilealligator.infinityforreddit.dark_theme"
    const val AMOLED_THEME_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.amoled_theme"
    const val LIGHT_STATUS_BAR = "lightStatusBar"
    const val LIGHT_NAV_BAR = "lightNavBar"
    const val CHANGE_STATUS_BAR_ICON_COLOR_AFTER_TOOLBAR_COLLAPSED_IN_IMMERSIVE_INTERFACE =
        "changeStatusBarIconColorImmersive"
    const val COLOR_PRIMARY = "colorPrimary"
    const val COLOR_PRIMARY_DARK = "colorPrimaryDark"
    const val COLOR_ACCENT = "colorAccent"
    const val COLOR_PRIMARY_LIGHT_THEME = "colorPrimaryLightTheme"
    const val POST_TITLE_COLOR = "postTitleColor"
    const val POST_CONTENT_COLOR = "postContentColor"
    const val READ_POST_TITLE_COLOR = "readPostTitleColor"
    const val READ_POST_CONTENT_COLOR = "readPostContentColor"
    const val COMMENT_COLOR = "commentColor"
    const val PRIMARY_TEXT_COLOR = "primaryTextColor"
    const val SECONDARY_TEXT_COLOR = "secondaryTextColor"
    const val BUTTON_TEXT_COLOR = "buttonTextColor"
    const val BACKGROUND_COLOR = "backgroundColor"
    const val CARD_VIEW_BACKGROUND_COLOR = "cardViewBackgroundColor"
    const val READ_POST_CARD_VIEW_BACKGROUND_COLOR = "readPostCardViewBackgroundColor"
    const val FILLED_CARD_VIEW_BACKGROUND_COLOR = "filledCardViewBackgroundColor"
    const val READ_POST_FILLED_CARD_VIEW_BACKGROUND_COLOR = "readPostFilledCardViewBackgroundColor"
    const val COMMENT_BACKGROUND_COLOR = "commentBackgroundColor"
    const val BOTTOM_APP_BAR_BACKGROUND_COLOR = "bottomAppBarBackgroundColor"
    const val PRIMARY_ICON_COLOR = "primaryIconColor"
    const val BOTTOM_APP_BAR_ICON_COLOR = "bottomAppBarIconColor"
    const val POST_ICON_AND_INFO_COLOR = "postIconAndInfoColor"
    const val COMMENT_ICON_AND_INFO_COLOR = "commentIconAndInfoColor"
    const val TOOLBAR_PRIMARY_TEXT_AND_ICON_COLOR = "toolbarPrimaryTextAndIconColor"
    const val TOOLBAR_SECONDARY_TEXT_COLOR = "toolbarSecondaryTextColor"
    const val CIRCULAR_PROGRESS_BAR_BACKGROUND = "circularProgressBarBackground"
    const val MEDIA_INDICATOR_ICON_COLOR = "mediaIndicatorIconColor"
    const val MEDIA_INDICATOR_BACKGROUND_COLOR = "mediaIndicatorBackgroundColor"
    const val TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TAB_BACKGROUND =
        "tabLayoutWithExpandedCollapsingToolbarTabBackground"
    const val TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TEXT_COLOR =
        "tabLayoutWithExpandedCollapsingToolbarTextColor"
    const val TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TAB_INDICATOR =
        "tabLayoutWithExpandedCollapsingToolbarTabIndicator"
    const val TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TAB_BACKGROUND =
        "tabLayoutWithCollapsedCollapsingToolbarTabBackground"
    const val TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TEXT_COLOR =
        "tabLayoutWithCollapsedCollapsingToolbarTextColor"
    const val TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TAB_INDICATOR =
        "tabLayoutWithCollapsedCollapsingToolbarTabIndicator"
    const val NAV_BAR_COLOR = "navBarColor"
    const val UPVOTED = "upvoted"
    const val DOWNVOTED = "downvoted"
    const val POST_TYPE_BACKGROUND_COLOR = "postTypeBackgroundColor"
    const val POST_TYPE_TEXT_COLOR = "postTypeTextColor"
    const val TEXT_TYPE_BACKGROUND_COLOR = "textTypeBackgroundColor"
    const val IMAGE_TYPE_BACKGROUND_COLOR = "imageTypeBackgroundColor"
    const val LINK_TYPE_BACKGROUND_COLOR = "linkTypeBackgroundColor"
    const val VIDEO_TYPE_BACKGROUND_COLOR = "videoTypeBackgroundColor"
    const val GIF_TYPE_BACKGROUND_COLOR = "gifTypeBackgroundColor"
    const val GALLERY_TYPE_BACKGROUND_COLOR = "galleryTypeBackgroundColor"
    const val SPOILER_BACKGROUND_COLOR = "spoilerBackgroundColor"
    const val SPOILER_TEXT_COLOR = "spoilerTextColor"
    const val NSFW_BACKGROUND_COLOR = "nsfwBackgroundColor"
    const val NSFW_TEXT_COLOR = "nsfwTextColor"
    const val FLAIR_BACKGROUND_COLOR = "flairBackgroundColor"
    const val FLAIR_TEXT_COLOR = "flairTextColor"
    const val ARCHIVED_ICON_TINT = "archivedIconTint"
    const val LOCKED_ICON_TINT = "lockedIconTint"
    const val CROSSPOST_ICON_TINT = "crosspostIconTint"
    const val UPVOTE_RATIO_ICON_TINT = "upvoteRatioIconTint"
    const val STICKIED_POST_ICON_TINT = "stickiedPost"
    const val NO_PREVIEW_POST_TYPE_ICON_TINT = "noPreviewPostTypeIconTint"
    const val SUBSCRIBED = "subscribed"
    const val UNSUBSCRIBED = "unsubscribed"
    const val USERNAME = "username"
    const val SUBREDDIT = "subreddit"
    const val AUTHOR_FLAIR_TEXT_COLOR = "authorFlairTextColor"
    const val SUBMITTER = "submitter"
    const val MODERATOR = "moderator"
    const val CURRENT_USER = "currentUser"
    const val SINGLE_COMMENT_THREAD_BACKGROUND_COLOR = "singleCommentThreadBackgroundColor"
    const val UNREAD_MESSAGE_BACKGROUND_COLOR = "unreadMessageBackgroundColor"
    const val DIVIDER_COLOR = "dividerColor"
    const val NO_PREVIEW_POST_TYPE_BACKGROUND_COLOR = "noPreviewLinkBackgroundColor"
    const val VOTE_AND_REPLY_UNAVAILABLE_BUTTON_COLOR = "voteAndReplyUnavailableButtonColor"
    const val COMMENT_VERTICAL_BAR_COLOR_1 = "commentVerticalBarColor1"
    const val COMMENT_VERTICAL_BAR_COLOR_2 = "commentVerticalBarColor2"
    const val COMMENT_VERTICAL_BAR_COLOR_3 = "commentVerticalBarColor3"
    const val COMMENT_VERTICAL_BAR_COLOR_4 = "commentVerticalBarColor4"
    const val COMMENT_VERTICAL_BAR_COLOR_5 = "commentVerticalBarColor5"
    const val COMMENT_VERTICAL_BAR_COLOR_6 = "commentVerticalBarColor6"
    const val COMMENT_VERTICAL_BAR_COLOR_7 = "commentVerticalBarColor7"
    const val FAB_ICON_COLOR = "fabIconColor"
    const val CHIP_TEXT_COLOR = "chipTextColor"
    const val LINK_COLOR = "linkColor"
    const val RECEIVED_MESSAGE_TEXT_COLOR = "receivedMessageTextColor"
    const val SENT_MESSAGE_TEXT_COLOR = "sentMessageTextColor"
    const val RECEIVED_MESSAGE_BACKROUND_COLOR = "receivedMessageBackgroundColor"
    const val SENT_MESSAGE_BACKGROUND_COLOR = "sentMessageBackgroundColor"
    const val SEND_MESSAGE_ICON_COLOR = "sentMessageIconColor"
    const val FULLY_COLLAPSED_COMMENT_BACKGROUND_COLOR = "fullyCollapsedCommentBackgroundColor"

    @JvmStatic
    fun insertThemeToSharedPreferences(
        customTheme: CustomTheme,
        themeSharedPreferences: SharedPreferences,
    ) {
        val editor = themeSharedPreferences.edit()
        editor.putInt(COLOR_PRIMARY, customTheme.colorPrimary)
        editor.putInt(COLOR_PRIMARY_DARK, customTheme.colorPrimaryDark)
        editor.putInt(COLOR_ACCENT, customTheme.colorAccent)
        editor.putInt(COLOR_PRIMARY_LIGHT_THEME, customTheme.colorPrimaryLightTheme)
        editor.putInt(PRIMARY_TEXT_COLOR, customTheme.primaryTextColor)
        editor.putInt(SECONDARY_TEXT_COLOR, customTheme.secondaryTextColor)
        editor.putInt(POST_TITLE_COLOR, customTheme.postTitleColor)
        editor.putInt(POST_CONTENT_COLOR, customTheme.postContentColor)
        editor.putInt(READ_POST_TITLE_COLOR, customTheme.readPostTitleColor)
        editor.putInt(READ_POST_CONTENT_COLOR, customTheme.readPostContentColor)
        editor.putInt(COMMENT_COLOR, customTheme.commentColor)
        editor.putInt(BUTTON_TEXT_COLOR, customTheme.buttonTextColor)
        editor.putInt(BACKGROUND_COLOR, customTheme.backgroundColor)
        editor.putInt(CARD_VIEW_BACKGROUND_COLOR, customTheme.cardViewBackgroundColor)
        editor.putInt(
            READ_POST_CARD_VIEW_BACKGROUND_COLOR,
            customTheme.readPostCardViewBackgroundColor,
        )
        editor.putInt(FILLED_CARD_VIEW_BACKGROUND_COLOR, customTheme.filledCardViewBackgroundColor)
        editor.putInt(
            READ_POST_FILLED_CARD_VIEW_BACKGROUND_COLOR,
            customTheme.readPostFilledCardViewBackgroundColor,
        )
        editor.putInt(COMMENT_BACKGROUND_COLOR, customTheme.commentBackgroundColor)
        editor.putInt(BOTTOM_APP_BAR_BACKGROUND_COLOR, customTheme.bottomAppBarBackgroundColor)
        editor.putInt(PRIMARY_ICON_COLOR, customTheme.primaryIconColor)
        editor.putInt(BOTTOM_APP_BAR_ICON_COLOR, customTheme.bottomAppBarIconColor)
        editor.putInt(POST_ICON_AND_INFO_COLOR, customTheme.postIconAndInfoColor)
        editor.putInt(COMMENT_ICON_AND_INFO_COLOR, customTheme.commentIconAndInfoColor)
        editor.putInt(
            TOOLBAR_PRIMARY_TEXT_AND_ICON_COLOR,
            customTheme.toolbarPrimaryTextAndIconColor,
        )
        editor.putInt(TOOLBAR_SECONDARY_TEXT_COLOR, customTheme.toolbarSecondaryTextColor)
        editor.putInt(CIRCULAR_PROGRESS_BAR_BACKGROUND, customTheme.circularProgressBarBackground)
        editor.putInt(MEDIA_INDICATOR_ICON_COLOR, customTheme.mediaIndicatorIconColor)
        editor.putInt(MEDIA_INDICATOR_BACKGROUND_COLOR, customTheme.mediaIndicatorBackgroundColor)
        editor.putInt(
            TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TAB_BACKGROUND,
            customTheme.tabLayoutWithExpandedCollapsingToolbarTabBackground,
        )
        editor.putInt(
            TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TEXT_COLOR,
            customTheme.tabLayoutWithExpandedCollapsingToolbarTextColor,
        )
        editor.putInt(
            TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TAB_INDICATOR,
            customTheme.tabLayoutWithExpandedCollapsingToolbarTabIndicator,
        )
        editor.putInt(
            TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TAB_BACKGROUND,
            customTheme.tabLayoutWithCollapsedCollapsingToolbarTabBackground,
        )
        editor.putInt(
            TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TEXT_COLOR,
            customTheme.tabLayoutWithCollapsedCollapsingToolbarTextColor,
        )
        editor.putInt(
            TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TAB_INDICATOR,
            customTheme.tabLayoutWithCollapsedCollapsingToolbarTabIndicator,
        )
        editor.putInt(NAV_BAR_COLOR, customTheme.navBarColor)
        editor.putInt(UPVOTED, customTheme.upvoted)
        editor.putInt(DOWNVOTED, customTheme.downvoted)
        editor.putInt(POST_TYPE_BACKGROUND_COLOR, customTheme.postTypeBackgroundColor)
        editor.putInt(POST_TYPE_TEXT_COLOR, customTheme.postTypeTextColor)
        editor.putInt(TEXT_TYPE_BACKGROUND_COLOR, customTheme.textTypeBackgroundColor)
        editor.putInt(IMAGE_TYPE_BACKGROUND_COLOR, customTheme.imageTypeBackgroundColor)
        editor.putInt(LINK_TYPE_BACKGROUND_COLOR, customTheme.linkTypeBackgroundColor)
        editor.putInt(VIDEO_TYPE_BACKGROUND_COLOR, customTheme.videoTypeBackgroundColor)
        editor.putInt(GIF_TYPE_BACKGROUND_COLOR, customTheme.gifTypeBackgroundColor)
        editor.putInt(GALLERY_TYPE_BACKGROUND_COLOR, customTheme.galleryTypeBackgroundColor)
        editor.putInt(SPOILER_BACKGROUND_COLOR, customTheme.spoilerBackgroundColor)
        editor.putInt(SPOILER_TEXT_COLOR, customTheme.spoilerTextColor)
        editor.putInt(NSFW_BACKGROUND_COLOR, customTheme.nsfwBackgroundColor)
        editor.putInt(NSFW_TEXT_COLOR, customTheme.nsfwTextColor)
        editor.putInt(FLAIR_BACKGROUND_COLOR, customTheme.flairBackgroundColor)
        editor.putInt(FLAIR_TEXT_COLOR, customTheme.flairTextColor)
        editor.putInt(ARCHIVED_ICON_TINT, customTheme.archivedTint)
        editor.putInt(LOCKED_ICON_TINT, customTheme.lockedIconTint)
        editor.putInt(CROSSPOST_ICON_TINT, customTheme.crosspostIconTint)
        editor.putInt(UPVOTE_RATIO_ICON_TINT, customTheme.upvoteRatioIconTint)
        editor.putInt(STICKIED_POST_ICON_TINT, customTheme.stickiedPostIconTint)
        editor.putInt(NO_PREVIEW_POST_TYPE_ICON_TINT, customTheme.noPreviewPostTypeIconTint)
        editor.putInt(SUBSCRIBED, customTheme.subscribed)
        editor.putInt(UNSUBSCRIBED, customTheme.unsubscribed)
        editor.putInt(USERNAME, customTheme.username)
        editor.putInt(SUBREDDIT, customTheme.subreddit)
        editor.putInt(AUTHOR_FLAIR_TEXT_COLOR, customTheme.authorFlairTextColor)
        editor.putInt(SUBMITTER, customTheme.submitter)
        editor.putInt(MODERATOR, customTheme.moderator)
        editor.putInt(CURRENT_USER, customTheme.currentUser)
        editor.putInt(
            SINGLE_COMMENT_THREAD_BACKGROUND_COLOR,
            customTheme.singleCommentThreadBackgroundColor,
        )
        editor.putInt(UNREAD_MESSAGE_BACKGROUND_COLOR, customTheme.unreadMessageBackgroundColor)
        editor.putInt(DIVIDER_COLOR, customTheme.dividerColor)
        editor.putInt(
            NO_PREVIEW_POST_TYPE_BACKGROUND_COLOR,
            customTheme.noPreviewPostTypeBackgroundColor,
        )
        editor.putInt(
            VOTE_AND_REPLY_UNAVAILABLE_BUTTON_COLOR,
            customTheme.voteAndReplyUnavailableButtonColor,
        )
        editor.putInt(COMMENT_VERTICAL_BAR_COLOR_1, customTheme.commentVerticalBarColor1)
        editor.putInt(COMMENT_VERTICAL_BAR_COLOR_2, customTheme.commentVerticalBarColor2)
        editor.putInt(COMMENT_VERTICAL_BAR_COLOR_3, customTheme.commentVerticalBarColor3)
        editor.putInt(COMMENT_VERTICAL_BAR_COLOR_4, customTheme.commentVerticalBarColor4)
        editor.putInt(COMMENT_VERTICAL_BAR_COLOR_5, customTheme.commentVerticalBarColor5)
        editor.putInt(COMMENT_VERTICAL_BAR_COLOR_6, customTheme.commentVerticalBarColor6)
        editor.putInt(COMMENT_VERTICAL_BAR_COLOR_7, customTheme.commentVerticalBarColor7)
        editor.putInt(FAB_ICON_COLOR, customTheme.fabIconColor)
        editor.putInt(CHIP_TEXT_COLOR, customTheme.chipTextColor)
        editor.putInt(LINK_COLOR, customTheme.linkColor)
        editor.putInt(RECEIVED_MESSAGE_TEXT_COLOR, customTheme.receivedMessageTextColor)
        editor.putInt(SENT_MESSAGE_TEXT_COLOR, customTheme.sentMessageTextColor)
        editor.putInt(RECEIVED_MESSAGE_BACKROUND_COLOR, customTheme.receivedMessageBackgroundColor)
        editor.putInt(SENT_MESSAGE_BACKGROUND_COLOR, customTheme.sentMessageBackgroundColor)
        editor.putInt(SEND_MESSAGE_ICON_COLOR, customTheme.sendMessageIconColor)
        editor.putInt(
            FULLY_COLLAPSED_COMMENT_BACKGROUND_COLOR,
            customTheme.fullyCollapsedCommentBackgroundColor,
        )
        editor.putBoolean(LIGHT_STATUS_BAR, customTheme.isLightStatusBar)
        editor.putBoolean(LIGHT_NAV_BAR, customTheme.isLightNavBar)
        editor.putBoolean(
            CHANGE_STATUS_BAR_ICON_COLOR_AFTER_TOOLBAR_COLLAPSED_IN_IMMERSIVE_INTERFACE,
            customTheme.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface,
        )
        editor.apply()
    }
}
