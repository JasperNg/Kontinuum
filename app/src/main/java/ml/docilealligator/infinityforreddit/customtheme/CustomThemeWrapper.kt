package ml.docilealligator.infinityforreddit.customtheme

import android.content.Context
import android.content.SharedPreferences
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils as Keys

class CustomThemeWrapper(
    private val lightThemeSharedPreferences: SharedPreferences,
    private val darkThemeSharedPreferences: SharedPreferences,
    private val amoledThemeSharedPreferences: SharedPreferences,
) {
    var themeType: Int = Keys.LIGHT

    // Some Kotlin callers still invoke the Java accessors directly.
    @JvmName("selectThemeType")
    fun setThemeType(themeType: Int) {
        this.themeType = themeType
    }

    private val preferences: SharedPreferences
        get() = when (themeType) {
            Keys.DARK -> darkThemeSharedPreferences
            Keys.AMOLED -> amoledThemeSharedPreferences
            else -> lightThemeSharedPreferences
        }

    private fun color(key: String, light: Int, dark: Int, amoled: Int): Int {
        val default = when (themeType) {
            Keys.DARK -> dark
            Keys.AMOLED -> amoled
            else -> light
        }
        return preferences.getInt(key, default)
    }

    val colorPrimary: Int
        get() = color(Keys.COLOR_PRIMARY, 0xFF0336FF.toInt(), 0xFF242424.toInt(), 0xFF000000.toInt())

    val colorPrimaryDark: Int
        get() = color(Keys.COLOR_PRIMARY_DARK, 0xFF002BF0.toInt(), 0xFF121212.toInt(), 0xFF000000.toInt())

    val colorAccent: Int
        get() = color(Keys.COLOR_ACCENT, 0xFFFF1868.toInt(), 0xFFFF1868.toInt(), 0xFFFF1868.toInt())

    @JvmName("readColorAccent")
    fun getColorAccent(): Int = colorAccent

    val colorPrimaryLightTheme: Int
        get() = color(Keys.COLOR_PRIMARY_LIGHT_THEME, 0xFF0336FF.toInt(), 0xFF0336FF.toInt(), 0xFF0336FF.toInt())

    val primaryTextColor: Int
        get() = color(Keys.PRIMARY_TEXT_COLOR, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    @JvmName("readPrimaryTextColor")
    fun getPrimaryTextColor(): Int = primaryTextColor

    val secondaryTextColor: Int
        get() = color(Keys.SECONDARY_TEXT_COLOR, 0x8A000000.toInt(), 0xB3FFFFFF.toInt(), 0xB3FFFFFF.toInt())

    val postTitleColor: Int
        get() = color(Keys.POST_TITLE_COLOR, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val postContentColor: Int
        get() = color(Keys.POST_CONTENT_COLOR, 0x8A000000.toInt(), 0xB3FFFFFF.toInt(), 0xB3FFFFFF.toInt())

    @JvmName("readPostContentColor")
    fun getPostContentColor(): Int = postContentColor

    val readPostTitleColor: Int
        get() = color(Keys.READ_POST_TITLE_COLOR, 0xFF9D9D9D.toInt(), 0xFF979797.toInt(), 0xFF979797.toInt())

    val readPostContentColor: Int
        get() = color(Keys.READ_POST_CONTENT_COLOR, 0xFF9D9D9D.toInt(), 0xFF979797.toInt(), 0xFF979797.toInt())

    val commentColor: Int
        get() = color(Keys.COMMENT_COLOR, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val buttonTextColor: Int
        get() = color(Keys.BUTTON_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val backgroundColor: Int
        get() = color(Keys.BACKGROUND_COLOR, 0xFFFFFFFF.toInt(), 0xFF121212.toInt(), 0xFF000000.toInt())

    val cardViewBackgroundColor: Int
        get() = color(Keys.CARD_VIEW_BACKGROUND_COLOR, 0xFFFFFFFF.toInt(), 0xFF242424.toInt(), 0xFF000000.toInt())

    val readPostCardViewBackgroundColor: Int
        get() = color(Keys.READ_POST_CARD_VIEW_BACKGROUND_COLOR, 0xFFF5F5F5.toInt(), 0xFF101010.toInt(), 0xFF000000.toInt())

    val filledCardViewBackgroundColor: Int
        get() = color(Keys.FILLED_CARD_VIEW_BACKGROUND_COLOR, 0xFFEDF6FD.toInt(), 0xFF242424.toInt(), 0xFF000000.toInt())

    val readPostFilledCardViewBackgroundColor: Int
        get() = color(Keys.READ_POST_FILLED_CARD_VIEW_BACKGROUND_COLOR, 0xFFF5F5F5.toInt(), 0xFF101010.toInt(), 0xFF000000.toInt())

    val commentBackgroundColor: Int
        get() = color(Keys.COMMENT_BACKGROUND_COLOR, 0xFFFFFFFF.toInt(), 0xFF242424.toInt(), 0xFF000000.toInt())

    val bottomAppBarBackgroundColor: Int
        get() = color(Keys.BOTTOM_APP_BAR_BACKGROUND_COLOR, 0xFFFFFFFF.toInt(), 0xFF121212.toInt(), 0xFF000000.toInt())

    val primaryIconColor: Int
        get() = color(Keys.PRIMARY_ICON_COLOR, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val bottomAppBarIconColor: Int
        get() = color(Keys.BOTTOM_APP_BAR_ICON_COLOR, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val postIconAndInfoColor: Int
        get() = color(Keys.POST_ICON_AND_INFO_COLOR, 0x8A000000.toInt(), 0xB3FFFFFF.toInt(), 0xB3FFFFFF.toInt())

    val commentIconAndInfoColor: Int
        get() = color(Keys.COMMENT_ICON_AND_INFO_COLOR, 0x8A000000.toInt(), 0xB3FFFFFF.toInt(), 0xB3FFFFFF.toInt())

    val toolbarPrimaryTextAndIconColor: Int
        get() = color(Keys.TOOLBAR_PRIMARY_TEXT_AND_ICON_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val toolbarSecondaryTextColor: Int
        get() = color(Keys.TOOLBAR_SECONDARY_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val circularProgressBarBackground: Int
        get() = color(Keys.CIRCULAR_PROGRESS_BAR_BACKGROUND, 0xFFFFFFFF.toInt(), 0xFF242424.toInt(), 0xFF000000.toInt())

    val mediaIndicatorIconColor: Int
        get() = color(Keys.MEDIA_INDICATOR_ICON_COLOR, 0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt())

    val mediaIndicatorBackgroundColor: Int
        get() = color(Keys.MEDIA_INDICATOR_BACKGROUND_COLOR, 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val tabLayoutWithExpandedCollapsingToolbarTabBackground: Int
        get() = color(Keys.TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TAB_BACKGROUND, 0xFFFFFFFF.toInt(), 0xFF242424.toInt(), 0xFF000000.toInt())

    val tabLayoutWithExpandedCollapsingToolbarTextColor: Int
        get() = color(Keys.TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TEXT_COLOR, 0xFF0336FF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val tabLayoutWithExpandedCollapsingToolbarTabIndicator: Int
        get() = color(Keys.TAB_LAYOUT_WITH_EXPANDED_COLLAPSING_TOOLBAR_TAB_INDICATOR, 0xFF0336FF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val tabLayoutWithCollapsedCollapsingToolbarTabBackground: Int
        get() = color(Keys.TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TAB_BACKGROUND, 0xFF0336FF.toInt(), 0xFF242424.toInt(), 0xFF000000.toInt())

    val tabLayoutWithCollapsedCollapsingToolbarTextColor: Int
        get() = color(Keys.TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val tabLayoutWithCollapsedCollapsingToolbarTabIndicator: Int
        get() = color(Keys.TAB_LAYOUT_WITH_COLLAPSED_COLLAPSING_TOOLBAR_TAB_INDICATOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val upvoted: Int
        get() = color(Keys.UPVOTED, 0xFFFF1868.toInt(), 0xFFFF1868.toInt(), 0xFFFF1868.toInt())

    val downvoted: Int
        get() = color(Keys.DOWNVOTED, 0xFF007DDE.toInt(), 0xFF007DDE.toInt(), 0xFF007DDE.toInt())

    val postTypeBackgroundColor: Int
        get() = color(Keys.POST_TYPE_BACKGROUND_COLOR, 0xFF002BF0.toInt(), 0xFF0336FF.toInt(), 0xFF0336FF.toInt())

    val postTypeTextColor: Int
        get() = color(Keys.POST_TYPE_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val textTypeBackgroundColor: Int
        get() = color(Keys.TEXT_TYPE_BACKGROUND_COLOR, 0xFF6A737D.toInt(), 0xFF6A737D.toInt(), 0xFF6A737D.toInt())

    val imageTypeBackgroundColor: Int
        get() = color(Keys.IMAGE_TYPE_BACKGROUND_COLOR, 0xFF2EA44F.toInt(), 0xFF2EA44F.toInt(), 0xFF2EA44F.toInt())

    val linkTypeBackgroundColor: Int
        get() = color(Keys.LINK_TYPE_BACKGROUND_COLOR, 0xFF0969DA.toInt(), 0xFF0969DA.toInt(), 0xFF0969DA.toInt())

    val videoTypeBackgroundColor: Int
        get() = color(Keys.VIDEO_TYPE_BACKGROUND_COLOR, 0xFFCF222E.toInt(), 0xFFCF222E.toInt(), 0xFFCF222E.toInt())

    val gifTypeBackgroundColor: Int
        get() = color(Keys.GIF_TYPE_BACKGROUND_COLOR, 0xFFBF3989.toInt(), 0xFFBF3989.toInt(), 0xFFBF3989.toInt())

    val galleryTypeBackgroundColor: Int
        get() = color(Keys.GALLERY_TYPE_BACKGROUND_COLOR, 0xFF8250DF.toInt(), 0xFF8250DF.toInt(), 0xFF8250DF.toInt())

    val spoilerBackgroundColor: Int
        get() = color(Keys.SPOILER_BACKGROUND_COLOR, 0xFFEE02EB.toInt(), 0xFFEE02EB.toInt(), 0xFFEE02EB.toInt())

    val spoilerTextColor: Int
        get() = color(Keys.SPOILER_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val nsfwBackgroundColor: Int
        get() = color(Keys.NSFW_BACKGROUND_COLOR, 0xFFFF1868.toInt(), 0xFFFF1868.toInt(), 0xFFFF1868.toInt())

    val nsfwTextColor: Int
        get() = color(Keys.NSFW_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val flairBackgroundColor: Int
        get() = color(Keys.FLAIR_BACKGROUND_COLOR, 0xFF00AA8C.toInt(), 0xFF00AA8C.toInt(), 0xFF00AA8C.toInt())

    val flairTextColor: Int
        get() = color(Keys.FLAIR_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val archivedIconTint: Int
        get() = color(Keys.ARCHIVED_ICON_TINT, 0xFFB4009F.toInt(), 0xFFB4009F.toInt(), 0xFFB4009F.toInt())

    val lockedIconTint: Int
        get() = color(Keys.LOCKED_ICON_TINT, 0xFFEE7302.toInt(), 0xFFEE7302.toInt(), 0xFFEE7302.toInt())

    val crosspostIconTint: Int
        get() = color(Keys.CROSSPOST_ICON_TINT, 0xFFFF1868.toInt(), 0xFFFF1868.toInt(), 0xFFFF1868.toInt())

    val upvoteRatioIconTint: Int
        get() = color(Keys.UPVOTE_RATIO_ICON_TINT, 0xFF0256EE.toInt(), 0xFF0256EE.toInt(), 0xFF0256EE.toInt())

    val stickiedPostIconTint: Int
        get() = color(Keys.STICKIED_POST_ICON_TINT, 0xFF002BF0.toInt(), 0xFF0336FF.toInt(), 0xFF0336FF.toInt())

    val noPreviewPostTypeIconTint: Int
        get() = color(Keys.NO_PREVIEW_POST_TYPE_ICON_TINT, 0xFF808080.toInt(), 0xFF808080.toInt(), 0xFF808080.toInt())

    val subscribed: Int
        get() = color(Keys.SUBSCRIBED, 0xFFFF1868.toInt(), 0xFFFF1868.toInt(), 0xFFFF1868.toInt())

    val unsubscribed: Int
        get() = color(Keys.UNSUBSCRIBED, 0xFF002BF0.toInt(), 0xFF0336FF.toInt(), 0xFF0336FF.toInt())

    val username: Int
        get() = color(Keys.USERNAME, 0xFF002BF0.toInt(), 0xFF1E88E5.toInt(), 0xFF1E88E5.toInt())

    val subreddit: Int
        get() = color(Keys.SUBREDDIT, 0xFFFF1868.toInt(), 0xFFFF1868.toInt(), 0xFFFF1868.toInt())

    val authorFlairTextColor: Int
        get() = color(Keys.AUTHOR_FLAIR_TEXT_COLOR, 0xFFEE02C4.toInt(), 0xFFEE02C4.toInt(), 0xFFEE02C4.toInt())

    val submitter: Int
        get() = color(Keys.SUBMITTER, 0xFFEE8A02.toInt(), 0xFFEE8A02.toInt(), 0xFFEE8A02.toInt())

    val moderator: Int
        get() = color(Keys.MODERATOR, 0xFF00BA81.toInt(), 0xFF00BA81.toInt(), 0xFF00BA81.toInt())

    val currentUser: Int
        get() = color(Keys.CURRENT_USER, 0xFF00D5EA.toInt(), 0xFF00D5EA.toInt(), 0xFF00D5EA.toInt())

    val singleCommentThreadBackgroundColor: Int
        get() = color(Keys.SINGLE_COMMENT_THREAD_BACKGROUND_COLOR, 0xFFB3E5F9.toInt(), 0xFF123E77.toInt(), 0xFF123E77.toInt())

    val unreadMessageBackgroundColor: Int
        get() = color(Keys.UNREAD_MESSAGE_BACKGROUND_COLOR, 0xFFB3E5F9.toInt(), 0xFF123E77.toInt(), 0xFF123E77.toInt())

    val dividerColor: Int
        get() = color(Keys.DIVIDER_COLOR, 0xFFE0E0E0.toInt(), 0xFF69666C.toInt(), 0xFF69666C.toInt())

    val noPreviewPostTypeBackgroundColor: Int
        get() = color(Keys.NO_PREVIEW_POST_TYPE_BACKGROUND_COLOR, 0xFFE0E0E0.toInt(), 0xFF424242.toInt(), 0xFF424242.toInt())

    val voteAndReplyUnavailableButtonColor: Int
        get() = color(Keys.VOTE_AND_REPLY_UNAVAILABLE_BUTTON_COLOR, 0xFFF0F0F0.toInt(), 0xFF3C3C3C.toInt(), 0xFF3C3C3C.toInt())

    val commentVerticalBarColor1: Int
        get() = color(Keys.COMMENT_VERTICAL_BAR_COLOR_1, 0xFF0336FF.toInt(), 0xFF0336FF.toInt(), 0xFF0336FF.toInt())

    val commentVerticalBarColor2: Int
        get() = color(Keys.COMMENT_VERTICAL_BAR_COLOR_2, 0xFFEE02BE.toInt(), 0xFFC300B3.toInt(), 0xFFC300B3.toInt())

    val commentVerticalBarColor3: Int
        get() = color(Keys.COMMENT_VERTICAL_BAR_COLOR_3, 0xFF02DFEE.toInt(), 0xFF00B8DA.toInt(), 0xFF00B8DA.toInt())

    val commentVerticalBarColor4: Int
        get() = color(Keys.COMMENT_VERTICAL_BAR_COLOR_4, 0xFFEED502.toInt(), 0xFFEDCA00.toInt(), 0xFFEDCA00.toInt())

    val commentVerticalBarColor5: Int
        get() = color(Keys.COMMENT_VERTICAL_BAR_COLOR_5, 0xFFEE0220.toInt(), 0xFFEE0219.toInt(), 0xFFEE0219.toInt())

    val commentVerticalBarColor6: Int
        get() = color(Keys.COMMENT_VERTICAL_BAR_COLOR_6, 0xFF02EE6E.toInt(), 0xFF00B925.toInt(), 0xFF00B925.toInt())

    val commentVerticalBarColor7: Int
        get() = color(Keys.COMMENT_VERTICAL_BAR_COLOR_7, 0xFFEE4602.toInt(), 0xFFEE4602.toInt(), 0xFFEE4602.toInt())

    @get:JvmName("getFABIconColor")
    val fabIconColor: Int
        get() = color(Keys.FAB_ICON_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val chipTextColor: Int
        get() = color(Keys.CHIP_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val linkColor: Int
        get() = color(Keys.LINK_COLOR, 0xFFFF1868.toInt(), 0xFFFF1868.toInt(), 0xFFFF1868.toInt())

    @JvmName("readLinkColor")
    fun getLinkColor(): Int = linkColor

    val receivedMessageTextColor: Int
        get() = color(Keys.RECEIVED_MESSAGE_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val sentMessageTextColor: Int
        get() = color(Keys.SENT_MESSAGE_TEXT_COLOR, 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt(), 0xFFFFFFFF.toInt())

    val receivedMessageBackgroundColor: Int
        get() = color(Keys.RECEIVED_MESSAGE_BACKROUND_COLOR, 0xFF4185F4.toInt(), 0xFF4185F4.toInt(), 0xFF4185F4.toInt())

    val sentMessageBackgroundColor: Int
        get() = color(Keys.SENT_MESSAGE_BACKGROUND_COLOR, 0xFF31BF7D.toInt(), 0xFF31BF7D.toInt(), 0xFF31BF7D.toInt())

    val sendMessageIconColor: Int
        get() = color(Keys.SEND_MESSAGE_ICON_COLOR, 0xFF4185F4.toInt(), 0xFF4185F4.toInt(), 0xFF4185F4.toInt())

    val fullyCollapsedCommentBackgroundColor: Int
        get() = color(Keys.FULLY_COLLAPSED_COMMENT_BACKGROUND_COLOR, 0xFF8EDFBA.toInt(), 0xFF21C561.toInt(), 0xFF21C561.toInt())

    val navBarColor: Int
        get() = color(Keys.NAV_BAR_COLOR, 0xFFFFFFFF.toInt(), 0xFF121212.toInt(), 0xFF000000.toInt())

    val isLightStatusBar: Boolean
        get() = preferences.getBoolean(Keys.LIGHT_STATUS_BAR, false)

    val isLightNavBar: Boolean
        get() = preferences.getBoolean(Keys.LIGHT_NAV_BAR, themeType == Keys.LIGHT)

    val isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface: Boolean
        get() = preferences.getBoolean(Keys.CHANGE_STATUS_BAR_ICON_COLOR_AFTER_TOOLBAR_COLLAPSED_IN_IMMERSIVE_INTERFACE, themeType == Keys.LIGHT)

    companion object {
        @JvmStatic
        fun getPredefinedCustomTheme(context: Context, name: String): CustomTheme = when (name) {
            context.getString(R.string.theme_name_solarized_amoled) -> getSolarizedAmoled(context)
            context.getString(R.string.theme_name_indigo_dark) -> getIndigoDark(context)
            context.getString(R.string.theme_name_indigo_amoled) -> getIndigoAmoled(context)
            context.getString(R.string.theme_name_white) -> getWhite(context)
            context.getString(R.string.theme_name_white_dark) -> getWhiteDark(context)
            context.getString(R.string.theme_name_white_amoled) -> getWhiteAmoled(context)
            context.getString(R.string.theme_name_red) -> getRed(context)
            context.getString(R.string.theme_name_red_dark) -> getRedDark(context)
            context.getString(R.string.theme_name_red_amoled) -> getRedAmoled(context)
            context.getString(R.string.theme_name_dracula) -> getDracula(context)
            context.getString(R.string.theme_name_calm_pastel) -> getCalmPastel(context)
            else -> getIndigo(context)
        }

        @JvmStatic
        fun getPredefinedThemes(context: Context): ArrayList<CustomTheme> = arrayListOf(
            getSolarizedAmoled(context),
            getIndigo(context),
            getIndigoDark(context),
            getIndigoAmoled(context),
            getWhite(context),
            getWhiteDark(context),
            getWhiteAmoled(context),
            getRed(context),
            getRedDark(context),
            getRedAmoled(context),
            getDracula(context),
            getCalmPastel(context),
        )

        @JvmStatic
        fun getSolarizedAmoled(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_solarized_amoled)).apply {
                isAmoledTheme = true
                isDarkTheme = false
                isLightTheme = false
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
                isLightNavBar = false
                isLightStatusBar = false
                archivedTint = 0xFFD33682.toInt()
                authorFlairTextColor = 0xFFD33682.toInt()
                backgroundColor = 0xFF000000.toInt()
                bottomAppBarBackgroundColor = 0xFF000000.toInt()
                bottomAppBarIconColor = 0xFFE4E4E4.toInt()
                buttonTextColor = 0xFFE4E4E4.toInt()
                cardViewBackgroundColor = 0xFF000000.toInt()
                chipTextColor = 0xFFE4E4E4.toInt()
                circularProgressBarBackground = 0xFF000000.toInt()
                colorAccent = 0xFFCB4B16.toInt()
                colorPrimary = 0xFF070000.toInt()
                colorPrimaryDark = 0xFF000000.toInt()
                colorPrimaryLightTheme = 0xFF268BD2.toInt()
                commentBackgroundColor = 0xFF000000.toInt()
                commentColor = 0xFFE4E4E4.toInt()
                commentIconAndInfoColor = 0xFF586E75.toInt()
                commentVerticalBarColor1 = 0xFF268BD2.toInt()
                commentVerticalBarColor2 = 0xFFD33682.toInt()
                commentVerticalBarColor3 = 0xFF2AA198.toInt()
                commentVerticalBarColor4 = 0xFFEDCA00.toInt()
                commentVerticalBarColor5 = 0xFFDC322F.toInt()
                commentVerticalBarColor6 = 0xFF5F8700.toInt()
                commentVerticalBarColor7 = 0xFFCB4B16.toInt()
                crosspostIconTint = 0xFFCB4B16.toInt()
                currentUser = 0xFF00D5EA.toInt()
                dividerColor = 0xFF1C1C1C.toInt()
                downvoted = 0xFF268BD2.toInt()
                fabIconColor = 0xFFE4E4E4.toInt()
                filledCardViewBackgroundColor = 0xFF000000.toInt()
                flairBackgroundColor = 0xFF2AA198.toInt()
                flairTextColor = 0xFFE4E4E4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF000000.toInt()
                linkColor = 0xFFCB4B16.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                mediaIndicatorBackgroundColor = 0xFFE4E4E4.toInt()
                mediaIndicatorIconColor = 0xFF000000.toInt()
                moderator = 0xFF00BA81.toInt()
                navBarColor = 0xFF000000.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF424242.toInt()
                noPreviewPostTypeIconTint = 0xFF808080.toInt()
                nsfwBackgroundColor = 0xFFCB4B16.toInt()
                nsfwTextColor = 0xFFE4E4E4.toInt()
                postContentColor = 0xFFE4E4E4.toInt()
                postIconAndInfoColor = 0xFF586E75.toInt()
                postTitleColor = 0xFFE4E4E4.toInt()
                postTypeBackgroundColor = 0xFF268BD2.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFE4E4E4.toInt()
                primaryIconColor = 0xFFE4E4E4.toInt()
                primaryTextColor = 0xFFE4E4E4.toInt()
                readPostCardViewBackgroundColor = 0xFF000000.toInt()
                readPostContentColor = 0xFF979797.toInt()
                readPostFilledCardViewBackgroundColor = 0xFF000000.toInt()
                readPostTitleColor = 0xFF979797.toInt()
                receivedMessageBackgroundColor = 0xFF268BD2.toInt()
                receivedMessageTextColor = 0xFFE4E4E4.toInt()
                secondaryTextColor = 0xFF93A1A1.toInt()
                sendMessageIconColor = 0xFF268BD2.toInt()
                sentMessageBackgroundColor = 0xFF2AA198.toInt()
                sentMessageTextColor = 0xFFE4E4E4.toInt()
                singleCommentThreadBackgroundColor = 0xFF123E77.toInt()
                spoilerBackgroundColor = 0xFFD33682.toInt()
                spoilerTextColor = 0xFFE4E4E4.toInt()
                stickiedPostIconTint = 0xFF268BD2.toInt()
                submitter = 0xFFEE8A02.toInt()
                subreddit = 0xFFCB4B16.toInt()
                subscribed = 0xFFCB4B16.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF000000.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFE4E4E4.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFE4E4E4.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFE4E4E4.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFE4E4E4.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFE4E4E4.toInt()
                toolbarSecondaryTextColor = 0xFFE4E4E4.toInt()
                unreadMessageBackgroundColor = 0xFF123E77.toInt()
                unsubscribed = 0xFF93A1A1.toInt()
                upvoted = 0xFFCB4B16.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                username = 0xFF1E88E5.toInt()
                voteAndReplyUnavailableButtonColor = 0xFF3C3C3C.toInt()
            }

        @JvmStatic
        fun getIndigo(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_indigo)).apply {
                isLightTheme = true
                isDarkTheme = false
                isAmoledTheme = false
                colorPrimary = 0xFF0336FF.toInt()
                colorPrimaryDark = 0xFF002BF0.toInt()
                colorAccent = 0xFFFF1868.toInt()
                colorPrimaryLightTheme = 0xFF0336FF.toInt()
                primaryTextColor = 0xFF000000.toInt()
                secondaryTextColor = 0x8A000000.toInt()
                postTitleColor = 0xFF000000.toInt()
                postContentColor = 0x8A000000.toInt()
                readPostTitleColor = 0xFF9D9D9D.toInt()
                readPostContentColor = 0xFF9D9D9D.toInt()
                commentColor = 0xFF000000.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFFFFFFFF.toInt()
                cardViewBackgroundColor = 0xFFFFFFFF.toInt()
                readPostCardViewBackgroundColor = 0xFFF5F5F5.toInt()
                filledCardViewBackgroundColor = 0xFFE6F4FF.toInt()
                readPostFilledCardViewBackgroundColor = 0xFFF5F5F5.toInt()
                commentBackgroundColor = 0xFFFFFFFF.toInt()
                bottomAppBarBackgroundColor = 0xFFFFFFFF.toInt()
                primaryIconColor = 0xFF000000.toInt()
                bottomAppBarIconColor = 0xFF000000.toInt()
                postIconAndInfoColor = 0x8A000000.toInt()
                commentIconAndInfoColor = 0x8A000000.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFFFFFFFF.toInt()
                mediaIndicatorIconColor = 0xFFFFFFFF.toInt()
                mediaIndicatorBackgroundColor = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFF0336FF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFF0336FF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF0336FF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF002BF0.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF002BF0.toInt()
                noPreviewPostTypeIconTint = 0xFF808080.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF002BF0.toInt()
                username = 0xFF002BF0.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFFB3E5F9.toInt()
                unreadMessageBackgroundColor = 0xFFB3E5F9.toInt()
                dividerColor = 0xFFE0E0E0.toInt()
                noPreviewPostTypeBackgroundColor = 0xFFE0E0E0.toInt()
                voteAndReplyUnavailableButtonColor = 0xFFF0F0F0.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFEE02BE.toInt()
                commentVerticalBarColor3 = 0xFF02DFEE.toInt()
                commentVerticalBarColor4 = 0xFFEED502.toInt()
                commentVerticalBarColor5 = 0xFFEE0220.toInt()
                commentVerticalBarColor6 = 0xFF02EE6E.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFFFFFFFF.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF8EDFBA.toInt()
                navBarColor = 0xFFFFFFFF.toInt()
                isLightStatusBar = false
                isLightNavBar = true
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = true
            }

        @JvmStatic
        fun getIndigoDark(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_indigo_dark)).apply {
                isLightTheme = false
                isDarkTheme = true
                isAmoledTheme = false
                colorPrimary = 0xFF242424.toInt()
                colorPrimaryDark = 0xFF121212.toInt()
                colorAccent = 0xFFFF1868.toInt()
                colorPrimaryLightTheme = 0xFF0336FF.toInt()
                primaryTextColor = 0xFFFFFFFF.toInt()
                secondaryTextColor = 0xB3FFFFFF.toInt()
                postTitleColor = 0xFFFFFFFF.toInt()
                postContentColor = 0xB3FFFFFF.toInt()
                readPostTitleColor = 0xFF979797.toInt()
                readPostContentColor = 0xFF979797.toInt()
                commentColor = 0xFFFFFFFF.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFF121212.toInt()
                cardViewBackgroundColor = 0xFF242424.toInt()
                readPostCardViewBackgroundColor = 0xFF101010.toInt()
                filledCardViewBackgroundColor = 0xFF242424.toInt()
                readPostFilledCardViewBackgroundColor = 0xFF101010.toInt()
                commentBackgroundColor = 0xFF242424.toInt()
                bottomAppBarBackgroundColor = 0xFF121212.toInt()
                primaryIconColor = 0xFFFFFFFF.toInt()
                bottomAppBarIconColor = 0xFFFFFFFF.toInt()
                postIconAndInfoColor = 0xB3FFFFFF.toInt()
                commentIconAndInfoColor = 0xB3FFFFFF.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFF242424.toInt()
                mediaIndicatorIconColor = 0xFF000000.toInt()
                mediaIndicatorBackgroundColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFF242424.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF242424.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF0336FF.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF0336FF.toInt()
                noPreviewPostTypeIconTint = 0xFF808080.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF0336FF.toInt()
                username = 0xFF1E88E5.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFF123E77.toInt()
                unreadMessageBackgroundColor = 0xFF123E77.toInt()
                dividerColor = 0xFF69666C.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF424242.toInt()
                voteAndReplyUnavailableButtonColor = 0xFF3C3C3C.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFC300B3.toInt()
                commentVerticalBarColor3 = 0xFF00B8DA.toInt()
                commentVerticalBarColor4 = 0xFFEDCA00.toInt()
                commentVerticalBarColor5 = 0xFFEE0219.toInt()
                commentVerticalBarColor6 = 0xFF00B925.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFFFFFFFF.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF21C561.toInt()
                navBarColor = 0xFF121212.toInt()
                isLightStatusBar = false
                isLightNavBar = false
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }

        @JvmStatic
        fun getIndigoAmoled(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_indigo_amoled)).apply {
                isLightTheme = false
                isDarkTheme = false
                isAmoledTheme = true
                colorPrimary = 0xFF000000.toInt()
                colorPrimaryDark = 0xFF000000.toInt()
                colorAccent = 0xFFFF1868.toInt()
                colorPrimaryLightTheme = 0xFF0336FF.toInt()
                primaryTextColor = 0xFFFFFFFF.toInt()
                secondaryTextColor = 0xB3FFFFFF.toInt()
                postTitleColor = 0xFFFFFFFF.toInt()
                postContentColor = 0xB3FFFFFF.toInt()
                readPostTitleColor = 0xFF979797.toInt()
                readPostContentColor = 0xFF979797.toInt()
                commentColor = 0xFFFFFFFF.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFF000000.toInt()
                cardViewBackgroundColor = 0xFF000000.toInt()
                readPostCardViewBackgroundColor = 0xFF000000.toInt()
                filledCardViewBackgroundColor = 0xFF000000.toInt()
                readPostFilledCardViewBackgroundColor = 0xFF000000.toInt()
                commentBackgroundColor = 0xFF000000.toInt()
                bottomAppBarBackgroundColor = 0xFF000000.toInt()
                primaryIconColor = 0xFFFFFFFF.toInt()
                bottomAppBarIconColor = 0xFFFFFFFF.toInt()
                postIconAndInfoColor = 0xB3FFFFFF.toInt()
                commentIconAndInfoColor = 0xB3FFFFFF.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFF000000.toInt()
                mediaIndicatorIconColor = 0xFF000000.toInt()
                mediaIndicatorBackgroundColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF000000.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF0336FF.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF0336FF.toInt()
                noPreviewPostTypeIconTint = 0xFF808080.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF0336FF.toInt()
                username = 0xFF1E88E5.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFF123E77.toInt()
                unreadMessageBackgroundColor = 0xFF123E77.toInt()
                dividerColor = 0xFF69666C.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF424242.toInt()
                voteAndReplyUnavailableButtonColor = 0xFF3C3C3C.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFC300B3.toInt()
                commentVerticalBarColor3 = 0xFF00B8DA.toInt()
                commentVerticalBarColor4 = 0xFFEDCA00.toInt()
                commentVerticalBarColor5 = 0xFFEE0219.toInt()
                commentVerticalBarColor6 = 0xFF00B925.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFFFFFFFF.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF21C561.toInt()
                navBarColor = 0xFF000000.toInt()
                isLightStatusBar = false
                isLightNavBar = false
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }

        private fun getWhite(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_white)).apply {
                isLightTheme = true
                isDarkTheme = false
                isAmoledTheme = false
                colorPrimary = 0xFFFFFFFF.toInt()
                colorPrimaryDark = 0xFFFFFFFF.toInt()
                colorAccent = 0xFF000000.toInt()
                colorPrimaryLightTheme = 0xFF000000.toInt()
                primaryTextColor = 0xFF000000.toInt()
                secondaryTextColor = 0x8A000000.toInt()
                postTitleColor = 0xFF000000.toInt()
                postContentColor = 0x8A000000.toInt()
                readPostTitleColor = 0xFF9D9D9D.toInt()
                readPostContentColor = 0xFF9D9D9D.toInt()
                commentColor = 0xFF000000.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFFFFFFFF.toInt()
                cardViewBackgroundColor = 0xFFFFFFFF.toInt()
                readPostCardViewBackgroundColor = 0xFFF5F5F5.toInt()
                filledCardViewBackgroundColor = 0xFFE6F4FF.toInt()
                readPostFilledCardViewBackgroundColor = 0xFFF5F5F5.toInt()
                commentBackgroundColor = 0xFFFFFFFF.toInt()
                bottomAppBarBackgroundColor = 0xFFFFFFFF.toInt()
                primaryIconColor = 0xFF000000.toInt()
                bottomAppBarIconColor = 0xFF000000.toInt()
                postIconAndInfoColor = 0xFF3C4043.toInt()
                commentIconAndInfoColor = 0xFF3C4043.toInt()
                toolbarPrimaryTextAndIconColor = 0xFF3C4043.toInt()
                toolbarSecondaryTextColor = 0xFF3C4043.toInt()
                circularProgressBarBackground = 0xFFFFFFFF.toInt()
                mediaIndicatorIconColor = 0xFFFFFFFF.toInt()
                mediaIndicatorBackgroundColor = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFF3C4043.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFF3C4043.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFF3C4043.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFF3C4043.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF002BF0.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF002BF0.toInt()
                noPreviewPostTypeIconTint = 0xFFFFFFFF.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF002BF0.toInt()
                username = 0xFF002BF0.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFFB3E5F9.toInt()
                unreadMessageBackgroundColor = 0xFFB3E5F9.toInt()
                dividerColor = 0xFFE0E0E0.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF000000.toInt()
                voteAndReplyUnavailableButtonColor = 0xFFF0F0F0.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFEE02BE.toInt()
                commentVerticalBarColor3 = 0xFF02DFEE.toInt()
                commentVerticalBarColor4 = 0xFFEED502.toInt()
                commentVerticalBarColor5 = 0xFFEE0220.toInt()
                commentVerticalBarColor6 = 0xFF02EE6E.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFFFFFFFF.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF8EDFBA.toInt()
                navBarColor = 0xFFFFFFFF.toInt()
                isLightStatusBar = true
                isLightNavBar = true
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }

        private fun getWhiteDark(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_white_dark)).apply {
                isLightTheme = false
                isDarkTheme = true
                isAmoledTheme = false
                colorPrimary = 0xFF242424.toInt()
                colorPrimaryDark = 0xFF121212.toInt()
                colorAccent = 0xFFFFFFFF.toInt()
                colorPrimaryLightTheme = 0xFF121212.toInt()
                primaryTextColor = 0xFFFFFFFF.toInt()
                secondaryTextColor = 0xB3FFFFFF.toInt()
                postTitleColor = 0xFFFFFFFF.toInt()
                postContentColor = 0xB3FFFFFF.toInt()
                readPostTitleColor = 0xFF979797.toInt()
                readPostContentColor = 0xFF979797.toInt()
                commentColor = 0xFFFFFFFF.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFF121212.toInt()
                cardViewBackgroundColor = 0xFF242424.toInt()
                readPostCardViewBackgroundColor = 0xFF101010.toInt()
                filledCardViewBackgroundColor = 0xFF242424.toInt()
                readPostFilledCardViewBackgroundColor = 0xFF101010.toInt()
                commentBackgroundColor = 0xFF242424.toInt()
                bottomAppBarBackgroundColor = 0xFF121212.toInt()
                primaryIconColor = 0xFFFFFFFF.toInt()
                bottomAppBarIconColor = 0xFFFFFFFF.toInt()
                postIconAndInfoColor = 0xB3FFFFFF.toInt()
                commentIconAndInfoColor = 0xB3FFFFFF.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFF242424.toInt()
                mediaIndicatorIconColor = 0xFF000000.toInt()
                mediaIndicatorBackgroundColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFF242424.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF242424.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF0336FF.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF0336FF.toInt()
                noPreviewPostTypeIconTint = 0xFFFFFFFF.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF0336FF.toInt()
                username = 0xFF1E88E5.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFF123E77.toInt()
                unreadMessageBackgroundColor = 0xFF123E77.toInt()
                dividerColor = 0xFF69666C.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF000000.toInt()
                voteAndReplyUnavailableButtonColor = 0xFF3C3C3C.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFC300B3.toInt()
                commentVerticalBarColor3 = 0xFF00B8DA.toInt()
                commentVerticalBarColor4 = 0xFFEDCA00.toInt()
                commentVerticalBarColor5 = 0xFFEE0219.toInt()
                commentVerticalBarColor6 = 0xFF00B925.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFF000000.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF21C561.toInt()
                navBarColor = 0xFF121212.toInt()
                isLightStatusBar = false
                isLightNavBar = false
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }

        private fun getWhiteAmoled(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_white_amoled)).apply {
                isLightTheme = false
                isDarkTheme = false
                isAmoledTheme = true
                colorPrimary = 0xFF000000.toInt()
                colorPrimaryDark = 0xFF000000.toInt()
                colorAccent = 0xFFFFFFFF.toInt()
                colorPrimaryLightTheme = 0xFF000000.toInt()
                primaryTextColor = 0xFFFFFFFF.toInt()
                secondaryTextColor = 0xB3FFFFFF.toInt()
                postTitleColor = 0xFFFFFFFF.toInt()
                postContentColor = 0xB3FFFFFF.toInt()
                readPostTitleColor = 0xFF979797.toInt()
                readPostContentColor = 0xFF979797.toInt()
                commentColor = 0xFFFFFFFF.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFF000000.toInt()
                cardViewBackgroundColor = 0xFF000000.toInt()
                readPostCardViewBackgroundColor = 0xFF000000.toInt()
                filledCardViewBackgroundColor = 0xFF000000.toInt()
                readPostFilledCardViewBackgroundColor = 0xFF000000.toInt()
                commentBackgroundColor = 0xFF000000.toInt()
                bottomAppBarBackgroundColor = 0xFF000000.toInt()
                primaryIconColor = 0xFFFFFFFF.toInt()
                bottomAppBarIconColor = 0xFFFFFFFF.toInt()
                postIconAndInfoColor = 0xB3FFFFFF.toInt()
                commentIconAndInfoColor = 0xB3FFFFFF.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFF000000.toInt()
                mediaIndicatorIconColor = 0xFF000000.toInt()
                mediaIndicatorBackgroundColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF000000.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF0336FF.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF0336FF.toInt()
                noPreviewPostTypeIconTint = 0xFFFFFFFF.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF0336FF.toInt()
                username = 0xFF1E88E5.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFF123E77.toInt()
                unreadMessageBackgroundColor = 0xFF123E77.toInt()
                dividerColor = 0xFF69666C.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF000000.toInt()
                voteAndReplyUnavailableButtonColor = 0xFF3C3C3C.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFC300B3.toInt()
                commentVerticalBarColor3 = 0xFF00B8DA.toInt()
                commentVerticalBarColor4 = 0xFFEDCA00.toInt()
                commentVerticalBarColor5 = 0xFFEE0219.toInt()
                commentVerticalBarColor6 = 0xFF00B925.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFF000000.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF21C561.toInt()
                navBarColor = 0xFF000000.toInt()
                isLightStatusBar = false
                isLightNavBar = false
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }

        private fun getRed(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_red)).apply {
                isLightTheme = true
                isDarkTheme = false
                isAmoledTheme = false
                colorPrimary = 0xFFEE0270.toInt()
                colorPrimaryDark = 0xFFC60466.toInt()
                colorAccent = 0xFF02EE80.toInt()
                colorPrimaryLightTheme = 0xFFEE0270.toInt()
                primaryTextColor = 0xFF000000.toInt()
                secondaryTextColor = 0x8A000000.toInt()
                postTitleColor = 0xFF000000.toInt()
                postContentColor = 0x8A000000.toInt()
                readPostTitleColor = 0xFF9D9D9D.toInt()
                readPostContentColor = 0xFF9D9D9D.toInt()
                commentColor = 0xFF000000.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFFFFFFFF.toInt()
                cardViewBackgroundColor = 0xFFFFFFFF.toInt()
                readPostCardViewBackgroundColor = 0xFFF5F5F5.toInt()
                filledCardViewBackgroundColor = 0xFFFFE9F3.toInt()
                readPostFilledCardViewBackgroundColor = 0xFFF5F5F5.toInt()
                commentBackgroundColor = 0xFFFFFFFF.toInt()
                bottomAppBarBackgroundColor = 0xFFFFFFFF.toInt()
                primaryIconColor = 0xFF000000.toInt()
                bottomAppBarIconColor = 0xFF000000.toInt()
                postIconAndInfoColor = 0x8A000000.toInt()
                commentIconAndInfoColor = 0x8A000000.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFFFFFFFF.toInt()
                mediaIndicatorIconColor = 0xFFFFFFFF.toInt()
                mediaIndicatorBackgroundColor = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFEE0270.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFEE0270.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFFEE0270.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF002BF0.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF002BF0.toInt()
                noPreviewPostTypeIconTint = 0xFF808080.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF002BF0.toInt()
                username = 0xFF002BF0.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFFB3E5F9.toInt()
                unreadMessageBackgroundColor = 0xFFB3E5F9.toInt()
                dividerColor = 0xFFE0E0E0.toInt()
                noPreviewPostTypeBackgroundColor = 0xFFE0E0E0.toInt()
                voteAndReplyUnavailableButtonColor = 0xFFF0F0F0.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFEE02BE.toInt()
                commentVerticalBarColor3 = 0xFF02DFEE.toInt()
                commentVerticalBarColor4 = 0xFFEED502.toInt()
                commentVerticalBarColor5 = 0xFFEE0220.toInt()
                commentVerticalBarColor6 = 0xFF02EE6E.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFFFFFFFF.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF8EDFBA.toInt()
                navBarColor = 0xFFFFFFFF.toInt()
                isLightStatusBar = false
                isLightNavBar = true
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = true
            }

        private fun getRedDark(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_red_dark)).apply {
                isLightTheme = false
                isDarkTheme = true
                isAmoledTheme = false
                colorPrimary = 0xFF242424.toInt()
                colorPrimaryDark = 0xFF121212.toInt()
                colorAccent = 0xFF02EE80.toInt()
                colorPrimaryLightTheme = 0xFFEE0270.toInt()
                primaryTextColor = 0xFFFFFFFF.toInt()
                secondaryTextColor = 0xB3FFFFFF.toInt()
                postTitleColor = 0xFFFFFFFF.toInt()
                postContentColor = 0xB3FFFFFF.toInt()
                readPostTitleColor = 0xFF979797.toInt()
                readPostContentColor = 0xFF979797.toInt()
                commentColor = 0xFFFFFFFF.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFF121212.toInt()
                cardViewBackgroundColor = 0xFF242424.toInt()
                readPostCardViewBackgroundColor = 0xFF101010.toInt()
                filledCardViewBackgroundColor = 0xFF242424.toInt()
                readPostFilledCardViewBackgroundColor = 0xFF101010.toInt()
                commentBackgroundColor = 0xFF242424.toInt()
                bottomAppBarBackgroundColor = 0xFF121212.toInt()
                primaryIconColor = 0xFFFFFFFF.toInt()
                bottomAppBarIconColor = 0xFFFFFFFF.toInt()
                postIconAndInfoColor = 0xB3FFFFFF.toInt()
                commentIconAndInfoColor = 0xB3FFFFFF.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFF242424.toInt()
                mediaIndicatorIconColor = 0xFF000000.toInt()
                mediaIndicatorBackgroundColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFF242424.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF242424.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF0336FF.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF0336FF.toInt()
                noPreviewPostTypeIconTint = 0xFF808080.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF0336FF.toInt()
                username = 0xFF1E88E5.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFF123E77.toInt()
                unreadMessageBackgroundColor = 0xFF123E77.toInt()
                dividerColor = 0xFF69666C.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF424242.toInt()
                voteAndReplyUnavailableButtonColor = 0xFF3C3C3C.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFC300B3.toInt()
                commentVerticalBarColor3 = 0xFF00B8DA.toInt()
                commentVerticalBarColor4 = 0xFFEDCA00.toInt()
                commentVerticalBarColor5 = 0xFFEE0219.toInt()
                commentVerticalBarColor6 = 0xFF00B925.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFFFFFFFF.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF21C561.toInt()
                navBarColor = 0xFF121212.toInt()
                isLightStatusBar = false
                isLightNavBar = false
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }

        private fun getRedAmoled(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_red_amoled)).apply {
                isLightTheme = false
                isDarkTheme = false
                isAmoledTheme = true
                colorPrimary = 0xFF000000.toInt()
                colorPrimaryDark = 0xFF000000.toInt()
                colorAccent = 0xFF02EE80.toInt()
                colorPrimaryLightTheme = 0xFFEE0270.toInt()
                primaryTextColor = 0xFFFFFFFF.toInt()
                secondaryTextColor = 0xB3FFFFFF.toInt()
                postTitleColor = 0xFFFFFFFF.toInt()
                postContentColor = 0xB3FFFFFF.toInt()
                readPostTitleColor = 0xFF979797.toInt()
                readPostContentColor = 0xFF979797.toInt()
                commentColor = 0xFFFFFFFF.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFF000000.toInt()
                cardViewBackgroundColor = 0xFF000000.toInt()
                readPostCardViewBackgroundColor = 0xFF000000.toInt()
                filledCardViewBackgroundColor = 0xFF000000.toInt()
                readPostFilledCardViewBackgroundColor = 0xFF000000.toInt()
                commentBackgroundColor = 0xFF000000.toInt()
                bottomAppBarBackgroundColor = 0xFF000000.toInt()
                primaryIconColor = 0xFFFFFFFF.toInt()
                bottomAppBarIconColor = 0xFFFFFFFF.toInt()
                postIconAndInfoColor = 0xB3FFFFFF.toInt()
                commentIconAndInfoColor = 0xB3FFFFFF.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFF000000.toInt()
                mediaIndicatorIconColor = 0xFF000000.toInt()
                mediaIndicatorBackgroundColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF000000.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF0336FF.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF0336FF.toInt()
                noPreviewPostTypeIconTint = 0xFF808080.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF0336FF.toInt()
                username = 0xFF1E88E5.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFF123E77.toInt()
                unreadMessageBackgroundColor = 0xFF123E77.toInt()
                dividerColor = 0xFF69666C.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF424242.toInt()
                voteAndReplyUnavailableButtonColor = 0xFF3C3C3C.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFC300B3.toInt()
                commentVerticalBarColor3 = 0xFF00B8DA.toInt()
                commentVerticalBarColor4 = 0xFFEDCA00.toInt()
                commentVerticalBarColor5 = 0xFFEE0219.toInt()
                commentVerticalBarColor6 = 0xFF00B925.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFFFFFFFF.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF21C561.toInt()
                navBarColor = 0xFF000000.toInt()
                isLightStatusBar = false
                isLightNavBar = false
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }

        private fun getDracula(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_dracula)).apply {
                isLightTheme = true
                isDarkTheme = true
                isAmoledTheme = true
                colorPrimary = 0xFF393A59.toInt()
                colorPrimaryDark = 0xFF393A59.toInt()
                colorAccent = 0xFFF8F8F2.toInt()
                colorPrimaryLightTheme = 0xFF393A59.toInt()
                primaryTextColor = 0xFFFFFFFF.toInt()
                secondaryTextColor = 0xB3FFFFFF.toInt()
                postTitleColor = 0xFFFFFFFF.toInt()
                postContentColor = 0xB3FFFFFF.toInt()
                readPostTitleColor = 0xFF9D9D9D.toInt()
                readPostContentColor = 0xFF9D9D9D.toInt()
                commentColor = 0xFFFFFFFF.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFF282A36.toInt()
                cardViewBackgroundColor = 0xFF393A59.toInt()
                readPostCardViewBackgroundColor = 0xFF1C1F3D.toInt()
                filledCardViewBackgroundColor = 0xFF393A59.toInt()
                readPostFilledCardViewBackgroundColor = 0xFF1C1F3D.toInt()
                commentBackgroundColor = 0xFF393A59.toInt()
                bottomAppBarBackgroundColor = 0xFF393A59.toInt()
                primaryIconColor = 0xFFFFFFFF.toInt()
                bottomAppBarIconColor = 0xFFFFFFFF.toInt()
                postIconAndInfoColor = 0xFFFFFFFF.toInt()
                commentIconAndInfoColor = 0xFFFFFFFF.toInt()
                toolbarPrimaryTextAndIconColor = 0xFFFFFFFF.toInt()
                toolbarSecondaryTextColor = 0xFFFFFFFF.toInt()
                circularProgressBarBackground = 0xFF393A59.toInt()
                mediaIndicatorIconColor = 0xFFFFFFFF.toInt()
                mediaIndicatorBackgroundColor = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFF393A59.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFF393A59.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFFFFFFFF.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFFFFFFFF.toInt()
                upvoted = 0xFFFF008C.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF0336FF.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF02ABEE.toInt()
                noPreviewPostTypeIconTint = 0xFFFFFFFF.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF002BF0.toInt()
                username = 0xFF1E88E5.toInt()
                subreddit = 0xFFFF4B9C.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFF5F5B85.toInt()
                unreadMessageBackgroundColor = 0xFF5F5B85.toInt()
                dividerColor = 0xFF69666C.toInt()
                noPreviewPostTypeBackgroundColor = 0xFF6272A4.toInt()
                voteAndReplyUnavailableButtonColor = 0xFF777C82.toInt()
                commentVerticalBarColor1 = 0xFF8BE9FD.toInt()
                commentVerticalBarColor2 = 0xFF50FA7B.toInt()
                commentVerticalBarColor3 = 0xFFFFB86C.toInt()
                commentVerticalBarColor4 = 0xFFFF79C6.toInt()
                commentVerticalBarColor5 = 0xFFBD93F9.toInt()
                commentVerticalBarColor6 = 0xFFFF5555.toInt()
                commentVerticalBarColor7 = 0xFFF1FA8C.toInt()
                fabIconColor = 0xFF000000.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF21C561.toInt()
                navBarColor = 0xFF393A59.toInt()
                isLightStatusBar = false
                isLightNavBar = false
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }

        private fun getCalmPastel(context: Context): CustomTheme =
            CustomTheme(context.getString(R.string.theme_name_calm_pastel)).apply {
                isLightTheme = true
                isDarkTheme = false
                isAmoledTheme = false
                colorPrimary = 0xFFD48AE0.toInt()
                colorPrimaryDark = 0xFFD476E0.toInt()
                colorAccent = 0xFF775EFF.toInt()
                colorPrimaryLightTheme = 0xFFD48AE0.toInt()
                primaryTextColor = 0xFF000000.toInt()
                secondaryTextColor = 0x8A000000.toInt()
                postTitleColor = 0xFF000000.toInt()
                postContentColor = 0x8A000000.toInt()
                readPostTitleColor = 0xFF979797.toInt()
                readPostContentColor = 0xFF979797.toInt()
                commentColor = 0xFF000000.toInt()
                buttonTextColor = 0xFFFFFFFF.toInt()
                backgroundColor = 0xFFDAD0DE.toInt()
                cardViewBackgroundColor = 0xFFC0F0F4.toInt()
                readPostCardViewBackgroundColor = 0xFFD2E7EA.toInt()
                filledCardViewBackgroundColor = 0xFFC0F0F4.toInt()
                readPostFilledCardViewBackgroundColor = 0xFFD2E7EA.toInt()
                commentBackgroundColor = 0xFFC0F0F4.toInt()
                bottomAppBarBackgroundColor = 0xFFD48AE0.toInt()
                primaryIconColor = 0xFF000000.toInt()
                bottomAppBarIconColor = 0xFF000000.toInt()
                postIconAndInfoColor = 0xFF000000.toInt()
                commentIconAndInfoColor = 0xFF000000.toInt()
                toolbarPrimaryTextAndIconColor = 0xFF3C4043.toInt()
                toolbarSecondaryTextColor = 0xFF3C4043.toInt()
                circularProgressBarBackground = 0xFFD48AE0.toInt()
                mediaIndicatorIconColor = 0xFFFFFFFF.toInt()
                mediaIndicatorBackgroundColor = 0xFF000000.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabBackground = 0xFFFFFFFF.toInt()
                tabLayoutWithExpandedCollapsingToolbarTextColor = 0xFFD48AE0.toInt()
                tabLayoutWithExpandedCollapsingToolbarTabIndicator = 0xFFD48AE0.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabBackground = 0xFFD48AE0.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTextColor = 0xFF3C4043.toInt()
                tabLayoutWithCollapsedCollapsingToolbarTabIndicator = 0xFF3C4043.toInt()
                upvoted = 0xFFFF1868.toInt()
                downvoted = 0xFF007DDE.toInt()
                postTypeBackgroundColor = 0xFF002BF0.toInt()
                textTypeBackgroundColor = 0xFF6A737D.toInt()
                imageTypeBackgroundColor = 0xFF2EA44F.toInt()
                linkTypeBackgroundColor = 0xFF0969DA.toInt()
                videoTypeBackgroundColor = 0xFFCF222E.toInt()
                gifTypeBackgroundColor = 0xFFBF3989.toInt()
                galleryTypeBackgroundColor = 0xFF8250DF.toInt()
                postTypeTextColor = 0xFFFFFFFF.toInt()
                spoilerBackgroundColor = 0xFFEE02EB.toInt()
                spoilerTextColor = 0xFFFFFFFF.toInt()
                nsfwBackgroundColor = 0xFFFF1868.toInt()
                nsfwTextColor = 0xFFFFFFFF.toInt()
                flairBackgroundColor = 0xFF00AA8C.toInt()
                flairTextColor = 0xFFFFFFFF.toInt()
                archivedTint = 0xFFB4009F.toInt()
                lockedIconTint = 0xFFEE7302.toInt()
                crosspostIconTint = 0xFFFF1868.toInt()
                upvoteRatioIconTint = 0xFF0256EE.toInt()
                stickiedPostIconTint = 0xFF002BF0.toInt()
                noPreviewPostTypeIconTint = 0xFF808080.toInt()
                subscribed = 0xFFFF1868.toInt()
                unsubscribed = 0xFF002BF0.toInt()
                username = 0xFF002BF0.toInt()
                subreddit = 0xFFFF1868.toInt()
                authorFlairTextColor = 0xFFEE02C4.toInt()
                submitter = 0xFFEE8A02.toInt()
                moderator = 0xFF00BA81.toInt()
                currentUser = 0xFF00D5EA.toInt()
                singleCommentThreadBackgroundColor = 0xFF25D5E5.toInt()
                unreadMessageBackgroundColor = 0xFF25D5E5.toInt()
                dividerColor = 0xFFE0E0E0.toInt()
                noPreviewPostTypeBackgroundColor = 0xFFE0E0E0.toInt()
                voteAndReplyUnavailableButtonColor = 0xFFF0F0F0.toInt()
                commentVerticalBarColor1 = 0xFF0336FF.toInt()
                commentVerticalBarColor2 = 0xFFEE02BE.toInt()
                commentVerticalBarColor3 = 0xFF02DFEE.toInt()
                commentVerticalBarColor4 = 0xFFEED502.toInt()
                commentVerticalBarColor5 = 0xFFEE0220.toInt()
                commentVerticalBarColor6 = 0xFF02EE6E.toInt()
                commentVerticalBarColor7 = 0xFFEE4602.toInt()
                fabIconColor = 0xFF000000.toInt()
                chipTextColor = 0xFFFFFFFF.toInt()
                linkColor = 0xFFFF1868.toInt()
                receivedMessageTextColor = 0xFFFFFFFF.toInt()
                sentMessageTextColor = 0xFFFFFFFF.toInt()
                receivedMessageBackgroundColor = 0xFF4185F4.toInt()
                sentMessageBackgroundColor = 0xFF31BF7D.toInt()
                sendMessageIconColor = 0xFF4185F4.toInt()
                fullyCollapsedCommentBackgroundColor = 0xFF8EDFBA.toInt()
                navBarColor = 0xFFD48AE0.toInt()
                isLightStatusBar = true
                isLightNavBar = true
                isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface = false
            }
    }
}
