package ml.docilealligator.infinityforreddit.customtheme

import android.content.Context
import android.os.Build
import android.os.Parcel
import android.os.Parcelable
import java.util.ArrayList
import ml.docilealligator.infinityforreddit.R

class CustomThemeSettingsItem : Parcelable {
    @JvmField var itemName: String
    @JvmField var itemDetails: String? = null
    @JvmField var colorValue = 0
    @JvmField var isEnabled = false

    private constructor(itemName: String, itemDetails: String, colorValue: Int) {
        this.itemName = itemName
        this.itemDetails = itemDetails
        this.colorValue = colorValue
    }

    private constructor(itemName: String, isEnabled: Boolean) {
        this.itemName = itemName
        this.isEnabled = isEnabled
    }

    protected constructor(input: Parcel) {
        itemName = input.readString().orEmpty()
        itemDetails = input.readString()
        colorValue = input.readInt()
        isEnabled = input.readByte().toInt() != 0
    }

    override fun describeContents(): Int = 0

    override fun writeToParcel(parcel: Parcel, i: Int) {
        parcel.writeString(itemName)
        parcel.writeString(itemDetails)
        parcel.writeInt(colorValue)
        parcel.writeByte(if (isEnabled) 1 else 0)
    }

    companion object {
        @JvmField val CREATOR = object : Parcelable.Creator<CustomThemeSettingsItem> {
            override fun createFromParcel(input: Parcel): CustomThemeSettingsItem = CustomThemeSettingsItem(input)

            override fun newArray(size: Int): Array<CustomThemeSettingsItem?> = arrayOfNulls<CustomThemeSettingsItem>(size)
        }

        @JvmStatic fun convertCustomThemeToSettingsItem(context: Context, customTheme: CustomTheme?, androidVersion: Int): ArrayList<CustomThemeSettingsItem> {
            val customThemeSettingsItems = ArrayList<CustomThemeSettingsItem>(92)

            if (customTheme == null) {
                return customThemeSettingsItems
            }

            customThemeSettingsItems.add(CustomThemeSettingsItem(context.getString(R.string.theme_item_is_light_theme), customTheme.isLightTheme))
            customThemeSettingsItems.add(CustomThemeSettingsItem(context.getString(R.string.theme_item_is_dark_theme), customTheme.isDarkTheme))
            customThemeSettingsItems.add(CustomThemeSettingsItem(context.getString(R.string.theme_item_is_amoled_theme), customTheme.isAmoledTheme))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_color_primary),
                context.getString(R.string.theme_item_color_primary_detail),
                customTheme.colorPrimary,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_color_primary_dark),
                context.getString(R.string.theme_item_color_primary_dark_detail),
                customTheme.colorPrimaryDark,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_color_accent),
                context.getString(R.string.theme_item_color_accent_detail),
                customTheme.colorAccent,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_color_primary_light_theme),
                context.getString(R.string.theme_item_color_primary_light_theme_detail),
                customTheme.colorPrimaryLightTheme,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_primary_text_color),
                context.getString(R.string.theme_item_primary_text_color_detail),
                customTheme.primaryTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_secondary_text_color),
                context.getString(R.string.theme_item_secondary_text_color_detail),
                customTheme.secondaryTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_post_title_color),
                context.getString(R.string.theme_item_post_title_color_detail),
                customTheme.postTitleColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_post_content_color),
                context.getString(R.string.theme_item_post_content_color_detail),
                customTheme.postContentColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_read_post_title_color),
                context.getString(R.string.theme_item_read_post_title_color_detail),
                customTheme.readPostTitleColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_read_post_content_color),
                context.getString(R.string.theme_item_read_post_content_color_detail),
                customTheme.readPostContentColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_color),
                context.getString(R.string.theme_item_comment_color_detail),
                customTheme.commentColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_button_text_color),
                context.getString(R.string.theme_item_button_text_color_detail),
                customTheme.buttonTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_chip_text_color),
                context.getString(R.string.theme_item_chip_text_color_detail),
                customTheme.chipTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_link_color),
                context.getString(R.string.theme_item_link_color_detail),
                customTheme.linkColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_received_message_text_color),
                context.getString(R.string.theme_item_received_message_text_color_detail),
                customTheme.receivedMessageTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_sent_message_text_color),
                context.getString(R.string.theme_item_sent_message_text_color_detail),
                customTheme.sentMessageTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_background_color),
                context.getString(R.string.theme_item_background_color_detail),
                customTheme.backgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_card_view_background_color),
                context.getString(R.string.theme_item_card_view_background_color_detail),
                customTheme.cardViewBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_read_post_card_view_background_color),
                context.getString(R.string.theme_item_read_post_card_view_background_color_detail),
                customTheme.readPostCardViewBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_filled_card_view_background_color),
                context.getString(R.string.theme_item_filled_card_view_background_color_detail),
                customTheme.filledCardViewBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_read_post_filled_card_view_background_color),
                context.getString(R.string.theme_item_read_post_filled_card_view_background_color_detail),
                customTheme.readPostFilledCardViewBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_background_color),
                context.getString(R.string.theme_item_comment_background_color_detail),
                customTheme.commentBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_fully_collapsed_comment_background_color),
                context.getString(R.string.theme_item_fully_collapsed_comment_background_color_detail),
                customTheme.fullyCollapsedCommentBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_received_message_background_color),
                context.getString(R.string.theme_item_received_message_background_color_detail),
                customTheme.receivedMessageBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_sent_message_background_color),
                context.getString(R.string.theme_item_sent_message_background_color_detail),
                customTheme.sentMessageBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_bottom_app_bar_background_color),
                context.getString(R.string.theme_item_bottom_app_bar_background_color_detail),
                customTheme.bottomAppBarBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_primary_icon_color),
                context.getString(R.string.theme_item_primary_icon_color_detail),
                customTheme.primaryIconColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_bottom_app_bar_icon_color),
                context.getString(R.string.theme_item_bottom_app_bar_icon_color_detail),
                customTheme.bottomAppBarIconColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_post_icon_and_info_color),
                context.getString(R.string.theme_item_post_icon_and_info_color_detail),
                customTheme.postIconAndInfoColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_icon_and_info_color),
                context.getString(R.string.theme_item_comment_icon_and_info_color_detail),
                customTheme.commentIconAndInfoColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_fab_icon_color),
                context.getString(R.string.theme_item_fab_icon_color_detail),
                customTheme.fabIconColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_send_message_icon_color),
                context.getString(R.string.theme_item_send_message_icon_color_detail),
                customTheme.sendMessageIconColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_toolbar_primary_text_and_icon_color),
                context.getString(R.string.theme_item_toolbar_primary_text_and_icon_color_detail),
                customTheme.toolbarPrimaryTextAndIconColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_toolbar_secondary_text_color),
                context.getString(R.string.theme_item_toolbar_secondary_text_color_detail),
                customTheme.toolbarSecondaryTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_circular_progress_bar_background_color),
                context.getString(R.string.theme_item_circular_progress_bar_background_color_detail),
                customTheme.circularProgressBarBackground,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_media_indicator_icon_color),
                context.getString(R.string.theme_item_media_indicator_icon_color_detail),
                customTheme.mediaIndicatorIconColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_media_indicator_background_color),
                context.getString(R.string.theme_item_media_indicator_background_color_detail),
                customTheme.mediaIndicatorBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_tab_layout_with_expanded_collapsing_toolbar_tab_background),
                context.getString(R.string.theme_item_tab_layout_with_expanded_collapsing_toolbar_tab_background_detail),
                customTheme.tabLayoutWithExpandedCollapsingToolbarTabBackground,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_tab_layout_with_expanded_collapsing_toolbar_text_color),
                context.getString(R.string.theme_item_tab_layout_with_expanded_collapsing_toolbar_text_color_detail),
                customTheme.tabLayoutWithExpandedCollapsingToolbarTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_tab_layout_with_expanded_collapsing_toolbar_tab_indicator),
                context.getString(R.string.theme_item_tab_layout_with_expanded_collapsing_toolbar_tab_indicator_detail),
                customTheme.tabLayoutWithExpandedCollapsingToolbarTabIndicator,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_tab_layout_with_collapsed_collapsing_toolbar_tab_background),
                context.getString(R.string.theme_item_tab_layout_with_collapsed_collapsing_toolbar_tab_background_detail),
                customTheme.tabLayoutWithCollapsedCollapsingToolbarTabBackground,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_tab_layout_with_collapsed_collapsing_toolbar_text_color),
                context.getString(R.string.theme_item_tab_layout_with_collapsed_collapsing_toolbar_text_color_detail),
                customTheme.tabLayoutWithCollapsedCollapsingToolbarTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_tab_layout_with_collapsed_collapsing_toolbar_tab_indicator),
                context.getString(R.string.theme_item_tab_layout_with_collapsed_collapsing_toolbar_tab_indicator_detail),
                customTheme.tabLayoutWithCollapsedCollapsingToolbarTabIndicator,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_upvoted_color),
                context.getString(R.string.theme_item_upvoted_color_detail),
                customTheme.upvoted,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_downvoted_color),
                context.getString(R.string.theme_item_downvoted_color_detail),
                customTheme.downvoted,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_post_type_background_color),
                context.getString(R.string.theme_item_post_type_background_color_detail),
                customTheme.postTypeBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_post_type_text_color),
                context.getString(R.string.theme_item_post_type_text_color_detail),
                customTheme.postTypeTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_spoiler_background_color),
                context.getString(R.string.theme_item_spoiler_background_color_detail),
                customTheme.spoilerBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_spoiler_text_color),
                context.getString(R.string.theme_item_spoiler_text_color_detail),
                customTheme.spoilerTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_nsfw_background_color),
                context.getString(R.string.theme_item_nsfw_background_color_detail),
                customTheme.nsfwBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_nsfw_text_color),
                context.getString(R.string.theme_item_nsfw_text_color_detail),
                customTheme.nsfwTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_flair_background_color),
                context.getString(R.string.theme_item_flair_background_color_detail),
                customTheme.flairBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_flair_text_color),
                context.getString(R.string.theme_item_flair_text_color_detail),
                customTheme.flairTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_archived_tint),
                context.getString(R.string.theme_item_archived_tint_detail),
                customTheme.archivedTint,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_locked_icon_tint),
                context.getString(R.string.theme_item_locked_icon_tint_detail),
                customTheme.lockedIconTint,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_crosspost_icon_tint),
                context.getString(R.string.theme_item_crosspost_icon_tint_detail),
                customTheme.crosspostIconTint,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_upvote_ratio_icon_tint),
                context.getString(R.string.theme_item_upvote_ratio_icon_tint_detail),
                customTheme.upvoteRatioIconTint,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_stickied_post_icon_tint),
                context.getString(R.string.theme_item_stickied_post_icon_tint_detail),
                customTheme.stickiedPostIconTint,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_no_preview_post_type_icon_tint),
                context.getString(R.string.theme_item_no_preview_post_type_icon_tint_detail),
                customTheme.noPreviewPostTypeIconTint,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_subscribed_color),
                context.getString(R.string.theme_item_subscribed_color_detail),
                customTheme.subscribed,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_unsubscribed_color),
                context.getString(R.string.theme_item_unsubscribed_color_detail),
                customTheme.unsubscribed,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_username_color),
                context.getString(R.string.theme_item_username_color_detail),
                customTheme.username,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_subreddit_color),
                context.getString(R.string.theme_item_subreddit_color_detail),
                customTheme.subreddit,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_author_flair_text_color),
                context.getString(R.string.theme_item_author_flair_text_color_detail),
                customTheme.authorFlairTextColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_submitter_color),
                context.getString(R.string.theme_item_submitter_color_detail),
                customTheme.submitter,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_moderator_color),
                context.getString(R.string.theme_item_moderator_color_detail),
                customTheme.moderator,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_current_user_color),
                context.getString(R.string.theme_item_current_user_color_detail),
                customTheme.currentUser,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_single_comment_thread_background_color),
                context.getString(R.string.theme_item_single_comment_thread_background_color_detail),
                customTheme.singleCommentThreadBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_unread_message_background_color),
                context.getString(R.string.theme_item_unread_message_background_color_detail),
                customTheme.unreadMessageBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_divider_color),
                context.getString(R.string.theme_item_divider_color_detail),
                customTheme.dividerColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_no_preview_post_type_background_color),
                context.getString(R.string.theme_item_no_preview_post_type_background_color_detail),
                customTheme.noPreviewPostTypeBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_vote_and_reply_unavailable_button_color),
                context.getString(R.string.theme_item_vote_and_reply_unavailable_button_color_detail),
                customTheme.voteAndReplyUnavailableButtonColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_vertical_bar_color_1),
                context.getString(R.string.theme_item_comment_vertical_bar_color_1_detail),
                customTheme.commentVerticalBarColor1,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_vertical_bar_color_2),
                context.getString(R.string.theme_item_comment_vertical_bar_color_2_detail),
                customTheme.commentVerticalBarColor2,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_vertical_bar_color_3),
                context.getString(R.string.theme_item_comment_vertical_bar_color_3_detail),
                customTheme.commentVerticalBarColor3,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_vertical_bar_color_4),
                context.getString(R.string.theme_item_comment_vertical_bar_color_4_detail),
                customTheme.commentVerticalBarColor4,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_vertical_bar_color_5),
                context.getString(R.string.theme_item_comment_vertical_bar_color_5_detail),
                customTheme.commentVerticalBarColor5,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_vertical_bar_color_6),
                context.getString(R.string.theme_item_comment_vertical_bar_color_6_detail),
                customTheme.commentVerticalBarColor6,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_comment_vertical_bar_color_7),
                context.getString(R.string.theme_item_comment_vertical_bar_color_7_detail),
                customTheme.commentVerticalBarColor7,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_nav_bar_color),
                context.getString(R.string.theme_item_nav_bar_color_detail),
                customTheme.navBarColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_text_type_background_color),
                context.getString(R.string.theme_item_text_type_background_color_detail),
                customTheme.textTypeBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_image_type_background_color),
                context.getString(R.string.theme_item_image_type_background_color_detail),
                customTheme.imageTypeBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_link_type_background_color),
                context.getString(R.string.theme_item_link_type_background_color_detail),
                customTheme.linkTypeBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_video_type_background_color),
                context.getString(R.string.theme_item_video_type_background_color_detail),
                customTheme.videoTypeBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_gif_type_background_color),
                context.getString(R.string.theme_item_gif_type_background_color_detail),
                customTheme.gifTypeBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_gallery_type_background_color),
                context.getString(R.string.theme_item_gallery_type_background_color_detail),
                customTheme.galleryTypeBackgroundColor,
            ))
            customThemeSettingsItems.add(CustomThemeSettingsItem(context.getString(R.string.theme_item_light_status_bar), customTheme.isLightStatusBar))
            customThemeSettingsItems.add(CustomThemeSettingsItem(context.getString(R.string.theme_item_light_nav_bar), customTheme.isLightNavBar))
            customThemeSettingsItems.add(CustomThemeSettingsItem(
                context.getString(R.string.theme_item_change_status_bar_icon_color_after_toolbar_collapsed_in_immersive_interface),
                customTheme.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface,
            ))
            if (androidVersion < Build.VERSION_CODES.O) {
                customThemeSettingsItems[customThemeSettingsItems.size - 2].itemDetails = context.getString(R.string.theme_item_available_on_android_8)
            }
            if (androidVersion < Build.VERSION_CODES.M) {
                customThemeSettingsItems[customThemeSettingsItems.size - 3].itemDetails = context.getString(R.string.theme_item_available_on_android_6)
            }
            return customThemeSettingsItems
        }
    }
}
