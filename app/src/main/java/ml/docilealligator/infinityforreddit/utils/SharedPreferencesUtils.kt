package ml.docilealligator.infinityforreddit.utils

import android.content.SharedPreferences
import android.view.Display

/** Created by alex on 2/23/18. */
object SharedPreferencesUtils {
    const val API_MONITORING_ENABLED = "api_monitoring_enabled"
    const val API_STATISTICS = "api_statistics"
    const val ENABLE_NOTIFICATION_KEY = "enable_notification"
    const val NOTIFICATION_INTERVAL_KEY = "notificaiton_interval"
    const val LAZY_MODE_INTERVAL_KEY = "lazy_mode_interval"
    const val SHADOWBOX_HIDE_TEXT_AND_PREVIEWLESS_POSTS =
        "shadowbox_hide_text_and_previewless_posts"
    const val THEME_KEY = "theme"
    // Values of THEME_KEY, matching R.array.settings_theme_values.
    const val THEME_LIGHT = "0"
    const val THEME_DARK = "1"
    const val THEME_FOLLOW_SYSTEM = "2"
    const val ICON_FOREGROUND_KEY = "icon_foreground"
    const val ICON_BACKGROUND_KEY = "icon_background"
    const val ERROR_IMAGE_KEY = "error_image"
    const val CROSSPOST_ICON_KEY = "crosspost_icon"
    const val THUMBTACK_ICON_KEY = "thumbtack_icon"
    const val BEST_ROCKET_ICON_KEY = "best_rocket_icon"
    const val MATERIAL_ICONS_KEY = "material_icons"
    const val OPEN_SOURCE_KEY = "open_source"
    const val RATE_KEY = "rate"
    const val EMAIL_KEY = "email"
    const val REDDIT_ACCOUNT_KEY = "reddit_account"
    const val SUBREDDIT_KEY = "subreddit"
    const val SHARE_KEY = "share"
    const val PRIVACY_POLICY_KEY = "privacy_policy"
    const val VERSION_KEY = "version"
    const val CHECK_FOR_UPDATES = "check_for_updates"
    const val AUTO_CHECK_UPDATES = "auto_check_updates"
    const val INCLUDE_PRERELEASE_UPDATES = "include_prerelease_updates"
    const val LAST_AUTO_UPDATE_CHECK = "last_auto_update_check"
    const val SKIPPED_UPDATE_TAG = "skipped_update_tag"
    const val SCREEN_WIDTH_DP_KEY = "screen_width_dp"
    const val SMALLEST_SCREEN_WIDTH_DP_KEY = "smallest_screen_width_dp"
    const val IS_TABLET_KEY = "is_tablet"
    const val FONT_SIZE_KEY = "font_size"
    const val TITLE_FONT_SIZE_KEY = "title_font_size"
    const val CONTENT_FONT_SIZE_KEY = "content_font_size"
    const val FONT_FAMILY_KEY = "font_family"
    const val TITLE_FONT_FAMILY_KEY = "title_font_family"
    const val CONTENT_FONT_FAMILY_KEY = "content_font_family"
    const val AMOLED_DARK_KEY = "amoled_dark"
    const val IMMERSIVE_INTERFACE_ENTRY_KEY = "immersive_interface_entry"
    const val IMMERSIVE_INTERFACE_KEY = "immersive_interface"
    const val DISABLE_IMMERSIVE_INTERFACE_IN_LANDSCAPE_MODE =
        "disable_immersive_interface_in_landscape_mode"
    const val BOTTOM_APP_BAR_KEY = "bottom_app_bar"
    const val CENTER_TABS = "center_tabs"
    const val VOTE_BUTTONS_ON_THE_RIGHT_KEY = "vote_buttons_on_the_right"
    const val SHOW_AVATAR_ON_THE_RIGHT = "show_avatar_on_the_right"
    const val DEFAULT_SEARCH_RESULT_TAB = "default_search_result_tab"
    const val CUSTOM_FONT_FAMILY_KEY = "custom_font_family"
    const val CUSTOM_TITLE_FONT_FAMILY_KEY = "custom_title_font_family"
    const val CUSTOM_CONTENT_FONT_FAMILY_KEY = "custom_content_font_family"
    const val HIDE_FAB_IN_POST_FEED = "hide_fab_in_post_feed"
    const val FORCE_MAX_REFRESH_RATE_KEY = "force_max_refresh_rate"

    const val SORT_TYPE_SHARED_PREFERENCES_FILE = "ml.docilealligator.infinityforreddit.sort_type"
    const val SORT_TYPE_BEST_POST = "sort_type_best_post"
    const val SORT_TIME_BEST_POST = "sort_time_best_post"
    /**
     * Home's sort while browsing anonymously, which is a different feed ({@code
     * PostType.ANONYMOUS_FRONT_PAGE}) from the signed-in one and so remembers its own.
     *
     * It used to be stored as `SORT_TYPE_SUBREDDIT_POST_BASE + ANONYMOUS_ACCOUNT` -- anonymous
     * encoded as a subreddit named `"-"`. That stopped working when the account name gained a `.`,
     * since `AccountScope` splits a key on its last one.
     */
    const val SORT_TYPE_ANONYMOUS_FRONT_PAGE_POST = "sort_type_anonymous_front_page_post"
    const val SORT_TIME_ANONYMOUS_FRONT_PAGE_POST = "sort_time_anonymous_front_page_post"
    const val SORT_TYPE_SEARCH_POST = "sort_type_search_post"
    const val SORT_TIME_SEARCH_POST = "sort_time_search_post"
    const val SORT_TYPE_SUBREDDIT_POST_BASE = "sort_type_subreddit_post_"
    const val SORT_TIME_SUBREDDIT_POST_BASE = "sort_time_subreddit_post_"
    const val SORT_TYPE_MULTI_REDDIT_POST_BASE = "sort_type_multi_reddit_post_"
    const val SORT_TIME_MULTI_REDDIT_POST_BASE = "sort_time_multi_reddit_post_"
    const val SORT_TYPE_USER_POST_BASE = "sort_type_user_post_"
    const val SORT_TIME_USER_POST_BASE = "sort_time_user_post_"
    const val SORT_TYPE_USER_COMMENT = "sort_type_user_comment"
    const val SORT_TIME_USER_COMMENT = "sort_time_user_comment"
    const val SORT_TYPE_SEARCH_SUBREDDIT = "sort_type_search_subreddit"
    const val SORT_TYPE_SEARCH_USER = "sort_type_search_user"
    const val SORT_TYPE_POST_COMMENT = "sort_type_post_comment"
    const val SORT_TYPE_SUBREDDIT_COMMENT_BASE = "sort_type_subreddit_comment_"

    const val POST_LAYOUT_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.post_layout"
    const val POST_LAYOUT_FRONT_PAGE_POST = "post_layout_best_post"
    const val POST_LAYOUT_SUBREDDIT_POST_BASE = "post_layout_subreddit_post_"
    const val POST_LAYOUT_MULTI_REDDIT_POST_BASE = "post_layout_multi_reddit_post_"
    const val POST_LAYOUT_USER_POST_BASE = "post_layout_user_post_"
    const val POST_LAYOUT_SEARCH_POST = "post_layout_search_post"
    const val HISTORY_POST_LAYOUT_READ_POST = "history_post_layout_read_post"
    const val POST_LAYOUT_CARD = 0
    const val POST_LAYOUT_COMPACT = 1
    const val POST_LAYOUT_GALLERY = 2
    const val POST_LAYOUT_CARD_2 = 3
    const val POST_LAYOUT_CARD_3 = 4
    const val POST_LAYOUT_COMPACT_2 = 5

    const val FRONT_PAGE_SCROLLED_POSITION_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.front_page_scrolled_position"
    const val FRONT_PAGE_SCROLLED_POSITION_FRONT_PAGE_BASE = "_front_page"

    const val PULL_NOTIFICATION_TIME = "pull_notification_time"
    const val SHOW_ELAPSED_TIME_KEY = "show_elapsed_time"
    const val TIME_FORMAT_KEY = "time_format"
    const val TIME_FORMAT_DEFAULT_VALUE = "MMM d, yyyy, HH:mm"
    const val DEFAULT_POST_LAYOUT_KEY = "default_post_layout"
    const val SHOW_DIVIDER_IN_COMPACT_LAYOUT = "show_divider_in_compact_layout"
    const val SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT =
        "show_thumbnail_on_the_left_in_compact_layout"
    const val POST_COMPACT_THUMBNAIL_SIZE = "post_compact_thumbnail_size"
    /**
     * Matches @dimen/post_compact_thumbnail_size, which is what the compact layouts inflate with.
     */
    const val POST_COMPACT_THUMBNAIL_SIZE_DEFAULT_VALUE = "112"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT = "number_of_columns_in_post_feed_portrait"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE = "number_of_columns_in_post_feed_landscape"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_UNFOLDED =
        "number_of_columns_in_post_feed_portrait_unfolded"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_UNFOLDED =
        "number_of_columns_in_post_feed_landscape_unfolded"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_COMPACT_LAYOUT =
        "number_of_columns_in_post_feed_portrait_compact_layout"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_COMPACT_LAYOUT =
        "number_of_columns_in_post_feed_landscape_compact_layout"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_GALLERY_LAYOUT =
        "number_of_columns_in_post_feed_portrait_gallery_layout"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_GALLERY_LAYOUT =
        "number_of_columns_in_post_feed_landscape_gallery_layout"
    const val SWIPE_RIGHT_TO_GO_BACK = "swipe_to_go_back_from_post_detail"
    const val SWIPE_VERTICALLY_TO_GO_BACK_FROM_MEDIA = "swipe_vertically_to_go_back_from_media"
    const val VOLUME_KEYS_NAVIGATE_COMMENTS = "volume_keys_navigate_comments"
    const val VOLUME_KEYS_NAVIGATE_POSTS = "volume_keys_navigate_posts"
    const val MUTE_VIDEO = "mute_video"
    const val LINK_HANDLER = "link_handler"
    const val LINK_HANDLER_BASE = "_link_handler"
    const val EPHEMERAL_CUSTOM_TAB_PACKAGE = "ephemeral_custom_tab_package"
    const val EPHEMERAL_CUSTOM_TAB_PACKAGE_BASE = "_ephemeral_custom_tab_package"
    const val SPECIFIC_BROWSER_PACKAGE = "specific_browser_package"
    const val SPECIFIC_BROWSER_PACKAGE_BASE = "_specific_browser_package"
    /**
     * The switch [SHARED_LINK_DOMAIN] replaced. Nothing writes it any more; an upgrade or a
     * restored older backup can still hold it, and [SharedLinkDomainMigration] turns it into the
     * list's value at start-up.
     */
    const val USE_OLD_REDDIT_DOMAIN = "use_old_reddit_domain"
    const val SHARED_LINK_DOMAIN = "shared_link_domain"
    const val SHARED_LINK_CUSTOM_DOMAIN = "shared_link_custom_domain"
    const val PLAY_SHORT_CLIP_HOSTS_INLINE = "play_short_clip_hosts_inline"
    const val VIDEO_AUTOPLAY = "video_autoplay"
    const val VIDEO_AUTOPLAY_VALUE_ALWAYS_ON = "2"
    const val VIDEO_AUTOPLAY_VALUE_ON_WIFI = "1"
    const val VIDEO_AUTOPLAY_VALUE_NEVER = "0"
    const val SIMULTANEOUS_AUTOPLAY_LIMIT = "simultaneous_autoplay_limit"
    const val MUTE_AUTOPLAYING_VIDEOS = "mute_autoplaying_videos"
    const val AUTOPLAY_NSFW_VIDEOS = "autoplay_nsfw_videos"
    const val AUTOPLAY_COMMENT_GIF = "autoplay_comment_gif"
    const val LOCK_JUMP_TO_NEXT_TOP_LEVEL_COMMENT_BUTTON =
        "lock_jump_to_next_top_level_comment_button"
    const val SWAP_TAP_AND_LONG_COMMENTS = "swap_tap_and_long_in_comments"
    const val SWIPE_UP_TO_HIDE_JUMP_TO_NEXT_TOP_LEVEL_COMMENT_BUTTON =
        "swipe_up_to_hide_jump_to_next_top_level_comments_button"
    const val SHOW_TOP_LEVEL_COMMENTS_FIRST = "show_top_level_comments_first"
    const val MAIN_PAGE_BACK_BUTTON_ACTION = "main_page_back_button_action"
    const val MAIN_PAGE_BACK_BUTTON_ACTION_CONFIRM_EXIT = 1
    const val MAIN_PAGE_BACK_BUTTON_ACTION_OPEN_NAVIGATION_DRAWER = 2
    const val LOCK_TOOLBAR = "lock_toolbar"
    const val LOCK_BOTTOM_APP_BAR = "lock_bottom_app_bar"
    const val COMMENT_TOOLBAR_HIDDEN = "comment_toolbar_hidden"
    const val COMMENT_TOOLBAR_HIDE_ON_CLICK = "comment_toolbar_hide_on_click"
    const val FULLY_COLLAPSE_COMMENT = "fully_collapse_comment"
    // Per account, before it became the global USE_OLD_API_INFO_PREF_KEY; only
    // OldApiInfoMigration reads it now.
    const val USE_LEGACY_MORE_CHILDREN = "use_legacy_more_children"
    const val SHOW_COMMENT_DIVIDER = "show_comment_divider"
    const val SHOW_COMMENT_TOP_PADDING = "show_comment_top_padding"
    const val SHOW_ABSOLUTE_NUMBER_OF_VOTES = "show_absolute_number_of_votes"
    const val CUSTOMIZE_LIGHT_THEME = "customize_light_theme"
    const val CUSTOMIZE_DARK_THEME = "customize_dark_theme"
    const val CUSTOMIZE_AMOLED_THEME = "customize_amoled_theme"
    const val MANAGE_THEMES = "manage_themes"
    const val DELETE_ALL_THEMES_IN_DATABASE = "delete_all_themes_in_database"
    const val DELETE_ALL_LEGACY_SETTINGS = "delete_all_legacy_settings"
    const val RESET_ALL_SETTINGS = "reset_all_settings"
    const val COPY_SETTINGS_FROM_ACCOUNT = "copy_settings_from_account"
    const val RESET_ACCOUNT_SETTINGS = "reset_account_settings"
    const val DELETE_ACCOUNT_SUBREDDITS = "delete_account_subreddits"
    const val DELETE_ACCOUNT_USERS = "delete_account_users"
    const val DELETE_ACCOUNT_SORT_TYPES = "delete_account_sort_types"
    const val DELETE_ACCOUNT_POST_LAYOUTS = "delete_account_post_layouts"
    const val DELETE_ACCOUNT_FRONT_PAGE_SCROLLED_POSITION =
        "delete_account_front_page_scrolled_position"
    const val DELETE_ACCOUNT_RESUME_STATE = "delete_account_resume_state"
    const val DELETE_ACCOUNT_READ_POSTS = "delete_account_read_posts"
    const val DELETE_ACCOUNT_USER_TAGS = "delete_account_user_tags"
    const val IMAGE_DOWNLOAD_LOCATION = "image_download_location"
    const val GIF_DOWNLOAD_LOCATION = "gif_download_location"
    const val VIDEO_DOWNLOAD_LOCATION = "video_download_location"
    const val SEPARATE_FOLDER_FOR_EACH_SUBREDDIT = "separate_folder_for_each_subreddit"
    const val SAVE_NSFW_MEDIA_IN_DIFFERENT_FOLDER = "save_nsfw_media_in_different_folder"
    const val NSFW_DOWNLOAD_LOCATION = "nsfw_download_location"
    const val VIBRATE_WHEN_ACTION_TRIGGERED = "vibrate_when_action_triggered"
    const val DISABLE_SWIPING_BETWEEN_TABS = "disable_swiping_between_tabs"
    const val ENABLE_SWIPE_ACTION = "enable_swipe_action"
    const val SWIPE_ACTION_THRESHOLD = "swipe_action_threshold"
    const val PULL_TO_REFRESH = "pull_to_refresh"
    const val LONG_PRESS_TO_HIDE_TOOLBAR_IN_COMPACT_LAYOUT =
        "long_press_to_hide_toolbar_in_compact_layout"
    const val POST_COMPACT_LAYOUT_TOOLBAR_HIDDEN_BY_DEFAULT =
        "post_compact_layout_toolbar_hidden_by_default"
    const val SECURITY = "security"
    const val START_AUTOPLAY_VISIBLE_AREA_OFFSET_PORTRAIT =
        "start_autoplay_visible_area_offset_portrait"
    const val START_AUTOPLAY_VISIBLE_AREA_OFFSET_LANDSCAPE =
        "start_autoplay_visible_area_offset_landscape"
    const val MUTE_NSFW_VIDEO = "mute_nsfw_video"
    const val VIDEO_PLAYER_IGNORE_NAV_BAR = "video_player_ignore_nav_bar"
    const val SAVE_FRONT_PAGE_SCROLLED_POSITION = "save_front_page_scrolled_position"
    // Reopen on the screen the user left, at the place they left it, showing the posts that were
    // already loaded. Overrides SAVE_FRONT_PAGE_SCROLLED_POSITION on Home when both are on: that
    // one skips past what was read, this one goes back to it.
    const val RESUME_WHERE_I_LEFT_OFF = "resume_where_i_left_off"
    // The country r/popular is narrowed to, as Reddit's geo_filter code ("DE"). Absent or empty is
    // Everywhere. One value for every Popular feed in the app, like the website's own dropdown.
    const val POPULAR_GEO_FILTER = "popular_geo_filter"
    const val DATA_SAVING_MODE_PREFERENCE = "data_saving_mode_preference"
    const val DATA_SAVING_MODE = "data_saving_mode"
    const val DATA_SAVING_MODE_OFF = "0"
    const val DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA = "1"
    const val DATA_SAVING_MODE_ALWAYS = "2"
    const val NATIONAL_FLAGS = "national_flags"
    const val RESPECT_SUBREDDIT_RECOMMENDED_COMMENT_SORT_TYPE =
        "respect_subreddit_recommended_comment_sort_type"
    const val UFO_CAPTURING_ANIMATION = "ufo_capturing_animation"
    const val HIDE_SUBREDDIT_DESCRIPTION = "hide_subreddit_description"
    const val DISABLE_IMAGE_PREVIEW = "disable_image_preview"
    const val SWIPE_LEFT_ACTION = "swipe_left_action"
    const val SWIPE_RIGHT_ACTION = "swipe_right_action"
    // One swipe passes through up to three bands, each bound to its own action. Levels 2 and 3 are
    // empty until the user fills them in, which is what makes the ladder invisible by default.
    const val SWIPE_LEFT_ACTION_LEVEL_2 = "swipe_left_action_level_2"
    const val SWIPE_LEFT_ACTION_LEVEL_3 = "swipe_left_action_level_3"
    const val SWIPE_LEFT_ACTION_LEVEL_4 = "swipe_left_action_level_4"
    const val SWIPE_RIGHT_ACTION_LEVEL_2 = "swipe_right_action_level_2"
    const val SWIPE_RIGHT_ACTION_LEVEL_3 = "swipe_right_action_level_3"
    const val SWIPE_RIGHT_ACTION_LEVEL_4 = "swipe_right_action_level_4"
    // Comments used to share the post keys above, ENABLE_SWIPE_ACTION included. They have their
    // own now, because their action list is a different one: value 3 is Hide on a post and Reply
    // on a comment, and the two surfaces are switched on separately.
    const val ENABLE_COMMENT_SWIPE_ACTION = "enable_comment_swipe_action"
    const val COMMENT_SWIPE_LEFT_ACTION = "comment_swipe_left_action"
    const val COMMENT_SWIPE_LEFT_ACTION_LEVEL_2 = "comment_swipe_left_action_level_2"
    const val COMMENT_SWIPE_LEFT_ACTION_LEVEL_3 = "comment_swipe_left_action_level_3"
    const val COMMENT_SWIPE_RIGHT_ACTION = "comment_swipe_right_action"
    const val COMMENT_SWIPE_RIGHT_ACTION_LEVEL_2 = "comment_swipe_right_action_level_2"
    const val COMMENT_SWIPE_RIGHT_ACTION_LEVEL_3 = "comment_swipe_right_action_level_3"
    // The left/right keys above used to be named for the way the finger moved, and now name the
    // side of the row the action shows on -- the opposite meaning. This marks a default
    // preferences file whose values have been swapped to match; see SwipeActionSideMigration.
    // Not per-account: it describes the file, and travels with it in a backup.
    const val SWIPE_ACTION_SIDES_MIGRATED = "swipe_action_sides_migrated"
    // Post swipe actions. The stored value is what is in settings_post_swipe_actions_values, so the
    // first two have to keep the numbers the old two-action list gave them. The misspelling is the
    // one this block has always had; renaming it is its own change, not a rider on this one.
    const val SWIPE_ACITON_NONE = -1
    const val SWIPE_ACITON_UPVOTE = 0
    const val SWIPE_ACITON_DOWNVOTE = 1
    const val SWIPE_ACITON_SAVE = 2
    const val SWIPE_ACITON_HIDE = 3
    const val SWIPE_ACITON_MARK_AS_READ = 4
    const val SWIPE_ACITON_MARK_AS_UNREAD = 5
    const val SWIPE_ACITON_TOGGLE_READ = 6
    const val SWIPE_ACITON_SHARE = 7
    const val SWIPE_ACITON_PROFILE = 8
    /** Write a reply to the post, as the options sheet's "Comment" does. */
    const val SWIPE_ACITON_COMMENT = 9
    /**
     * Both halves of finishing with a post in one swipe. Numbered after the rest, not beside Hide,
     * because the stored value is what the old lists already handed out.
     */
    const val SWIPE_ACITON_MARK_AS_READ_AND_HIDE = 10
    const val SWIPE_ACITON_OPEN_IN_NEW_WINDOW = 11
    const val SWIPE_ACITON_CROSSPOST = 12
    // Comment swipe actions: a separate namespace from the post ones above, never mixed with them.
    const val COMMENT_SWIPE_ACITON_NONE = -1
    const val COMMENT_SWIPE_ACITON_UPVOTE = 0
    const val COMMENT_SWIPE_ACITON_DOWNVOTE = 1
    const val COMMENT_SWIPE_ACITON_SAVE = 2
    const val COMMENT_SWIPE_ACITON_REPLY = 3
    const val COMMENT_SWIPE_ACITON_SHARE = 4
    const val COMMENT_SWIPE_ACITON_PROFILE = 5
    const val COMMENT_SWIPE_ACITON_SHARE_AS_IMAGE = 6
    const val COMMENT_SWIPE_ACITON_SHARE_AS_IMAGE_WITH_THREAD = 7
    const val COMMENT_SWIPE_ACITON_SET_REMINDER = 8
    /** Dp of empty space above the first post, so the feed starts within reach of a thumb. */
    const val POST_FEED_TOP_BUFFER = "post_feed_top_buffer"
    const val LANGUAGE = "language"
    const val LANGUAGE_DEFAULT_VALUE = "auto"
    const val ENABLE_SEARCH_HISTORY = "enable_search_history"
    const val POST_FILTER = "post_filter"
    const val ONLY_DISABLE_PREVIEW_IN_VIDEO_AND_GIF_POSTS =
        "only_disable_preview_in_video_and_gif_posts"
    // Legacy combined toggle, kept only so the split can be migrated. Superseded by
    // SAVE_POST_SORT + SAVE_COMMENT_SORT.
    const val SAVE_SORT_TYPE = "save_sort_type"
    const val SAVE_POST_SORT = "save_post_sort"
    const val SAVE_COMMENT_SORT = "save_comment_sort"
    const val COMMENT_DEFAULT_SORT_TYPE = "comment_default_sort_type"
    const val SUBREDDIT_DEFAULT_SORT_TYPE = "subreddit_default_sort_type"
    const val SUBREDDIT_DEFAULT_SORT_TIME = "subreddit_default_sort_time"
    const val USER_DEFAULT_SORT_TYPE = "user_default_sort_type"
    const val USER_DEFAULT_SORT_TIME = "user_default_sort_time"
    const val CLICK_TO_SHOW_MEDIA_IN_GALLERY_LAYOUT = "click_to_show_media_in_gallery_layout"
    const val MEDIA_ONLY_POSTS_IN_GALLERY_LAYOUT = "media_only_posts_in_gallery_layout"
    const val HIDE_POST_TYPE = "hide_post_type"
    const val POST_TYPE_TRIANGLE_INDICATOR = "post_type_triangle_indicator"
    const val HIDE_POST_TYPE_INDICATOR = "hide_post_type_indicator"
    const val HIDE_IMAGE_COUNT_IN_GALLERY = "hide_image_count_in_gallery"
    const val HIDE_POST_FLAIR = "hide_post_flair"
    const val HIDE_SUBREDDIT_AND_USER_PREFIX = "hide_subreddit_and_user_prefix"
    const val HIDE_THE_NUMBER_OF_VOTES = "hide_the_number_of_votes"
    const val HIDE_THE_NUMBER_OF_COMMENTS = "hide_the_number_of_comments"
    const val BACKUP_SETTINGS = "backup_settings"
    const val RESTORE_SETTINGS = "restore_settings"
    const val SHOW_SUICIDE_PREVENTION_ACTIVITY = "show_suicide_prevention_activity"
    const val LOVE_ANIMATION = "love_animation"
    const val SWIPE_BETWEEN_POSTS = "swipe_between_posts"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_PORTRAIT_CARD_LAYOUT_2 =
        "number_of_columns_in_post_feed_portrait_card_layout_2"
    const val NUMBER_OF_COLUMNS_IN_POST_FEED_LANDSCAPE_CARD_LAYOUT_2 =
        "number_of_columns_in_post_feed_landscape_card_layout_2"
    const val SHOW_ONLY_ONE_COMMENT_LEVEL_INDICATOR = "show_only_one_comment_level_indicator"
    const val ENABLE_MATERIAL_YOU = "enable_material_you"
    const val APPLY_MATERIAL_YOU = "apply_material_you"
    const val VIDEO_PLAYER_AUTOMATIC_LANDSCAPE_ORIENTATION =
        "video_player_automatic_landscape_orientation"
    const val REMEMBER_MUTING_OPTION_IN_POST_FEED = "remember_muting_option_in_post_feed"
    const val DEFAULT_LINK_POST_LAYOUT_KEY = "default_link_post_layout"
    const val HIDE_ACCOUNT_KARMA_NAV_BAR = "hide_account_karma"
    const val LOCK_SCREEN_ANIMATION = "lock_screen_animation"
    const val ENABLE_FOLD_SUPPORT = "enable_fold_support"
    const val DEFAULT_POST_LAYOUT_UNFOLDED_KEY = "default_post_layout_unfolded"
    const val LOOP_VIDEO = "loop_video"
    const val DEFAULT_PLAYBACK_SPEED = "default_playback_speed"
    const val LEGACY_AUTOPLAY_VIDEO_CONTROLLER_UI = "legacy_autoplay_video_controller_ui"
    const val FIXED_HEIGHT_PREVIEW_IN_CARD = "fixed_height_preview_in_card"
    const val HIDE_TEXT_POST_CONTENT = "hide_text_post_content"
    const val SHOW_AUTHOR_AVATAR = "show_author_avatar"
    const val DISABLE_PROFILE_AVATAR_ANIMATION = "disable_profile_avatar_animation"
    const val SHOW_USER_PREFIX = "show_user_prefix"
    const val HIDE_UPVOTE_RATIO = "hide_upvote_ratio"
    const val POST_FEED_MAX_RESOLUTION = "post_feed_max_resolution"
    const val REDDIT_VIDEO_DEFAULT_RESOLUTION = "reddit_video_default_resolution"
    const val REDGIFS_VIDEO_DEFAULT_RESOLUTION = "redgifs_video_default_resolution"
    const val MLB_VIDEO_DEFAULT_BITRATE = "mlb_video_default_bitrate"
    const val EASIER_TO_WATCH_IN_FULL_SCREEN = "easier_to_watch_in_full_screen"
    const val HIDE_THE_NUMBER_OF_VOTES_IN_COMMENTS = "hide_the_number_of_votes_in_comments"
    const val COMMENT_DIVIDER_TYPE = "comment_divider_type"
    const val SUBSCRIBED_THINGS_SYNC_TIME = "subscribed_things_sync_time"
    const val COMMENT_FILTER = "comment_filter"
    private const val POST_DETAIL_FAB_PORTRAIT_X_BASE = "fab_portrait_x_"
    private const val POST_DETAIL_FAB_PORTRAIT_Y_BASE = "fab_portrait_y_"
    private const val POST_DETAIL_FAB_LANDSCAPE_X_BASE = "fab_landscape_x_"
    private const val POST_DETAIL_FAB_LANDSCAPE_Y_BASE = "fab_landscape_y_"
    const val REDDIT_VIDEO_DEFAULT_RESOLUTION_NO_DATA_SAVING =
        "reddit_video_default_resolution_no_data_saving"
    const val HIDE_FAB_IN_POST_DETAILS = "hide_fab_in_post_details"
    const val LONG_PRESS_POST_NON_MEDIA_AREA = "long_press_post_non_media_area"
    const val LONG_PRESS_POST_MEDIA = "long_press_post_media"
    const val LONG_PRESS_POST_VALUE_NONE = "0"
    const val LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS = "1"
    const val LONG_PRESS_POST_VALUE_PREVIEW_IN_FULLSCREEN = "2"
    const val TAB_SWITCHING_SENSITIVITY = "tab_switching_sensitivity"
    const val SWIPE_RIGHT_TO_GO_BACK_SENSITIVITY = "swipe_right_to_go_back_sensitivity"
    const val SWIPE_ACTION_SENSITIVITY_IN_COMMENTS = "swipe_action_sensitivity_in_comments"
    const val NAVIGATION_DRAWER_SWIPE_AREA = "navigation_drawer_swipe_area"
    const val COMMENT_THREAD_CONTINUITY_CAPACITY = "comment_thread_continuity_capacity"
    const val CURRENT_VERSION = "current_version"
    const val SHOW_GALLERY_MEDIA_AS_GRID = "show_gallery_media_as_grid"
    const val SHOW_POST_AND_COMMENT_TOOLBAR_ITEMS_BASED_ON_SPACE =
        "show_post_and_comment_toolbar_items_based_on_space"

    @JvmStatic
    fun getPostDetailFabPortraitX(display: Display?): String {
        if (display == null) {
            return POST_DETAIL_FAB_PORTRAIT_X_BASE
        }

        return POST_DETAIL_FAB_PORTRAIT_X_BASE + display.displayId
    }

    @JvmStatic
    fun getPostDetailFabPortraitY(display: Display?): String {
        if (display == null) {
            return POST_DETAIL_FAB_PORTRAIT_Y_BASE
        }

        return POST_DETAIL_FAB_PORTRAIT_Y_BASE + display.displayId
    }

    @JvmStatic
    fun getPostDetailFabLandscapeX(display: Display?): String {
        if (display == null) {
            return POST_DETAIL_FAB_LANDSCAPE_X_BASE
        }

        return POST_DETAIL_FAB_LANDSCAPE_X_BASE + display.displayId
    }

    @JvmStatic
    fun getPostDetailFabLandscapeY(display: Display?): String {
        if (display == null) {
            return POST_DETAIL_FAB_LANDSCAPE_Y_BASE
        }

        return POST_DETAIL_FAB_LANDSCAPE_Y_BASE + display.displayId
    }

    const val EMBEDDED_MEDIA_TYPE = "embedded_media_type"
    const val EMBEDDED_MEDIA_ALL = 15

    private const val EMBEDDED_MEDIA_EMOTE = 1
    private const val EMBEDDED_MEDIA_GIF = 2
    private const val EMBEDDED_MEDIA_IMAGE = 4
    private const val EMBEDDED_MEDIA_COMMENT_FACE = 8
    private const val EMBEDDED_MEDIA_FLAGS_CODE = 16

    /**
     * The media kinds an Embedded Media Type setting shows. The values from before comment faces
     * (0-15) name fixed combinations rather than bits — 3 is Image alone, 7 Image and GIF — and
     * stay as they are so existing settings keep their meaning, with All (15) now including faces.
     * Every combination added since is 16 plus a mask of the flags above.
     */
    @JvmStatic
    private fun embeddedMediaFlags(embeddedMediaType: Int): Int {
        if (embeddedMediaType >= EMBEDDED_MEDIA_FLAGS_CODE) {
            return embeddedMediaType and (EMBEDDED_MEDIA_FLAGS_CODE - 1)
        }
        when (embeddedMediaType) {
            EMBEDDED_MEDIA_ALL ->
                return EMBEDDED_MEDIA_IMAGE or
                    EMBEDDED_MEDIA_GIF or
                    EMBEDDED_MEDIA_EMOTE or
                    EMBEDDED_MEDIA_COMMENT_FACE
            7 -> return EMBEDDED_MEDIA_IMAGE or EMBEDDED_MEDIA_GIF
            6 -> return EMBEDDED_MEDIA_IMAGE or EMBEDDED_MEDIA_EMOTE
            5 -> return EMBEDDED_MEDIA_GIF or EMBEDDED_MEDIA_EMOTE
            3 -> return EMBEDDED_MEDIA_IMAGE
            2 -> return EMBEDDED_MEDIA_GIF
            1 -> return EMBEDDED_MEDIA_EMOTE
            else -> return 0
        }
    }

    @JvmStatic
    fun canShowImage(embeddedMediaType: Int): Boolean =
        (embeddedMediaFlags(embeddedMediaType) and EMBEDDED_MEDIA_IMAGE) != 0

    @JvmStatic
    fun canShowGif(embeddedMediaType: Int): Boolean =
        (embeddedMediaFlags(embeddedMediaType) and EMBEDDED_MEDIA_GIF) != 0

    @JvmStatic
    fun canShowEmote(embeddedMediaType: Int): Boolean =
        (embeddedMediaFlags(embeddedMediaType) and EMBEDDED_MEDIA_EMOTE) != 0

    /** Subreddit stylesheet comment faces, `[](#face)`; see `markdown.commentface`. */
    @JvmStatic
    fun canShowCommentFace(embeddedMediaType: Int): Boolean =
        (embeddedMediaFlags(embeddedMediaType) and EMBEDDED_MEDIA_COMMENT_FACE) != 0

    // Every numeric setting in the app is stored as a string (they are all backed by a
    // ListPreference or an EditTextPreference) and parsed on read. SharedPreferences.getString is
    // declared @Nullable whatever the default, so the raw Integer.parseInt(prefs.getString(key,
    // "0")) shape hands a possible null straight to the parser. The framework's own implementation
    // will not actually produce one -- Editor.putString(key, null) commits as a remove, so no key
    // ever holds null -- but the contract permits it, and these resolve it to the default, which is
    // what every call site already meant.

    @JvmStatic
    fun getInt(preferences: SharedPreferences, key: String, defaultValue: String): Int {
        val value = preferences.getString(key, defaultValue)
        return value?.toIntOrNull() ?: defaultValue.toInt()
    }

    @JvmStatic
    fun getLong(preferences: SharedPreferences, key: String, defaultValue: String): Long {
        val value = preferences.getString(key, defaultValue)
        return value?.toLongOrNull() ?: defaultValue.toLong()
    }

    @JvmStatic
    fun getFloat(preferences: SharedPreferences, key: String, defaultValue: String): Float {
        val value = preferences.getString(key, defaultValue)
        return value?.toFloatOrNull() ?: defaultValue.toFloat()
    }

    const val DEFAULT_PREFERENCES_FILE = "ml.docilealligator.infinityforreddit_preferences"
    const val SHARED_PREFERENCES_FILE = DEFAULT_PREFERENCES_FILE
    const val SUBSCRIBE_TO_SUB_WHEN_SCROLLING_THROUGH_POSTS_AFTER_SUB_BROWSING_HISTORY_KEY =
        "subscribe_to_subs_when_scrolling_through_posts_after_sub_browsing_history"
    const val MAIN_PAGE_TABS_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.main_page_tabs"
    const val MAIN_PAGE_TAB_COUNT = "_main_page_tab_count"
    // "Enable Tabs". Named for upstream's "Show Tab Names", which only hid the strip; off here also
    // leaves the main page a single page (issue #482).
    const val MAIN_PAGE_SHOW_TAB_NAMES = "_main_page_show_tab_names"
    const val MAIN_PAGE_TAB_1_TITLE = "_main_page_tab_1_title"
    const val MAIN_PAGE_TAB_2_TITLE = "_main_page_tab_2_title"
    const val MAIN_PAGE_TAB_3_TITLE = "_main_page_tab_3_title"
    const val MAIN_PAGE_TAB_4_TITLE = "_main_page_tab_4_title"
    const val MAIN_PAGE_TAB_5_TITLE = "_main_page_tab_5_title"
    const val MAIN_PAGE_TAB_6_TITLE = "_main_page_tab_6_title"
    const val MAIN_PAGE_TAB_1_POST_TYPE = "_main_page_tab_1_post_type"
    const val MAIN_PAGE_TAB_2_POST_TYPE = "_main_page_tab_2_post_type"
    const val MAIN_PAGE_TAB_3_POST_TYPE = "_main_page_tab_3_post_type"
    const val MAIN_PAGE_TAB_4_POST_TYPE = "_main_page_tab_4_post_type"
    const val MAIN_PAGE_TAB_5_POST_TYPE = "_main_page_tab_5_post_type"
    const val MAIN_PAGE_TAB_6_POST_TYPE = "_main_page_tab_6_post_type"
    const val MAIN_PAGE_TAB_1_NAME = "_main_page_tab_1_name"
    const val MAIN_PAGE_TAB_2_NAME = "_main_page_tab_2_name"
    const val MAIN_PAGE_TAB_3_NAME = "_main_page_tab_3_name"
    const val MAIN_PAGE_TAB_4_NAME = "_main_page_tab_4_name"
    const val MAIN_PAGE_TAB_5_NAME = "_main_page_tab_5_name"
    const val MAIN_PAGE_TAB_6_NAME = "_main_page_tab_6_name"
    const val MAIN_PAGE_TAB_POST_TYPE_HOME = 0
    const val MAIN_PAGE_TAB_POST_TYPE_POPULAR = 1
    const val MAIN_PAGE_TAB_POST_TYPE_ALL = 2
    const val MAIN_PAGE_TAB_POST_TYPE_SUBREDDIT = 3
    const val MAIN_PAGE_TAB_POST_TYPE_MULTIREDDIT = 4
    const val MAIN_PAGE_TAB_POST_TYPE_USER = 5
    const val MAIN_PAGE_TAB_POST_TYPE_UPVOTED = 6
    const val MAIN_PAGE_TAB_POST_TYPE_DOWNVOTED = 7
    const val MAIN_PAGE_TAB_POST_TYPE_HIDDEN = 8
    const val MAIN_PAGE_TAB_POST_TYPE_SAVED = 9
    const val MAIN_PAGE_TAB_POST_TYPE_SAVED_COMMENTS = 10
    const val MAIN_PAGE_TAB_POST_TYPE_GILDED = 11
    const val MAIN_PAGE_SHOW_MULTIREDDITS = "_main_page_show_multireddits"
    const val MAIN_PAGE_SHOW_FAVORITE_MULTIREDDITS = "_main_page_show_favorite_multireddits"
    const val MAIN_PAGE_SHOW_USERS_MULTIREDDITS = "_main_page_show_users_multireddits"
    const val MAIN_PAGE_SHOW_FAVORITE_USERS_MULTIREDDITS =
        "_main_page_show_favorite_users_multireddits"
    const val MAIN_PAGE_SHOW_SUBSCRIBED_SUBREDDITS = "_main_page_show_subscribed_subreddits"
    const val MAIN_PAGE_SHOW_FAVORITE_SUBSCRIBED_SUBREDDITS =
        "_main_page_show_favorite_subscribed_subreddits"
    // Ordered, variable-length replacement for the fixed MAIN_PAGE_TAB_N_* slots. Stores a
    // JSON List<MainPageTabInput> (account-prefixed). The legacy keys above are kept only so a
    // first launch can migrate the old configuration into this list (see MainPageTabsUtils).
    const val MAIN_PAGE_TABS_ORDER = "_main_page_tabs_order"
    // MainPageTabInput.source: where a list entry came from. USER = a single tab the user added;
    // the GROUP_* values are placeholders that expand into a "Show ..." toggle's dynamic list.
    const val MAIN_PAGE_TAB_SOURCE_USER = 0
    const val MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_MULTIREDDITS = 1
    const val MAIN_PAGE_TAB_SOURCE_GROUP_MULTIREDDITS = 2
    const val MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_SUBSCRIBED_SUBREDDITS = 3
    const val MAIN_PAGE_TAB_SOURCE_GROUP_SUBSCRIBED_SUBREDDITS = 4
    const val MAIN_PAGE_TAB_SOURCE_GROUP_FAVORITE_USERS_MULTIREDDITS = 5
    const val MAIN_PAGE_TAB_SOURCE_GROUP_USERS_MULTIREDDITS = 6

    const val BOTTOM_APP_BAR_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.bottom_app_bar"
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_COUNT =
        "main_activity_bottom_app_bar_option_count"
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_1 = "main_activity_bottom_app_bar_option_1"
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_2 = "main_activity_bottom_app_bar_option_2"
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_3 = "main_activity_bottom_app_bar_option_3"
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_4 = "main_activity_bottom_app_bar_option_4"
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB = "main_activity_bottom_app_bar_fab"
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_COUNT =
        "other_activities_bottom_app_bar_option_count"
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_1 = "other_activities_bottom_app_bar_option_1"
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_2 = "other_activities_bottom_app_bar_option_2"
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_3 = "other_activities_bottom_app_bar_option_3"
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_4 = "other_activities_bottom_app_bar_option_4"
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB = "other_activities_bottom_app_bar_fab"

    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS = 0
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_MULTIREDDITS = 1
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_INBOX = 2
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_PROFILE = 3
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS = 4
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_REFRESH = 5
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE = 6
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT = 7
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SEARCH = 8
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT = 9
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_USER = 10
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS = 11
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_FILTER_POSTS = 12
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_UPVOTED = 13
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_DOWNVOTED = 14
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_HIDDEN = 15
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SAVED = 16
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_GO_TO_TOP = 17
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT = 18

    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS = 0
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_REFRESH = 1
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE = 2
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT = 3
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_SEARCH = 4
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT = 5
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_USER = 6
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS = 7
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_FILTER_POSTS = 8
    const val MAIN_ACTIVITY_BOTTOM_APP_BAR_FAB_GO_TO_TOP = 9

    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HOME = 0
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBSCRIPTIONS = 1
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_INBOX = 2
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_PROFILE = 3
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_MULTIREDDITS = 4
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SUBMIT_POSTS = 5
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_REFRESH = 6
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_SORT_TYPE = 7
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_CHANGE_POST_LAYOUT = 8
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SEARCH = 9
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_SUBREDDIT = 10
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_USER = 11
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDE_READ_POSTS = 12
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_FILTER_POSTS = 13
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_UPVOTED = 14
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_DOWNVOTED = 15
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_HIDDEN = 16
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SAVED = 17
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_GO_TO_TOP = 18
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_OPTION_SHOW_THUMBNAIL_ON_THE_LEFT = 19
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SUBMIT_POSTS = 0
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_REFRESH = 1
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_CHANGE_SORT_TYPE = 2
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_CHANGE_POST_LAYOUT = 3
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_SEARCH = 4
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_SUBREDDIT = 5
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_USER = 6
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_HIDE_READ_POSTS = 7
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_FILTER_POSTS = 8
    const val OTHER_ACTIVITIES_BOTTOM_APP_BAR_FAB_GO_TO_TOP = 9

    const val NSFW_AND_SPOILER_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.nsfw_and_spoiler"
    const val NSFW_BASE = "_nsfw"
    const val BLUR_NSFW_BASE = "_blur_nsfw"
    const val DO_NOT_BLUR_NSFW_IN_NSFW_SUBREDDITS = "do_not_blur_nsfw_in_nsfw_subreddits"
    const val BLUR_SPOILER_BASE = "_blur_spoiler"

    const val POST_HISTORY_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.post_history"
    const val MARK_POSTS_AS_READ_BASE = "_mark_posts_as_read"
    const val READ_POSTS_LIMIT_ENABLED = "_read_posts_limit_enabled"
    const val READ_POSTS_LIMIT = "_read_posts_limit"
    const val MARK_POSTS_AS_READ_AFTER_VOTING_BASE = "_mark_posts_as_read_after_voting"
    const val MARK_POSTS_AS_READ_ON_SCROLL_BASE = "_mark_posts_as_read_on_scroll"
    const val HIDE_READ_POSTS_AUTOMATICALLY_BASE = "_hide_read_posts_automatically"
    const val HIDE_READ_POSTS_AUTOMATICALLY_IN_SUBREDDITS_BASE =
        "_hide_read_posts_automatically_in_subreddits"
    const val HIDE_READ_POSTS_AUTOMATICALLY_IN_USERS_BASE =
        "_hide_read_posts_automatically_in_users"
    const val HIDE_READ_POSTS_AUTOMATICALLY_IN_SEARCH_BASE =
        "_hide_read_posts_automatically_in_search"

    const val RECENTLY_VISITED_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.recently_visited"
    const val RECENTLY_VISITED_ENABLED_BASE = "_recently_visited_enabled"

    // ETag and check timestamps for the random-subreddit name lists. Its own file: the keys are
    // bookkeeping, not settings, and nothing on a preference screen reads them.
    const val RANDOM_SUBREDDITS_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.random_subreddits"

    const val CURRENT_ACCOUNT_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.current_account"
    const val ACCOUNT_NAME = "account_name"
    const val ACCESS_TOKEN = "access_token"
    const val ACCOUNT_IMAGE_URL = "account_image_url"
    const val REDGIFS_ACCESS_TOKEN = "redgifs_access_token"
    // Cached application-only (anonymous/userless) Reddit OAuth token
    const val ANONYMOUS_ACCESS_TOKEN = "anonymous_access_token"
    const val INBOX_COUNT = "inbox_count"

    const val NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.navigation_drawer"
    const val COLLAPSE_ACCOUNT_SECTION = "collapse_account_section"
    const val COLLAPSE_REDDIT_SECTION = "collapse_reddit_section"
    const val COLLAPSE_POST_SECTION = "collapse_post_section"
    const val COLLAPSE_PREFERENCES_SECTION = "collapse_preferences_section"
    const val COLLAPSE_FAVORITE_SUBREDDITS_SECTION = "collapse_favorite_subreddits_section"
    const val COLLAPSE_SUBSCRIBED_SUBREDDITS_SECTION = "collapse_subscribed_subreddits_section"
    const val HIDE_FAVORITE_SUBREDDITS_SECTION = "hide_favorite_subreddits_sections"
    const val HIDE_SUBSCRIBED_SUBREDDITS_SECTIONS = "hide_subscribed_subreddits_sections"
    const val SHOW_THEME_TOGGLE_IN_NAVIGATION_DRAWER = "show_theme_toggle_in_navigation_drawer"
    const val SHOW_NSFW_TOGGLE_IN_NAVIGATION_DRAWER = "show_nsfw_toggle_in_navigation_drawer"
    const val SHOW_THUMBNAIL_ON_THE_LEFT_TOGGLE_IN_NAVIGATION_DRAWER =
        "show_thumbnail_on_the_left_toggle_in_navigation_drawer"
    const val SHOW_RESUME_TOGGLE_IN_NAVIGATION_DRAWER = "show_resume_toggle_in_navigation_drawer"

    const val POST_DETAILS_SHARED_PREFERENCES_FILE =
        "ml.docilealligator.infinityforreddit.post_details"
    const val SEPARATE_POST_AND_COMMENTS_IN_PORTRAIT_MODE =
        "separate_post_and_comments_in_portrait_mode"
    const val SEPARATE_POST_AND_COMMENTS_IN_LANDSCAPE_MODE =
        "separate_post_and_comments_in_landscape_mode"
    const val SWAP_POST_AND_COMMENTS_IN_SPLIT_MODE = "swap_post_and_comments_in_split_mode"

    // One key per tagged user, the lowercased username, holding the tag; every key is per-account.
    const val USER_TAGS_SHARED_PREFERENCES_FILE = "ml.docilealligator.infinityforreddit.user_tags"

    const val SECURITY_SHARED_PREFERENCES_FILE = "ml.docilealligator.infinityforreddit.security"
    const val REQUIRE_AUTHENTICATION_TO_GO_TO_ACCOUNT_SECTION_IN_NAVIGATION_DRAWER =
        "require_auth_to_account_section"
    const val SECURE_MODE = "secure_mode"
    const val APP_LOCK = "app_lock"
    const val APP_LOCK_TIMEOUT = "app_lock_timeout"
    const val LAST_FOREGROUND_TIME = "last_foreground_time"

    const val INTERNAL_SHARED_PREFERENCES_FILE = "ml.docilealligator.infinityforreddit.internal"
    const val HAS_REQUESTED_NOTIFICATION_PERMISSION = "has_requested_notification_permission"
    const val DO_NOT_SHOW_REDDIT_API_INFO_V2_AGAIN = "do_not_show_reddit_api_info_v2_again"
    const val MATERIAL_YOU_SENTRY_COLOR = "material_you_sentry_color"
    const val DEFAULT_THEME_APPLIED = "default_theme_applied"
    const val DEFAULT_THEME_IN_PROGRESS = "default_theme_in_progress"
    const val ACCOUNT_SCOPE_MIGRATED = "account_scope_migrated"
    const val ACCOUNT_SCOPE_SEEDED = "account_scope_seeded"
    const val BOTTOM_APP_BAR_SCOPE_MIGRATED = "bottom_app_bar_scope_migrated"
    const val ACCOUNT_SCOPE_SEED_VERSION = "account_scope_seed_version"
    // The OAuth state of the login attempt in flight; see OAuthLoginHelper.newPendingState.
    const val OAUTH_PENDING_STATE = "oauth_pending_state"

    const val PROXY_SHARED_PREFERENCES_FILE = "ml.docilealligator.infinityforreddit.proxy"
    const val PROXY_ENABLED = "proxy_enabled"
    const val PROXY_TYPE = "proxy_type"
    const val PROXY_HOSTNAME = "proxy_hostname"
    const val PROXY_PORT = "proxy_port"
    const val CLIENT_ID_PREF_KEY = "client_id_pref_key"
    const val GIPHY_API_KEY_PREF_KEY = "giphy_api_key_pref_key"
    const val USER_AGENT_PREF_KEY = "user_agent_pref_key"
    const val REDIRECT_URI_PREF_KEY = "redirect_uri_pref_key"
    const val ENABLE_API_KEY_OVERRIDES_PREF_KEY = "enable_api_key_overrides_pref_key"
    // On the API Keys screen, so in DEFAULT_PREFERENCES_FILE: read it through
    // APIUtils.useOldApiInfo().
    const val USE_OLD_API_INFO_PREF_KEY = "use_old_api_info_pref_key"

    const val COOKIE_SHARED_PREFERENCES_FILE = "ml.docilealligator.infinityforreddit.cookie"

    // Legacy Settings
    const val MAIN_PAGE_TAB_1_TITLE_LEGACY = "main_page_tab_1_title"
    const val MAIN_PAGE_TAB_2_TITLE_LEGACY = "main_page_tab_2_title"
    const val MAIN_PAGE_TAB_3_TITLE_LEGACY = "main_page_tab_3_title"
    const val MAIN_PAGE_TAB_4_TITLE_LEGACY = "main_page_tab_4_title"
    const val MAIN_PAGE_TAB_5_TITLE_LEGACY = "main_page_tab_5_title"
    const val MAIN_PAGE_TAB_6_TITLE_LEGACY = "main_page_tab_6_title"
    const val MAIN_PAGE_TAB_1_POST_TYPE_LEGACY = "main_page_tab_1_post_type"
    const val MAIN_PAGE_TAB_2_POST_TYPE_LEGACY = "main_page_tab_2_post_type"
    const val MAIN_PAGE_TAB_3_POST_TYPE_LEGACY = "main_page_tab_3_post_type"
    const val MAIN_PAGE_TAB_4_POST_TYPE_LEGACY = "main_page_tab_4_post_type"
    const val MAIN_PAGE_TAB_5_POST_TYPE_LEGACY = "main_page_tab_5_post_type"
    const val MAIN_PAGE_TAB_6_POST_TYPE_LEGACY = "main_page_tab_6_post_type"
    const val MAIN_PAGE_TAB_1_NAME_LEGACY = "main_page_tab_1_name"
    const val MAIN_PAGE_TAB_2_NAME_LEGACY = "main_page_tab_2_name"
    const val MAIN_PAGE_TAB_3_NAME_LEGACY = "main_page_tab_3_name"
    const val MAIN_PAGE_TAB_4_NAME_LEGACY = "main_page_tab_4_name"
    const val MAIN_PAGE_TAB_5_NAME_LEGACY = "main_page_tab_5_name"
    const val MAIN_PAGE_TAB_6_NAME_LEGACY = "main_page_tab_6_name"

    const val SORT_TYPE_ALL_POST_LEGACY = "sort_type_all_post"
    const val SORT_TIME_ALL_POST_LEGACY = "sort_time_all_post"
    const val SORT_TYPE_POPULAR_POST_LEGACY = "sort_type_popular_post"
    const val SORT_TIME_POPULAR_POST_LEGACY = "sort_time_popular_post"

    const val POST_LAYOUT_POPULAR_POST_LEGACY = "post_layout_popular_post"
    const val POST_LAYOUT_ALL_POST_LEGACY = "post_layout_all_post"

    const val NSFW_KEY_LEGACY = "nsfw"
    const val BLUR_NSFW_KEY_LEGACY = "blur_nsfw"
    const val BLUR_SPOILER_KEY_LEGACY = "blur_spoiler"
    const val CONFIRM_TO_EXIT_LEGACY = "confirm_to_exit"
    const val OPEN_LINK_IN_APP_LEGACY = "open_link_in_app"
    const val AUTOMATICALLY_TRY_REDGIFS_LEGACY = "automatically_try_redgifs"

    const val DO_NOT_SHOW_REDDIT_API_INFO_AGAIN_LEGACY = "do_not_show_reddit_api_info_again"
    const val HIDE_THE_NUMBER_OF_AWARDS_LEGACY = "hide_the_number_of_awards"
    const val HIDE_COMMENT_AWARDS_LEGACY = "hide_comment_awards"
    const val IMMERSIVE_INTERFACE_IGNORE_NAV_BAR_KEY_LEGACY = "immersive_interface_ignore_nav_bar"
    const val SHOW_FEWER_TOOLBAR_OPTIONS_THRESHOLD = "show_fewer_toolbar_options_threshold"

    // Current account
    const val APPLICATION_ONLY_ACCESS_TOKEN_LEGACY = "app_only_access_token"
}
