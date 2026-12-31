package ml.docilealligator.infinityforreddit.customtheme

import android.graphics.Color
import android.os.Parcel
import android.os.Parcelable
import android.util.Log
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializationContext
import com.google.gson.JsonDeserializer
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParseException
import com.google.gson.JsonSerializationContext
import com.google.gson.JsonSerializer
import java.lang.reflect.Field
import java.lang.reflect.Type
import java.util.ArrayList

@Entity(tableName = "custom_themes")
class CustomTheme : Parcelable {
    @PrimaryKey @ColumnInfo(name = "name") @JvmField var name = ""
    @ColumnInfo(name = "is_light_theme") @JvmField var isLightTheme = false
    @ColumnInfo(name = "is_dark_theme") @JvmField var isDarkTheme = false
    @ColumnInfo(name = "is_amoled_theme") @JvmField var isAmoledTheme = false
    @ColumnInfo(name = "color_primary") @JvmField var colorPrimary = 0
    @ColumnInfo(name = "color_primary_dark") @JvmField var colorPrimaryDark = 0
    @ColumnInfo(name = "color_accent") @JvmField var colorAccent = 0
    @ColumnInfo(name = "color_primary_light_theme") @JvmField var colorPrimaryLightTheme = 0
    @ColumnInfo(name = "primary_text_color") @JvmField var primaryTextColor = 0
    @ColumnInfo(name = "secondary_text_color") @JvmField var secondaryTextColor = 0
    @ColumnInfo(name = "post_title_color") @JvmField var postTitleColor = 0
    @ColumnInfo(name = "post_content_color") @JvmField var postContentColor = 0
    @ColumnInfo(name = "read_post_title_color") @JvmField var readPostTitleColor = 0
    @ColumnInfo(name = "read_post_content_color") @JvmField var readPostContentColor = 0
    @ColumnInfo(name = "comment_color") @JvmField var commentColor = 0
    @ColumnInfo(name = "button_text_color") @JvmField var buttonTextColor = 0
    @ColumnInfo(name = "background_color") @JvmField var backgroundColor = 0
    @ColumnInfo(name = "card_view_background_color") @JvmField var cardViewBackgroundColor = 0
    @ColumnInfo(name = "read_post_card_view_background_color")
    @JvmField
    var readPostCardViewBackgroundColor = 0
    @ColumnInfo(name = "filled_card_view_background_color")
    @JvmField
    var filledCardViewBackgroundColor = 0
    @ColumnInfo(name = "read_post_filled_card_view_background_color")
    @JvmField
    var readPostFilledCardViewBackgroundColor = 0
    @ColumnInfo(name = "comment_background_color") @JvmField var commentBackgroundColor = 0
    @ColumnInfo(name = "bottom_app_bar_background_color")
    @JvmField
    var bottomAppBarBackgroundColor = 0
    @ColumnInfo(name = "primary_icon_color") @JvmField var primaryIconColor = 0
    @ColumnInfo(name = "bottom_app_bar_icon_color") @JvmField var bottomAppBarIconColor = 0
    @ColumnInfo(name = "post_icon_and_info_color") @JvmField var postIconAndInfoColor = 0
    @ColumnInfo(name = "comment_icon_and_info_color") @JvmField var commentIconAndInfoColor = 0
    @ColumnInfo(name = "toolbar_primary_text_and_icon_color")
    @JvmField
    var toolbarPrimaryTextAndIconColor = 0
    @ColumnInfo(name = "toolbar_secondary_text_color") @JvmField var toolbarSecondaryTextColor = 0
    @ColumnInfo(name = "circular_progress_bar_background")
    @JvmField
    var circularProgressBarBackground = 0
    @ColumnInfo(name = "media_indicator_icon_color") @JvmField var mediaIndicatorIconColor = 0
    @ColumnInfo(name = "media_indicator_background_color")
    @JvmField
    var mediaIndicatorBackgroundColor = 0
    @ColumnInfo(name = "tab_layout_with_expanded_collapsing_toolbar_tab_background")
    @JvmField
    var tabLayoutWithExpandedCollapsingToolbarTabBackground = 0
    @ColumnInfo(name = "tab_layout_with_expanded_collapsing_toolbar_text_color")
    @JvmField
    var tabLayoutWithExpandedCollapsingToolbarTextColor = 0
    @ColumnInfo(name = "tab_layout_with_expanded_collapsing_toolbar_tab_indicator")
    @JvmField
    var tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0
    @ColumnInfo(name = "tab_layout_with_collapsed_collapsing_toolbar_tab_background")
    @JvmField
    var tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0
    @ColumnInfo(name = "tab_layout_with_collapsed_collapsing_toolbar_text_color")
    @JvmField
    var tabLayoutWithCollapsedCollapsingToolbarTextColor = 0
    @ColumnInfo(name = "tab_layout_with_collapsed_collapsing_toolbar_tab_indicator")
    @JvmField
    var tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0
    @ColumnInfo(name = "nav_bar_color") @JvmField var navBarColor = 0
    @ColumnInfo(name = "upvoted") @JvmField var upvoted = 0
    @ColumnInfo(name = "downvoted") @JvmField var downvoted = 0
    @ColumnInfo(name = "post_type_background_color") @JvmField var postTypeBackgroundColor = 0
    @ColumnInfo(name = "post_type_text_color") @JvmField var postTypeTextColor = 0
    @ColumnInfo(name = "text_type_background_color", defaultValue = "-9800835")
    @JvmField
    var textTypeBackgroundColor = 0
    @ColumnInfo(name = "image_type_background_color", defaultValue = "-13720497")
    @JvmField
    var imageTypeBackgroundColor = 0
    @ColumnInfo(name = "link_type_background_color", defaultValue = "-16160294")
    @JvmField
    var linkTypeBackgroundColor = 0
    @ColumnInfo(name = "video_type_background_color", defaultValue = "-3202514")
    @JvmField
    var videoTypeBackgroundColor = 0
    @ColumnInfo(name = "gif_type_background_color", defaultValue = "-4245111")
    @JvmField
    var gifTypeBackgroundColor = 0
    @ColumnInfo(name = "gallery_type_background_color", defaultValue = "-8236833")
    @JvmField
    var galleryTypeBackgroundColor = 0
    @ColumnInfo(name = "spoiler_background_color") @JvmField var spoilerBackgroundColor = 0
    @ColumnInfo(name = "spoiler_text_color") @JvmField var spoilerTextColor = 0
    @ColumnInfo(name = "nsfw_background_color") @JvmField var nsfwBackgroundColor = 0
    @ColumnInfo(name = "nsfw_text_color") @JvmField var nsfwTextColor = 0
    @ColumnInfo(name = "flair_background_color") @JvmField var flairBackgroundColor = 0
    @ColumnInfo(name = "flair_text_color") @JvmField var flairTextColor = 0
    @ColumnInfo(name = "archived_tint") @JvmField var archivedTint = 0
    @ColumnInfo(name = "locked_icon_tint") @JvmField var lockedIconTint = 0
    @ColumnInfo(name = "crosspost_icon_tint") @JvmField var crosspostIconTint = 0
    @ColumnInfo(name = "upvote_ratio_icon_tint") @JvmField var upvoteRatioIconTint = 0
    @ColumnInfo(name = "stickied_post_icon_tint") @JvmField var stickiedPostIconTint = 0
    @ColumnInfo(name = "no_preview_post_type_icon_tint") @JvmField var noPreviewPostTypeIconTint = 0
    @ColumnInfo(name = "subscribed") @JvmField var subscribed = 0
    @ColumnInfo(name = "unsubscribed") @JvmField var unsubscribed = 0
    @ColumnInfo(name = "username") @JvmField var username = 0
    @ColumnInfo(name = "subreddit") @JvmField var subreddit = 0
    @ColumnInfo(name = "author_flair_text_color") @JvmField var authorFlairTextColor = 0
    @ColumnInfo(name = "submitter") @JvmField var submitter = 0
    @ColumnInfo(name = "moderator") @JvmField var moderator = 0
    @ColumnInfo(name = "current_user") @JvmField var currentUser = 0
    @ColumnInfo(name = "single_comment_thread_background_color")
    @JvmField
    var singleCommentThreadBackgroundColor = 0
    @ColumnInfo(name = "unread_message_background_color")
    @JvmField
    var unreadMessageBackgroundColor = 0
    @ColumnInfo(name = "divider_color") @JvmField var dividerColor = 0
    @ColumnInfo(name = "no_preview_link_background_color")
    @JvmField
    var noPreviewPostTypeBackgroundColor = 0
    @ColumnInfo(name = "vote_and_reply_unavailable_button_color")
    @JvmField
    var voteAndReplyUnavailableButtonColor = 0
    @ColumnInfo(name = "comment_vertical_bar_color_1") @JvmField var commentVerticalBarColor1 = 0
    @ColumnInfo(name = "comment_vertical_bar_color_2") @JvmField var commentVerticalBarColor2 = 0
    @ColumnInfo(name = "comment_vertical_bar_color_3") @JvmField var commentVerticalBarColor3 = 0
    @ColumnInfo(name = "comment_vertical_bar_color_4") @JvmField var commentVerticalBarColor4 = 0
    @ColumnInfo(name = "comment_vertical_bar_color_5") @JvmField var commentVerticalBarColor5 = 0
    @ColumnInfo(name = "comment_vertical_bar_color_6") @JvmField var commentVerticalBarColor6 = 0
    @ColumnInfo(name = "comment_vertical_bar_color_7") @JvmField var commentVerticalBarColor7 = 0
    @ColumnInfo(name = "fab_icon_color") @JvmField var fabIconColor = 0
    @ColumnInfo(name = "chip_text_color") @JvmField var chipTextColor = 0
    @ColumnInfo(name = "link_color") @JvmField var linkColor = 0
    @ColumnInfo(name = "received_message_text_color") @JvmField var receivedMessageTextColor = 0
    @ColumnInfo(name = "sent_message_text_color") @JvmField var sentMessageTextColor = 0
    @ColumnInfo(name = "received_message_background_color")
    @JvmField
    var receivedMessageBackgroundColor = 0
    @ColumnInfo(name = "sent_message_background_color") @JvmField var sentMessageBackgroundColor = 0
    @ColumnInfo(name = "send_message_icon_color") @JvmField var sendMessageIconColor = 0
    @ColumnInfo(name = "fully_collapsed_comment_background_color")
    @JvmField
    var fullyCollapsedCommentBackgroundColor = 0
    @ColumnInfo(name = "is_light_status_bar") @JvmField var isLightStatusBar = false
    @ColumnInfo(name = "is_light_nav_bar") @JvmField var isLightNavBar = false
    @ColumnInfo(
        name = "is_change_status_bar_icon_color_after_toolbar_collapsed_in_immersive_interface"
    )
    @JvmField
    var isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false

    constructor() {}

    // @Ignore keeps Room from considering the convenience and Parcelable constructors. Room already
    // picks the no-arg one and populates fields directly; marking the others makes that explicit
    // rather than leaving it to Room's "multiple good constructors" fallback.
    @Ignore
    constructor(name: String) {
        this.name = name
    }

    @Ignore
    protected constructor(input: Parcel) {
        name = input.readString().orEmpty()
        isLightTheme = input.readByte().toInt() != 0
        isDarkTheme = input.readByte().toInt() != 0
        isAmoledTheme = input.readByte().toInt() != 0
        colorPrimary = input.readInt()
        colorPrimaryDark = input.readInt()
        colorAccent = input.readInt()
        colorPrimaryLightTheme = input.readInt()
        primaryTextColor = input.readInt()
        secondaryTextColor = input.readInt()
        postTitleColor = input.readInt()
        postContentColor = input.readInt()
        readPostTitleColor = input.readInt()
        readPostContentColor = input.readInt()
        commentColor = input.readInt()
        buttonTextColor = input.readInt()
        backgroundColor = input.readInt()
        cardViewBackgroundColor = input.readInt()
        readPostCardViewBackgroundColor = input.readInt()
        filledCardViewBackgroundColor = input.readInt()
        readPostFilledCardViewBackgroundColor = input.readInt()
        commentBackgroundColor = input.readInt()
        bottomAppBarBackgroundColor = input.readInt()
        primaryIconColor = input.readInt()
        bottomAppBarIconColor = input.readInt()
        postIconAndInfoColor = input.readInt()
        commentIconAndInfoColor = input.readInt()
        toolbarPrimaryTextAndIconColor = input.readInt()
        toolbarSecondaryTextColor = input.readInt()
        circularProgressBarBackground = input.readInt()
        mediaIndicatorIconColor = input.readInt()
        mediaIndicatorBackgroundColor = input.readInt()
        tabLayoutWithExpandedCollapsingToolbarTabBackground = input.readInt()
        tabLayoutWithExpandedCollapsingToolbarTextColor = input.readInt()
        tabLayoutWithExpandedCollapsingToolbarTabIndicator = input.readInt()
        tabLayoutWithCollapsedCollapsingToolbarTabBackground = input.readInt()
        tabLayoutWithCollapsedCollapsingToolbarTextColor = input.readInt()
        tabLayoutWithCollapsedCollapsingToolbarTabIndicator = input.readInt()
        navBarColor = input.readInt()
        upvoted = input.readInt()
        downvoted = input.readInt()
        postTypeBackgroundColor = input.readInt()
        postTypeTextColor = input.readInt()
        textTypeBackgroundColor = input.readInt()
        imageTypeBackgroundColor = input.readInt()
        linkTypeBackgroundColor = input.readInt()
        videoTypeBackgroundColor = input.readInt()
        gifTypeBackgroundColor = input.readInt()
        galleryTypeBackgroundColor = input.readInt()
        spoilerBackgroundColor = input.readInt()
        spoilerTextColor = input.readInt()
        nsfwBackgroundColor = input.readInt()
        nsfwTextColor = input.readInt()
        flairBackgroundColor = input.readInt()
        flairTextColor = input.readInt()
        archivedTint = input.readInt()
        lockedIconTint = input.readInt()
        crosspostIconTint = input.readInt()
        upvoteRatioIconTint = input.readInt()
        stickiedPostIconTint = input.readInt()
        noPreviewPostTypeIconTint = input.readInt()
        subscribed = input.readInt()
        unsubscribed = input.readInt()
        username = input.readInt()
        subreddit = input.readInt()
        authorFlairTextColor = input.readInt()
        submitter = input.readInt()
        moderator = input.readInt()
        currentUser = input.readInt()
        singleCommentThreadBackgroundColor = input.readInt()
        unreadMessageBackgroundColor = input.readInt()
        dividerColor = input.readInt()
        noPreviewPostTypeBackgroundColor = input.readInt()
        voteAndReplyUnavailableButtonColor = input.readInt()
        commentVerticalBarColor1 = input.readInt()
        commentVerticalBarColor2 = input.readInt()
        commentVerticalBarColor3 = input.readInt()
        commentVerticalBarColor4 = input.readInt()
        commentVerticalBarColor5 = input.readInt()
        commentVerticalBarColor6 = input.readInt()
        commentVerticalBarColor7 = input.readInt()
        fabIconColor = input.readInt()
        chipTextColor = input.readInt()
        linkColor = input.readInt()
        receivedMessageTextColor = input.readInt()
        sentMessageTextColor = input.readInt()
        receivedMessageBackgroundColor = input.readInt()
        sentMessageBackgroundColor = input.readInt()
        sendMessageIconColor = input.readInt()
        fullyCollapsedCommentBackgroundColor = input.readInt()
        isLightStatusBar = input.readByte().toInt() != 0
        isLightNavBar = input.readByte().toInt() != 0
        isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface =
            input.readByte().toInt() != 0
    }

    fun getJSONModel(): String {
        return gson.toJson(this)
    }

    override fun describeContents(): Int = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(name)
        dest.writeByte(if (isLightTheme) 1 else 0)
        dest.writeByte(if (isDarkTheme) 1 else 0)
        dest.writeByte(if (isAmoledTheme) 1 else 0)
        dest.writeInt(colorPrimary)
        dest.writeInt(colorPrimaryDark)
        dest.writeInt(colorAccent)
        dest.writeInt(colorPrimaryLightTheme)
        dest.writeInt(primaryTextColor)
        dest.writeInt(secondaryTextColor)
        dest.writeInt(postTitleColor)
        dest.writeInt(postContentColor)
        dest.writeInt(readPostTitleColor)
        dest.writeInt(readPostContentColor)
        dest.writeInt(commentColor)
        dest.writeInt(buttonTextColor)
        dest.writeInt(backgroundColor)
        dest.writeInt(cardViewBackgroundColor)
        dest.writeInt(readPostCardViewBackgroundColor)
        dest.writeInt(filledCardViewBackgroundColor)
        dest.writeInt(readPostFilledCardViewBackgroundColor)
        dest.writeInt(commentBackgroundColor)
        dest.writeInt(bottomAppBarBackgroundColor)
        dest.writeInt(primaryIconColor)
        dest.writeInt(bottomAppBarIconColor)
        dest.writeInt(postIconAndInfoColor)
        dest.writeInt(commentIconAndInfoColor)
        dest.writeInt(toolbarPrimaryTextAndIconColor)
        dest.writeInt(toolbarSecondaryTextColor)
        dest.writeInt(circularProgressBarBackground)
        dest.writeInt(mediaIndicatorIconColor)
        dest.writeInt(mediaIndicatorBackgroundColor)
        dest.writeInt(tabLayoutWithExpandedCollapsingToolbarTabBackground)
        dest.writeInt(tabLayoutWithExpandedCollapsingToolbarTextColor)
        dest.writeInt(tabLayoutWithExpandedCollapsingToolbarTabIndicator)
        dest.writeInt(tabLayoutWithCollapsedCollapsingToolbarTabBackground)
        dest.writeInt(tabLayoutWithCollapsedCollapsingToolbarTextColor)
        dest.writeInt(tabLayoutWithCollapsedCollapsingToolbarTabIndicator)
        dest.writeInt(navBarColor)
        dest.writeInt(upvoted)
        dest.writeInt(downvoted)
        dest.writeInt(postTypeBackgroundColor)
        dest.writeInt(postTypeTextColor)
        dest.writeInt(textTypeBackgroundColor)
        dest.writeInt(imageTypeBackgroundColor)
        dest.writeInt(linkTypeBackgroundColor)
        dest.writeInt(videoTypeBackgroundColor)
        dest.writeInt(gifTypeBackgroundColor)
        dest.writeInt(galleryTypeBackgroundColor)
        dest.writeInt(spoilerBackgroundColor)
        dest.writeInt(spoilerTextColor)
        dest.writeInt(nsfwBackgroundColor)
        dest.writeInt(nsfwTextColor)
        dest.writeInt(flairBackgroundColor)
        dest.writeInt(flairTextColor)
        dest.writeInt(archivedTint)
        dest.writeInt(lockedIconTint)
        dest.writeInt(crosspostIconTint)
        dest.writeInt(upvoteRatioIconTint)
        dest.writeInt(stickiedPostIconTint)
        dest.writeInt(noPreviewPostTypeIconTint)
        dest.writeInt(subscribed)
        dest.writeInt(unsubscribed)
        dest.writeInt(username)
        dest.writeInt(subreddit)
        dest.writeInt(authorFlairTextColor)
        dest.writeInt(submitter)
        dest.writeInt(moderator)
        dest.writeInt(currentUser)
        dest.writeInt(singleCommentThreadBackgroundColor)
        dest.writeInt(unreadMessageBackgroundColor)
        dest.writeInt(dividerColor)
        dest.writeInt(noPreviewPostTypeBackgroundColor)
        dest.writeInt(voteAndReplyUnavailableButtonColor)
        dest.writeInt(commentVerticalBarColor1)
        dest.writeInt(commentVerticalBarColor2)
        dest.writeInt(commentVerticalBarColor3)
        dest.writeInt(commentVerticalBarColor4)
        dest.writeInt(commentVerticalBarColor5)
        dest.writeInt(commentVerticalBarColor6)
        dest.writeInt(commentVerticalBarColor7)
        dest.writeInt(fabIconColor)
        dest.writeInt(chipTextColor)
        dest.writeInt(linkColor)
        dest.writeInt(receivedMessageTextColor)
        dest.writeInt(sentMessageTextColor)
        dest.writeInt(receivedMessageBackgroundColor)
        dest.writeInt(sentMessageBackgroundColor)
        dest.writeInt(sendMessageIconColor)
        dest.writeInt(fullyCollapsedCommentBackgroundColor)
        dest.writeByte(if (isLightStatusBar) 1 else 0)
        dest.writeByte(if (isLightNavBar) 1 else 0)
        dest.writeByte(
            if (isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface) 1 else 0
        )
    }

    private class CustomThemeSerializer : JsonSerializer<CustomTheme> {
        override fun serialize(
            src: CustomTheme,
            typeofSrc: Type,
            context: JsonSerializationContext,
        ): JsonElement {
            val obj = JsonObject()

            for (field in src.javaClass.declaredFields) {
                if (java.lang.reflect.Modifier.isStatic(field.modifiers)) continue
                try {
                    if (field.type == Int::class.java) {
                        obj.addProperty(field.name, String.format("#%08X", field.getInt(src)))
                    } else {
                        obj.add(field.name, context.serialize(field.get(src)))
                    }
                } catch (ignored: IllegalAccessException) {
                    Log.d("CustomTheme", "serialize: ignoring IllegalAccessException", ignored)
                }
            }
            return obj
        }
    }

    private class CustomThemeDeserializer : JsonDeserializer<CustomTheme> {
        @Throws(JsonParseException::class)
        override fun deserialize(
            json: JsonElement,
            typeOfT: Type,
            context: JsonDeserializationContext,
        ): CustomTheme {
            val customTheme = CustomTheme()

            if (!json.isJsonObject) throw JsonParseException("Expected a theme object")
            val obj = json.asJsonObject

            for (entry in obj.entrySet()) {
                var field: Field
                try {
                    field = customTheme.javaClass.getDeclaredField(entry.key)
                } catch (e: NoSuchFieldException) {
                    // Field not found, skip
                    continue
                }

                val value = entry.value
                if (value.isJsonNull) continue
                if (!value.isJsonPrimitive)
                    throw JsonParseException("Invalid theme field: " + entry.key)

                try {
                    val type = field.type
                    if (Int::class.java.equals(type)) {
                        if (value.asJsonPrimitive.isString()) {
                            // Hex or text color string
                            field.set(customTheme, Color.parseColor(value.asString))
                        } else {
                            // Int color
                            field.set(customTheme, value.asInt)
                        }
                    } else if (String::class.java.equals(type)) {
                        field.set(customTheme, value.asString)
                    } else if (Boolean::class.java.equals(type)) {
                        field.set(customTheme, value.asBoolean)
                    }
                } catch (e: IllegalAccessException) {
                    throw JsonParseException("Failed to access theme field.")
                } catch (e: IllegalArgumentException) {
                    throw JsonParseException("Invalid color string.")
                }
            }
            return customTheme
        }
    }

    companion object {
        @JvmField
        val CREATOR =
            object : Parcelable.Creator<CustomTheme> {
                override fun createFromParcel(input: Parcel): CustomTheme = CustomTheme(input)

                override fun newArray(size: Int): Array<CustomTheme?> =
                    arrayOfNulls<CustomTheme>(size)
            }

        private val gson: Gson by lazy {
            val builder = GsonBuilder()
            builder.registerTypeAdapter(CustomTheme::class.java, CustomThemeSerializer())
            builder.registerTypeAdapter(CustomTheme::class.java, CustomThemeDeserializer())
            builder.create()
        }

        @JvmStatic
        @Throws(JsonParseException::class)
        fun fromJson(json: String): CustomTheme {
            return gson.fromJson(json, CustomTheme::class.java)
                ?: throw JsonParseException("Missing theme")
        }

        @JvmStatic
        fun convertSettingsItemsToCustomTheme(
            customThemeSettingsItems: ArrayList<CustomThemeSettingsItem>,
            themeName: String,
        ): CustomTheme {
            val customTheme = CustomTheme(themeName)

            if (customThemeSettingsItems.size < 92) {
                return customTheme
            }

            customTheme.isLightTheme = customThemeSettingsItems[0].isEnabled
            customTheme.isDarkTheme = customThemeSettingsItems[1].isEnabled
            customTheme.isAmoledTheme = customThemeSettingsItems[2].isEnabled
            customTheme.colorPrimary = customThemeSettingsItems[3].colorValue
            customTheme.colorPrimaryDark = customThemeSettingsItems[4].colorValue
            customTheme.colorAccent = customThemeSettingsItems[5].colorValue
            customTheme.colorPrimaryLightTheme = customThemeSettingsItems[6].colorValue
            customTheme.primaryTextColor = customThemeSettingsItems[7].colorValue
            customTheme.secondaryTextColor = customThemeSettingsItems[8].colorValue
            customTheme.postTitleColor = customThemeSettingsItems[9].colorValue
            customTheme.postContentColor = customThemeSettingsItems[10].colorValue
            customTheme.readPostTitleColor = customThemeSettingsItems[11].colorValue
            customTheme.readPostContentColor = customThemeSettingsItems[12].colorValue
            customTheme.commentColor = customThemeSettingsItems[13].colorValue
            customTheme.buttonTextColor = customThemeSettingsItems[14].colorValue
            customTheme.chipTextColor = customThemeSettingsItems[15].colorValue
            customTheme.linkColor = customThemeSettingsItems[16].colorValue
            customTheme.receivedMessageTextColor = customThemeSettingsItems[17].colorValue
            customTheme.sentMessageTextColor = customThemeSettingsItems[18].colorValue
            customTheme.backgroundColor = customThemeSettingsItems[19].colorValue
            customTheme.cardViewBackgroundColor = customThemeSettingsItems[20].colorValue
            customTheme.readPostCardViewBackgroundColor = customThemeSettingsItems[21].colorValue
            customTheme.filledCardViewBackgroundColor = customThemeSettingsItems[22].colorValue
            customTheme.readPostFilledCardViewBackgroundColor =
                customThemeSettingsItems[23].colorValue
            customTheme.commentBackgroundColor = customThemeSettingsItems[24].colorValue
            customTheme.fullyCollapsedCommentBackgroundColor =
                customThemeSettingsItems[25].colorValue
            customTheme.receivedMessageBackgroundColor = customThemeSettingsItems[26].colorValue
            customTheme.sentMessageBackgroundColor = customThemeSettingsItems[27].colorValue
            customTheme.bottomAppBarBackgroundColor = customThemeSettingsItems[28].colorValue
            customTheme.primaryIconColor = customThemeSettingsItems[29].colorValue
            customTheme.bottomAppBarIconColor = customThemeSettingsItems[30].colorValue
            customTheme.postIconAndInfoColor = customThemeSettingsItems[31].colorValue
            customTheme.commentIconAndInfoColor = customThemeSettingsItems[32].colorValue
            customTheme.fabIconColor = customThemeSettingsItems[33].colorValue
            customTheme.sendMessageIconColor = customThemeSettingsItems[34].colorValue
            customTheme.toolbarPrimaryTextAndIconColor = customThemeSettingsItems[35].colorValue
            customTheme.toolbarSecondaryTextColor = customThemeSettingsItems[36].colorValue
            customTheme.circularProgressBarBackground = customThemeSettingsItems[37].colorValue
            customTheme.mediaIndicatorIconColor = customThemeSettingsItems[38].colorValue
            customTheme.mediaIndicatorBackgroundColor = customThemeSettingsItems[39].colorValue
            customTheme.tabLayoutWithExpandedCollapsingToolbarTabBackground =
                customThemeSettingsItems[40].colorValue
            customTheme.tabLayoutWithExpandedCollapsingToolbarTextColor =
                customThemeSettingsItems[41].colorValue
            customTheme.tabLayoutWithExpandedCollapsingToolbarTabIndicator =
                customThemeSettingsItems[42].colorValue
            customTheme.tabLayoutWithCollapsedCollapsingToolbarTabBackground =
                customThemeSettingsItems[43].colorValue
            customTheme.tabLayoutWithCollapsedCollapsingToolbarTextColor =
                customThemeSettingsItems[44].colorValue
            customTheme.tabLayoutWithCollapsedCollapsingToolbarTabIndicator =
                customThemeSettingsItems[45].colorValue
            customTheme.upvoted = customThemeSettingsItems[46].colorValue
            customTheme.downvoted = customThemeSettingsItems[47].colorValue
            customTheme.postTypeBackgroundColor = customThemeSettingsItems[48].colorValue
            customTheme.postTypeTextColor = customThemeSettingsItems[49].colorValue
            customTheme.spoilerBackgroundColor = customThemeSettingsItems[50].colorValue
            customTheme.spoilerTextColor = customThemeSettingsItems[51].colorValue
            customTheme.nsfwBackgroundColor = customThemeSettingsItems[52].colorValue
            customTheme.nsfwTextColor = customThemeSettingsItems[53].colorValue
            customTheme.flairBackgroundColor = customThemeSettingsItems[54].colorValue
            customTheme.flairTextColor = customThemeSettingsItems[55].colorValue
            customTheme.archivedTint = customThemeSettingsItems[56].colorValue
            customTheme.lockedIconTint = customThemeSettingsItems[57].colorValue
            customTheme.crosspostIconTint = customThemeSettingsItems[58].colorValue
            customTheme.upvoteRatioIconTint = customThemeSettingsItems[59].colorValue
            customTheme.stickiedPostIconTint = customThemeSettingsItems[60].colorValue
            customTheme.noPreviewPostTypeIconTint = customThemeSettingsItems[61].colorValue
            customTheme.subscribed = customThemeSettingsItems[62].colorValue
            customTheme.unsubscribed = customThemeSettingsItems[63].colorValue
            customTheme.username = customThemeSettingsItems[64].colorValue
            customTheme.subreddit = customThemeSettingsItems[65].colorValue
            customTheme.authorFlairTextColor = customThemeSettingsItems[66].colorValue
            customTheme.submitter = customThemeSettingsItems[67].colorValue
            customTheme.moderator = customThemeSettingsItems[68].colorValue
            customTheme.currentUser = customThemeSettingsItems[69].colorValue
            customTheme.singleCommentThreadBackgroundColor = customThemeSettingsItems[70].colorValue
            customTheme.unreadMessageBackgroundColor = customThemeSettingsItems[71].colorValue
            customTheme.dividerColor = customThemeSettingsItems[72].colorValue
            customTheme.noPreviewPostTypeBackgroundColor = customThemeSettingsItems[73].colorValue
            customTheme.voteAndReplyUnavailableButtonColor = customThemeSettingsItems[74].colorValue
            customTheme.commentVerticalBarColor1 = customThemeSettingsItems[75].colorValue
            customTheme.commentVerticalBarColor2 = customThemeSettingsItems[76].colorValue
            customTheme.commentVerticalBarColor3 = customThemeSettingsItems[77].colorValue
            customTheme.commentVerticalBarColor4 = customThemeSettingsItems[78].colorValue
            customTheme.commentVerticalBarColor5 = customThemeSettingsItems[79].colorValue
            customTheme.commentVerticalBarColor6 = customThemeSettingsItems[80].colorValue
            customTheme.commentVerticalBarColor7 = customThemeSettingsItems[81].colorValue
            customTheme.navBarColor = customThemeSettingsItems[82].colorValue
            customTheme.textTypeBackgroundColor = customThemeSettingsItems[83].colorValue
            customTheme.imageTypeBackgroundColor = customThemeSettingsItems[84].colorValue
            customTheme.linkTypeBackgroundColor = customThemeSettingsItems[85].colorValue
            customTheme.videoTypeBackgroundColor = customThemeSettingsItems[86].colorValue
            customTheme.gifTypeBackgroundColor = customThemeSettingsItems[87].colorValue
            customTheme.galleryTypeBackgroundColor = customThemeSettingsItems[88].colorValue
            customTheme.isLightStatusBar = customThemeSettingsItems[89].isEnabled
            customTheme.isLightNavBar = customThemeSettingsItems[90].isEnabled
            customTheme.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface =
                customThemeSettingsItems[91].isEnabled

            return customTheme
        }
    }
}
