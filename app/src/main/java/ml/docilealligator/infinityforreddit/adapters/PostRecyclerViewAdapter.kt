package ml.docilealligator.infinityforreddit.adapters

import android.app.Dialog
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.DefaultTimeBar
import androidx.media3.ui.PlayerView
import androidx.media3.ui.TimeBar
import androidx.media3.ui.TrackSelectionDialogBuilder
import androidx.paging.ItemSnapshotList
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestBuilder
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.Request
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import com.google.android.material.button.MaterialButton
import com.google.android.material.loadingindicator.LoadingIndicator
import com.google.android.material.snackbar.Snackbar
import com.google.common.collect.ImmutableList
import com.libRG.CustomTextView
import jp.wasabeef.glide.transformations.BlurTransformation
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.PostGalleryGridLayoutItemDecoration
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.CommentActivity
import ml.docilealligator.infinityforreddit.activities.FilteredPostsActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.SubmitCrosspostActivity
import ml.docilealligator.infinityforreddit.activities.ViewImageOrGifActivity
import ml.docilealligator.infinityforreddit.activities.ViewImgurMediaActivity
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewRedditGalleryActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewUserDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewVideoActivity
import ml.docilealligator.infinityforreddit.apis.StreamableAPI
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.ShareBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.AspectRatioGifImageView
import ml.docilealligator.infinityforreddit.customviews.BadgedNameTextView
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.customviews.MaxHeightSquareFrameLayout
import ml.docilealligator.infinityforreddit.customviews.PostTypeIndicatorView
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard2CompactLinkBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard2CompactLinkRightThumbnailBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard2GalleryTypeBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard2TextBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard2VideoAutoplayBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard2VideoAutoplayLegacyControllerBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard2WithPreviewBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard3GalleryTypeBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard3TextBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard3VideoTypeAutoplayBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard3VideoTypeAutoplayLegacyControllerBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCard3WithPreviewBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCompact2Binding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCompact2RightThumbnailBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCompactBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostCompactRightThumbnailBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostGalleryBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostGalleryGalleryTypeBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostGalleryTypeBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostTextBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostVideoTypeAutoplayBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostVideoTypeAutoplayLegacyControllerBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostWithPreviewBinding
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostDetailFragment
import ml.docilealligator.infinityforreddit.events.PostUpdateEventToPostList
import ml.docilealligator.infinityforreddit.fragments.PostFragmentBase
import ml.docilealligator.infinityforreddit.localsaved.LocalSaved
import ml.docilealligator.infinityforreddit.post.FetchImageHostMedia
import ml.docilealligator.infinityforreddit.post.FetchShortClipVideo
import ml.docilealligator.infinityforreddit.post.FetchStreamableVideo
import ml.docilealligator.infinityforreddit.post.HidePost
import ml.docilealligator.infinityforreddit.post.MarkPostAsReadInterface
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.thing.SaveThing
import ml.docilealligator.infinityforreddit.thing.StreamableVideo
import ml.docilealligator.infinityforreddit.thing.VoteThing
import ml.docilealligator.infinityforreddit.user.UserMarkChanges
import ml.docilealligator.infinityforreddit.user.UserMarks
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.ImageHostUtils
import ml.docilealligator.infinityforreddit.utils.NewWindowUtils
import ml.docilealligator.infinityforreddit.utils.SavedPostCacheNotifier
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils
import ml.docilealligator.infinityforreddit.utils.UserMarkIcon
import ml.docilealligator.infinityforreddit.utils.UserTagChip
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.VideoHttpErrorLog
import ml.docilealligator.infinityforreddit.video.FetchVideoLinkListener
import ml.docilealligator.infinityforreddit.video.RedditDashFallback
import ml.docilealligator.infinityforreddit.video.videoautoplay.CacheManager
import ml.docilealligator.infinityforreddit.video.videoautoplay.ExoCreator
import ml.docilealligator.infinityforreddit.video.videoautoplay.ExoPlayerViewHelper
import ml.docilealligator.infinityforreddit.video.videoautoplay.MultiPlayPlayerSelector
import ml.docilealligator.infinityforreddit.video.videoautoplay.Playable
import ml.docilealligator.infinityforreddit.video.videoautoplay.PlayerSelector
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroPlayer
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroUtil
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container
import okhttp3.OkHttpClient
import org.greenrobot.eventbus.EventBus
import pl.droidsonroids.gif.GifImageView
import retrofit2.Call
import retrofit2.Retrofit
import java.util.ArrayList
import java.util.Collections
import java.util.HashSet
import java.util.Locale
import java.util.concurrent.Executor
import java.util.function.Supplier
import javax.inject.Provider

/**
 * Created by alex on 2/25/18.
 */

@OptIn(UnstableApi::class)
class PostRecyclerViewAdapter :
    PagingDataAdapter<Post, RecyclerView.ViewHolder>,
    CacheManager {
    private companion object {
        /** @see PostCardPreviewStyle.SQUARE_PREVIEW_RATIO */
        private const val SQUARE_PREVIEW_RATIO: Float = PostCardPreviewStyle.SQUARE_PREVIEW_RATIO

        private const val VIEW_TYPE_POST_CARD_VIDEO_AUTOPLAY_TYPE: Int = 1
        private const val VIEW_TYPE_POST_CARD_WITH_PREVIEW_TYPE: Int = 2
        private const val VIEW_TYPE_POST_CARD_GALLERY_TYPE: Int = 3
        private const val VIEW_TYPE_POST_CARD_TEXT_TYPE: Int = 4
        private const val VIEW_TYPE_POST_COMPACT: Int = 5
        private const val VIEW_TYPE_POST_COMPACT_2: Int = 6
        private const val VIEW_TYPE_POST_GALLERY: Int = 7
        private const val VIEW_TYPE_POST_GALLERY_GALLERY_TYPE: Int = 8
        private const val VIEW_TYPE_POST_CARD_2_VIDEO_AUTOPLAY_TYPE: Int = 9
        private const val VIEW_TYPE_POST_CARD_2_WITH_PREVIEW_TYPE: Int = 10
        private const val VIEW_TYPE_POST_CARD_2_GALLERY_TYPE: Int = 11
        private const val VIEW_TYPE_POST_CARD_2_TEXT_TYPE: Int = 12
        private const val VIEW_TYPE_POST_CARD_3_VIDEO_AUTOPLAY_TYPE: Int = 13
        private const val VIEW_TYPE_POST_CARD_3_WITH_PREVIEW_TYPE: Int = 14
        private const val VIEW_TYPE_POST_CARD_3_GALLERY_TYPE: Int = 15
        private const val VIEW_TYPE_POST_CARD_3_TEXT_TYPE: Int = 16
        private const val VIEW_TYPE_POST_CARD_2_COMPACT_LINK: Int = 17

        private val DIFF_CALLBACK: DiffUtil.ItemCallback<Post> =
            object : DiffUtil.ItemCallback<Post>() {
                override fun areItemsTheSame(
                    post: Post,
                    t1: Post,
                ): Boolean = post.id == t1.id

                override fun areContentsTheSame(
                    post: Post,
                    t1: Post,
                ): Boolean = false
            }
    }

    private val avatarCorners = RoundedCornersTransformation(72, 0)
    private val avatarOptions = RequestOptions.bitmapTransform(avatarCorners)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mActivity: BaseActivity
    private val mFragment: PostFragmentBase
    private val mSharedPreferences: SharedPreferences
    private val mPostHistorySharedPreferences: SharedPreferences?
    private val mRedditDataRoomDatabase: RedditDataRoomDatabase
    private val mExecutor: Executor
    private val mOauthRetrofit: Retrofit
    private val mStreamableApiProvider: Provider<StreamableAPI>
    private val mShortClipOkHttpClient: OkHttpClient
    private val mImageHostOkHttpClient: OkHttpClient
    private val mAccessToken: String?
    private val mAccountName: String
    private val mGlide: RequestManager
    private var mMaxResolution: Int = 0
    private val mSaveMemoryCenterInsideDownsampleStrategy: SaveMemoryCenterInisdeDownsampleStrategy
    private val mCustomThemeWrapper: CustomThemeWrapper
    private val mLocale: Locale
    private var canStartActivity: Boolean = true
    private val mPostType: Int
    private var mPostLayout: Int = 0
    private var mDefaultLinkPostLayout: Int = 0
    private val mColorAccent: Int
    private val mCardViewBackgroundColor: Int
    private val mReadPostCardViewBackgroundColor: Int
    private val mFilledCardViewBackgroundColor: Int
    private val mReadPostFilledCardViewBackgroundColor: Int
    private val mPrimaryTextColor: Int
    private val mSecondaryTextColor: Int
    private val mPostTitleColor: Int
    private val mPostContentColor: Int
    private val mReadPostTitleColor: Int
    private val mReadPostContentColor: Int
    private val mStickiedPostIconTint: Int
    private val mTextTypeBackgroundColor: Int
    private val mImageTypeBackgroundColor: Int
    private val mLinkTypeBackgroundColor: Int
    private val mVideoTypeBackgroundColor: Int
    private val mGifTypeBackgroundColor: Int
    private val mGalleryTypeBackgroundColor: Int
    private val mPostTypeTextColor: Int
    private val mSubredditColor: Int
    private val mUsernameColor: Int
    private val mModeratorColor: Int

    /** The account's followed, saved and favourited users; see [UserMarkIcon]. */
    private var mUserMarks: UserMarks = UserMarks.EMPTY
    private val mSpoilerBackgroundColor: Int
    private val mSpoilerTextColor: Int
    private val mFlairBackgroundColor: Int
    private val mFlairTextColor: Int
    private val mNSFWBackgroundColor: Int
    private val mNSFWTextColor: Int
    private val mArchivedIconTint: Int
    private val mLockedIconTint: Int
    private val mCrosspostIconTint: Int
    private val mMediaIndicatorIconTint: Int
    private val mMediaIndicatorBackgroundColor: Int
    private val mNoPreviewPostTypeBackgroundColor: Int
    private val mNoPreviewPostTypeIconTint: Int
    private val mUpvotedColor: Int
    private val mDownvotedColor: Int
    private val mVoteAndReplyUnavailableVoteButtonColor: Int
    private val mPostIconAndInfoColor: Int
    private val mDividerColor: Int
    private val mScale: Float
    private var mCompactThumbnailSizeDp: Int = 0
    private var mCompactThumbnailBoxSizePx: Int = 0

    // The inset the gallery grid's item decoration takes from each cell, for working out the cells'
    // boxes before layout. Half the decoration's offset, as PostGalleryGridLayoutItemDecoration halves it.
    private val mGalleryGridCellInsetPx: Int
    private val mDisplaySubredditName: Boolean
    private var mVoteButtonsOnTheRight: Boolean = false
    private var mNeedBlurNsfw: Boolean = false
    private var mDoNotBlurNsfwInNsfwSubreddits: Boolean = false
    private var mNeedBlurSpoiler: Boolean = false
    private var mShowElapsedTime: Boolean = false
    private var mTimeFormatPattern: String
    private var mShowDividerInCompactLayout: Boolean = false
    private var mShowAbsoluteNumberOfVotes: Boolean = false
    private var mAutoplay: Boolean = false
    private var mAutoplayNsfwVideos: Boolean = false
    private var mMuteAutoplayingVideos: Boolean = false
    private var mShowThumbnailOnTheLeftInCompactLayout: Boolean = false
    private var mHidePostTypeIndicator: Boolean = false
    private var mHideImageCountInGallery: Boolean = false
    private var mStartAutoplayVisibleAreaOffset: Double = 0.0
    private var mMuteNSFWVideo: Boolean = false
    private var mLongPressToHideToolbarInCompactLayout: Boolean = false
    private var mCompactLayoutToolbarHiddenByDefault: Boolean = false
    private var mDataSavingMode: Boolean = false
    private var mDisableImagePreview: Boolean = false
    private var mOnlyDisablePreviewInVideoAndGifPosts: Boolean = false
    private var mMarkPostsAsRead: Boolean = false
    private var mMarkPostsAsReadAfterVoting: Boolean = false
    private var mMarkPostsAsReadOnScroll: Boolean = false
    private var mHidePostType: Boolean = false
    private var mPostTypeTriangleIndicator: Boolean = false
    private var mHidePostFlair: Boolean = false
    private var mHideSubredditAndUserPrefix: Boolean = false
    private var mHideTheNumberOfVotes: Boolean = false
    private var mHideTheNumberOfComments: Boolean = false
    private var mLegacyAutoplayVideoControllerUI: Boolean = false
    private var mFixedHeightPreviewInCard: Boolean = false
    private var mHideTextPostContent: Boolean = false
    private var mEasierToWatchInFullScreen: Boolean = false
    private var mDisableProfileAvatarAnimation: Boolean = false
    private var mShowGalleryMediaAsGrid: Boolean = false
    private var mShowToolbarItemsBasedOnSpace: Boolean = false
    private var mDataSavingModeDefaultResolution: Int = 0
    private var mNonDataSavingModeDefaultResolution: Int = 0
    private var mSimultaneousAutoplayLimit: Int = 0
    private var mLongPressPostNonMediaAreaAction: String = SharedPreferencesUtils.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS
    private var mLongPressPostMediaAction: String = SharedPreferencesUtils.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS
    private var mHandleReadPost = false
    private val mExoCreator: ExoCreator
    private val mCallback: Callback
    private var canPlayVideo: Boolean = true
    private val mGalleryRecycledViewPool: RecyclerView.RecycledViewPool
    private val multiPlayPlayerSelector: MultiPlayPlayerSelector
    private var itemWidth: Int = 0

    // The same column in pixels, as laid out. Not itemWidth times the density: that is rounded to
    // a whole dp, and a box a pixel off the view's is a decode at the wrong size.
    private var itemWidthPx: Int = 0

    // Whether the feed is in more than one column, where its decoration cancels Card Layout 3's own
    // margins (PostFragmentBase.StaggeredGridLayoutManagerItemOffsetDecoration).
    private var multiColumn: Boolean = false

    // postHistorySharedPreferences will be null when being used in HistoryPostFragment.
    constructor(
        activity: BaseActivity,
        fragment: PostFragmentBase,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        executor: Executor,
        oauthRetrofit: Retrofit,
        redgifsRetrofit: Retrofit,
        streamableApiProvider: Provider<StreamableAPI>,
        shortClipOkHttpClient: OkHttpClient,
        imageHostOkHttpClient: OkHttpClient,
        customThemeWrapper: CustomThemeWrapper,
        locale: Locale,
        accessToken: String?,
        accountName: String,
        postType: Int,
        postLayout: Int,
        displaySubredditName: Boolean,
        sharedPreferences: SharedPreferences,
        currentAccountSharedPreferences: SharedPreferences,
        nsfwAndSpoilerSharedPreferences: SharedPreferences,
        postHistorySharedPreferences: SharedPreferences?,
        exoCreator: ExoCreator,
        callback: Callback,
    ) : super(DIFF_CALLBACK) {
        mActivity = activity
        mFragment = fragment
        mSharedPreferences = sharedPreferences
        mRedditDataRoomDatabase = redditDataRoomDatabase
        mExecutor = executor
        mOauthRetrofit = oauthRetrofit
        mStreamableApiProvider = streamableApiProvider
        mShortClipOkHttpClient = shortClipOkHttpClient
        mImageHostOkHttpClient = imageHostOkHttpClient
        mAccessToken = accessToken
        mAccountName = accountName
        mPostType = postType
        mDisplaySubredditName = displaySubredditName
        mNeedBlurNsfw =
            nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(accountName, SharedPreferencesUtils.BLUR_NSFW_BASE), true)
        mDoNotBlurNsfwInNsfwSubreddits =
            nsfwAndSpoilerSharedPreferences.getBoolean(
                AccountScope.key(accountName, SharedPreferencesUtils.DO_NOT_BLUR_NSFW_IN_NSFW_SUBREDDITS),
                false,
            )
        mNeedBlurSpoiler =
            nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(accountName, SharedPreferencesUtils.BLUR_SPOILER_BASE), false)
        mVoteButtonsOnTheRight = sharedPreferences.getBoolean(SharedPreferencesUtils.VOTE_BUTTONS_ON_THE_RIGHT_KEY, false)
        mShowElapsedTime = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ELAPSED_TIME_KEY, false)
        mTimeFormatPattern =
            sharedPreferences.getString(SharedPreferencesUtils.TIME_FORMAT_KEY, SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE)
                ?: SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE
        mShowDividerInCompactLayout = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_DIVIDER_IN_COMPACT_LAYOUT, true)
        mShowAbsoluteNumberOfVotes = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ABSOLUTE_NUMBER_OF_VOTES, true)
        val autoplayString =
            sharedPreferences.getString(SharedPreferencesUtils.VIDEO_AUTOPLAY, SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_NEVER)
                ?: SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_NEVER
        val networkType = Utils.getConnectedNetwork(activity)
        if (autoplayString.equals(SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_ALWAYS_ON)) {
            mAutoplay = true
        } else if (autoplayString.equals(SharedPreferencesUtils.VIDEO_AUTOPLAY_VALUE_ON_WIFI)) {
            mAutoplay = networkType == Utils.NETWORK_TYPE_WIFI
        }
        mAutoplayNsfwVideos = sharedPreferences.getBoolean(SharedPreferencesUtils.AUTOPLAY_NSFW_VIDEOS, true)
        mMuteAutoplayingVideos = sharedPreferences.getBoolean(SharedPreferencesUtils.MUTE_AUTOPLAYING_VIDEOS, true)
        mShowThumbnailOnTheLeftInCompactLayout =
            sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT, false)
        mHidePostTypeIndicator = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_POST_TYPE_INDICATOR, false)
        mHideImageCountInGallery = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_IMAGE_COUNT_IN_GALLERY, false)

        val resources = activity.resources
        mStartAutoplayVisibleAreaOffset =
            if (resources.configuration.orientation ==
                Configuration.ORIENTATION_PORTRAIT
            ) {
                sharedPreferences.getInt(SharedPreferencesUtils.START_AUTOPLAY_VISIBLE_AREA_OFFSET_PORTRAIT, 75) /
                    100.0
            } else {
                sharedPreferences.getInt(SharedPreferencesUtils.START_AUTOPLAY_VISIBLE_AREA_OFFSET_LANDSCAPE, 50) / 100.0
            }

        mMuteNSFWVideo = sharedPreferences.getBoolean(SharedPreferencesUtils.MUTE_NSFW_VIDEO, false)

        mLongPressToHideToolbarInCompactLayout =
            sharedPreferences.getBoolean(SharedPreferencesUtils.LONG_PRESS_TO_HIDE_TOOLBAR_IN_COMPACT_LAYOUT, false)
        mCompactLayoutToolbarHiddenByDefault =
            sharedPreferences.getBoolean(SharedPreferencesUtils.POST_COMPACT_LAYOUT_TOOLBAR_HIDDEN_BY_DEFAULT, false)

        val dataSavingModeString =
            sharedPreferences.getString(SharedPreferencesUtils.DATA_SAVING_MODE, SharedPreferencesUtils.DATA_SAVING_MODE_OFF)
                ?: SharedPreferencesUtils.DATA_SAVING_MODE_OFF
        if (dataSavingModeString.equals(SharedPreferencesUtils.DATA_SAVING_MODE_ALWAYS)) {
            mDataSavingMode = true
        } else if (dataSavingModeString.equals(SharedPreferencesUtils.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA)) {
            mDataSavingMode = networkType == Utils.NETWORK_TYPE_CELLULAR
        }
        mDisableImagePreview = sharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_IMAGE_PREVIEW, false)
        mOnlyDisablePreviewInVideoAndGifPosts =
            sharedPreferences.getBoolean(SharedPreferencesUtils.ONLY_DISABLE_PREVIEW_IN_VIDEO_AND_GIF_POSTS, false)
        mDisableProfileAvatarAnimation = sharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_PROFILE_AVATAR_ANIMATION, false)

        mPostHistorySharedPreferences = postHistorySharedPreferences
        if (postHistorySharedPreferences != null) {
            mMarkPostsAsRead =
                postHistorySharedPreferences.getBoolean(
                    AccountScope.key(accountName, SharedPreferencesUtils.MARK_POSTS_AS_READ_BASE),
                    false,
                )
            mMarkPostsAsReadAfterVoting =
                postHistorySharedPreferences.getBoolean(
                    AccountScope.key(accountName, SharedPreferencesUtils.MARK_POSTS_AS_READ_AFTER_VOTING_BASE),
                    false,
                )
            mMarkPostsAsReadOnScroll =
                postHistorySharedPreferences.getBoolean(
                    AccountScope.key(accountName, SharedPreferencesUtils.MARK_POSTS_AS_READ_ON_SCROLL_BASE),
                    false,
                )
            mHandleReadPost = true
        }

        mHidePostType = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_POST_TYPE, false)
        mPostTypeTriangleIndicator = sharedPreferences.getBoolean(SharedPreferencesUtils.POST_TYPE_TRIANGLE_INDICATOR, false)
        mHidePostFlair = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_POST_FLAIR, false)
        mHideSubredditAndUserPrefix = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_SUBREDDIT_AND_USER_PREFIX, false)
        mHideTheNumberOfVotes = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_THE_NUMBER_OF_VOTES, false)
        mHideTheNumberOfComments = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_THE_NUMBER_OF_COMMENTS, false)
        mLegacyAutoplayVideoControllerUI = sharedPreferences.getBoolean(SharedPreferencesUtils.LEGACY_AUTOPLAY_VIDEO_CONTROLLER_UI, false)
        mFixedHeightPreviewInCard = sharedPreferences.getBoolean(SharedPreferencesUtils.FIXED_HEIGHT_PREVIEW_IN_CARD, false)
        mHideTextPostContent = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_TEXT_POST_CONTENT, false)
        mEasierToWatchInFullScreen = sharedPreferences.getBoolean(SharedPreferencesUtils.EASIER_TO_WATCH_IN_FULL_SCREEN, false)
        mShowGalleryMediaAsGrid = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_GALLERY_MEDIA_AS_GRID, true)
        mShowToolbarItemsBasedOnSpace =
            sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_POST_AND_COMMENT_TOOLBAR_ITEMS_BASED_ON_SPACE, false)
        mDataSavingModeDefaultResolution =
            SharedPreferencesUtils.getInt(mSharedPreferences, SharedPreferencesUtils.REDDIT_VIDEO_DEFAULT_RESOLUTION, "360")
        mNonDataSavingModeDefaultResolution =
            SharedPreferencesUtils.getInt(mSharedPreferences, SharedPreferencesUtils.REDDIT_VIDEO_DEFAULT_RESOLUTION_NO_DATA_SAVING, "0")
        mSimultaneousAutoplayLimit =
            SharedPreferencesUtils.getInt(mSharedPreferences, SharedPreferencesUtils.SIMULTANEOUS_AUTOPLAY_LIMIT, "1")

        mPostLayout = postLayout
        mDefaultLinkPostLayout = SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.DEFAULT_LINK_POST_LAYOUT_KEY, "-1")

        mColorAccent = customThemeWrapper.colorAccent
        mCardViewBackgroundColor = customThemeWrapper.cardViewBackgroundColor
        mReadPostCardViewBackgroundColor = customThemeWrapper.readPostCardViewBackgroundColor
        mFilledCardViewBackgroundColor = customThemeWrapper.filledCardViewBackgroundColor
        mReadPostFilledCardViewBackgroundColor = customThemeWrapper.readPostFilledCardViewBackgroundColor
        mPrimaryTextColor = customThemeWrapper.primaryTextColor
        mSecondaryTextColor = customThemeWrapper.secondaryTextColor
        mPostTitleColor = customThemeWrapper.postTitleColor
        mPostContentColor = customThemeWrapper.postContentColor
        mReadPostTitleColor = customThemeWrapper.readPostTitleColor
        mReadPostContentColor = customThemeWrapper.readPostContentColor
        mStickiedPostIconTint = customThemeWrapper.stickiedPostIconTint
        mTextTypeBackgroundColor = customThemeWrapper.textTypeBackgroundColor
        mImageTypeBackgroundColor = customThemeWrapper.imageTypeBackgroundColor
        mLinkTypeBackgroundColor = customThemeWrapper.linkTypeBackgroundColor
        mVideoTypeBackgroundColor = customThemeWrapper.videoTypeBackgroundColor
        mGifTypeBackgroundColor = customThemeWrapper.gifTypeBackgroundColor
        mGalleryTypeBackgroundColor = customThemeWrapper.galleryTypeBackgroundColor
        mPostTypeTextColor = customThemeWrapper.postTypeTextColor
        mSubredditColor = customThemeWrapper.subreddit
        mUsernameColor = customThemeWrapper.username
        mModeratorColor = customThemeWrapper.moderator
        mSpoilerBackgroundColor = customThemeWrapper.spoilerBackgroundColor
        mSpoilerTextColor = customThemeWrapper.spoilerTextColor
        mFlairBackgroundColor = customThemeWrapper.flairBackgroundColor
        mFlairTextColor = customThemeWrapper.flairTextColor
        mNSFWBackgroundColor = customThemeWrapper.nsfwBackgroundColor
        mNSFWTextColor = customThemeWrapper.nsfwTextColor
        mArchivedIconTint = customThemeWrapper.archivedIconTint
        mLockedIconTint = customThemeWrapper.lockedIconTint
        mCrosspostIconTint = customThemeWrapper.crosspostIconTint
        mMediaIndicatorIconTint = customThemeWrapper.mediaIndicatorIconColor
        mMediaIndicatorBackgroundColor = customThemeWrapper.mediaIndicatorBackgroundColor
        mNoPreviewPostTypeBackgroundColor = customThemeWrapper.noPreviewPostTypeBackgroundColor
        mNoPreviewPostTypeIconTint = customThemeWrapper.noPreviewPostTypeIconTint
        mUpvotedColor = customThemeWrapper.upvoted
        mDownvotedColor = customThemeWrapper.downvoted
        mVoteAndReplyUnavailableVoteButtonColor = customThemeWrapper.voteAndReplyUnavailableButtonColor
        mPostIconAndInfoColor = customThemeWrapper.postIconAndInfoColor
        mDividerColor = customThemeWrapper.dividerColor

        mScale = resources.displayMetrics.density
        mCompactThumbnailSizeDp =
            SharedPreferencesUtils.getInt(
                sharedPreferences,
                SharedPreferencesUtils.POST_COMPACT_THUMBNAIL_SIZE,
                SharedPreferencesUtils.POST_COMPACT_THUMBNAIL_SIZE_DEFAULT_VALUE,
            )
        mCompactThumbnailBoxSizePx = Math.round(mCompactThumbnailSizeDp * mScale)
        mGalleryGridCellInsetPx = resources.getDimensionPixelSize(R.dimen.staggeredLayoutManagerItemOffset) / 2
        mGlide = Glide.with(mActivity)
        mMaxResolution = SharedPreferencesUtils.getInt(mSharedPreferences, SharedPreferencesUtils.POST_FEED_MAX_RESOLUTION, "5000000")
        mSaveMemoryCenterInsideDownsampleStrategy = SaveMemoryCenterInisdeDownsampleStrategy(mMaxResolution)
        mCustomThemeWrapper = customThemeWrapper
        mLocale = locale
        mExoCreator = exoCreator
        mCallback = callback

        mGalleryRecycledViewPool = RecyclerView.RecycledViewPool()
        multiPlayPlayerSelector =
            MultiPlayPlayerSelector(
                mSimultaneousAutoplayLimit,
                this::unifiedAutoplaySelection,
            )
    }

    fun setCanStartActivity(canStartActivity: Boolean) {
        this.canStartActivity = canStartActivity
    }

    override fun getItemViewType(position: Int): Int = viewTypeFor(getItem(position))

    /**
     * The view type a row showing `post` gets, or the layout's default while the post is not
     * loaded. Separate from [getItemViewType] so [CompactThumbnailPreloader] can ask what
     * a post will be drawn as without going through a position, which would ask Paging to load it.
     */
    private fun viewTypeFor(post: Post?): Int =
        when (mPostLayout) {
            SharedPreferencesUtils.POST_LAYOUT_GALLERY -> {
                if (post?.postType == Post.GALLERY_TYPE) VIEW_TYPE_POST_GALLERY_GALLERY_TYPE else VIEW_TYPE_POST_GALLERY
            }

            SharedPreferencesUtils.POST_LAYOUT_COMPACT, SharedPreferencesUtils.POST_LAYOUT_COMPACT_2 -> {
                val compact =
                    if (mPostLayout == SharedPreferencesUtils.POST_LAYOUT_COMPACT) {
                        VIEW_TYPE_POST_COMPACT
                    } else {
                        VIEW_TYPE_POST_COMPACT_2
                    }
                if (post?.postType == Post.LINK_TYPE || post?.postType == Post.NO_PREVIEW_LINK_TYPE) {
                    linkViewType(compact, VIEW_TYPE_POST_COMPACT)
                } else {
                    compact
                }
            }

            SharedPreferencesUtils.POST_LAYOUT_CARD -> {
                cardViewType(
                    post,
                    VIEW_TYPE_POST_CARD_TEXT_TYPE,
                    VIEW_TYPE_POST_CARD_WITH_PREVIEW_TYPE,
                    VIEW_TYPE_POST_CARD_VIDEO_AUTOPLAY_TYPE,
                    VIEW_TYPE_POST_CARD_GALLERY_TYPE,
                    VIEW_TYPE_POST_COMPACT,
                )
            }

            SharedPreferencesUtils.POST_LAYOUT_CARD_2 -> {
                cardViewType(
                    post,
                    VIEW_TYPE_POST_CARD_2_TEXT_TYPE,
                    VIEW_TYPE_POST_CARD_2_WITH_PREVIEW_TYPE,
                    VIEW_TYPE_POST_CARD_2_VIDEO_AUTOPLAY_TYPE,
                    VIEW_TYPE_POST_CARD_2_GALLERY_TYPE,
                    VIEW_TYPE_POST_CARD_2_COMPACT_LINK,
                )
            }

            else -> {
                cardViewType(
                    post,
                    VIEW_TYPE_POST_CARD_3_TEXT_TYPE,
                    VIEW_TYPE_POST_CARD_3_WITH_PREVIEW_TYPE,
                    VIEW_TYPE_POST_CARD_3_VIDEO_AUTOPLAY_TYPE,
                    VIEW_TYPE_POST_CARD_3_GALLERY_TYPE,
                    VIEW_TYPE_POST_COMPACT,
                )
            }
        }

    private fun cardViewType(
        post: Post?,
        text: Int,
        preview: Int,
        video: Int,
        gallery: Int,
        compact: Int,
    ): Int {
        if (post == null) return text
        return when (post.postType) {
            Post.VIDEO_TYPE -> {
                when {
                    shouldUseCompactLayout(post) -> compact
                    mAutoplay && (mAutoplayNsfwVideos || !post.isNSFW) && !post.isSpoiler -> video
                    else -> preview
                }
            }

            Post.GIF_TYPE, Post.IMAGE_TYPE -> {
                if (shouldUseCompactLayout(post)) compact else preview
            }

            Post.GALLERY_TYPE -> {
                if (shouldUseCompactLayout(post)) compact else gallery
            }

            Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> {
                if (shouldUseCompactLayout(post)) compact else linkViewType(preview, compact)
            }

            else -> {
                if (post.previews.isEmpty()) text else preview
            }
        }
    }

    private fun linkViewType(
        default: Int,
        compact: Int,
    ): Int =
        when (mDefaultLinkPostLayout) {
            SharedPreferencesUtils.POST_LAYOUT_CARD -> {
                VIEW_TYPE_POST_CARD_WITH_PREVIEW_TYPE
            }

            SharedPreferencesUtils.POST_LAYOUT_CARD_2 -> {
                VIEW_TYPE_POST_CARD_2_WITH_PREVIEW_TYPE
            }

            SharedPreferencesUtils.POST_LAYOUT_CARD_3 -> {
                VIEW_TYPE_POST_CARD_3_WITH_PREVIEW_TYPE
            }

            SharedPreferencesUtils.POST_LAYOUT_GALLERY -> {
                VIEW_TYPE_POST_GALLERY
            }

            SharedPreferencesUtils.POST_LAYOUT_COMPACT -> {
                compact
            }

            // The original compact feed keeps its own row for both compact link preferences.
            SharedPreferencesUtils.POST_LAYOUT_COMPACT_2 -> {
                if (default == VIEW_TYPE_POST_COMPACT) default else VIEW_TYPE_POST_COMPACT_2
            }

            else -> {
                default
            }
        }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_POST_CARD_VIDEO_AUTOPLAY_TYPE -> {
                when {
                    mDataSavingMode -> {
                        PostWithPreviewTypeViewHolder(ItemPostWithPreviewBinding.inflate(inflater, parent, false))
                    }

                    mLegacyAutoplayVideoControllerUI -> {
                        PostVideoAutoplayLegacyControllerViewHolder(
                            ItemPostVideoTypeAutoplayLegacyControllerBinding.inflate(inflater, parent, false),
                        )
                    }

                    else -> {
                        PostVideoAutoplayViewHolder(ItemPostVideoTypeAutoplayBinding.inflate(inflater, parent, false))
                    }
                }
            }

            VIEW_TYPE_POST_CARD_WITH_PREVIEW_TYPE -> {
                PostWithPreviewTypeViewHolder(ItemPostWithPreviewBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_CARD_GALLERY_TYPE -> {
                PostGalleryTypeViewHolder(ItemPostGalleryTypeBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_CARD_TEXT_TYPE -> {
                PostTextTypeViewHolder(ItemPostTextBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_COMPACT -> {
                if (mShowThumbnailOnTheLeftInCompactLayout) {
                    PostCompactLeftThumbnailViewHolder(ItemPostCompactBinding.inflate(inflater, parent, false))
                } else {
                    PostCompactRightThumbnailViewHolder(ItemPostCompactRightThumbnailBinding.inflate(inflater, parent, false))
                }
            }

            VIEW_TYPE_POST_COMPACT_2 -> {
                if (mShowThumbnailOnTheLeftInCompactLayout) {
                    PostCompact2LeftThumbnailViewHolder(ItemPostCompact2Binding.inflate(inflater, parent, false))
                } else {
                    PostCompact2RightThumbnailViewHolder(ItemPostCompact2RightThumbnailBinding.inflate(inflater, parent, false))
                }
            }

            VIEW_TYPE_POST_CARD_2_COMPACT_LINK -> {
                if (mShowThumbnailOnTheLeftInCompactLayout) {
                    PostCard2CompactLinkLeftThumbnailViewHolder(ItemPostCard2CompactLinkBinding.inflate(inflater, parent, false))
                } else {
                    PostCard2CompactLinkRightThumbnailViewHolder(
                        ItemPostCard2CompactLinkRightThumbnailBinding.inflate(inflater, parent, false),
                    )
                }
            }

            VIEW_TYPE_POST_GALLERY -> {
                PostGalleryViewHolder(ItemPostGalleryBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_GALLERY_GALLERY_TYPE -> {
                PostGalleryGalleryTypeViewHolder(ItemPostGalleryGalleryTypeBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_CARD_2_VIDEO_AUTOPLAY_TYPE -> {
                when {
                    mDataSavingMode -> {
                        PostCard2WithPreviewViewHolder(ItemPostCard2WithPreviewBinding.inflate(inflater, parent, false))
                    }

                    mLegacyAutoplayVideoControllerUI -> {
                        PostCard2VideoAutoplayLegacyControllerViewHolder(
                            ItemPostCard2VideoAutoplayLegacyControllerBinding.inflate(inflater, parent, false),
                        )
                    }

                    else -> {
                        PostCard2VideoAutoplayViewHolder(ItemPostCard2VideoAutoplayBinding.inflate(inflater, parent, false))
                    }
                }
            }

            VIEW_TYPE_POST_CARD_2_WITH_PREVIEW_TYPE -> {
                PostCard2WithPreviewViewHolder(ItemPostCard2WithPreviewBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_CARD_2_GALLERY_TYPE -> {
                PostCard2GalleryTypeViewHolder(ItemPostCard2GalleryTypeBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_CARD_2_TEXT_TYPE -> {
                PostCard2TextTypeViewHolder(ItemPostCard2TextBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_CARD_3_VIDEO_AUTOPLAY_TYPE -> {
                when {
                    mDataSavingMode -> {
                        PostMaterial3CardWithPreviewViewHolder(ItemPostCard3WithPreviewBinding.inflate(inflater, parent, false))
                    }

                    mLegacyAutoplayVideoControllerUI -> {
                        PostMaterial3CardVideoAutoplayLegacyControllerViewHolder(
                            ItemPostCard3VideoTypeAutoplayLegacyControllerBinding.inflate(inflater, parent, false),
                        )
                    }

                    else -> {
                        PostMaterial3CardVideoAutoplayViewHolder(ItemPostCard3VideoTypeAutoplayBinding.inflate(inflater, parent, false))
                    }
                }
            }

            VIEW_TYPE_POST_CARD_3_WITH_PREVIEW_TYPE -> {
                PostMaterial3CardWithPreviewViewHolder(ItemPostCard3WithPreviewBinding.inflate(inflater, parent, false))
            }

            VIEW_TYPE_POST_CARD_3_GALLERY_TYPE -> {
                PostMaterial3CardGalleryTypeViewHolder(ItemPostCard3GalleryTypeBinding.inflate(inflater, parent, false))
            }

            else -> {
                PostMaterial3CardTextTypeViewHolder(ItemPostCard3TextBinding.inflate(inflater, parent, false))
            }
        }
    }

    /** A view of the loaded items, excluding Paging placeholders without copying the batch. */
    private fun iconBatch(position: Int): List<Post> {
        val snapshot = snapshot()
        val start = position - snapshot.placeholdersBefore
        if (start !in snapshot.items.indices) return emptyList()
        return snapshot.items.subList(start, minOf(start + 100, snapshot.items.size))
    }

    /** One listener per holder. A rebind before layout should only load the current preview. */
    private fun previewLayoutListener(holder: RecyclerView.ViewHolder) =
        object : View.OnLayoutChangeListener {
            override fun onLayoutChange(
                view: View,
                left: Int,
                top: Int,
                right: Int,
                bottom: Int,
                oldLeft: Int,
                oldTop: Int,
                oldRight: Int,
                oldBottom: Int,
            ) {
                view.removeOnLayoutChangeListener(this)
                loadImage(holder)
            }
        }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val post = getItemByPosition(position)
        when (holder) {
            is PostViewHolder -> {
                holder.post = post
                if (post == null) return
                if (mHandleReadPost && post.isRead) {
                    holder.setItemViewBackgroundColor(true)
                    holder.titleTextView.setTextColor(mReadPostTitleColor)
                }
                bindAvatar(holder, post, position)
                bindPostInfo(holder, post)
                when (holder) {
                    is PostBaseViewHolder -> bindCard(holder, post)
                    is PostCompactBaseViewHolder -> bindCompact(holder, post)
                }
                val current = holder.bindingAdapterPosition
                if (current != RecyclerView.NO_POSITION) mCallback.currentlyBindItem(current)
                bindToolbar(holder)
            }

            is PostGalleryViewHolder -> {
                holder.binding.imageViewItemPostGallery.removeOnLayoutChangeListener(holder.previewLayoutListener)
                holder.post = post
                if (post != null) bindGalleryTile(holder, post)
            }

            is PostGalleryBaseGalleryTypeViewHolder -> {
                holder.post = post
                if (post != null) bindGalleryCarousel(holder, post)
            }
        }
    }

    private fun bindAvatar(holder: PostViewHolder, post: Post, position: Int) {
        if (mDisplaySubredditName) {
            if (post.authorNamePrefixed.equals(post.subredditNamePrefixed)) {
                if (post.authorIconUrl == null && !post.authorFullname.isNullOrEmpty()) {
                    mFragment.loadUserIcon(
                        iconBatch(position),
                        { subredditOrUserName, iconUrl ->
                            if (holder.post === post && holder.bindingAdapterPosition != RecyclerView.NO_POSITION &&
                                post.author.equals(subredditOrUserName)
                            ) {
                                if (iconUrl.isNullOrEmpty()) {
                                    mGlide
                                        .load(R.drawable.subreddit_default_icon)
                                        .apply(avatarOptions)
                                        .into(holder.iconGifImageView)
                                } else {
                                    mGlide
                                        .load(iconUrl)
                                        .apply(avatarOptions)
                                        .error(
                                            mGlide
                                                .load(R.drawable.subreddit_default_icon)
                                                .apply(avatarOptions),
                                        ).into(holder.iconGifImageView)
                                }

                                post.authorIconUrl = iconUrl
                            }
                        },
                    )
                } else if (!post.authorIconUrl.isNullOrEmpty()) {
                    if (mDisableProfileAvatarAnimation) {
                        mGlide
                            .asBitmap()
                            .load(post.authorIconUrl)
                            .transform(avatarCorners)
                            .error(
                                mGlide
                                    .load(R.drawable.subreddit_default_icon)
                                    .transform(avatarCorners),
                            ).into(holder.iconGifImageView)
                    } else {
                        mGlide
                            .load(post.authorIconUrl)
                            .transform(avatarCorners)
                            .error(
                                mGlide
                                    .load(R.drawable.subreddit_default_icon)
                                    .transform(avatarCorners),
                            ).into(holder.iconGifImageView)
                    }
                } else {
                    mGlide
                        .load(R.drawable.subreddit_default_icon)
                        .transform(avatarCorners)
                        .into(holder.iconGifImageView)
                }
            } else {
                if (post.subredditIconUrl == null) {
                    mFragment.loadIcon(post.subredditName, true, { subredditOrUserName, iconUrl ->
                        if (holder.post === post && holder.bindingAdapterPosition != RecyclerView.NO_POSITION &&
                            post.subredditName.equals(subredditOrUserName)
                        ) {
                            if (iconUrl.isNullOrEmpty()) {
                                mGlide
                                    .load(R.drawable.subreddit_default_icon)
                                    .transform(avatarCorners)
                                    .into(holder.iconGifImageView)
                            } else {
                                if (mDisableProfileAvatarAnimation) {
                                    mGlide
                                        .asBitmap()
                                        .load(iconUrl)
                                        .transform(avatarCorners)
                                        .error(
                                            mGlide
                                                .load(R.drawable.subreddit_default_icon)
                                                .transform(avatarCorners),
                                        ).into(holder.iconGifImageView)
                                } else {
                                    mGlide
                                        .load(iconUrl)
                                        .transform(avatarCorners)
                                        .error(
                                            mGlide
                                                .load(R.drawable.subreddit_default_icon)
                                                .transform(avatarCorners),
                                        ).into(holder.iconGifImageView)
                                }
                            }

                            post.subredditIconUrl = iconUrl
                        }
                    })
                } else if (!post.subredditIconUrl.isNullOrEmpty()) {
                    if (mDisableProfileAvatarAnimation) {
                        mGlide
                            .asBitmap()
                            .load(post.subredditIconUrl)
                            .transform(avatarCorners)
                            .error(
                                mGlide
                                    .load(R.drawable.subreddit_default_icon)
                                    .transform(avatarCorners),
                            ).into(holder.iconGifImageView)
                    } else {
                        mGlide
                            .load(post.subredditIconUrl)
                            .transform(avatarCorners)
                            .error(
                                mGlide
                                    .load(R.drawable.subreddit_default_icon)
                                    .transform(avatarCorners),
                            ).into(holder.iconGifImageView)
                    }
                } else {
                    mGlide
                        .load(R.drawable.subreddit_default_icon)
                        .transform(avatarCorners)
                        .into(holder.iconGifImageView)
                }
            }
        } else {
            if (post.authorIconUrl == null && !post.authorFullname.isNullOrEmpty()) {
                val authorName = post.author
                mFragment.loadUserIcon(
                    iconBatch(position),
                    { subredditOrUserName, iconUrl ->
                        if (holder.post === post && holder.bindingAdapterPosition != RecyclerView.NO_POSITION &&
                            authorName == subredditOrUserName
                        ) {
                            if (iconUrl.isNullOrEmpty()) {
                                mGlide
                                    .load(R.drawable.subreddit_default_icon)
                                    .apply(avatarOptions)
                                    .into(holder.iconGifImageView)
                            } else {
                                mGlide
                                    .load(iconUrl)
                                    .apply(avatarOptions)
                                    .error(
                                        mGlide
                                            .load(R.drawable.subreddit_default_icon)
                                            .apply(avatarOptions),
                                    ).into(holder.iconGifImageView)
                            }

                            post.authorIconUrl = iconUrl
                        }
                    },
                )
            } else if (!post.authorIconUrl.isNullOrEmpty()) {
                var requestBuilder =
                    mGlide
                        .load(post.authorIconUrl)
                        .transform(avatarCorners)
                        .error(
                            mGlide
                                .load(R.drawable.subreddit_default_icon)
                                .transform(avatarCorners),
                        )
                if (mDisableProfileAvatarAnimation) {
                    requestBuilder = requestBuilder.dontAnimate()
                }
                requestBuilder.into(holder.iconGifImageView)
            } else {
                mGlide
                    .load(R.drawable.subreddit_default_icon)
                    .transform(avatarCorners)
                    .into(holder.iconGifImageView)
            }
        }
    }

    private fun bindPostInfo(holder: PostViewHolder, post: Post) {
        if (mShowElapsedTime) {
            holder.postTimeTextView.setText(Utils.getElapsedTime(mActivity, post.postTimeMillis))
        } else {
            holder.postTimeTextView.setText(Utils.getFormattedTime(mLocale, post.postTimeMillis, mTimeFormatPattern))
        }

        holder.titleTextView.setText(post.title)
        if (!mHideTheNumberOfVotes) {
            holder.scoreTextView.setText(
                Utils.getNVotes(
                    mShowAbsoluteNumberOfVotes,
                    post.score + (if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) 0 else post.voteType),
                ),
            )
        } else {
            holder.scoreTextView.setText(mActivity.getString(R.string.vote))
        }

        holder.typeTextView?.visibility =
            if (mHidePostType || (mPostTypeTriangleIndicator && holder is PostCompactBaseViewHolder)) View.GONE else View.VISIBLE

        if (post.isLocked) {
            holder.lockedImageView?.visibility = View.VISIBLE
        }

        if (post.isNSFW) {
            holder.nsfwTextView?.visibility = View.VISIBLE
        }

        if (post.isSpoiler) {
            holder.spoilerTextView?.visibility = View.VISIBLE
        }

        if (holder.flairTextView != null && post.flair.isNotEmpty()) {
            if (mHidePostFlair) {
                holder.flairTextView?.visibility = View.GONE
            } else {
                holder.flairTextView?.visibility = View.VISIBLE
                holder.flairTextView?.let { Utils.setHTMLWithImageToTextView(it, post.flair, false) }
            }
        }

        if (post.isArchived) {
            holder.archivedImageView?.visibility = View.VISIBLE

            holder.upvoteButton.setIconTint(ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor))
            holder.scoreTextView.setTextColor(mVoteAndReplyUnavailableVoteButtonColor)
            holder.downvoteButton.setIconTint(ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor))
        }

        if (post.isCrosspost) {
            holder.crosspostImageView?.visibility = View.VISIBLE
        }

        when (post.voteType) {
            1 -> {
                holder.upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                holder.upvoteButton.setIconTint(ColorStateList.valueOf(mUpvotedColor))
                holder.scoreTextView.setTextColor(mUpvotedColor)
            }

            -1 -> {
                holder.downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                holder.downvoteButton.setIconTint(ColorStateList.valueOf(mDownvotedColor))
                holder.scoreTextView.setTextColor(mDownvotedColor)
            }
        }

        if (mPostType == PostType.SUBREDDIT && !mDisplaySubredditName && post.isStickied) {
            holder.stickiedPostImageView.visibility = View.VISIBLE
            mGlide.load(R.drawable.ic_thumbtack_24dp).into(holder.stickiedPostImageView)
        }

        if (holder.commentsCountButton != null) {
            if (!mHideTheNumberOfComments) {
                holder.commentsCountButton?.visibility = View.VISIBLE
                holder.commentsCountButton?.setText(Integer.toString(post.nComments))
            } else {
                holder.commentsCountButton?.visibility = View.GONE
            }
        }

        holder.saveButton?.setIconResource(
            if (post.isSaved) R.drawable.ic_bookmark_grey_24dp else R.drawable.ic_bookmark_border_grey_24dp,
        )
    }

    private fun bindCard(holder: PostBaseViewHolder, post: Post) {
        // A feed row has no flair line under the author, so the marker and the user tag
        // follow the name.
        val userColor = userColor(post)
        if (mHideSubredditAndUserPrefix) {
            holder.subredditTextView.setText(post.subredditName)
            holder.userTextView.setText(userTagged(post, post.author, userColor))
        } else {
            holder.subredditTextView.setText(post.subredditNamePrefixed)
            holder.userTextView.setText(userTagged(post, post.authorNamePrefixed, userColor))
        }

        holder.userTextView.setTextColor(userColor)

        when (holder) {
            is PostBaseVideoAutoplayViewHolder -> bindVideoCard(holder, post)
            is PostWithPreviewTypeViewHolder -> bindPreviewCard(holder, post)
            is PostBaseGalleryTypeViewHolder -> bindGalleryCard(holder, post)
            is PostTextTypeViewHolder -> {
                if (!mHideTextPostContent && !post.isSpoiler && !post.selfTextPlainTrimmed.isNullOrEmpty()) {
                    holder.contentTextView.visibility = View.VISIBLE
                    if (mHandleReadPost && post.isRead) {
                        holder.contentTextView.setTextColor(mReadPostContentColor)
                    }
                    holder.contentTextView.setText(post.selfTextPlainTrimmed)
                }
                applyTypeColor(holder.typeTextView, post.postType)
            }
        }
    }

    private fun bindVideoCard(holder: PostBaseVideoAutoplayViewHolder, post: Post) {
        holder.toroPlayer.previewImageView.visibility = View.VISIBLE
        val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
        val toroPlayer = holder.toroPlayer
        if (preview != null && !isSquarePreview(preview)) {
            toroPlayer.previewFrameLayout.squarePreview = false
            toroPlayer.aspectRatioFrameLayout.setAspectRatio(preview.previewWidth.toFloat() / preview.previewHeight)
            // Restated because a recycled holder may carry the centred scale type the
            // placeholder below sets, which would crop a real preview.
            toroPlayer.previewImageView.setScaleType(ImageView.ScaleType.FIT_START)
        } else {
            // The square is the wrapper's to impose, so that it can bound the height;
            // clearing the media3 frame's own ratio makes it honour that measurement.
            toroPlayer.aspectRatioFrameLayout.setAspectRatio(0f)
            toroPlayer.previewFrameLayout.maxHeight = getMaxPreviewHeight()
            toroPlayer.previewFrameLayout.squarePreview = true
            // Fitted rather than cropped, because the clip this still stands in for is
            // fitted: the PlayerView keeps media3's default fit mode, so a 16:9 video
            // in the square is shown whole between black bars. Cropping the still
            // would show the card one picture and then replace it with a smaller one.
            toroPlayer.previewImageView.setScaleType(ImageView.ScaleType.FIT_CENTER)
        }
        // Outside the branch above, because a squared card has a preview to draw as
        // often as a ratio-sized one does. Loading it only on the ratio path left
        // every video card in the feed blank under "Fixed Height in Card" until the
        // clip's first frame landed -- and permanently, for a card that never played.
        if (preview == null) {
            showNoPreviewPlaceholder(toroPlayer.previewImageView)
        } else {
            // The with-preview card's request, at the box this card measures to: sized
            // by the view instead, a recycled card decoded the still into the shape the
            // previous video left on it. The same request lets the preloader warm it.
            // Never blurred: a video that would be is not given an autoplay card.
            cardPreviewRequest(preview, false, false)
                .listener(toroPlayer.previewRequestListener)
                .into(toroPlayer.previewImageView)
        }
        if (!toroPlayer.isManuallyPaused) {
            val muted = mFragment.getMasterMutingOption() ?: (mMuteAutoplayingVideos || (post.isNSFW && mMuteNSFWVideo))
            toroPlayer.setVolume(if (muted) 0f else 1f)
        }

        holder.toroPlayer.loadVideo()
        applyTypeColor(holder.typeTextView, post.postType)
    }

    private fun bindPreviewCard(holder: PostWithPreviewTypeViewHolder, post: Post) {
        holder.imageView.removeOnLayoutChangeListener(holder.previewLayoutListener)
        // Both snippet slots start hidden on every bind, not only on a recycle: a
        // holder pulled off the scrap list is rebound without onViewRecycled, so the
        // snippet of the text post this card last held would otherwise stay on screen
        // under the next one -- a link post, which sets no snippet at all, or a text
        // post whose body wants it on the other side of the image.
        hideSnippetSlots(holder)
        // The play badge starts hidden for the same reason, and only the video and gif
        // branches below ever show it: without this, the badge of the gif card this
        // holder last carried stays over a text post's image -- a pairing the feed now
        // makes routine, since a text post with a body image shares this card with an
        // autoplay-off gif post.
        holder.videoOrGifIndicator.visibility = View.GONE
        if (post.postType == Post.VIDEO_TYPE) {
            holder.videoOrGifIndicator.setVisibility(if (mHidePostTypeIndicator) View.GONE else View.VISIBLE)
            holder.videoOrGifIndicator.setImageDrawable(ContextCompat.getDrawable(mActivity, R.drawable.ic_play_circle_36dp))
            holder.typeTextView?.setText(mActivity.getString(R.string.video))
        } else if (post.postType == Post.GIF_TYPE) {
            if (!mAutoplay) {
                holder.videoOrGifIndicator.setVisibility(if (mHidePostTypeIndicator) View.GONE else View.VISIBLE)
                holder.videoOrGifIndicator.setImageDrawable(
                    ContextCompat.getDrawable(mActivity, R.drawable.ic_play_circle_36dp),
                )
            }
            holder.typeTextView?.setText(mActivity.getString(R.string.gif))
        } else if (post.postType == Post.IMAGE_TYPE) {
            holder.typeTextView?.setText(mActivity.getString(R.string.image))
        } else if (post.postType == Post.LINK_TYPE || post.postType == Post.NO_PREVIEW_LINK_TYPE) {
            holder.typeTextView?.setText(mActivity.getString(R.string.link))
            holder.linkTextView.visibility = View.VISIBLE
            val domain = post.url?.let(Uri::parse)?.host
            holder.linkTextView.setText(domain)
            if (post.postType == Post.NO_PREVIEW_LINK_TYPE) {
                holder.imageViewNoPreviewGallery.visibility = View.VISIBLE
                holder.imageViewNoPreviewGallery.setImageResource(R.drawable.ic_link_day_night_24dp)
            }
        } else if (post.postType == Post.TEXT_TYPE) {
            holder.typeTextView?.setText(mActivity.getString(R.string.text))
            // Text post that also has a preview: keep the selftext snippet alongside the
            // image, honouring the "Hide Text Post Content" setting like the text holder.
            // The card reads in the same order the post detail does -- an image out of
            // the body keeps its place in the body, so a body of text, image, text does
            // not come out as text, text, image, and a preview Reddit built from a link
            // leads the card the way the detail's link holder leads with it. Both slots
            // were hidden on the way into this bind, so the one this post has nothing
            // for stays hidden.
            if (!mHideTextPostContent && !post.isSpoiler) {
                val hasBelowSlot = holder.contentTextViewBelowPreview != null
                bindSnippet(
                    holder.contentTextView,
                    PostCardPreviewStyle.snippetAbovePreview(post, hasBelowSlot),
                    post,
                )
                bindSnippet(
                    holder.contentTextViewBelowPreview,
                    PostCardPreviewStyle.snippetBelowPreview(post, hasBelowSlot),
                    post,
                )
            }
        }
        applyTypeColor(holder.typeTextView, post.postType)

        if (mDataSavingMode && mDisableImagePreview) {
            holder.imageViewNoPreviewGallery.visibility = View.VISIBLE
            // Every post type that reaches this card gets a glyph. A text post whose
            // preview came out of its own body reaches it too, and had no branch here:
            // its box was left empty, or showing the glyph of whatever post this
            // holder carried before, since onViewRecycled only hides the box and never
            // clears what is in it. The suppressed preview of a text post is an image,
            // which is not what the no-preview fallback says for a text post -- there
            // the post has no image at all.
            holder.imageViewNoPreviewGallery.setImageResource(
                if (post.postType ==
                    Post.TEXT_TYPE
                ) {
                    R.drawable.ic_image_day_night_24dp
                } else {
                    noPreviewIconFor(post.postType)
                },
            )
            // There is no still here to badge, whatever the video and gif branches
            // above decided.
            holder.videoOrGifIndicator.visibility = View.GONE
        } else if (mDataSavingMode && mOnlyDisablePreviewInVideoAndGifPosts &&
            (post.postType == Post.VIDEO_TYPE || post.postType == Post.GIF_TYPE)
        ) {
            holder.imageViewNoPreviewGallery.visibility = View.VISIBLE
            holder.imageViewNoPreviewGallery.setImageResource(R.drawable.ic_video_day_night_24dp)
            holder.videoOrGifIndicator.visibility = View.GONE
        } else {
            if (post.postType == Post.GIF_TYPE &&
                (
                    (
                        post.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit()) &&
                            !(mAutoplay && mAutoplayNsfwVideos)
                    ) ||
                        (post.isSpoiler && mNeedBlurSpoiler)
                )
            ) {
                holder.imageViewNoPreviewGallery.visibility = View.VISIBLE
                holder.imageViewNoPreviewGallery.setImageResource(R.drawable.ic_image_day_night_24dp)
                holder.videoOrGifIndicator.visibility = View.GONE
            } else {
                val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
                holder.preview = preview
                if (preview != null) {
                    holder.imageWrapperFrameLayout?.visibility = View.VISIBLE
                    holder.imageView.visibility = View.VISIBLE
                    PostCardPreviewStyle.applyPreviewShape(
                        holder.imageView,
                        preview,
                        post,
                        mFixedHeightPreviewInCard,
                        mAutoplay,
                        getMaxPreviewHeight(),
                    )
                    holder.imageView.addOnLayoutChangeListener(holder.previewLayoutListener)
                    // Hide placeholder since we have a preview (including thumbnail fallback)
                    holder.imageViewNoPreviewGallery.visibility = View.GONE
                } else {
                    holder.imageViewNoPreviewGallery.visibility = View.VISIBLE
                    if (post.postType == Post.VIDEO_TYPE) {
                        holder.imageViewNoPreviewGallery.setImageResource(R.drawable.ic_video_day_night_24dp)
                        holder.videoOrGifIndicator.visibility = View.GONE
                    } else if (post.postType == Post.IMAGE_TYPE || post.postType == Post.GIF_TYPE) {
                        holder.imageViewNoPreviewGallery.setImageResource(R.drawable.ic_image_day_night_24dp)
                        holder.videoOrGifIndicator.visibility = View.GONE
                    } else if (post.postType == Post.LINK_TYPE) {
                        holder.imageViewNoPreviewGallery.setImageResource(R.drawable.ic_link_day_night_24dp)
                    } else if (post.postType == Post.GALLERY_TYPE) {
                        holder.imageViewNoPreviewGallery.setImageResource(R.drawable.ic_gallery_day_night_24dp)
                    }
                }
            }
        }
    }

    private fun bindGalleryCard(holder: PostBaseGalleryTypeViewHolder, post: Post) {
        val gallerySize = post.gallery.size
        if (mDataSavingMode && mDisableImagePreview) {
            holder.noPreviewImageView.visibility = View.VISIBLE
            holder.noPreviewImageView.setImageResource(R.drawable.ic_gallery_day_night_24dp)
        } else {
            holder.frameLayout.visibility = View.VISIBLE
            // The image the user swiped to, not image one. The holder is recycled and
            // the inner list comes back at whatever position the last post left it, so
            // this has to be set from the post either way -- and because the post
            // carries it into the feed cache, a resume reopens the gallery where it was.
            val galleryPage = Math.max(0, Math.min(post.galleryPageIndex, gallerySize - 1))
            holder.imageIndexTextView.setText(
                mActivity.getString(R.string.image_index_in_gallery, galleryPage + 1, gallerySize),
            )
            val galleryList = holder.galleryRecyclerView
            val galleryLayout = galleryList.layoutManager
            // One rule for this and the post-detail header, in GalleryPagePlacement:
            // they draw the same carousel from the same recorded page, and while the
            // condition lived inline in both binds it drifted apart.
            val sameImages =
                holder.adapter
                    .showsImages(post.gallery)
            val atRightPage =
                galleryLayout is LinearLayoutManagerBugFixed &&
                    galleryLayout
                        .findFirstVisibleItemPosition() == galleryPage
            if (GalleryPagePlacement.shouldApplyPage(
                    !sameImages,
                    atRightPage,
                    holder.galleryTouchedByUser,
                    galleryList.getScrollState() == RecyclerView.SCROLL_STATE_IDLE,
                )
            ) {
                if (galleryLayout is LinearLayoutManagerBugFixed) {
                    // Offset zero, so the tile lands flush at the leading edge rather
                    // than merely visible and left for PagerSnapHelper to settle --
                    // that settle is a card that shows one image and shifts to another.
                    galleryLayout
                        .scrollToPositionWithOffset(galleryPage, 0)
                } else {
                    galleryList.scrollToPosition(galleryPage)
                }
            }
            val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
            // The tile adapter crops a square to fill it, and tells the two apart by
            // the height cap, which only the square gets.
            if (preview == null || galleryTileIsSquare(preview)) {
                holder.adapter.setMaxPreviewHeight(getMaxPreviewHeight())
                holder.adapter.setRatio(SQUARE_PREVIEW_RATIO)
            } else {
                holder.adapter.setMaxPreviewHeight(0)
                holder.adapter.setRatio(preview.previewHeight.toFloat() / preview.previewWidth)
            }
            // The box every tile decodes to, from the column rather than from the view,
            // so a recycled tile cannot decode to the shape the last post left on it and
            // the preloader can warm the page this card opens on at the same size.
            val tileWidth: Int = if (mShowGalleryMediaAsGrid) 0 else cardPreviewWidthPx()
            holder.adapter.setTileSize(tileWidth, galleryTileHeightPx(preview, tileWidth))
            holder.adapter.setDataSavingMode(mDataSavingMode)
            val blurGallery = shouldBlurGallery(post)
            holder.adapter.setBlurImage(blurGallery)
            holder.adapter.setAutoplayGif(shouldAutoplayGalleryGif(post, blurGallery))
            holder.adapter.setGalleryImages(post.gallery)
            resolveImageHostGallery(holder, post)
        }
        applyTypeColor(holder.typeTextView, post.postType)

        var layoutManager = holder.galleryRecyclerView.layoutManager
        if (mShowGalleryMediaAsGrid) {
            if (layoutManager !is GridLayoutManager) {
                layoutManager = GridLayoutManager(mActivity, 3)
                holder.galleryRecyclerView.setLayoutManager(layoutManager)
            }

            applyGalleryGridShape(holder, gallerySize)

            val padding = galleryGridPaddingPx()
            holder.galleryRecyclerView.setPadding(
                0,
                if ((holder is PostGalleryTypeViewHolder)) 0 else padding,
                padding,
                if ((holder is PostGalleryTypeViewHolder)) 0 else padding,
            )
            holder.adapter.setIsGridLayout(true)
            holder.imageIndexTextView.visibility = View.GONE
        } else {
            if (layoutManager !is LinearLayoutManagerBugFixed) {
                layoutManager = LinearLayoutManagerBugFixed(mActivity, RecyclerView.HORIZONTAL, false)
                holder.galleryRecyclerView.setLayoutManager(layoutManager)
            }

            holder.galleryRecyclerView.setPadding(0, 0, 0, 0)
            holder.adapter.setIsGridLayout(false)
            // Hide Image Count in Gallery: the holder hides it once when it is built,
            // and this bind would otherwise show it again on every post.
            holder.imageIndexTextView.setVisibility(if (mHideImageCountInGallery) View.GONE else View.VISIBLE)
        }
    }

    private fun bindCompact(holder: PostCompactBaseViewHolder, post: Post) {
        holder.applyCompactItemLayoutParams()

        // A compact row gives the author only what is left between the icon and the
        // timestamp, so its badges are handed over separately: BadgedNameTextView puts
        // them on a second line rather than let the name's ellipsis eat them.
        val compactUserColor = userColor(post)
        val inlineBadges = userBadges(post, compactUserColor, true)
        // Built only if the row turns out to need a second line for them. The two forms
        // differ only in the lead-in gap, so one exists exactly when the other does.
        val standaloneBadges =
            if (inlineBadges == null) {
                null
            } else {
                Supplier {
                    userBadges(post, compactUserColor, false) ?: inlineBadges
                }
            }
        val compactAuthor: String = if (mHideSubredditAndUserPrefix) post.author else post.authorNamePrefixed
        if (mDisplaySubredditName) {
            holder.nameTextView.setTextColor(mSubredditColor)
            holder.nameTextView.setNameAndBadges(
                if (mHideSubredditAndUserPrefix) post.subredditName else post.subredditNamePrefixed,
                null,
                null,
            )

            holder.usernameTextView.setTextColor(compactUserColor)
            holder.usernameTextView.setNameAndBadges(compactAuthor, inlineBadges, standaloneBadges)
            holder.usernameTextView.visibility = View.VISIBLE
        } else {
            holder.nameTextView.setTextColor(compactUserColor)
            holder.nameTextView.setNameAndBadges(compactAuthor, inlineBadges, standaloneBadges)
            holder.usernameTextView.visibility = View.GONE
        }

        holder.bottomConstraintLayout?.let { toolbar ->
            val params = toolbar.layoutParams
            params.height = if (mCompactLayoutToolbarHiddenByDefault) 0 else LinearLayout.LayoutParams.WRAP_CONTENT
            toolbar.layoutParams = params
        }

        if (mPostLayout == SharedPreferencesUtils.POST_LAYOUT_CARD_2 || mShowDividerInCompactLayout) {
            holder.divider.visibility = View.VISIBLE
        } else {
            holder.divider.visibility = View.GONE
        }

        if (showsCompactThumbnailBox(post)) {
            holder.relativeLayout.visibility = View.VISIBLE
            if (postHasPreviews(post)) {
                holder.imageView.visibility = View.VISIBLE
                // loadImage decides on the loading indicator: a thumbnail already in memory
                // must not show one, even for the frame before the listener hides it.
                loadImage(holder)
            } else {
                // Nothing to load. The indicator only ever goes away in loadImage's
                // success and failure callbacks, which never run when there is no image, so
                // a recycled holder that still carries a previous post's spinner would sit
                // here spinning forever. Reddit generates no preview at all for some posts,
                // such as the direct MP4 links r/baseball posts its highlights as.
                holder.loadingIndicator.visibility = View.GONE
                holder.noPreviewPostImageFrameLayout.visibility = View.VISIBLE
                holder.noPreviewPostImageView.setImageResource(noPreviewIconFor(post.postType))
            }
        }

        when (post.postType) {
            Post.IMAGE_TYPE -> {
                holder.typeTextView?.setText(R.string.image)
                if (mDataSavingMode && mDisableImagePreview) {
                    holder.noPreviewPostImageFrameLayout.visibility = View.VISIBLE
                    holder.noPreviewPostImageView.setImageResource(R.drawable.ic_image_day_night_24dp)
                }
            }

            Post.LINK_TYPE -> {
                holder.typeTextView?.setText(R.string.link)
                if (mDataSavingMode && mDisableImagePreview) {
                    holder.noPreviewPostImageFrameLayout.visibility = View.VISIBLE
                    holder.noPreviewPostImageView.setImageResource(R.drawable.ic_link_day_night_24dp)
                }

                holder.linkTextView?.visibility = View.VISIBLE
                val domain = post.url?.let(Uri::parse)?.host
                holder.linkTextView?.setText(domain)
            }

            Post.GIF_TYPE -> {
                holder.typeTextView?.setText(R.string.gif)
                if (mDataSavingMode && (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts)) {
                    holder.noPreviewPostImageFrameLayout.visibility = View.VISIBLE
                    holder.noPreviewPostImageView.setImageResource(R.drawable.ic_image_day_night_24dp)
                } else {
                    holder.playButtonImageView.setVisibility(if (mHidePostTypeIndicator) View.GONE else View.VISIBLE)
                    holder.playButtonImageView.setImageDrawable(
                        ContextCompat.getDrawable(mActivity, R.drawable.ic_play_circle_24dp),
                    )
                }
            }

            Post.VIDEO_TYPE -> {
                holder.typeTextView?.setText(R.string.video)
                if (mDataSavingMode && (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts)) {
                    holder.noPreviewPostImageFrameLayout.visibility = View.VISIBLE
                    holder.noPreviewPostImageView.setImageResource(R.drawable.ic_video_day_night_24dp)
                } else {
                    holder.playButtonImageView.setVisibility(if (mHidePostTypeIndicator) View.GONE else View.VISIBLE)
                    holder.playButtonImageView.setImageDrawable(
                        ContextCompat.getDrawable(mActivity, R.drawable.ic_play_circle_24dp),
                    )
                }
            }

            Post.NO_PREVIEW_LINK_TYPE -> {
                holder.typeTextView?.setText(R.string.link)

                if (holder.linkTextView != null) {
                    holder.linkTextView?.visibility = View.VISIBLE
                    val noPreviewLinkUrl = post.url
                    val noPreviewLinkDomain = noPreviewLinkUrl?.let(Uri::parse)?.host
                    holder.linkTextView?.setText(noPreviewLinkDomain)
                }
                holder.noPreviewPostImageFrameLayout.visibility = View.VISIBLE
                holder.noPreviewPostImageView.setImageResource(R.drawable.ic_link_day_night_24dp)
            }

            Post.GALLERY_TYPE -> {
                holder.typeTextView?.setText(R.string.gallery)
                if (mDataSavingMode && mDisableImagePreview) {
                    holder.noPreviewPostImageFrameLayout.visibility = View.VISIBLE
                    holder.noPreviewPostImageView.setImageResource(R.drawable.ic_gallery_day_night_24dp)
                } else {
                    holder.playButtonImageView.setVisibility(if (mHidePostTypeIndicator) View.GONE else View.VISIBLE)
                    holder.playButtonImageView.setImageDrawable(
                        ContextCompat.getDrawable(mActivity, R.drawable.ic_gallery_day_night_24dp),
                    )
                }
            }

            Post.TEXT_TYPE -> {
                holder.typeTextView?.setText(R.string.text)
            }
        }
        applyTypeColor(holder.typeTextView, post.postType)
        applyTriangleIndicator(holder, post.postType)
    }

    private fun bindToolbar(holder: PostViewHolder) {
        val width = if (mShowToolbarItemsBasedOnSpace) itemWidth else Int.MAX_VALUE
        holder.commentsCountButton?.visibility = if (width < 420) View.GONE else View.VISIBLE
        holder.saveButton?.visibility = if (width < 250) View.GONE else View.VISIBLE
        holder.shareButton?.visibility = if (width < 316) View.GONE else View.VISIBLE
    }

    private fun bindGalleryTile(holder: PostGalleryViewHolder, post: Post) {
        if (mHandleReadPost && post.isRead) {
            holder.itemView.setBackgroundTintList(ColorStateList.valueOf(mReadPostCardViewBackgroundColor))
            holder.binding.titleTextViewItemPostGallery.setTextColor(mReadPostTitleColor)
        }

        if (mDataSavingMode && (
                mDisableImagePreview ||
                    ((post.postType == Post.VIDEO_TYPE || post.postType == Post.GIF_TYPE) && mOnlyDisablePreviewInVideoAndGifPosts)
            )
        ) {
            holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.VISIBLE
            if (post.postType == Post.VIDEO_TYPE) {
                holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_video_day_night_24dp)
                holder.binding.videoOrGifIndicatorImageViewItemPostGallery.visibility = View.GONE
            } else if (post.postType == Post.IMAGE_TYPE || post.postType == Post.GIF_TYPE) {
                holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_image_day_night_24dp)
                holder.binding.videoOrGifIndicatorImageViewItemPostGallery.visibility = View.GONE
            } else if (post.postType == Post.LINK_TYPE) {
                holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_link_day_night_24dp)
            } else if (post.postType == Post.GALLERY_TYPE) {
                holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_gallery_day_night_24dp)
            }
        } else {
            when (post.postType) {
                Post.IMAGE_TYPE -> {
                    val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
                    holder.preview = preview
                    if (preview != null) {
                        holder.binding.imageViewItemPostGallery.visibility = View.VISIBLE

                        if (mFixedHeightPreviewInCard || (preview.previewWidth <= 0 || preview.previewHeight <= 0)) {
                            setSquarePreview(holder.binding.imageViewItemPostGallery, false)
                        } else {
                            setPreviewRatio(holder.binding.imageViewItemPostGallery, preview)
                        }
                        holder.binding.imageViewItemPostGallery.addOnLayoutChangeListener(holder.previewLayoutListener)
                        // Hide placeholder since we have a preview (including thumbnail fallback)
                        holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.GONE
                    } else {
                        holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.VISIBLE
                        holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_image_day_night_24dp)
                    }
                }

                Post.GIF_TYPE -> {
                    if (post.postType == Post.GIF_TYPE &&
                        (
                            (
                                post.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit()) &&
                                    !(mAutoplay && mAutoplayNsfwVideos)
                            ) ||
                                (post.isSpoiler && mNeedBlurSpoiler)
                        )
                    ) {
                        holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.VISIBLE
                        holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_image_day_night_24dp)
                    } else {
                        val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
                        holder.preview = preview
                        if (preview != null) {
                            holder.binding.imageViewItemPostGallery.visibility = View.VISIBLE
                            holder.binding.videoOrGifIndicatorImageViewItemPostGallery.setVisibility(
                                if (mHidePostTypeIndicator) View.GONE else View.VISIBLE,
                            )
                            holder.binding.videoOrGifIndicatorImageViewItemPostGallery.setImageDrawable(
                                ContextCompat.getDrawable(mActivity, R.drawable.ic_play_circle_36dp),
                            )

                            if (mFixedHeightPreviewInCard || (preview.previewWidth <= 0 || preview.previewHeight <= 0)) {
                                setSquarePreview(holder.binding.imageViewItemPostGallery, false)
                            } else {
                                setPreviewRatio(holder.binding.imageViewItemPostGallery, preview)
                            }
                            holder.binding.imageViewItemPostGallery.addOnLayoutChangeListener(holder.previewLayoutListener)
                        } else {
                            holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.VISIBLE
                            holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_image_day_night_24dp)
                        }
                    }
                }

                Post.VIDEO_TYPE -> {
                    val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
                    holder.preview = preview
                    if (preview != null) {
                        holder.binding.imageViewItemPostGallery.visibility = View.VISIBLE
                        holder.binding.videoOrGifIndicatorImageViewItemPostGallery.setVisibility(
                            if (mHidePostTypeIndicator) View.GONE else View.VISIBLE,
                        )
                        holder.binding.videoOrGifIndicatorImageViewItemPostGallery.setImageDrawable(
                            ContextCompat.getDrawable(mActivity, R.drawable.ic_play_circle_36dp),
                        )

                        if (mFixedHeightPreviewInCard || (preview.previewWidth <= 0 || preview.previewHeight <= 0)) {
                            setSquarePreview(holder.binding.imageViewItemPostGallery, false)
                        } else {
                            setPreviewRatio(holder.binding.imageViewItemPostGallery, preview)
                        }
                        holder.binding.imageViewItemPostGallery.addOnLayoutChangeListener(holder.previewLayoutListener)
                        // Hide placeholder since we have a preview (including thumbnail fallback)
                        holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.GONE
                    } else {
                        holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.VISIBLE
                        holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_video_day_night_24dp)
                    }
                }

                Post.LINK_TYPE -> {
                    val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
                    holder.preview = preview
                    if (preview != null) {
                        holder.binding.imageViewItemPostGallery.visibility = View.VISIBLE
                        holder.binding.videoOrGifIndicatorImageViewItemPostGallery.setVisibility(
                            if (mHidePostTypeIndicator) View.GONE else View.VISIBLE,
                        )
                        holder.binding.videoOrGifIndicatorImageViewItemPostGallery.setImageDrawable(
                            ContextCompat.getDrawable(mActivity, R.drawable.ic_link_post_type_indicator_day_night_24dp),
                        )

                        if (mFixedHeightPreviewInCard || (preview.previewWidth <= 0 || preview.previewHeight <= 0)) {
                            setSquarePreview(holder.binding.imageViewItemPostGallery, false)
                        } else {
                            setPreviewRatio(holder.binding.imageViewItemPostGallery, preview)
                        }
                        holder.binding.imageViewItemPostGallery.addOnLayoutChangeListener(holder.previewLayoutListener)
                        // Hide placeholder since we have a preview (including thumbnail fallback)
                        holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.GONE
                    } else {
                        holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.VISIBLE
                        holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_link_day_night_24dp)
                    }
                }

                Post.NO_PREVIEW_LINK_TYPE -> {
                    holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.VISIBLE
                    holder.binding.imageViewNoPreviewItemPostGallery.setImageResource(R.drawable.ic_link_day_night_24dp)
                }

                Post.TEXT_TYPE -> {
                    holder.binding.titleTextViewItemPostGallery.visibility = View.VISIBLE
                    holder.binding.titleTextViewItemPostGallery.setText(post.title)
                }
            }
        }
    }

    private fun bindGalleryCarousel(holder: PostGalleryBaseGalleryTypeViewHolder, post: Post) {
        if (mHandleReadPost && post.isRead) {
            holder.itemView.setBackgroundTintList(ColorStateList.valueOf(mReadPostCardViewBackgroundColor))
        }

        if (mDataSavingMode && mDisableImagePreview) {
            holder.noPreviewImageView.visibility = View.VISIBLE
            holder.noPreviewImageView.setImageResource(R.drawable.ic_gallery_day_night_24dp)
        } else {
            val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
            holder.preview = preview

            holder.frameLayout.visibility = View.VISIBLE
            holder.imageIndexTextView.setText(mActivity.getString(R.string.image_index_in_gallery, 1, post.gallery.size))
            if (preview != null) {
                if (mFixedHeightPreviewInCard || (preview.previewWidth <= 0 || preview.previewHeight <= 0)) {
                    holder.adapter.setMaxPreviewHeight(getMaxPreviewHeight())
                    holder.adapter.setRatio(SQUARE_PREVIEW_RATIO)
                } else {
                    holder.adapter.setMaxPreviewHeight(0)
                    holder.adapter.setRatio(preview.previewHeight.toFloat() / preview.previewWidth)
                }
            } else {
                holder.adapter.setMaxPreviewHeight(getMaxPreviewHeight())
                holder.adapter.setRatio(SQUARE_PREVIEW_RATIO)
            }
            // No tile box: this layout's columns are only measured once laid out, so the
            // tiles size themselves from their views.
            holder.adapter.setDataSavingMode(mDataSavingMode)
            val blurGallery = shouldBlurGallery(post)
            holder.adapter.setBlurImage(blurGallery)
            holder.adapter.setAutoplayGif(shouldAutoplayGalleryGif(post, blurGallery))
            holder.adapter.setGalleryImages(post.gallery)
            resolveImageHostGallery(holder, post)
        }
    }

    /**
     * Size a preview to a square, as tall as the column it sits in is wide. See
     * [PostCardPreviewStyle.squareShape], which holds this rule and the reasons for it.
     */
    private fun setSquarePreview(
        imageView: AspectRatioGifImageView,
        letterbox: Boolean,
    ) {
        PostCardPreviewStyle.squareShape(imageView, letterbox, getMaxPreviewHeight())
    }

    /**
     * Shows `text` in one of a card's selftext snippet slots, or leaves that slot hidden when
     * the body has nothing for it -- a card whose image opens the body has no words above it, one
     * whose body ends with its image has none below, and a card led by Reddit's own preview of a
     * link has none above at all.
     */
    private fun bindSnippet(
        slot: TextView?,
        text: String?,
        post: Post,
    ) {
        if (slot == null || text == null || text.isEmpty()) {
            return
        }
        slot.setTextColor(if (mHandleReadPost && post.isRead) mReadPostContentColor else mPostContentColor)
        slot.setText(text)
        slot.visibility = View.VISIBLE
    }

    /**
     * Hides both of a card's selftext snippet slots, the one above the preview and the one below
     * it. Called at the top of every bind of this holder, so only the slot the bound post asks for
     * is made visible again.
     */
    private fun hideSnippetSlots(holder: PostWithPreviewTypeViewHolder) {
        holder.contentTextView?.visibility = View.GONE
        holder.contentTextViewBelowPreview?.visibility = View.GONE
    }

    /**
     * Whether `post`'s letterboxed square gets an autoplaying video card's black bars rather
     * than the card colour. See [PostCardPreviewStyle.letterboxWithVideoBars].
     */
    private fun letterboxWithVideoBars(post: Post): Boolean = PostCardPreviewStyle.letterboxWithVideoBars(post, mAutoplay)

    /**
     * Whether `preview` is drawn by [setSquarePreview] rather than
     * [setPreviewRatio]. See [PostCardPreviewStyle.squarePreview].
     */
    private fun isSquarePreview(preview: Post.Preview): Boolean = PostCardPreviewStyle.squarePreview(preview, mFixedHeightPreviewInCard)

    /**
     * Size a preview from the dimensions Reddit reported for it, the behaviour when "Fixed Height
     * in Card" is off. See [PostCardPreviewStyle.ratioShape].
     */
    private fun setPreviewRatio(
        imageView: AspectRatioGifImageView,
        preview: Post.Preview,
    ) {
        PostCardPreviewStyle.ratioShape(imageView, preview)
    }

    /**
     * Draws the standing "video, no preview" glyph where the still would go.
     *
     * Reddit does not generate a preview for every video post -- MLB highlights on r/baseball
     * are posted as direct MP4 links and have none -- and the autoplay card makes its preview view
     * visible whether or not there is anything to put in it. Left empty it is a black rectangle
     * with the player's buffering spinner turning on top of it, which reads as a card stuck
     * loading. This is the same placeholder the no-preview link and gallery cards already use.
     */
    private fun showNoPreviewPlaceholder(previewImageView: ImageView) {
        mGlide.clear(previewImageView)
        applyNoPreviewPlaceholder(previewImageView)
    }

    /**
     * The placeholder's appearance on its own, without cancelling any request.
     *
     * Separate because a load that has just failed reports it from inside Glide's own callback,
     * where clearing the request it is reporting on is not allowed.
     */
    private fun applyNoPreviewPlaceholder(previewImageView: ImageView) {
        previewImageView.setScaleType(ImageView.ScaleType.CENTER)
        previewImageView.setImageResource(R.drawable.ic_video_day_night_24dp)
    }

    /**
     * The glyph a card shows where a preview would go when the post has none.
     *
     * Mirrors what the compact and card layouts already draw for a post whose preview is
     * suppressed by data saving, so a post with no preview and one with a hidden preview look the
     * same rather than each having its own empty state.
     */
    private fun noPreviewIconFor(postType: Int): Int {
        when (postType) {
            Post.VIDEO_TYPE -> return R.drawable.ic_video_day_night_24dp
            Post.IMAGE_TYPE, Post.GIF_TYPE -> return R.drawable.ic_image_day_night_24dp
            Post.GALLERY_TYPE -> return R.drawable.ic_gallery_day_night_24dp
            else -> return R.drawable.ic_link_day_night_24dp
        }
    }

    /**
     * Fills a seeded image-host album in with its real images, once the album page has been read.
     *
     * The card is already a gallery card showing the cover Reddit previewed, so this only ever adds
     * tiles: nothing blanks, and the index badge goes from 1/1 to 1/N in place. Resolved albums are
     * cached, so scrolling back to a card, or opening the post, costs nothing and shows the full
     * count in the first frame.
     *
     * A scrape that fails leaves the cover tile, which is a card that still shows the post and still
     * opens the album on tap -- the same outcome the row would have had without any of this.
     */
    private fun resolveImageHostGallery(
        holder: PostBaseGalleryTypeViewHolder,
        post: Post,
    ) {
        if (holder.fetchAlbumCancellable != null) {
            holder.fetchAlbumCancellable?.cancel()
            holder.fetchAlbumCancellable = null
        }
        val imageHost = post.imageHost
        val pageUrl = post.url
        if (post.isImageHostGalleryResolved || imageHost == null || pageUrl == null) {
            return
        }

        val cancellable = FetchImageHostMedia.Cancellable()
        holder.fetchAlbumCancellable = cancellable
        FetchImageHostMedia.fetchAlbumInRecyclerViewAdapter(
            mExecutor,
            mainHandler,
            mImageHostOkHttpClient,
            imageHost,
            pageUrl,
            cancellable,
            { media ->
                post.setResolvedImageHostGallery(
                    FetchImageHostMedia.toGallery(media, post.subredditName, post.id),
                )
                // Only when this holder is still the one that asked: a fling rebinds it to
                // another post while the page is still being read.
                if (holder.fetchAlbumCancellable === cancellable && holder.post === post) {
                    holder.fetchAlbumCancellable = null
                    // The grid was shaped for the single cover tile the card was seeded with.
                    if (mShowGalleryMediaAsGrid) {
                        applyGalleryGridShape(holder, post.gallery.size)
                    }
                    holder.adapter.setGalleryImages(post.gallery)
                    // The page the user is on, not page one. The seeded card held a single
                    // tile, so a resume that reopened on image nine put the carousel back at
                    // the cover the moment the album arrived and overwrote nine with zero.
                    val gallerySize = post.gallery.size
                    val galleryPage = Math.max(0, Math.min(post.galleryPageIndex, gallerySize - 1))
                    holder.imageIndexTextView.setText(
                        mActivity.getString(R.string.image_index_in_gallery, galleryPage + 1, gallerySize),
                    )
                    // Not under a finger: the album landing while the user is already swiping
                    // the cover must not pull the carousel back.
                    if (galleryPage > 0 &&
                        holder.galleryRecyclerView.getScrollState() == RecyclerView.SCROLL_STATE_IDLE
                    ) {
                        holder.galleryRecyclerView.scrollToPosition(galleryPage)
                    }
                }
            },
        )
    }

    /**
     * The same fill-in for the Gallery post layout, whose rows are a separate holder.
     *
     * Without it an image-host album in that layout keeps the single cover tile it was seeded with
     * for good -- nothing else ever reads the page -- so the card reads 1/1 and its carousel has
     * nothing to swipe to. Shorter than the card version because this layout's badge is a fixed
     * "1 of N" and it restores no page, so there is only the tile list to put back.
     */
    private fun resolveImageHostGallery(
        holder: PostGalleryBaseGalleryTypeViewHolder,
        post: Post,
    ) {
        if (holder.fetchAlbumCancellable != null) {
            holder.fetchAlbumCancellable?.cancel()
            holder.fetchAlbumCancellable = null
        }
        val imageHost = post.imageHost
        val pageUrl = post.url
        if (post.isImageHostGalleryResolved || imageHost == null || pageUrl == null) {
            return
        }

        val cancellable = FetchImageHostMedia.Cancellable()
        holder.fetchAlbumCancellable = cancellable
        FetchImageHostMedia.fetchAlbumInRecyclerViewAdapter(
            mExecutor,
            mainHandler,
            mImageHostOkHttpClient,
            imageHost,
            pageUrl,
            cancellable,
            { media ->
                post.setResolvedImageHostGallery(
                    FetchImageHostMedia.toGallery(media, post.subredditName, post.id),
                )
                // Only when this holder is still the one that asked: a fling rebinds it to
                // another post while the page is still being read.
                if (holder.fetchAlbumCancellable === cancellable && holder.post === post) {
                    holder.fetchAlbumCancellable = null
                    holder.adapter.setGalleryImages(post.gallery)
                    holder.imageIndexTextView.setText(
                        mActivity.getString(R.string.image_index_in_gallery, 1, post.gallery.size),
                    )
                }
            },
        )
    }

    /**
     * Reads `post`'s album page ahead of the row that will draw it, for the preloader warming
     * the rows the feed is about to reach.
     *
     * An album is seeded with one tile until its page has been read, and a one-tile carousel cannot
     * be swiped and reads 1/1. Resolving on bind means every card wears that for the length of a
     * page load; resolving ahead of the viewport means the card is a real carousel in its first
     * frame -- and so is the post opened from it, which shares the cache.
     */
    fun prefetchImageHostAlbum(post: Post) {
        val imageHost = post.imageHost
        val pageUrl = post.url
        if (imageHost == null || pageUrl == null || post.isImageHostGalleryResolved) {
            return
        }
        FetchImageHostMedia.prefetch(mImageHostOkHttpClient, imageHost, pageUrl)
    }

    /**
     * Ceiling for a fixed-height preview: half the feed's visible height.
     *
     * A square preview is as tall as its column is wide. In portrait a column is never
     * especially wide, so that lands well, but in landscape a column can be wider than the screen
     * is tall -- measured at one column on a phone, the preview alone came to more than two
     * screenfuls. Deriving the ceiling from the viewport instead of the width keeps a post's header
     * and the top of the next post on screen at any column count and any orientation.
     */
    private fun getMaxPreviewHeight(): Int = mActivity.resources.displayMetrics.heightPixels / 2

    private fun getSuitablePreview(previews: ArrayList<Post.Preview>): Post.Preview? {
        if (previews.isEmpty()) return null
        val start = if (mDataSavingMode && previews.size > 2) previews.size / 2 else 0
        var preview = previews[start]
        if (preview.previewWidth.toLong() * preview.previewHeight > mMaxResolution) {
            for (i in previews.lastIndex downTo 1) {
                preview = previews[i]
                if (preview.previewWidth.toLong() * preview.previewHeight <= mMaxResolution) break
            }
        }
        return preview
    }

    private fun getSuitablePreviewWithThumbnailFallback(
        previews: ArrayList<Post.Preview>,
        thumbnailUrl: String?,
    ): Post.Preview? =
        getSuitablePreview(previews)
            ?: thumbnailUrl?.takeIf(::hasValidThumbnailFallback)?.let { Post.Preview(it, 0, 0, "", "") }

    // Reddit also sends sentinel values like "self", "spoiler" and "nsfw".
    private fun hasValidThumbnailFallback(thumbnailUrl: String?): Boolean = thumbnailUrl?.startsWith("http") == true

    private fun shouldUseCompactLayout(post: Post): Boolean = post.previews.isEmpty() && !hasValidThumbnailFallback(post.thumbnailUrl)

    /**
     * Whether a gallery post may animate its gifs in the feed (issue #382). This is the same rule
     * an autoplaying video post follows — Settings -&gt; Video -&gt; "Video Autoplay" (already folded
     * into [mAutoplay] together with the Wi-Fi check), skipping NSFW posts when "Autoplay
     * NSFW videos" is off, and skipping spoilers — plus two of its own: a blurred gallery keeps its
     * still, and so does the grid layout, where every tile is on screen at once and animating them
     * would mean pulling every gif in the gallery at full size.
     */
    private fun shouldAutoplayGalleryGif(
        post: Post,
        blurGallery: Boolean,
    ): Boolean =
        mAutoplay && !blurGallery && !mShowGalleryMediaAsGrid &&
            !((!mAutoplayNsfwVideos && post.isNSFW) || post.isSpoiler) &&
            post.hasGalleryGif()

    /**
     * The scroll-idle hook that decides which gif cards animate.
     *
     * Registered on whatever RecyclerView hosts this adapter, so every feed gets the behaviour
     * without its fragment wiring anything.
     */
    private val gifAutoplayScrollListener: RecyclerView.OnScrollListener =
        object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(
                recyclerView: RecyclerView,
                newState: Int,
            ) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    updateAnimatedGifs(recyclerView)
                }
            }
        }

    private var attachedRecyclerView: RecyclerView? = null

    private val gifAutoplayUpdate =
        Runnable {
            attachedRecyclerView?.let(::updateAnimatedGifs)
        }

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        attachedRecyclerView = recyclerView
        recyclerView.addOnScrollListener(gifAutoplayScrollListener)
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        recyclerView.removeOnScrollListener(gifAutoplayScrollListener)
        recyclerView.removeCallbacks(gifAutoplayUpdate)
        attachedRecyclerView = null
    }

    /**
     * Re-runs the gif selection once the current burst of binds has settled.
     *
     * [gifAutoplayScrollListener] only hears genuine scroll-state transitions, so a feed
     * that has just loaded -- or one whose rows resized under a late-arriving preview -- would sit
     * on stills until the user scrolled. Debounced because a screenful of rows binds at once.
     */
    private fun scheduleGifAutoplayUpdate() {
        val recyclerView = attachedRecyclerView ?: return
        recyclerView.removeCallbacks(gifAutoplayUpdate)
        recyclerView.postDelayed(gifAutoplayUpdate, 100)
    }

    /**
     * Swaps gif cards between their still and their animation so that only the card being
     * autoplayed pulls the gif down.
     *
     * Every gif card used to start loading its full-size original the moment it bound, so a
     * screenful of them fetched several multi-megabyte files at once and each card sat blank until
     * its own finished -- Glide cannot decode a gif frame until the whole file has arrived. The
     * preview is a small still that is already on its way, so binding to that first gives the card
     * something to show immediately, and the animation is fetched only for the card the same rule
     * would have autoplayed a video on.
     *
     * That rule is deliberately the video one: Settings -&gt; Video -&gt; "Autoplay Videos
     * Visible Area Offset" and "Simultaneous Autoplay Limit", the nsfw/spoiler blur, and the data
     * saving switches that suppress a gif preview outright. The limit is one budget across both --
     * see [unifiedAutoplaySelection].
     */
    private fun updateAnimatedGifs(recyclerView: RecyclerView) {
        val layoutManager = recyclerView.layoutManager
        if (layoutManager == null) {
            return
        }

        // null means no limit, in which case every card that is visible enough animates.
        val selected = if (mSimultaneousAutoplayLimit < 0) null else unifiedAutoplaySelection(recyclerView)

        for (i in 0 until layoutManager.childCount) {
            val child = layoutManager.getChildAt(i)
            if (child == null) {
                continue
            }
            val holder = recyclerView.getChildViewHolder(child)
            val mediaView = gifMediaView(holder)
            if (mediaView == null) {
                continue
            }
            // Every gif card on screen is visited, not just the winners: one that has dropped below
            // the threshold has to be put back to its still.
            val animate =
                ToroUtil.visibleAreaOffset(mediaView, recyclerView) >= mStartAutoplayVisibleAreaOffset &&
                    (selected == null || selected.contains(holder.bindingAdapterPosition))
            setGifAnimating(holder, animate)
        }
    }

    /**
     * The adapter positions allowed to autoplay right now -- video rows and gif cards ranked
     * against one another by position and handed the same
     * [SharedPreferencesUtils.SIMULTANEOUS_AUTOPLAY_LIMIT] budget -- or null for a container
     * the budget does not cover.
     *
     * Videos are selected by Toro and gifs here, so without a shared ranking each population
     * would spend the limit separately and a setting of one would autoplay one of each. Both sides
     * call this and act on the same answer: [MultiPlayPlayerSelector] keeps only the players
     * named here, and [updateAnimatedGifs] animates only the gif cards named here.
     *
     * Null for the gallery containers nested inside a card, whose player order is an index
     * within that gallery and so means nothing next to a feed position; those keep the old
     * first-N-candidates behaviour.
     */
    private fun unifiedAutoplaySelection(recyclerView: RecyclerView): Set<Int>? {
        if (recyclerView !== attachedRecyclerView || mSimultaneousAutoplayLimit < 0) {
            return null
        }
        val layoutManager = recyclerView.layoutManager
        if (layoutManager == null) {
            return Collections.emptySet()
        }

        val candidates = ArrayList<Int>()
        for (i in 0 until layoutManager.childCount) {
            val child = layoutManager.getChildAt(i)
            if (child == null) {
                continue
            }
            val holder = recyclerView.getChildViewHolder(child)
            val position = holder.bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION) {
                continue
            }
            if (holder is PostBaseVideoAutoplayViewHolder) {
                // The same question Toro asks of its own candidates.
                if (holder.wantsToPlay()) {
                    candidates.add(position)
                }
            } else {
                val mediaView = gifMediaView(holder)
                if (mediaView != null &&
                    ToroUtil.visibleAreaOffset(mediaView, recyclerView) >= mStartAutoplayVisibleAreaOffset
                ) {
                    candidates.add(position)
                }
            }
        }

        candidates.sort()
        val selected = HashSet<Int>()
        for (i in 0 until Math.min(candidates.size, mSimultaneousAutoplayLimit)) {
            selected.add(candidates[i])
        }
        return selected
    }

    /**
     * The media view of a card that may animate a gif, or null when this holder is not one -- not a
     * gif post, blurred, preview-suppressed by data saving, or autoplay off. Video posts are
     * excluded because Toro already drives those.
     */
    private fun gifMediaView(holder: RecyclerView.ViewHolder): View? {
        val post: Post
        val mediaView: View
        if (holder is PostWithPreviewTypeViewHolder) {
            post = holder.post ?: return null
            mediaView = holder.imageView
        } else if (holder is PostGalleryViewHolder) {
            post = holder.post ?: return null
            mediaView = holder.binding.imageViewItemPostGallery
        } else {
            return null
        }

        if (post.postType != Post.GIF_TYPE || !mAutoplay) {
            return null
        }
        if (mDataSavingMode && (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts)) {
            return null
        }
        val blurImage =
            (
                post.isNSFW && mNeedBlurNsfw &&
                    !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit()) &&
                    !(mAutoplay && mAutoplayNsfwVideos)
            ) ||
                (post.isSpoiler && mNeedBlurSpoiler)
        return if (blurImage) null else mediaView
    }

    /** Loads the animation or the still into `holder`, if it is not already showing it. */
    private fun setGifAnimating(
        holder: RecyclerView.ViewHolder,
        animating: Boolean,
    ) {
        val post: Post
        val preview: Post.Preview?
        val imageView: ImageView
        val listener: RequestListener<Drawable>
        val showing: Boolean
        if (holder is PostWithPreviewTypeViewHolder) {
            val previewHolder = holder
            showing = previewHolder.animatingGif
            post = previewHolder.post ?: return
            preview = previewHolder.preview
            imageView = previewHolder.imageView
            listener = previewHolder.glideRequestListener
        } else if (holder is PostGalleryViewHolder) {
            val galleryHolder = holder
            showing = galleryHolder.animatingGif
            post = galleryHolder.post ?: return
            preview = galleryHolder.preview
            imageView = galleryHolder.binding.imageViewItemPostGallery
            listener = galleryHolder.requestListener
        } else {
            return
        }

        if (showing == animating) {
            return
        }
        // Every reason to do nothing is settled before the flag moves. Recording a swap that was
        // then skipped would latch the card into a state it never entered, and the guard above
        // would keep it there once the missing piece arrived.
        if (preview == null) {
            return
        }
        val gifUrl = post.url
        if (animating && gifUrl == null) {
            // Glide clears the view for a null model, which would drop the still the card is
            // already showing in exchange for nothing.
            return
        }

        if (holder is PostWithPreviewTypeViewHolder) {
            holder.animatingGif = animating
        } else if (holder is PostGalleryViewHolder) {
            holder.animatingGif = animating
        }

        if (animating) {
            // The still rides along as the thumbnail so the card keeps showing something for the
            // seconds the original takes to arrive, instead of blanking back to the placeholder.
            mGlide
                .load(gifUrl)
                .listener(listener)
                .thumbnail(
                    mGlide
                        .load(preview.previewUrl)
                        .centerInside()
                        .downsample(mSaveMemoryCenterInsideDownsampleStrategy),
                ).centerInside()
                .downsample(mSaveMemoryCenterInsideDownsampleStrategy)
                .into(imageView)
        } else {
            mGlide
                .load(preview.previewUrl)
                .listener(listener)
                .centerInside()
                .downsample(mSaveMemoryCenterInsideDownsampleStrategy)
                .into(imageView)
        }
    }

    /**
     * The request a with-preview card draws its picture with, sized to the box that card will
     * measure to. One builder for the row's own load and for the preload that warms it; Glide keys
     * its memory cache on url, size and transformation, so anything that differs between the two
     * costs a second decode and leaves the pop-in in place.
     *
     * @param crop whether the card centre-crops the picture to a square; see
     *             [cardPreviewCrops]
     */
    private fun cardPreviewRequest(
        preview: Post.Preview,
        blurImage: Boolean,
        crop: Boolean,
    ): RequestBuilder<Drawable> {
        val width = cardPreviewWidthPx()
        val height =
            PostCardPreviewStyle.previewHeightPx(
                preview,
                mFixedHeightPreviewInCard,
                getMaxPreviewHeight(),
                width,
            )
        var builder = mGlide.load(preview.previewUrl)
        if (blurImage) {
            builder = builder.apply(RequestOptions.bitmapTransform(BlurTransformation(50, 10)))
        } else if (crop) {
            // Decoded to cover the square and cut to it, so the card's centre crop is 1:1 rather
            // than an enlargement of a picture fitted inside it.
            builder = builder.centerCrop().downsample(mSaveMemoryCenterInsideDownsampleStrategy.filling())
        } else {
            builder = builder.centerInside().downsample(mSaveMemoryCenterInsideDownsampleStrategy)
        }
        // Only when both are known: override(0, 0) is not a size, and Glide would rather wait for
        // the view than be told that.
        return if (width > 0 && height > 0) builder.override(width, height) else builder
    }

    /**
     * Width in pixels of the image a with-preview card draws.
     *
     * `itemWidthPx` is the item as laid out, which is the whole card in the card-1 layout.
     * Card 2 draws inside a card with a 16dp margin on each side, resolved to pixels the way a
     * layout resolves it. Card 3's item is the card itself, inset by those margins too -- except in
     * a multi-column feed, whose decoration cancels them, leaving the item the card's width. Zero
     * until the feed has been laid out once, which is the signal to leave the size to the view.
     */
    private fun cardPreviewWidthPx(): Int {
        if (itemWidthPx <= 0) {
            return 0
        }
        val inset =
            mPostLayout == SharedPreferencesUtils.POST_LAYOUT_CARD_2 ||
                (mPostLayout == SharedPreferencesUtils.POST_LAYOUT_CARD_3 && !multiColumn)
        return Math.max(0, itemWidthPx - (if (inset) 2 * Math.round(16 * mScale) else 0))
    }

    /**
     * Whether a with-preview card centre-crops `post`'s `preview` to its square, which
     * decides how the picture is decoded. A video card's still is fitted, never cropped.
     */
    private fun cardPreviewCrops(
        post: Post,
        preview: Post.Preview,
    ): Boolean = PostCardPreviewStyle.cropsSquare(preview, post, mFixedHeightPreviewInCard, mAutoplay)

    /**
     * Whether `post`'s card blurs its preview, which is part of the request's cache key.
     */
    private fun shouldBlurPreview(post: Post): Boolean =
        (
            post.isNSFW && mNeedBlurNsfw &&
                !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit()) &&
                !(post.postType == Post.GIF_TYPE && mAutoplay && mAutoplayNsfwVideos)
        ) ||
            (post.isSpoiler && mNeedBlurSpoiler)

    private fun getTypeColor(postType: Int): Int {
        when (postType) {
            Post.VIDEO_TYPE -> return mVideoTypeBackgroundColor
            Post.GIF_TYPE -> return mGifTypeBackgroundColor
            Post.IMAGE_TYPE -> return mImageTypeBackgroundColor
            Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> return mLinkTypeBackgroundColor
            Post.GALLERY_TYPE -> return mGalleryTypeBackgroundColor
            else -> return mTextTypeBackgroundColor
        }
    }

    private fun createRoundedBackground(
        color: Int,
        cornerRadiusDp: Float,
    ): GradientDrawable {
        val background = GradientDrawable()
        background.setShape(GradientDrawable.RECTANGLE)
        background.setColor(color)
        background.setCornerRadius(cornerRadiusDp * mScale)
        return background
    }

    private fun applyTypeColor(
        typeTextView: CustomTextView?,
        postType: Int,
    ) {
        if (typeTextView == null) return
        val color = getTypeColor(postType)
        typeTextView.setBackgroundColor(color)
        typeTextView.setBorderColor(color)
    }

    private fun applyTriangleIndicator(
        holder: PostCompactBaseViewHolder,
        postType: Int,
    ) {
        // The indicator lives in both the preview-image wrapper and the no-preview placeholder
        // frame; only one of those frames is visible at a time, so colouring both keeps the
        // triangle visible whether or not the post has a usable preview image.
        applyTriangleIndicator(holder.postTypeIndicatorView, postType)
        applyTriangleIndicator(holder.noPreviewPostTypeIndicatorView, postType)
    }

    private fun applyTriangleIndicator(
        indicatorView: PostTypeIndicatorView?,
        postType: Int,
    ) {
        if (indicatorView == null) return
        if (mPostTypeTriangleIndicator && !mHidePostType) {
            indicatorView.setIndicatorColor(getTypeColor(postType))
            indicatorView.visibility = View.VISIBLE
        } else {
            indicatorView.visibility = View.GONE
        }
    }

    private fun loadImage(holder: RecyclerView.ViewHolder) {
        if (holder is PostWithPreviewTypeViewHolder) {
            holder.loadingIndicator.visibility = View.VISIBLE
            val post = holder.post ?: return
            val preview = holder.preview
            // A gif letterboxed in its square gets the black bars an autoplaying video card draws
            // around its clip (the #000000 behind that card's PlayerView); every other card keeps
            // the card colour behind its still. Cleared rather than left, because this holder may
            // have carried the bars, or the transparent-image backdrop, for the post before.
            if (preview != null && isSquarePreview(preview) && letterboxWithVideoBars(post)) {
                holder.imageView.setBackgroundColor(Color.BLACK)
            } else {
                holder.imageView.setBackground(null)
            }
            if (preview != null) {
                val blurImage = shouldBlurPreview(post)
                // The still, always -- a gif card starts on its preview even with autoplay on, and
                // only swaps to the animation once it is the card being autoplayed. See
                // updateAnimatedGifs. The flag has to follow, because this runs on an in-place
                // rebind too (a vote, a save, the read-state recolour) where the holder is not
                // recycled: leaving it set would have setGifAnimating believe the card was already
                // animating and decline to swap the animation back in.
                holder.animatingGif = false
                // Sized through cardPreviewRequest rather than by the view, so that the preloader
                // warming this row ahead of the scroll asks Glide for the same box and the bitmap
                // it decoded is the one this load finds in the memory cache.
                val imageRequestBuilder =
                    cardPreviewRequest(preview, blurImage, cardPreviewCrops(post, preview))
                        .listener(holder.glideRequestListener)
                imageRequestBuilder.into(holder.imageView)
                if (post.postType == Post.GIF_TYPE) {
                    scheduleGifAutoplayUpdate()
                }
            }
        } else if (holder is PostCompactBaseViewHolder) {
            val compactHolder = holder
            val post = compactHolder.post ?: return
            // Reset to the rounded-edge shape (not null): it feeds clipToOutline the 8dp rounded
            // outline so opaque thumbnails keep rounded corners (Infinity parity), and it also
            // clears any transparent-image backdrop left on a recycled holder. The requestListener
            // swaps in the (also-rounded) transparent backdrop when the loaded image needs it.
            // Cache the drawable once per holder so scrolling doesn't re-inflate it every bind.
            if (compactHolder.thumbnailRoundedEdgeBackground == null) {
                compactHolder.thumbnailRoundedEdgeBackground =
                    ContextCompat.getDrawable(mActivity, R.drawable.thumbnail_compact_layout_rounded_edge)
            }
            compactHolder.imageView.setBackground(compactHolder.thumbnailRoundedEdgeBackground)
            val thumbnailRequest = compactThumbnailRequest(post)
            if (thumbnailRequest != null) {
                val request =
                    thumbnailRequest
                        .error(R.drawable.ic_error_outline_black_day_night_24dp)
                        .listener(compactHolder.requestListener)
                        .into(compactHolder.imageView)
                        .getRequest()
                // A thumbnail Glide already holds in memory -- which CompactThumbnailPreloader sees to
                // for rows about to scroll in -- is set, and reported to the listener, inside into()
                // itself. Only one still on its way gets the spinner.
                compactHolder.loadingIndicator.setVisibility(if (request != null && request.isRunning()) View.VISIBLE else View.GONE)
            } else {
                compactHolder.loadingIndicator.visibility = View.GONE
            }
        } else if (holder is PostGalleryViewHolder) {
            holder.binding.progressBarItemPostGallery.visibility = View.VISIBLE
            holder.binding.imageViewItemPostGallery.setBackground(null)
            val post = holder.post ?: return
            val preview = holder.preview
            if (preview != null) {
                val blurImage =
                    (
                        post.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit()) &&
                            !(post.postType == Post.GIF_TYPE && mAutoplay && mAutoplayNsfwVideos)
                    ) ||
                        (post.isSpoiler && mNeedBlurSpoiler)
                // The still, always; updateAnimatedGifs swaps in the animation for the card that is
                // being autoplayed. The flag follows the load for the same reason as above.
                holder.animatingGif = false
                val imageRequestBuilder = mGlide.load(preview.previewUrl).listener(holder.requestListener)

                if (blurImage) {
                    imageRequestBuilder
                        .apply(RequestOptions.bitmapTransform(BlurTransformation(50, 10)))
                        .into(holder.binding.imageViewItemPostGallery)
                } else {
                    imageRequestBuilder
                        .centerInside()
                        .downsample(
                            mSaveMemoryCenterInsideDownsampleStrategy,
                        ).into(holder.binding.imageViewItemPostGallery)
                }
                if (post.postType == Post.GIF_TYPE) {
                    scheduleGifAutoplayUpdate()
                }
            }
        }
    }

    /**
     * Picks the Reddit preview to show in the square compact/card-2 thumbnail box. `previews`
     * is ordered [source, resolutions ascending] (see ParsePost); Reddit's resolution rungs
     * are a prefix of 108/216/320/640/960/1080 px wide. We choose the smallest rung whose shorter
     * side still covers the box, so Glide down-scales it (crisp) instead of up-scaling a tiny rung
     * (the blur in issue #339). When no rung is large enough (e.g. wide/short banners) we fall back
     * to the largest available rung rather than the source, keeping the download bounded (Reddit
     * rungs cap at 1080px wide) instead of pulling the uncapped original. The box size comes from the
     * Thumbnail size preference at the device's density, so shrinking the box also shrinks the rung
     * we download rather than leaving it pinned to the largest size the setting offers.
     */
    private fun getBestPreviewForCompactThumbnail(previews: ArrayList<Post.Preview>): Post.Preview {
        // Largest available rung (or the source itself when it's the only entry, e.g. galleries).
        var best = previews.last()
        for (i in previews.lastIndex downTo 1) {
            val preview = previews[i]
            if (Math.min(preview.previewWidth, preview.previewHeight) >= mCompactThumbnailBoxSizePx) {
                best = preview
            } else {
                break
            }
        }
        return best
    }

    /**
     * The request a compact row makes for `post`'s thumbnail, or null when there is no url to
     * load. The row and [CompactThumbnailPreloader] both build from this, which is what makes a
     * warmed thumbnail the one the row asks for: Glide's memory cache is keyed on the url, the size
     * and the transformation, and a request that differed in any of them would decode a second copy.
     *
     * So two things the row used to leave to Glide are spelled out. The size is the box's, which
     * the ImageView fills exactly in every compact layout; naming it also lets the load start as the
     * row binds, off screen during a prefetch, instead of waiting for the view to be measured. And
     * the center crop is the one into() derived from the view's scaleType, which a preload has no view
     * to derive from.
     */
    private fun compactThumbnailRequest(post: Post): RequestBuilder<Drawable>? {
        var url: String? = null
        val previews = post.previews
        if (previews.isNotEmpty()) {
            url = getBestPreviewForCompactThumbnail(previews).previewUrl
        } else {
            // Use thumbnail as fallback for compact view
            val thumbnailUrl = post.thumbnailUrl
            if (hasValidThumbnailFallback(thumbnailUrl)) {
                url = thumbnailUrl
            }
        }
        if (url == null) {
            return null
        }

        val request = mGlide.load(url).override(mCompactThumbnailBoxSizePx)
        if ((post.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())) ||
            (post.isSpoiler && mNeedBlurSpoiler)
        ) {
            return request.transform(BlurTransformation(50, 2))
        }
        return request.optionalCenterCrop()
    }

    /**
     * Whether a compact row shows its thumbnail box for `post`, holding either the thumbnail or,
     * for a post with no preview, the no-preview glyph.
     */
    private fun showsCompactThumbnailBox(post: Post): Boolean {
        val textPostWithPreview = post.postType == Post.TEXT_TYPE && postHasPreviews(post)
        return ((post.postType != Post.TEXT_TYPE && post.postType != Post.NO_PREVIEW_LINK_TYPE) || textPostWithPreview) &&
            !(mDataSavingMode && mDisableImagePreview)
    }

    private fun postHasPreviews(post: Post): Boolean = !post.previews.isEmpty()

    /**
     * The requests and boxes that warming [post]'s row would need, empty when that row draws no
     * picture this preloader can get ahead of.
     *
     * Covers both families, because the pop-in is the same on either: a compact row's square
     * thumbnail, and a card's full-width picture -- its preview, a video card's still, the gallery
     * tile the card opens on, or every cell of its gallery grid. Everything comes from the builders
     * the rows themselves use, which is what makes the warmed bitmap the one they find.
     */
    fun previewPreloadRequests(post: Post): List<PreloadRequest> {
        val viewType = viewTypeFor(post)
        if (viewType == VIEW_TYPE_POST_CARD_GALLERY_TYPE ||
            viewType == VIEW_TYPE_POST_CARD_2_GALLERY_TYPE ||
            viewType == VIEW_TYPE_POST_CARD_3_GALLERY_TYPE
        ) {
            return if (mShowGalleryMediaAsGrid) galleryGridPreloadRequests(post) else asList(galleryPreloadRequest(post))
        }
        return asList(previewPreloadRequest(post, viewType))
    }

    private fun asList(request: PreloadRequest?): List<PreloadRequest> =
        if (request == null) Collections.emptyList() else Collections.singletonList(request)

    // previewPreloadRequests for every row but a gallery card's.
    private fun previewPreloadRequest(
        post: Post,
        viewType: Int,
    ): PreloadRequest? {
        if (viewType == VIEW_TYPE_POST_COMPACT || viewType == VIEW_TYPE_POST_COMPACT_2 ||
            viewType == VIEW_TYPE_POST_CARD_2_COMPACT_LINK
        ) {
            if (!showsCompactThumbnailBox(post) || !postHasPreviews(post)) {
                return null
            }
            val request = compactThumbnailRequest(post)
            return if (request == null) null else PreloadRequest(request, mCompactThumbnailBoxSizePx, mCompactThumbnailBoxSizePx)
        }

        val videoAutoplayType =
            viewType == VIEW_TYPE_POST_CARD_VIDEO_AUTOPLAY_TYPE ||
                viewType == VIEW_TYPE_POST_CARD_2_VIDEO_AUTOPLAY_TYPE ||
                viewType == VIEW_TYPE_POST_CARD_3_VIDEO_AUTOPLAY_TYPE
        // Data saving builds a with-preview card for the autoplay type (onCreateViewHolder), so
        // only without it is the row a video card drawing its unblurred still.
        val videoStill = videoAutoplayType && !mDataSavingMode
        if (!videoAutoplayType &&
            viewType != VIEW_TYPE_POST_CARD_WITH_PREVIEW_TYPE &&
            viewType != VIEW_TYPE_POST_CARD_2_WITH_PREVIEW_TYPE &&
            viewType != VIEW_TYPE_POST_CARD_3_WITH_PREVIEW_TYPE
        ) {
            return null
        }
        // A blurred gif card draws the no-preview icon instead of its picture, so there is nothing
        // to warm; the same exclusion the bind makes.
        if (post.postType == Post.GIF_TYPE && shouldBlurPreview(post) &&
            !(mAutoplay && mAutoplayNsfwVideos && post.isNSFW)
        ) {
            return null
        }
        // The same preview the card picks, so the url matches too.
        val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
        if (preview == null) {
            return null
        }
        val width = cardPreviewWidthPx()
        val height =
            PostCardPreviewStyle.previewHeightPx(
                preview,
                mFixedHeightPreviewInCard,
                getMaxPreviewHeight(),
                width,
            )
        if (width <= 0 || height <= 0) {
            // The feed has not been laid out yet, so the row would not decode to a known box
            // either and a preload could only miss.
            return null
        }
        return PreloadRequest(
            cardPreviewRequest(
                preview,
                !videoStill && shouldBlurPreview(post),
                !videoStill && cardPreviewCrops(post, preview),
            ),
            width,
            height,
        )
    }

    /**
     * The page a gallery card opens on, warmed at the tile's box through the tile's own builder,
     * so the card arrives with its picture in place. The page after it is the tile adapter's to
     * warm once the card is bound.
     */
    private fun galleryPreloadRequest(post: Post): PreloadRequest? {
        val gallery = post.gallery
        if ((mDataSavingMode && mDisableImagePreview) || gallery.isEmpty()) {
            return null
        }
        val preview = getSuitablePreviewWithThumbnailFallback(post.previews, post.thumbnailUrl)
        val width = cardPreviewWidthPx()
        val height = galleryTileHeightPx(preview, width)
        if (width <= 0 || height <= 0) {
            return null
        }
        val page = Math.max(0, Math.min(post.galleryPageIndex, gallery.size - 1))
        val still =
            GalleryTileStill.url(
                gallery[page],
                width,
                mSaveMemoryCenterInsideDownsampleStrategy.threshold,
                mDataSavingMode,
            )
        if (still == null) {
            // Nothing but the animation, which is loaded only once autoplay settles on the tile.
            return null
        }
        return PreloadRequest(
            PostGalleryTypeImageRecyclerViewAdapter.tileRequest(
                mGlide,
                still,
                false,
                shouldBlurGallery(post),
                preview == null || galleryTileIsSquare(preview),
                mSaveMemoryCenterInsideDownsampleStrategy,
                width,
                height,
            ),
            width,
            height,
        )
    }

    /**
     * Every cell of a gallery card's grid, warmed at its box through the cell's own builder: the
     * grid shows them all at once, so the card arrives with none of them blank.
     */
    private fun galleryGridPreloadRequests(post: Post): List<PreloadRequest> {
        val gallery = post.gallery
        if ((mDataSavingMode && mDisableImagePreview) || gallery.isEmpty()) {
            return Collections.emptyList()
        }
        val space = galleryGridSpacePx()
        val spanCount = galleryGridSpanCount(gallery.size)
        val blur = shouldBlurGallery(post)
        val cells = galleryGridCellCount(gallery.size)
        val requests = ArrayList<PreloadRequest>(cells)
        for (i in 0 until cells) {
            val cell = GalleryGridCell.widthPx(space, spanCount, i % spanCount, mGalleryGridCellInsetPx)
            // The cell's own choice of still (PostGalleryTypeImageRecyclerViewAdapter.loadImage).
            val still =
                GalleryTileStill.url(
                    gallery[i],
                    0,
                    mSaveMemoryCenterInsideDownsampleStrategy.threshold,
                    mDataSavingMode,
                )
            if (cell <= 0 || still == null) {
                continue
            }
            requests.add(
                PreloadRequest(
                    PostGalleryTypeImageRecyclerViewAdapter.gridCellRequest(
                        mGlide,
                        still,
                        false,
                        blur,
                        mSaveMemoryCenterInsideDownsampleStrategy,
                        cell,
                    ),
                    cell,
                    cell,
                ),
            )
        }
        return requests
    }

    /**
     * Shapes a gallery card's grid for `gallerySize` images: its columns, which the item
     * decoration has to agree with, how many cells are bound while the card is prefetched off screen
     * (all of them, rather than the two a nested list is given by default), and the cells' boxes,
     * known before layout so each decodes off screen and finds what the preloader warmed. On every
     * bind, and again when an image-host album arrives after the card was bound with its cover.
     */
    private fun applyGalleryGridShape(
        holder: PostBaseGalleryTypeViewHolder,
        gallerySize: Int,
    ) {
        val layoutManager = holder.galleryRecyclerView.layoutManager
        if (layoutManager !is GridLayoutManager) {
            return
        }
        val spanCount = galleryGridSpanCount(gallerySize)
        layoutManager.setSpanCount(spanCount)
        layoutManager.setInitialPrefetchItemCount(galleryGridCellCount(gallerySize))
        if (holder.galleryRecyclerView.itemDecorationCount > 0) {
            val itemDecoration = holder.galleryRecyclerView.getItemDecorationAt(0)
            if (itemDecoration is PostGalleryGridLayoutItemDecoration) {
                itemDecoration.spanCount = spanCount
            }
        }
        holder.adapter.setGridGeometry(galleryGridSpacePx(), spanCount, mGalleryGridCellInsetPx)
    }

    // Columns of a gallery card's grid (GalleryGridCell.spanCount).
    private fun galleryGridSpanCount(gallerySize: Int): Int = GalleryGridCell.spanCount(gallerySize)

    // Cells a gallery card's grid shows (GalleryGridCell.cellCount).
    private fun galleryGridCellCount(gallerySize: Int): Int = GalleryGridCell.cellCount(gallerySize)

    /**
     * The width a gallery card's grid divides between its columns: the card's picture width less
     * the end padding the bind gives the grid, or 0 before the feed has been laid out.
     */
    private fun galleryGridSpacePx(): Int {
        val width = cardPreviewWidthPx()
        return if (width > 0) Math.max(0, width - galleryGridPaddingPx()) else 0
    }

    private fun galleryGridPaddingPx(): Int = (8 * mScale).toInt()

    /**
     * Height in pixels of a gallery card's tile `widthPx` wide, or 0 when the width is not
     * known: the shape the bind gives the tile adapter -- the preview's own ratio, or the square
     * capped at {@link #getMaxPreviewHeight()} under "Fixed Height in Card" or with no usable
     * preview -- worked out the way `AspectRatioGifImageView.onMeasure` will measure it.
     */
    private fun galleryTileHeightPx(
        preview: Post.Preview?,
        widthPx: Int,
    ): Int {
        if (widthPx <= 0) {
            return 0
        }
        if (preview == null) {
            return Math.min(widthPx, getMaxPreviewHeight())
        }
        return PostCardPreviewStyle.previewHeightPx(
            preview,
            mFixedHeightPreviewInCard,
            getMaxPreviewHeight(),
            widthPx,
        )
    }

    /**
     * Whether a gallery card's tiles are the capped square, cropped to fill, rather than the
     * preview's own shape: "Fixed Height in Card", or a preview with no usable size. A card with no
     * preview at all is square too.
     */
    private fun galleryTileIsSquare(preview: Post.Preview): Boolean = PostCardPreviewStyle.squarePreview(preview, mFixedHeightPreviewInCard)

    /** Whether a gallery card blurs its tiles, which is part of each tile request's cache key. */
    private fun shouldBlurGallery(post: Post): Boolean =
        (
            post.isNSFW && mNeedBlurNsfw &&
                !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())
        ) ||
            (post.isSpoiler && mNeedBlurSpoiler)

    /** A warmable image: the row's own request, and the box the row will decode it to. */
    class PreloadRequest(
        @JvmField val request: RequestBuilder<Drawable>,
        @JvmField val width: Int,
        @JvmField val height: Int,
    )

    /**
     * How many rows ahead of the viewport are worth warming, which depends entirely on how big each
     * row's picture is.
     *
     * Glide's default memory cache is about two screens of pixels. A compact row's thumbnail is a
     * 70dp square, so dozens fit and warming a couple of screens of them costs nothing. A card's
     * preview is the full column and can be 6MB decoded, so only a handful fit at once -- warming
     * the same count would evict the previews the user is about to reach to make room for ones they
     * have not got to yet, which is slower than not preloading at all.
     */
    fun preloadRowsAhead(): Int = when (mPostLayout) {
        SharedPreferencesUtils.POST_LAYOUT_CARD,
        SharedPreferencesUtils.POST_LAYOUT_CARD_2,
        SharedPreferencesUtils.POST_LAYOUT_CARD_3,
        -> PostCardPreviewStyle.CARD_PRELOAD_ROWS_AHEAD
        else -> PreloadWindow.MAX_AHEAD
    }

    /** Edge of the square compact thumbnail box in pixels, which every thumbnail is decoded to. */
    val compactThumbnailBoxSizePx: Int get() = mCompactThumbnailBoxSizePx

    private fun shareLink(post: Post) {
        val bundle = Bundle()
        bundle.putString(ShareBottomSheetFragment.EXTRA_POST_LINK, post.permalink)
        if (post.postType != Post.TEXT_TYPE) {
            bundle.putInt(ShareBottomSheetFragment.EXTRA_MEDIA_TYPE, post.postType)
            when (post.postType) {
                Post.IMAGE_TYPE, Post.GIF_TYPE, Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> {
                    bundle.putString(
                        ShareBottomSheetFragment.EXTRA_MEDIA_LINK,
                        post.url,
                    )
                }

                Post.VIDEO_TYPE -> {
                    bundle.putString(ShareBottomSheetFragment.EXTRA_MEDIA_LINK, post.videoDownloadUrl)
                }
            }
        }
        bundle.putParcelable(ShareBottomSheetFragment.EXTRA_POST, post)
        val shareBottomSheetFragment = ShareBottomSheetFragment()
        shareBottomSheetFragment.setArguments(bundle)
        shareBottomSheetFragment.show(mActivity.getSupportFragmentManager(), shareBottomSheetFragment.getTag())
    }

    fun getItemByPosition(position: Int): Post? = if (position in 0 until itemCount) getItem(position) else null

    fun setVoteButtonsPosition(voteButtonsOnTheRight: Boolean) {
        mVoteButtonsOnTheRight = voteButtonsOnTheRight
    }

    fun setPostLayout(postLayout: Int) {
        mPostLayout = postLayout
    }

    fun setBlurNsfwAndDoNotBlurNsfwInNsfwSubreddits(
        needBlurNsfw: Boolean,
        doNotBlurNsfwInNsfwSubreddits: Boolean,
    ) {
        mNeedBlurNsfw = needBlurNsfw
        mDoNotBlurNsfwInNsfwSubreddits = doNotBlurNsfwInNsfwSubreddits
    }

    fun setBlurSpoiler(needBlurSpoiler: Boolean) {
        mNeedBlurSpoiler = needBlurSpoiler
    }

    fun setShowElapsedTime(showElapsedTime: Boolean) {
        mShowElapsedTime = showElapsedTime
    }

    fun setTimeFormat(timeFormat: String) {
        mTimeFormatPattern = timeFormat
    }

    fun setShowDividerInCompactLayout(showDividerInCompactLayout: Boolean) {
        mShowDividerInCompactLayout = showDividerInCompactLayout
    }

    fun setShowAbsoluteNumberOfVotes(showAbsoluteNumberOfVotes: Boolean) {
        mShowAbsoluteNumberOfVotes = showAbsoluteNumberOfVotes
    }

    fun setAutoplay(autoplay: Boolean): Boolean {
        if (mAutoplay != autoplay) {
            mAutoplay = autoplay
            return true
        }

        return false
    }

    fun isAutoplay(): Boolean = mAutoplay

    fun setAutoplayNsfwVideos(autoplayNsfwVideos: Boolean) {
        mAutoplayNsfwVideos = autoplayNsfwVideos
    }

    fun setMuteAutoplayingVideos(muteAutoplayingVideos: Boolean) {
        mMuteAutoplayingVideos = muteAutoplayingVideos
    }

    fun setShowThumbnailOnTheLeftInCompactLayout(showThumbnailOnTheLeftInCompactLayout: Boolean) {
        mShowThumbnailOnTheLeftInCompactLayout = showThumbnailOnTheLeftInCompactLayout
    }

    fun setLegacyAutoplayVideoControllerUI(legacyAutoplayVideoControllerUI: Boolean) {
        mLegacyAutoplayVideoControllerUI = legacyAutoplayVideoControllerUI
    }

    fun setStartAutoplayVisibleAreaOffset(startAutoplayVisibleAreaOffset: Double) {
        this.mStartAutoplayVisibleAreaOffset = startAutoplayVisibleAreaOffset / 100.0
    }

    fun setMuteNSFWVideo(muteNSFWVideo: Boolean) {
        this.mMuteNSFWVideo = muteNSFWVideo
    }

    fun setLongPressToHideToolbarInCompactLayout(longPressToHideToolbarInCompactLayout: Boolean) {
        mLongPressToHideToolbarInCompactLayout = longPressToHideToolbarInCompactLayout
    }

    fun setCompactLayoutToolbarHiddenByDefault(compactLayoutToolbarHiddenByDefault: Boolean) {
        mCompactLayoutToolbarHiddenByDefault = compactLayoutToolbarHiddenByDefault
    }

    fun setDataSavingMode(dataSavingMode: Boolean): Boolean {
        if (mDataSavingMode != dataSavingMode) {
            mDataSavingMode = dataSavingMode
            return true
        }

        return false
    }

    fun setDisableImagePreview(disableImagePreview: Boolean) {
        mDisableImagePreview = disableImagePreview
    }

    fun setOnlyDisablePreviewInVideoPosts(onlyDisablePreviewInVideoAndGifPosts: Boolean) {
        mOnlyDisablePreviewInVideoAndGifPosts = onlyDisablePreviewInVideoAndGifPosts
    }

    fun setHidePostType(hidePostType: Boolean) {
        mHidePostType = hidePostType
    }

    fun setHidePostFlair(hidePostFlair: Boolean) {
        mHidePostFlair = hidePostFlair
    }

    /**
     * `name` with the author's followed/saved marker and user tag chip after it, when the
     * author has either; see [UserMarkIcon] and [UserTagChip]. `name` is
     * whichever spelling of the author the prefix setting calls for, and `nameColor` the
     * colour it is drawn in, which the marker follows.
     */
    private fun userTagged(
        post: Post,
        name: String,
        nameColor: Int,
    ): CharSequence {
        val marked = UserMarkIcon.appendTo(mActivity, name, mUserMarks.of(post.author), nameColor)
        return UserTagChip.appendTo(mActivity, marked, post.author, mFlairBackgroundColor, mFlairTextColor)
    }

    /** The colour this post's author is drawn in; see [userTagged]. */
    private fun userColor(post: Post): Int = if (post.isModerator) mModeratorColor else mUsernameColor

    /**
     * The author's marker and tag chip with no name in front of them, or null when the author has
     * neither, for a row that may have to move them to a line of their own. `leading` is
     * whether they follow a name on the line, which decides the gap in front of the first one.
     */
    private fun userBadges(
        post: Post,
        nameColor: Int,
        leading: Boolean,
    ): CharSequence? {
        val marker = UserMarkIcon.badgeFor(mActivity, mUserMarks.of(post.author), nameColor, leading)
        val chip =
            UserTagChip.chipFor(
                mActivity,
                post.author,
                mFlairBackgroundColor,
                mFlairTextColor,
                leading || marker != null,
            )
        if (marker == null) {
            return chip
        }
        if (chip == null) {
            return marker
        }
        return SpannableStringBuilder(marker).append(chip)
    }

    /**
     * Takes the new list of followed, saved and favourited users and rebinds the rows whose author
     * moved between them. Only those rows, for the reason [notifyUserTagChanged] gives.
     */
    fun setUserMarks(userMarks: UserMarks) {
        val changes = userMarks.changedFrom(mUserMarks)
        mUserMarks = userMarks
        if (changes.isEmpty) {
            return
        }
        val snapshot = snapshot()
        for (i in 0 until snapshot.size) {
            val post = snapshot[i]
            if (post != null && changes.affects(post.author)) {
                notifyItemChanged(i)
            }
        }
    }

    /**
     * Rebinds the rows whose author is `username`, whose tag has just changed — or every
     * row when `username` is null, which is every tag going at once. Only those rows: a
     * rebind restarts an autoplaying video, and the other rows have nothing new to show.
     */
    fun notifyUserTagChanged(username: String?) {
        if (username == null) {
            notifyDataSetChanged()
            return
        }
        val snapshot = snapshot()
        for (i in 0 until snapshot.size) {
            val post = snapshot[i]
            if (post != null && username.equals(post.author, ignoreCase = true)) {
                notifyItemChanged(i)
            }
        }
    }

    fun setHideSubredditAndUserPrefix(hideSubredditAndUserPrefix: Boolean) {
        mHideSubredditAndUserPrefix = hideSubredditAndUserPrefix
    }

    fun setHideTheNumberOfVotes(hideTheNumberOfVotes: Boolean) {
        mHideTheNumberOfVotes = hideTheNumberOfVotes
    }

    fun setHideTheNumberOfComments(hideTheNumberOfComments: Boolean) {
        mHideTheNumberOfComments = hideTheNumberOfComments
    }

    fun setDefaultLinkPostLayout(defaultLinkPostLayout: Int) {
        mDefaultLinkPostLayout = defaultLinkPostLayout
    }

    fun setFixedHeightPreviewInCard(fixedHeightPreviewInCard: Boolean) {
        mFixedHeightPreviewInCard = fixedHeightPreviewInCard
    }

    fun setMarkPostsAsReadSettings(
        markPostsAsRead: Boolean,
        markPostsAsReadAfterVoting: Boolean,
        markPostsAsReadOnScroll: Boolean,
    ) {
        mMarkPostsAsRead = markPostsAsRead
        mMarkPostsAsReadAfterVoting = markPostsAsReadAfterVoting
        mMarkPostsAsReadOnScroll = markPostsAsReadOnScroll
    }

    fun setHideTextPostContent(hideTextPostContent: Boolean) {
        mHideTextPostContent = hideTextPostContent
    }

    fun setPostFeedMaxResolution(postFeedMaxResolution: Int) {
        mMaxResolution = postFeedMaxResolution
        mSaveMemoryCenterInsideDownsampleStrategy.threshold = postFeedMaxResolution
    }

    fun setEasierToWatchInFullScreen(easierToWatchInFullScreen: Boolean) {
        this.mEasierToWatchInFullScreen = easierToWatchInFullScreen
    }

    fun setLongPressPostNonMediaAreaAction(value: String) {
        mLongPressPostNonMediaAreaAction = value
    }

    fun setLongPressPostMediaAction(value: String) {
        mLongPressPostMediaAction = value
    }

    fun setDataSavingModeDefaultResolution(value: Int) {
        mDataSavingModeDefaultResolution = value
    }

    fun setNonDataSavingModeDefaultResolution(value: Int) {
        mNonDataSavingModeDefaultResolution = value
    }

    fun setSimultaneousAutoplayLimit(limit: Int) {
        mSimultaneousAutoplayLimit = limit
        multiPlayPlayerSelector.simultaneousAutoplayLimit = limit
        // Toro re-selects on its next dispatch; the gif cards need telling.
        scheduleGifAutoplayUpdate()
    }

    /**
     * The compact/card-2 thumbnail box edge, in dp. Returns true if it changed, in which case the
     * caller must rebuild the view holders -- the size is written into layout params in
     * PostCompactBaseViewHolder.setBaseView, so holders already in the pool keep the old one.
     */
    fun setCompactThumbnailSizeDp(compactThumbnailSizeDp: Int): Boolean {
        if (mCompactThumbnailSizeDp != compactThumbnailSizeDp) {
            mCompactThumbnailSizeDp = compactThumbnailSizeDp
            mCompactThumbnailBoxSizePx = Math.round(compactThumbnailSizeDp * mScale)
            return true
        }

        return false
    }

    // return true if the current value is not the same as the new value
    fun setShowGalleryMediaAsGrid(showGalleryMediaAsGrid: Boolean): Boolean {
        if (mShowGalleryMediaAsGrid != showGalleryMediaAsGrid) {
            mShowGalleryMediaAsGrid = showGalleryMediaAsGrid
            return true
        }

        return false
    }

    // return true if the current value is not the same as the new value
    fun setShowToolbarItemsBasedOnSpace(showToolbarItemsBasedOnSpace: Boolean): Boolean {
        if (mShowToolbarItemsBasedOnSpace != showToolbarItemsBasedOnSpace) {
            mShowToolbarItemsBasedOnSpace = showToolbarItemsBasedOnSpace
            return true
        }

        return false
    }

    // return true if the current value is not the same as the new value
    fun setPostTypeTriangleIndicator(postTypeTriangleIndicator: Boolean): Boolean {
        if (mPostTypeTriangleIndicator != postTypeTriangleIndicator) {
            mPostTypeTriangleIndicator = postTypeTriangleIndicator
            return true
        }

        return false
    }

    // return true if the current value is not the same as the new value
    fun setHidePostTypeIndicator(hidePostTypeIndicator: Boolean): Boolean {
        if (mHidePostTypeIndicator != hidePostTypeIndicator) {
            mHidePostTypeIndicator = hidePostTypeIndicator
            return true
        }

        return false
    }

    // return true if the current value is not the same as the new value
    fun setHideImageCountInGallery(hideImageCountInGallery: Boolean): Boolean {
        if (mHideImageCountInGallery != hideImageCountInGallery) {
            mHideImageCountInGallery = hideImageCountInGallery
            return true
        }

        return false
    }

    // return true if the current value is not the same as the new value
    fun setDisableProfileAvatarAnimation(disableProfileAvatarAnimation: Boolean): Boolean {
        if (mDisableProfileAvatarAnimation != disableProfileAvatarAnimation) {
            mDisableProfileAvatarAnimation = disableProfileAvatarAnimation
            return true
        }

        return false
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is PostViewHolder) {
            if (mHandleReadPost && mMarkPostsAsReadOnScroll) {
                // Read from the holder's own bound post, not from a position captured at bind
                // time: by the time a holder is recycled the list may have shifted, and
                // getItem(staleIndex) then marks a different post read. bindingAdapterPosition
                // is not an option here either — it is NO_POSITION once the holder is recycled.
                val recycledPost = holder.post
                if (recycledPost != null) {
                    holder.markPostRead(recycledPost, false)
                }
            }
            holder.post = null

            holder.setItemViewBackgroundColor(false)

            holder.titleTextView.setTextColor(mPostTitleColor)
            mGlide.clear(holder.iconGifImageView)

            holder.stickiedPostImageView.visibility = View.GONE

            holder.crosspostImageView?.visibility = View.GONE
            holder.archivedImageView?.visibility = View.GONE
            holder.lockedImageView?.visibility = View.GONE
            holder.nsfwTextView?.visibility = View.GONE
            holder.spoilerTextView?.visibility = View.GONE
            if (holder.flairTextView != null) {
                holder.flairTextView?.setText("")
                holder.flairTextView?.visibility = View.GONE
            }

            holder.upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
            holder.upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            holder.scoreTextView.setTextColor(mPostIconAndInfoColor)
            holder.downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
            holder.downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))

            if (holder is PostBaseViewHolder) {
                if (holder is PostBaseVideoAutoplayViewHolder) {
                    holder.toroPlayer.mediaUri = null
                    holder.toroPlayer.fetchRedgifsOrStreamableVideoCall?.cancel()
                    holder.toroPlayer.fetchRedgifsOrStreamableVideoCall = null
                    holder.toroPlayer.fetchShortClipVideoCancellable?.cancel()
                    holder.toroPlayer.fetchShortClipVideoCancellable = null
                    holder.toroPlayer.errorLoadingRedgifsImageView.visibility = View.GONE
                    holder.toroPlayer.videoQualityButton.visibility = View.GONE
                    holder.toroPlayer.muteButton.visibility = View.GONE
                    if (!holder.toroPlayer.isManuallyPaused) {
                        holder.toroPlayer.resetVolume()
                    }
                    mGlide.clear(holder.toroPlayer.previewImageView)
                    holder.toroPlayer.previewImageView.visibility = View.GONE
                    holder.toroPlayer.setDefaultResolutionAlready = false
                } else if (holder is PostWithPreviewTypeViewHolder) {
                    holder.imageView.removeOnLayoutChangeListener(holder.previewLayoutListener)
                    mGlide.clear(holder.imageView)
                    // The next post bound here starts on its still like any other.
                    holder.animatingGif = false
                    holder.imageView.setScaleType(ImageView.ScaleType.FIT_CENTER)
                    holder.imageWrapperFrameLayout?.visibility = View.GONE
                    holder.imageView.visibility = View.GONE
                    holder.loadImageErrorTextView.visibility = View.GONE
                    holder.imageViewNoPreviewGallery.visibility = View.GONE
                    holder.loadingIndicator.visibility = View.GONE
                    holder.videoOrGifIndicator.visibility = View.GONE
                    holder.linkTextView.visibility = View.GONE
                    if (holder.contentTextView != null) {
                        holder.contentTextView?.setText("")
                        holder.contentTextView?.visibility = View.GONE
                    }
                    if (holder.contentTextViewBelowPreview != null) {
                        holder.contentTextViewBelowPreview?.setText("")
                        holder.contentTextViewBelowPreview?.visibility = View.GONE
                    }
                } else if (holder is PostBaseGalleryTypeViewHolder) {
                    if (holder.fetchAlbumCancellable != null) {
                        holder.fetchAlbumCancellable?.cancel()
                        holder.fetchAlbumCancellable = null
                    }
                    holder.frameLayout.visibility = View.GONE
                    holder.noPreviewImageView.visibility = View.GONE
                    holder.adapter.setGalleryImages(null)
                } else if (holder is PostTextTypeViewHolder) {
                    holder.contentTextView.setText("")
                    holder.contentTextView.setTextColor(mPostContentColor)
                    holder.contentTextView.visibility = View.GONE
                }
            } else if (holder is PostCompactBaseViewHolder) {
                mGlide.clear(holder.imageView)
                holder.relativeLayout.visibility = View.GONE
                holder.linkTextView?.visibility = View.GONE
                holder.loadingIndicator.visibility = View.GONE
                holder.imageView.visibility = View.GONE
                holder.playButtonImageView.visibility = View.GONE
                holder.noPreviewPostImageFrameLayout.visibility = View.GONE
                holder.postTypeIndicatorView?.visibility = View.GONE
                holder.noPreviewPostTypeIndicatorView?.visibility = View.GONE
            }
        } else if (holder is PostGalleryViewHolder) {
            holder.binding.imageViewItemPostGallery.removeOnLayoutChangeListener(holder.previewLayoutListener)
            if (mHandleReadPost && mMarkPostsAsReadOnScroll) {
                // Read from the holder's own bound post, not from a position captured at bind
                // time: by the time a holder is recycled the list may have shifted, and
                // getItem(staleIndex) then marks a different post read. bindingAdapterPosition
                // is not an option here either — it is NO_POSITION once the holder is recycled.
                val recycledPost = holder.post
                if (recycledPost != null) {
                    holder.markPostRead(recycledPost, false)
                }
            }
            holder.post = null
            holder.itemView.setBackgroundTintList(ColorStateList.valueOf(mCardViewBackgroundColor))

            holder.binding.titleTextViewItemPostGallery.setText("")
            holder.binding.titleTextViewItemPostGallery.visibility = View.GONE
            mGlide.clear(holder.binding.imageViewItemPostGallery)
            // The next post bound here starts on its still like any other.
            holder.animatingGif = false
            holder.binding.imageViewItemPostGallery.setScaleType(ImageView.ScaleType.FIT_CENTER)
            holder.binding.imageViewItemPostGallery.visibility = View.GONE
            holder.binding.progressBarItemPostGallery.visibility = View.GONE
            holder.binding.loadImageErrorTextViewItemGallery.visibility = View.GONE
            holder.binding.videoOrGifIndicatorImageViewItemPostGallery.visibility = View.GONE
            holder.binding.imageViewNoPreviewItemPostGallery.visibility = View.GONE
        } else if (holder is PostGalleryBaseGalleryTypeViewHolder) {
            // The album scrape this row started is of no use to whatever post binds here next.
            if (holder.fetchAlbumCancellable != null) {
                holder.fetchAlbumCancellable?.cancel()
                holder.fetchAlbumCancellable = null
            }
            if (mHandleReadPost && mMarkPostsAsReadOnScroll) {
                // Read from the holder's own bound post, not from a position captured at bind
                // time: by the time a holder is recycled the list may have shifted, and
                // getItem(staleIndex) then marks a different post read. bindingAdapterPosition
                // is not an option here either — it is NO_POSITION once the holder is recycled.
                val recycledPost = holder.post
                if (recycledPost != null) {
                    holder.markPostRead(recycledPost, false)
                }
            }
            holder.post = null
            holder.itemView.setBackgroundTintList(ColorStateList.valueOf(mCardViewBackgroundColor))
            holder.frameLayout.visibility = View.GONE
            holder.noPreviewImageView.visibility = View.GONE
        }
    }

    override fun getKeyForOrder(order: Int): Any? {
        if (order !in 0 until itemCount) {
            return null
        }
        return order
    }

    override fun getOrderForKey(key: Any): Int? {
        if (key is Int) {
            return key
        }

        return null
    }

    /**
     * Runs the action a swipe landed on. Which of the direction's three levels was reached is the
     * fragment's decision; by the time it gets here it is one action on one row.
     *
     * Voting goes through the row's own buttons, which every swipeable layout has and which carry
     * the optimistic vote styling with them. Nothing else can: a compact row's toolbar can be
     * hidden and the card layouts differ, so clicking a button that may not be there would be a
     * silent no-op on whichever layout lacks it.
     */
    fun onItemSwipe(
        viewHolder: RecyclerView.ViewHolder,
        action: Int,
    ) {
        if (viewHolder !is PostViewHolder) {
            return
        }
        val holder = viewHolder
        val position = holder.bindingAdapterPosition
        if (position == RecyclerView.NO_POSITION) {
            return
        }
        val post = getItemByPosition(position)
        if (post == null) {
            return
        }

        when (action) {
            SharedPreferencesUtils.SWIPE_ACITON_UPVOTE -> {
                holder.upvoteButton.performClick()
            }

            SharedPreferencesUtils.SWIPE_ACITON_DOWNVOTE -> {
                holder.downvoteButton.performClick()
            }

            SharedPreferencesUtils.SWIPE_ACITON_SAVE -> {
                holder.toggleSave(post, position)
            }

            SharedPreferencesUtils.SWIPE_ACITON_HIDE -> {
                toggleHideWithUndo(holder.itemView, post, position)
            }

            SharedPreferencesUtils.SWIPE_ACITON_MARK_AS_READ_AND_HIDE -> {
                holder.setReadStateFromSwipe(post, true)
                hideReadPostWithUndo(holder.itemView, post, position)
            }

            SharedPreferencesUtils.SWIPE_ACITON_MARK_AS_READ -> {
                holder.setReadStateFromSwipe(post, true)
            }

            SharedPreferencesUtils.SWIPE_ACITON_MARK_AS_UNREAD -> {
                holder.setReadStateFromSwipe(post, false)
            }

            SharedPreferencesUtils.SWIPE_ACITON_TOGGLE_READ -> {
                holder.setReadStateFromSwipe(post, !post.isRead)
            }

            SharedPreferencesUtils.SWIPE_ACITON_SHARE -> {
                shareLink(post)
            }

            SharedPreferencesUtils.SWIPE_ACITON_PROFILE -> {
                if (!post.isAuthorDeleted) {
                    val profileIntent = Intent(mActivity, ViewUserDetailActivity::class.java)
                    profileIntent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, post.author)
                    mActivity.startActivity(profileIntent)
                }
            }

            SharedPreferencesUtils.SWIPE_ACITON_COMMENT -> {
                writeComment(post)
            }

            SharedPreferencesUtils.SWIPE_ACITON_OPEN_IN_NEW_WINDOW -> {
                openInNewWindow(holder, post, position)
            }

            SharedPreferencesUtils.SWIPE_ACITON_CROSSPOST -> {
                if (requiresAccount()) {
                    val crosspostIntent = Intent(mActivity, SubmitCrosspostActivity::class.java)
                    crosspostIntent.putExtra(SubmitCrosspostActivity.EXTRA_POST, post)
                    mActivity.startActivity(crosspostIntent)
                }
            }

        }
    }

    /** Whether this action can go ahead, telling the user to log in when it cannot. */
    private fun requiresAccount(): Boolean {
        if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
            Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show()
            return false
        }
        return true
    }

    /** Reply to the post, the way the options sheet's Comment entry does. */
    private fun writeComment(post: Post) {
        if (!requiresAccount()) {
            return
        }
        if (post.isArchived) {
            Toast.makeText(mActivity, R.string.archived_post_comment_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        if (post.isLocked) {
            Toast.makeText(mActivity, R.string.locked_post_comment_unavailable, Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(mActivity, CommentActivity::class.java)
        intent.putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, post.fullName)
        intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_AUTHOR_KEY, post.author)
        intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_TITLE_KEY, post.title)
        intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, post.selfText)
        intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_KEY, post.selfTextPlain)
        intent.putExtra(CommentActivity.EXTRA_SUBREDDIT_NAME_KEY, post.subredditName)
        intent.putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, false)
        intent.putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, 0)
        mActivity.startActivity(intent)
    }

    /**
     * Opens the post in its own window, as the options sheet does. The list position travels with
     * it so the vote, save and hide the window reports back still find the row they came from;
     * what is deliberately not sent is the fragment id, which would tie the window to this feed.
     */
    private fun openInNewWindow(
        holder: PostViewHolder,
        post: Post,
        position: Int,
    ) {
        holder.markPostRead(post, true)

        val intent = Intent(mActivity, ViewPostDetailActivity::class.java)
        intent.putExtra(ViewPostDetailActivity.EXTRA_POST_DATA, post)
        intent.putExtra(ViewPostDetailActivity.EXTRA_POST_LIST_POSITION, position)
        mActivity.startActivity(NewWindowUtils.addNewWindowFlags(intent))
    }

    /**
     * Hides or unhides, and offers to put it back. Hiding is the one destructive action on the
     * list, and on a three-level swipe it is the easiest one to overshoot into.
     */
    private fun toggleHideWithUndo(
        anchor: View,
        post: Post,
        position: Int,
    ) {
        val hide = !post.isHidden
        setHidden(post, position, hide, {
            Snackbar
                .make(
                    anchor,
                    if (hide) R.string.post_hide_success else R.string.post_unhide_success,
                    Snackbar.LENGTH_LONG,
                ).setAction(R.string.undo, { view -> setHidden(post, position, !hide, null) })
                .show()
        })
    }

    /**
     * Hides a post that has just been marked read, and puts both halves back together.
     *
     * Unlike the plain Hide action this never unhides: "Mark as Read + Hide" is one direction, and
     * swiping an already-hidden post would otherwise mark it read and unhide it in the same
     * gesture -- two answers at once. An already-hidden post has only the read half left to do,
     * which the caller has already done.
     */
    private fun hideReadPostWithUndo(
        anchor: View,
        post: Post,
        position: Int,
    ) {
        if (post.isHidden) {
            return
        }
        // Names both halves, because Undo puts both back: a message that mentioned only the
        // hiding would quietly un-mark the post read as well.
        setHidden(post, position, true, {
            Snackbar
                .make(anchor, R.string.post_marked_as_read_and_hidden, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, { view ->
                    // The stored half only. Unhiding posts an update event that repaints
                    // the row, and by then this holder may show a different post.
                    storeReadState(post, false)
                    setHidden(post, position, false, null)
                })
                .show()
        })
    }

    /**
     * Anonymous accounts have no Reddit-side hidden list, so they keep their own; both branches
     * have to announce the change or the row will not redraw.
     */
    private fun setHidden(
        post: Post,
        position: Int,
        hidden: Boolean,
        onSuccess: Runnable?,
    ) {
        if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
            if (hidden) {
                ReadPostModification.insertReadPost(
                    mRedditDataRoomDatabase,
                    mExecutor,
                    mActivity.accountName,
                    post.id,
                    ReadPostType.ANONYMOUS_HIDDEN_POSTS,
                    ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences),
                )
            } else {
                ReadPostModification.deleteReadPost(
                    mRedditDataRoomDatabase,
                    mExecutor,
                    mActivity.accountName,
                    post.id,
                    ReadPostType.ANONYMOUS_HIDDEN_POSTS,
                )
            }
            onHidden(post, position, hidden, onSuccess)
            return
        }

        val listener =
            object : HidePost.HidePostListener {
                override fun success() {
                    onHidden(post, position, hidden, onSuccess)
                }

                override fun failed() {
                    post.isHidden = !hidden
                    Toast
                        .makeText(
                            mActivity,
                            if (hidden) R.string.post_hide_failed else R.string.post_unhide_failed,
                            Toast.LENGTH_SHORT,
                        ).show()
                    EventBus.getDefault().post(PostUpdateEventToPostList(post, position))
                    EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                }
            }
        if (hidden) {
            HidePost.hidePost(mOauthRetrofit, mAccessToken, post.fullName, listener)
        } else {
            HidePost.unhidePost(mOauthRetrofit, mAccessToken, post.fullName, listener)
        }
    }

    /**
     * The stored half of a post's read state, with none of the row's colours. Assumes the caller
     * has checked that this feed handles read posts at all.
     */
    private fun storeReadState(
        post: Post,
        read: Boolean,
    ) {
        if (read) {
            post.markAsRead()
            ReadPostModification.insertReadPost(
                mRedditDataRoomDatabase,
                mExecutor,
                mActivity.accountName,
                post.id,
                ReadPostType.READ_POSTS,
                ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences),
            )
        } else {
            post.markAsUnread()
            ReadPostModification.deleteReadPost(
                mRedditDataRoomDatabase,
                mExecutor,
                mActivity.accountName,
                post.id,
                ReadPostType.READ_POSTS,
            )
        }
    }

    private fun onHidden(
        post: Post,
        position: Int,
        hidden: Boolean,
        onSuccess: Runnable?,
    ) {
        post.isHidden = hidden
        EventBus.getDefault().post(PostUpdateEventToPostList(post, position))
        EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
        if (onSuccess != null) {
            onSuccess.run()
        } else {
            Toast
                .makeText(
                    mActivity,
                    if (hidden) R.string.post_hide_success else R.string.post_unhide_success,
                    Toast.LENGTH_SHORT,
                ).show()
        }
    }

    interface Callback {
        fun typeChipClicked(filter: Int)

        fun flairChipClicked(flair: String)

        fun nsfwChipClicked()

        fun currentlyBindItem(position: Int)

        fun delayTransition()
    }

    private fun openViewPostDetailActivity(
        post: Post,
        position: Int,
    ) {
        if (canStartActivity) {
            canStartActivity = false
            val intent = Intent(mActivity, ViewPostDetailActivity::class.java)
            intent.putExtra(ViewPostDetailActivity.EXTRA_POST_DATA, post)
            intent.putExtra(ViewPostDetailActivity.EXTRA_POST_LIST_POSITION, position)
            intent.putExtra(ViewPostDetailActivity.EXTRA_POST_FRAGMENT_ID, mFragment.postFragmentId)
            intent.putExtra(ViewPostDetailActivity.EXTRA_IS_NSFW_SUBREDDIT, mFragment.getIsNsfwSubreddit())
            mActivity.startActivity(intent)
        }
    }

    private fun openMedia(post: Post) {
        openMedia(post, 0, false)
    }

    private fun openMedia(
        post: Post,
        peekMedia: Boolean,
    ) {
        openMedia(post, 0, peekMedia)
    }

    private fun openMedia(
        post: Post,
        galleryItemIndex: Int,
        peekMedia: Boolean,
    ) {
        openMedia(post, galleryItemIndex, -1, peekMedia)
    }

    private fun openMedia(
        post: Post,
        videoProgress: Long,
    ) {
        openMedia(post, 0, videoProgress, false)
    }

    private fun openMedia(
        post: Post,
        galleryItemIndex: Int,
        videoProgress: Long,
        peekMedia: Boolean,
    ) {
        if (canStartActivity) {
            canStartActivity = false
            if (post.postType == Post.VIDEO_TYPE) {
                if (peekMedia) {
                    mActivity.setShouldTrackFullscreenMediaPeekTouchEvent(true)
                }

                val intent = Intent(mActivity, ViewVideoActivity::class.java)
                if (post.isImgur) {
                    intent.data = post.videoUrl?.let(Uri::parse)
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_IMGUR)
                } else if (post.isRedgifs) {
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_REDGIFS)
                    intent.putExtra(ViewVideoActivity.EXTRA_REDGIFS_ID, post.redgifsId)
                    intent.data = post.videoUrl?.let(Uri::parse)
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.videoDownloadUrl)
                } else if (post.isStreamable) {
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_STREAMABLE)
                    intent.putExtra(ViewVideoActivity.EXTRA_STREAMABLE_SHORT_CODE, post.streamableShortCode)
                    if (post.isLoadedStreamableVideoAlready) {
                        intent.data = post.videoUrl?.let(Uri::parse)
                        intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.videoDownloadUrl)
                    }
                } else if (post.isShortClip) {
                    val shortClipHost = post.shortClipHost
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_SHORT_CLIP)
                    intent.putExtra(ViewVideoActivity.EXTRA_SHORT_CLIP_HOST, shortClipHost?.name)
                    intent.putExtra(ViewVideoActivity.EXTRA_SHORT_CLIP_ID, post.shortClipId)
                    // Without a data URI the player resolves for itself; with one it reuses what
                    // the feed already resolved and skips a second round trip.
                    if (post.isLoadedStreamableVideoAlready) {
                        intent.data = post.videoUrl?.let(Uri::parse)
                        intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.videoDownloadUrl)
                    }
                } else if (post.isMlbClip) {
                    // A direct single-file MP4. Without this it would fall into the branch below,
                    // which means VIDEO_TYPE_NORMAL, and the player builds an HlsMediaSource for
                    // that -- an HLS parser handed an MP4. Tumblr needed the same override.
                    intent.data = post.videoUrl?.let(Uri::parse)
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_DIRECT)
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.videoDownloadUrl)
                } else {
                    intent.data = post.videoUrl?.let(Uri::parse)
                    intent.putExtra(ViewVideoActivity.EXTRA_SUBREDDIT, post.subredditName)
                    intent.putExtra(ViewVideoActivity.EXTRA_ID, post.id)
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.videoDownloadUrl)
                }
                intent.putExtra(ViewVideoActivity.EXTRA_POST, post)
                if (videoProgress > 0) {
                    intent.putExtra(ViewVideoActivity.EXTRA_PROGRESS_SECONDS, videoProgress)
                }
                intent.putExtra(ViewVideoActivity.EXTRA_IS_NSFW, post.isNSFW)
                mActivity.startActivity(intent)
            } else if (post.postType == Post.IMAGE_TYPE) {
                if (peekMedia) {
                    mActivity.setShouldTrackFullscreenMediaPeekTouchEvent(true)
                }

                // An imgchest or imgbb post's url is the album's landing page rather than an image,
                // and it can address twenty of them, so it goes to the album pager. Handing that
                // url to the single-image viewer would hand Glide an HTML document.
                val albumIntent = ViewImgurMediaActivity.newImageHostAlbumIntent(mActivity, post)
                if (albumIntent == null) {
                    val intent = Intent(mActivity, ViewImageOrGifActivity::class.java)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, post.url)
                    intent.putExtra(
                        ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY,
                        post.subredditName +
                            "-" + post.id + ".jpg",
                    )
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, post.title)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, post.id)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, post.subredditName)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, post.isNSFW)
                    mActivity.startActivity(intent)
                } else {
                    mActivity.startActivity(albumIntent)
                }
            } else if (post.postType == Post.GIF_TYPE) {
                if (peekMedia) {
                    mActivity.setShouldTrackFullscreenMediaPeekTouchEvent(true)
                }

                if (post.mp4Variant != null) {
                    val intent = Intent(mActivity, ViewVideoActivity::class.java)
                    intent.data = post.mp4Variant?.let(Uri::parse)
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_DIRECT)
                    intent.putExtra(ViewVideoActivity.EXTRA_SUBREDDIT, post.subredditName)
                    intent.putExtra(ViewVideoActivity.EXTRA_ID, post.id)
                    intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL, post.mp4Variant)
                    intent.putExtra(ViewVideoActivity.EXTRA_POST, post)
                    intent.putExtra(ViewVideoActivity.EXTRA_IS_NSFW, post.isNSFW)
                    mActivity.startActivity(intent)
                } else {
                    val intent = Intent(mActivity, ViewImageOrGifActivity::class.java)
                    intent.putExtra(
                        ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY,
                        post.subredditName +
                            "-" + post.id + ".gif",
                    )
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, post.videoUrl)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, post.title)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, post.id)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, post.subredditName)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, post.isNSFW)
                    mActivity.startActivity(intent)
                }
            } else if (post.postType == Post.LINK_TYPE || post.postType == Post.NO_PREVIEW_LINK_TYPE) {
                if (peekMedia) {
                    canStartActivity = true
                } else {
                    val intent = Intent(mActivity, LinkResolverActivity::class.java)
                    val uri =
                        post.url?.let(Uri::parse) ?: run {
                            canStartActivity = true
                            return
                        }
                    intent.setData(uri)
                    intent.putExtra(LinkResolverActivity.EXTRA_IS_NSFW, post.isNSFW)
                    intent.putExtra(LinkResolverActivity.EXTRA_SUBREDDIT_NAME, post.subredditName)
                    intent.putExtra(LinkResolverActivity.EXTRA_POST_TITLE_KEY, post.title)
                    mActivity.startActivity(intent)
                }
            } else if (post.postType == Post.GALLERY_TYPE) {
                if (peekMedia) {
                    mActivity.setShouldTrackFullscreenMediaPeekTouchEvent(true)
                }

                // An image-host album whose page has not been read yet has only its cover tile, so the
                // gallery viewer would show one picture and call it the album. The album viewer reads
                // the page itself, which is the whole point of it.
                if (post.isImageHostAlbum && !post.isImageHostGalleryResolved) {
                    val albumIntent = ViewImgurMediaActivity.newImageHostAlbumIntent(mActivity, post)
                    if (albumIntent != null) {
                        mActivity.startActivity(albumIntent)
                        return
                    }
                }
                val intent = Intent(mActivity, ViewRedditGalleryActivity::class.java)
                intent.putExtra(ViewRedditGalleryActivity.EXTRA_POST, post)
                intent.putExtra(ViewRedditGalleryActivity.EXTRA_GALLERY_ITEM_INDEX, galleryItemIndex)
                mActivity.startActivity(intent)
            } else {
                // Text posts have no media viewer (they can still carry a preview image). Releasing
                // the guard lets the holder's click handler open the post detail instead of stalling.
                canStartActivity = true
            }
        }
    }

    fun setCanPlayVideo(canPlayVideo: Boolean) {
        this.canPlayVideo = canPlayVideo
    }

    /**
     * The feed's column in dp, the pixels an item is laid out across within it, and whether there is
     * more than one column.
     */
    fun provideItemWidth(
        widthDp: Int,
        widthPx: Int,
        multiColumn: Boolean,
    ) {
        itemWidth = widthDp
        itemWidthPx = widthPx
        this.multiColumn = multiColumn
    }

    abstract inner class PostViewHolder : RecyclerView.ViewHolder {
        lateinit var iconGifImageView: AspectRatioGifImageView
        lateinit var stickiedPostImageView: ImageView
        lateinit var postTimeTextView: TextView
        lateinit var titleTextView: TextView

        @JvmField var typeTextView: CustomTextView? = null

        @JvmField var archivedImageView: ImageView? = null

        @JvmField var lockedImageView: ImageView? = null

        @JvmField var crosspostImageView: ImageView? = null

        @JvmField var nsfwTextView: CustomTextView? = null

        @JvmField var spoilerTextView: CustomTextView? = null

        @JvmField var flairTextView: CustomTextView? = null

        lateinit var upvoteButton: MaterialButton
        lateinit var scoreTextView: TextView
        lateinit var downvoteButton: MaterialButton

        @JvmField var commentsCountButton: MaterialButton? = null

        @JvmField var saveButton: MaterialButton? = null

        @JvmField var shareButton: MaterialButton? = null

        @JvmField var post: Post? = null

        constructor(itemView: View) : super(itemView)

        fun startSubredditOrUserActivity(subredditName: String) {
            if (subredditName.startsWith("u_")) {
                val intent = Intent(mActivity, ViewUserDetailActivity::class.java)
                intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, subredditName.substring(2))
                mActivity.startActivity(intent)
            } else {
                val intent = Intent(mActivity, ViewSubredditDetailActivity::class.java)
                intent.putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, subredditName)
                mActivity.startActivity(intent)
            }
        }

        fun setBaseView(
            iconGifImageView: AspectRatioGifImageView,
            subredditTextView: TextView,
            userTextView: TextView,
            stickiedPostImageView: ImageView,
            postTimeTextView: TextView,
            titleTextView: TextView,
            typeTextView: CustomTextView?,
            archivedImageView: ImageView?,
            lockedImageView: ImageView?,
            crosspostImageView: ImageView?,
            nsfwTextView: CustomTextView?,
            spoilerTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton?,
            saveButton: MaterialButton?,
            shareButton: MaterialButton?,
        ) {
            this.iconGifImageView = iconGifImageView
            this.stickiedPostImageView = stickiedPostImageView
            this.postTimeTextView = postTimeTextView
            this.titleTextView = titleTextView

            this.typeTextView = typeTextView
            this.archivedImageView = archivedImageView
            this.lockedImageView = lockedImageView
            this.crosspostImageView = crosspostImageView
            this.nsfwTextView = nsfwTextView
            this.spoilerTextView = spoilerTextView
            this.flairTextView = flairTextView

            this.upvoteButton = upvoteButton
            this.scoreTextView = scoreTextView
            this.downvoteButton = downvoteButton
            this.commentsCountButton = commentsCountButton
            this.saveButton = saveButton
            this.shareButton = shareButton

            if (mDisplaySubredditName) {
                subredditTextView.setOnClickListener click@{
                    val position = bindingAdapterPosition
                    if (position == RecyclerView.NO_POSITION) {
                        return@click
                    }
                    val post = getItemByPosition(position)
                    if (post != null) {
                        if (canStartActivity) {
                            canStartActivity = false
                            startSubredditOrUserActivity(post.subredditName)
                        }
                    }
                }

                iconGifImageView.setOnClickListener click@{
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                    subredditTextView.performClick()
                }
            } else {
                subredditTextView.setOnClickListener click@{
                    val position = bindingAdapterPosition
                    if (position == RecyclerView.NO_POSITION) {
                        return@click
                    }
                    val post = getItemByPosition(position)
                    if (post != null) {
                        if (canStartActivity) {
                            canStartActivity = false
                            startSubredditOrUserActivity(post.subredditName)
                        }
                    }
                }

                iconGifImageView.setOnClickListener click@{
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                    userTextView.performClick()
                }
            }

            userTextView.setOnClickListener click@{
                if (!canStartActivity) {
                    return@click
                }
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) {
                    return@click
                }
                val post = getItemByPosition(position)
                if (post == null || post.isAuthorDeleted) {
                    return@click
                }
                canStartActivity = false
                val intent = Intent(mActivity, ViewUserDetailActivity::class.java)
                intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, post.author)
                mActivity.startActivity(intent)
            }

            setOnClickListeners(
                typeTextView,
                nsfwTextView,
                flairTextView,
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )
        }

        fun setBaseView(
            iconGifImageView: AspectRatioGifImageView,
            nameTextView: TextView,
            stickiedPostImageView: ImageView,
            postTimeTextView: TextView,
            titleTextView: TextView,
            typeTextView: CustomTextView?,
            archivedImageView: ImageView?,
            lockedImageView: ImageView?,
            crosspostImageView: ImageView?,
            nsfwTextView: CustomTextView?,
            spoilerTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton?,
            saveButton: MaterialButton?,
            shareButton: MaterialButton?,
        ) {
            this.iconGifImageView = iconGifImageView
            this.stickiedPostImageView = stickiedPostImageView
            this.postTimeTextView = postTimeTextView
            this.titleTextView = titleTextView

            this.typeTextView = typeTextView
            this.archivedImageView = archivedImageView
            this.lockedImageView = lockedImageView
            this.crosspostImageView = crosspostImageView
            this.nsfwTextView = nsfwTextView
            this.spoilerTextView = spoilerTextView
            this.flairTextView = flairTextView

            this.upvoteButton = upvoteButton
            this.scoreTextView = scoreTextView
            this.downvoteButton = downvoteButton
            this.commentsCountButton = commentsCountButton
            this.saveButton = saveButton
            this.shareButton = shareButton

            nameTextView.setOnClickListener click@{
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) {
                    return@click
                }
                val post = getItemByPosition(position)
                if (post != null && canStartActivity) {
                    canStartActivity = false
                    if (mDisplaySubredditName) {
                        startSubredditOrUserActivity(post.subredditName)
                    } else if (!post.isAuthorDeleted) {
                        val intent = Intent(mActivity, ViewUserDetailActivity::class.java)
                        intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, post.author)
                        mActivity.startActivity(intent)
                    }
                }
            }

            iconGifImageView.setOnClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                nameTextView.performClick()
            }

            setOnClickListeners(
                typeTextView,
                nsfwTextView,
                flairTextView,
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )
        }

        fun setOnClickListeners(
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton?,
            saveButton: MaterialButton?,
            shareButton: MaterialButton?,
        ) {
            itemView.setOnClickListener click@{
                val position = bindingAdapterPosition
                if (position >= 0 && canStartActivity) {
                    val post = getItemByPosition(position)
                    if (post != null) {
                        markPostRead(post, true)

                        openViewPostDetailActivity(post, position)
                    }
                }
            }

            upvoteButton.setOnClickListener click@{
                val votePosition = bindingAdapterPosition
                if (votePosition == RecyclerView.NO_POSITION) {
                    return@click
                }
                val post = getItemByPosition(votePosition)
                if (post != null) {
                    if (!Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                        if (post.isArchived) {
                            Toast.makeText(mActivity, R.string.archived_post_vote_unavailable, Toast.LENGTH_SHORT).show()
                            return@click
                        }
                    }

                    if (mMarkPostsAsReadAfterVoting) {
                        markPostRead(post, true)
                    }

                    val previousUpvoteButtonIconTint = upvoteButton.getIconTint()
                    val previousDownvoteButtonIconTint = downvoteButton.getIconTint()
                    val previousScoreTextViewColor = scoreTextView.getCurrentTextColor()
                    val previousUpvoteButtonDrawable = upvoteButton.getIcon()
                    val previousDownvoteButtonDrawable = downvoteButton.getIcon()

                    val previousVoteType = post.voteType
                    val newVoteType: String

                    downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                    downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))

                    if (previousVoteType != 1) {
                        // Not upvoted before
                        post.voteType = 1
                        newVoteType = APIUtils.DIR_UPVOTE
                        upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                        upvoteButton.setIconTint(ColorStateList.valueOf(mUpvotedColor))
                        scoreTextView.setTextColor(mUpvotedColor)
                    } else {
                        // Upvoted before
                        post.voteType = 0
                        newVoteType = APIUtils.DIR_UNVOTE
                        upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                        upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
                        scoreTextView.setTextColor(mPostIconAndInfoColor)
                    }

                    if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                        if (previousVoteType == 1) {
                            ReadPostModification.deleteReadPost(
                                mRedditDataRoomDatabase,
                                mExecutor,
                                mActivity.accountName,
                                post.id,
                                ReadPostType.ANONYMOUS_UPVOTED_POSTS,
                            )
                        } else {
                            ReadPostModification.insertReadPost(
                                mRedditDataRoomDatabase,
                                mExecutor,
                                mActivity.accountName,
                                post.id,
                                ReadPostType.ANONYMOUS_UPVOTED_POSTS,
                                ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences),
                            )
                        }
                        EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                        return@click
                    } else {
                        if (!mHideTheNumberOfVotes) {
                            scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes, post.score + post.voteType))
                        }
                    }

                    VoteThing.voteThing(
                        mActivity,
                        mOauthRetrofit,
                        mAccessToken,
                        object : VoteThing.VoteThingListener {
                            override fun onVoteThingSuccess(position: Int) {
                                val currentPosition = bindingAdapterPosition
                                if (newVoteType.equals(APIUtils.DIR_UPVOTE)) {
                                    post.voteType = 1
                                    if (currentPosition == votePosition && this@PostViewHolder.post === post) {
                                        upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                                        upvoteButton.setIconTint(ColorStateList.valueOf(mUpvotedColor))
                                        scoreTextView.setTextColor(mUpvotedColor)
                                    }
                                } else {
                                    post.voteType = 0
                                    if (currentPosition == votePosition && this@PostViewHolder.post === post) {
                                        upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                                        upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
                                        scoreTextView.setTextColor(mPostIconAndInfoColor)
                                    }
                                }

                                if (currentPosition == votePosition && this@PostViewHolder.post === post) {
                                    downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                                    downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
                                    if (!mHideTheNumberOfVotes) {
                                        scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes, post.score + post.voteType))
                                    }
                                }

                                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                            }

                            override fun onVoteThingFail(position: Int) {
                                Toast.makeText(mActivity, R.string.vote_failed, Toast.LENGTH_SHORT).show()
                                post.voteType = previousVoteType
                                if (bindingAdapterPosition == votePosition && this@PostViewHolder.post === post) {
                                    if (!mHideTheNumberOfVotes) {
                                        scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes, post.score + previousVoteType))
                                    }
                                    upvoteButton.setIcon(previousUpvoteButtonDrawable)
                                    upvoteButton.setIconTint(previousUpvoteButtonIconTint)
                                    scoreTextView.setTextColor(previousScoreTextViewColor)
                                    downvoteButton.setIcon(previousDownvoteButtonDrawable)
                                    downvoteButton.setIconTint(previousDownvoteButtonIconTint)
                                }

                                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                            }
                        },
                        post.fullName,
                        newVoteType,
                        votePosition,
                    )
                }
            }

            scoreTextView.setOnClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                upvoteButton.performClick()
            }

            downvoteButton.setOnClickListener click@{
                val votePosition = bindingAdapterPosition
                if (votePosition == RecyclerView.NO_POSITION) {
                    return@click
                }
                val post = getItemByPosition(votePosition)
                if (post != null) {
                    if (!Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                        if (post.isArchived) {
                            Toast.makeText(mActivity, R.string.archived_post_vote_unavailable, Toast.LENGTH_SHORT).show()
                            return@click
                        }
                    }

                    if (mMarkPostsAsReadAfterVoting) {
                        markPostRead(post, true)
                    }

                    val previousUpvoteButtonIconTint = upvoteButton.getIconTint()
                    val previousDownvoteButtonIconTint = downvoteButton.getIconTint()
                    val previousScoreTextViewColor = scoreTextView.getCurrentTextColor()
                    val previousUpvoteButtonDrawable = upvoteButton.getIcon()
                    val previousDownvoteButtonDrawable = downvoteButton.getIcon()

                    val previousVoteType = post.voteType
                    val newVoteType: String

                    upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                    upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))

                    if (previousVoteType != -1) {
                        // Not downvoted before
                        post.voteType = -1
                        newVoteType = APIUtils.DIR_DOWNVOTE
                        downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                        downvoteButton.setIconTint(ColorStateList.valueOf(mDownvotedColor))
                        scoreTextView.setTextColor(mDownvotedColor)
                    } else {
                        // Downvoted before
                        post.voteType = 0
                        newVoteType = APIUtils.DIR_UNVOTE
                        downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                        downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
                        scoreTextView.setTextColor(mPostIconAndInfoColor)
                    }

                    if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                        if (previousVoteType == -1) {
                            ReadPostModification.deleteReadPost(
                                mRedditDataRoomDatabase,
                                mExecutor,
                                mActivity.accountName,
                                post.id,
                                ReadPostType.ANONYMOUS_DOWNVOTED_POSTS,
                            )
                        } else {
                            ReadPostModification.insertReadPost(
                                mRedditDataRoomDatabase,
                                mExecutor,
                                mActivity.accountName,
                                post.id,
                                ReadPostType.ANONYMOUS_DOWNVOTED_POSTS,
                                ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences),
                            )
                        }
                        EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                        return@click
                    } else {
                        if (!mHideTheNumberOfVotes) {
                            scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes, post.score + post.voteType))
                        }
                    }

                    VoteThing.voteThing(
                        mActivity,
                        mOauthRetrofit,
                        mAccessToken,
                        object : VoteThing.VoteThingListener {
                            override fun onVoteThingSuccess(position: Int) {
                                val currentPosition = bindingAdapterPosition
                                if (newVoteType.equals(APIUtils.DIR_DOWNVOTE)) {
                                    post.voteType = -1
                                    if (currentPosition == votePosition && this@PostViewHolder.post === post) {
                                        downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                                        downvoteButton.setIconTint(ColorStateList.valueOf(mDownvotedColor))
                                        scoreTextView.setTextColor(mDownvotedColor)
                                    }
                                } else {
                                    post.voteType = 0
                                    if (currentPosition == votePosition && this@PostViewHolder.post === post) {
                                        downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                                        downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
                                        scoreTextView.setTextColor(mPostIconAndInfoColor)
                                    }
                                }

                                if (currentPosition == votePosition && this@PostViewHolder.post === post) {
                                    upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                                    upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
                                    if (!mHideTheNumberOfVotes) {
                                        scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes, post.score + post.voteType))
                                    }
                                }

                                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                            }

                            override fun onVoteThingFail(position: Int) {
                                Toast.makeText(mActivity, R.string.vote_failed, Toast.LENGTH_SHORT).show()
                                post.voteType = previousVoteType
                                if (bindingAdapterPosition == votePosition && this@PostViewHolder.post === post) {
                                    if (!mHideTheNumberOfVotes) {
                                        scoreTextView.setText(Utils.getNVotes(mShowAbsoluteNumberOfVotes, post.score + previousVoteType))
                                    }
                                    upvoteButton.setIcon(previousUpvoteButtonDrawable)
                                    upvoteButton.setIconTint(previousUpvoteButtonIconTint)
                                    scoreTextView.setTextColor(previousScoreTextViewColor)
                                    downvoteButton.setIcon(previousDownvoteButtonDrawable)
                                    downvoteButton.setIconTint(previousDownvoteButtonIconTint)
                                }

                                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                            }
                        },
                        post.fullName,
                        newVoteType,
                        votePosition,
                    )
                }
            }

            if (commentsCountButton != null) {
                commentsCountButton.setOnClickListener click@{
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                    itemView.performClick()
                }
            }

            if (saveButton != null) {
                saveButton.setOnClickListener click@{
                    val position = bindingAdapterPosition
                    if (position == RecyclerView.NO_POSITION) {
                        return@click
                    }
                    val post = getItemByPosition(position)
                    if (post != null) {
                        toggleSave(post, position)
                    }
                }
            }

            if (shareButton != null) {
                shareButton.setOnClickListener click@{
                    val position = bindingAdapterPosition
                    if (position == RecyclerView.NO_POSITION) {
                        return@click
                    }
                    val post = getItemByPosition(position)
                    if (post != null) {
                        shareLink(post)
                    }
                }

                shareButton.setOnLongClickListener click@{
                    val position = bindingAdapterPosition
                    if (position == RecyclerView.NO_POSITION) {
                        return@click false
                    }
                    val post = getItemByPosition(position)
                    if (post != null) {
                        mActivity.copyLink(post.permalink)
                        return@click true
                    }
                    return@click false
                }
            }
        }

        fun setOnClickListeners(
            typeTextView: CustomTextView?,
            nsfwTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton?,
            saveButton: MaterialButton?,
            shareButton: MaterialButton?,
        ) {
            setOnClickListeners(
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )

            if (!(mActivity is FilteredPostsActivity)) {
                if (nsfwTextView != null) {
                    nsfwTextView.setOnClickListener click@{
                        val position = bindingAdapterPosition
                        if (position == RecyclerView.NO_POSITION) {
                            return@click
                        }
                        val post = getItemByPosition(position)
                        if (post != null) {
                            mCallback.nsfwChipClicked()
                        }
                    }
                }

                if (typeTextView != null) {
                    typeTextView.setOnClickListener click@{
                        val position = bindingAdapterPosition
                        if (position == RecyclerView.NO_POSITION) {
                            return@click
                        }
                        val post = getItemByPosition(position)
                        if (post != null) {
                            mCallback.typeChipClicked(post.postType)
                        }
                    }
                }

                if (flairTextView != null) {
                    flairTextView.setOnClickListener click@{
                        val position = bindingAdapterPosition
                        if (position == RecyclerView.NO_POSITION) {
                            return@click
                        }
                        val post = getItemByPosition(position)
                        if (post != null) {
                            mCallback.flairChipClicked(post.flair)
                        }
                    }
                }
            }
        }

        /**
         * Save or unsave, from the button or from a swipe. A swipe can land on a layout whose
         * toolbar has no save button at all, so the icon write is the part that is optional here,
         * not the save.
         */
        fun toggleSave(
            post: Post,
            position: Int,
        ) {
            if (post.isSaved) {
                setSaveIcon(false)
                if (mAccountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                    ReadPostModification.deleteReadPost(
                        mRedditDataRoomDatabase,
                        mExecutor,
                        mActivity.accountName,
                        post.id,
                        ReadPostType.ANONYMOUS_SAVED_POSTS,
                    )
                    post.isSaved = !post.isSaved
                    Toast.makeText(mActivity, R.string.post_unsaved_success, Toast.LENGTH_SHORT).show()
                    EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                } else {
                    SaveThing.unsaveThing(
                        mOauthRetrofit,
                        mAccessToken,
                        post.fullName,
                        object : SaveThing.SaveThingListener {
                            override fun success() {
                                post.isSaved = false
                                LocalSaved.onUnsaved(
                                    mRedditDataRoomDatabase,
                                    mExecutor,
                                    mAccountName,
                                    post.fullName,
                                )
                                SavedPostCacheNotifier.onSavedPostChanged()
                                if (bindingAdapterPosition == position && this@PostViewHolder.post === post) {
                                    setSaveIcon(false)
                                }
                                Toast.makeText(mActivity, R.string.post_unsaved_success, Toast.LENGTH_SHORT).show()
                                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                            }

                            override fun failed() {
                                post.isSaved = true
                                if (bindingAdapterPosition == position && this@PostViewHolder.post === post) {
                                    setSaveIcon(true)
                                }
                                Toast.makeText(mActivity, R.string.post_unsaved_failed, Toast.LENGTH_SHORT).show()
                                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                            }
                        },
                    )
                }
            } else {
                setSaveIcon(true)
                if (mAccountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                    ReadPostModification.insertReadPost(
                        mRedditDataRoomDatabase,
                        mExecutor,
                        mActivity.accountName,
                        post.id,
                        ReadPostType.ANONYMOUS_SAVED_POSTS,
                        ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences),
                    )
                    post.isSaved = !post.isSaved
                    Toast.makeText(mActivity, R.string.post_saved_success, Toast.LENGTH_SHORT).show()
                    EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                } else {
                    SaveThing.saveThing(
                        mOauthRetrofit,
                        mAccessToken,
                        post.fullName,
                        object : SaveThing.SaveThingListener {
                            override fun success() {
                                post.isSaved = true
                                LocalSaved.onSaved(
                                    mRedditDataRoomDatabase,
                                    mExecutor,
                                    mOauthRetrofit,
                                    mAccessToken,
                                    mAccountName,
                                    post.fullName,
                                )
                                SavedPostCacheNotifier.onSavedPostChanged()
                                if (bindingAdapterPosition == position && this@PostViewHolder.post === post) {
                                    setSaveIcon(true)
                                }
                                Toast.makeText(mActivity, R.string.post_saved_success, Toast.LENGTH_SHORT).show()
                                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                            }

                            override fun failed() {
                                post.isSaved = false
                                if (bindingAdapterPosition == position && this@PostViewHolder.post === post) {
                                    setSaveIcon(false)
                                }
                                Toast.makeText(mActivity, R.string.post_saved_failed, Toast.LENGTH_SHORT).show()
                                EventBus.getDefault().post(PostUpdateEventToPostDetailFragment(post))
                            }
                        },
                    )
                }
            }
        }

        private fun setSaveIcon(saved: Boolean) {
            if (saveButton != null) {
                saveButton?.setIconResource(if (saved) R.drawable.ic_bookmark_grey_24dp else R.drawable.ic_bookmark_border_grey_24dp)
            }
        }

        /**
         * The read state the user asked for by swiping. Unlike [markPostRead], which is the
         * feed deciding on its own, this does not consult "Mark Posts As Read" -- the swipe is the
         * request. It also writes the row's colours back, which nothing else undoes.
         */
        fun setReadStateFromSwipe(
            post: Post,
            read: Boolean,
        ) {
            if (!mHandleReadPost) {
                Toast.makeText(mActivity, R.string.post_history_unavailable, Toast.LENGTH_SHORT).show()
                return
            }

            storeReadState(post, read)
            setItemViewBackgroundColor(read)
            titleTextView.setTextColor(if (read) mReadPostTitleColor else mPostTitleColor)
            if (this is PostTextTypeViewHolder) {
                this.contentTextView.setTextColor(if (read) mReadPostContentColor else mPostContentColor)
            }
            if (!read) {
                Toast.makeText(mActivity, R.string.post_marked_as_unread, Toast.LENGTH_SHORT).show()
            }
        }

        abstract fun setItemViewBackgroundColor(isReadPost: Boolean)

        abstract fun markPostRead(
            post: Post,
            changePostItemColor: Boolean,
        )
    }

    abstract inner class VideoAutoplayImpl : ToroPlayer {
        @JvmField var itemView: View

        @JvmField var previewFrameLayout: MaxHeightSquareFrameLayout

        @JvmField var aspectRatioFrameLayout: AspectRatioFrameLayout

        @JvmField var previewImageView: GifImageView

        @JvmField var errorLoadingRedgifsImageView: ImageView

        @JvmField var videoPlayer: PlayerView

        @JvmField var videoQualityButton: ImageView

        @JvmField var muteButton: ImageView

        @JvmField var fullscreenButton: ImageView

        @JvmField var playPauseButton: ImageView

        @JvmField var container: Container? = null

        @JvmField var helper: ExoPlayerViewHelper? = null

        @JvmField var mediaUri: Uri? = null

        /**
         * The URI [helper] was built for, which is not always the one this card shows now:
         * a helper is created once and goes on rendering into this surface until it is released.
         */
        private var initializedUri: Uri? = null

        /**
         * Puts the no-preview glyph up when a still fails to load, so a card whose preview could
         * not be fetched shows what a card with no preview at all shows, rather than a blank box
         * that stays blank until the clip's first frame.
         */
        val previewRequestListener: RequestListener<Drawable> =
            object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: Target<Drawable>,
                    isFirstResource: Boolean,
                ): Boolean {
                    applyNoPreviewPlaceholder(previewImageView)
                    // Handled here: returning false lets Glide put its own error drawable up instead,
                    // and there is none, which is the blank box this exists to replace.
                    return true
                }

                override fun onResourceReady(
                    resource: Drawable,
                    model: Any,
                    target: Target<Drawable>,
                    dataSource: DataSource,
                    isFirstResource: Boolean,
                ): Boolean = false
            }
        private var volume: Float = 0f

        @JvmField var fetchRedgifsOrStreamableVideoCall: Call<String>? = null

        @JvmField var fetchShortClipVideoCancellable: FetchShortClipVideo.Cancellable? = null

        @JvmField var isManuallyPaused: Boolean = false
        private val playDrawable: Drawable?
        private val pauseDrawable: Drawable?

        @JvmField var setDefaultResolutionAlready: Boolean = false

        constructor(
            itemView: View,
            previewFrameLayout: MaxHeightSquareFrameLayout,
            aspectRatioFrameLayout: AspectRatioFrameLayout,
            previewImageView: GifImageView,
            errorLoadingRedgifsImageView: ImageView,
            videoPlayer: PlayerView,
            videoQualityButton: ImageView,
            muteButton: ImageView,
            fullscreenButton: ImageView,
            playPauseButton: ImageView,
            progressBar: DefaultTimeBar,
            playDrawable: Drawable?,
            pauseDrawable: Drawable?,
        ) {
            this.itemView = itemView
            this.previewFrameLayout = previewFrameLayout
            this.aspectRatioFrameLayout = aspectRatioFrameLayout
            this.previewImageView = previewImageView
            this.errorLoadingRedgifsImageView = errorLoadingRedgifsImageView
            this.videoPlayer = videoPlayer
            this.videoQualityButton = videoQualityButton
            this.muteButton = muteButton
            this.fullscreenButton = fullscreenButton
            this.playPauseButton = playPauseButton
            this.playDrawable = playDrawable
            this.pauseDrawable = pauseDrawable

            aspectRatioFrameLayout.setOnClickListener(null)

            muteButton.setOnClickListener click@{
                if (getAdapterPosition() == RecyclerView.NO_POSITION) return@click
                helper?.let { helper ->
                    if (helper.getVolume() != 0f) {
                        muteButton.setImageDrawable(ContextCompat.getDrawable(mActivity, R.drawable.ic_mute_24dp))
                        helper.setVolume(0f)
                        volume = 0f
                        mFragment.videoAutoplayChangeMutingOption(true)
                    } else {
                        muteButton.setImageDrawable(ContextCompat.getDrawable(mActivity, R.drawable.ic_unmute_24dp))
                        helper.setVolume(1f)
                        volume = 1f
                        mFragment.videoAutoplayChangeMutingOption(false)
                    }
                }
            }

            fullscreenButton.setOnClickListener click@{
                if (getAdapterPosition() == RecyclerView.NO_POSITION) return@click
                val post = getPost()
                if (post != null) {
                    markPostRead(post, true)

                    openMedia(post, helper?.getLatestPlaybackInfo()?.resumePosition ?: -1L)
                }
            }

            playPauseButton.setOnClickListener click@{
                if (getAdapterPosition() == RecyclerView.NO_POSITION) return@click
                if (isPlaying()) {
                    pause()
                    isManuallyPaused = true
                    savePlaybackInfo(getPlayerOrder(), getCurrentPlaybackInfo())
                } else {
                    isManuallyPaused = false
                    play()
                }
            }

            progressBar.addListener(
                object : TimeBar.OnScrubListener {
                    override fun onScrubStart(
                        timeBar: TimeBar,
                        position: Long,
                    ) {
                    }

                    override fun onScrubMove(
                        timeBar: TimeBar,
                        position: Long,
                    ) {
                    }

                    override fun onScrubStop(
                        timeBar: TimeBar,
                        position: Long,
                        canceled: Boolean,
                    ) {
                        if (!canceled && getAdapterPosition() != RecyclerView.NO_POSITION) {
                            savePlaybackInfo(getPlayerOrder(), getCurrentPlaybackInfo())
                        }
                    }
                },
            )

            previewImageView.setOnClickListener click@{
                if (getAdapterPosition() == RecyclerView.NO_POSITION) return@click
                fullscreenButton.performClick()
            }

            videoPlayer.setOnClickListener click@{
                if (getAdapterPosition() == RecyclerView.NO_POSITION) return@click
                if (mEasierToWatchInFullScreen && videoPlayer.isControllerFullyVisible()) {
                    fullscreenButton.performClick()
                }
            }

            videoQualityButton.setOnClickListener click@{
                if (getAdapterPosition() == RecyclerView.NO_POSITION || getPost()?.isNormalVideo != true) return@click
                if (helper == null || mediaUri == null || mediaUri != initializedUri) return@click
                val player = videoPlayer.player ?: return@click
                val builder = TrackSelectionDialogBuilder(
                    mActivity,
                    mActivity.getString(R.string.select_video_quality),
                    player,
                    C.TRACK_TYPE_VIDEO,
                )
                builder.setShowDisableOption(true)
                builder.setAllowAdaptiveSelections(false)
                val dialog = builder.setTheme(R.style.MaterialAlertDialogTheme).build()
                dialog.show()
                if (dialog is AlertDialog) {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setTextColor(mCustomThemeWrapper.primaryTextColor)
                    dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.setTextColor(mCustomThemeWrapper.primaryTextColor)
                }
            }
        }

        /** Choose the highest resolution within the limit, falling back to the smallest available track. */
        private fun applyPreferredResolution(player: Player, tracks: Tracks) {
            val limit = if (mDataSavingMode) mDataSavingModeDefaultResolution else mNonDataSavingModeDefaultResolution
            if (limit <= 0) return

            var bestGroup: Tracks.Group? = null
            var bestIndex = -1
            var bestResolution = -1
            var smallestGroup: Tracks.Group? = null
            var smallestIndex = -1
            var smallestResolution = Int.MAX_VALUE
            for (group in tracks.groups) {
                if (group.type != C.TRACK_TYPE_VIDEO) continue
                for (index in 0 until group.length) {
                    val format = group.getTrackFormat(index)
                    val resolution = minOf(format.height, format.width)
                    if (resolution <= limit && resolution > bestResolution) {
                        bestGroup = group
                        bestIndex = index
                        bestResolution = resolution
                    }
                    if (resolution < smallestResolution) {
                        smallestGroup = group
                        smallestIndex = index
                        smallestResolution = resolution
                    }
                }
            }
            val group = bestGroup ?: smallestGroup ?: return
            val index = if (bestGroup != null) bestIndex else smallestIndex
            val selection = TrackSelectionOverride(group.mediaTrackGroup, ImmutableList.of(index))
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().addOverride(selection).build()
        }

        fun bindVideoUri(videoUri: Uri) {
            // A helper is built once, for one URI, and keeps rendering into this card's surface
            // until something releases it. A holder rebound off the scrap list never passes
            // through onViewRecycled, so without this the clip of the post this card last held
            // plays on under the new post's still -- and takes that still down with its next
            // frame. Letting it go here is also what makes a switch to the direct-URL fallback
            // take effect, since the old helper would otherwise keep the source that just failed.
            //
            // A Reddit video that has already fallen back to DASH binds to DASH: without that, a
            // rebind of the same post would go back to the HLS playlist that failed.
            val uri = RedditDashFallback.playbackUri(videoUri)
            if (helper != null && initializedUri != null && initializedUri != uri) {
                release()
            }
            mediaUri = uri
        }

        fun setVolume(volume: Float) {
            this.volume = volume
        }

        fun resetVolume() {
            volume = 0f
        }

        private fun savePlaybackInfo(
            order: Int,
            playbackInfo: PlaybackInfo?,
        ) {
            if (order != RecyclerView.NO_POSITION) container?.savePlaybackInfo(order, playbackInfo)
        }

        /**
         * The fetch callbacks below re-check that this holder is still showing the post the
         * fetch was started for. That used to be a position captured at bind time compared
         * against getAdapterPosition(); comparing the post itself says what is actually meant
         * and stays right when the list shifts under a holder that never rebound.
         */
        fun loadVideo() {
            val post = getPost() ?: return
            if (post.isStreamable && !post.isLoadedStreamableVideoAlready) {
                val streamableShortCode = post.streamableShortCode
                if (streamableShortCode != null) {
                    val call = mStreamableApiProvider.get().getStreamableData(streamableShortCode)
                    fetchRedgifsOrStreamableVideoCall = call
                    FetchStreamableVideo.fetchStreamableVideoInRecyclerViewAdapter(
                        mExecutor,
                        mainHandler,
                        call,
                        object : FetchVideoLinkListener {
                            // Reference equality is the point, not an oversight: this asks
                            // whether the holder is still bound to the very object the fetch was
                            // started for. Post.equals() compares id *plus* mutable state
                            // (voteType, saved, isRead...), so upvoting the post while the video
                            // URL was in flight would make equals() false and drop the binding
                            // for a post still on screen.
                            override fun onFetchStreamableVideoLinkSuccess(streamableVideo: StreamableVideo) {
                                val media = streamableVideo.mp4 ?: streamableVideo.mp4Mobile
                                if (media == null) {
                                    return
                                }
                                post.videoDownloadUrl = media.url
                                post.videoUrl = media.url
                                post.isLoadedStreamableVideoAlready = true
                                if (post === getPost()) {
                                    rebindResolvedVideo()
                                }
                            }

                            override fun failed(messageRes: Int?) {
                                if (post === getPost()) {
                                    loadFallbackDirectVideo()
                                }
                            }
                        },
                    )
                }
            } else if (post.isShortClip && !post.isLoadedStreamableVideoAlready) {
                val shortClipHost = post.shortClipHost
                val shortClipId = post.shortClipId
                if (shortClipHost != null && shortClipId != null) {
                    val cancellable = FetchShortClipVideo.Cancellable()
                    fetchShortClipVideoCancellable = cancellable
                    FetchShortClipVideo.fetchShortClipVideoInRecyclerViewAdapter(
                        mExecutor,
                        mainHandler,
                        mShortClipOkHttpClient,
                        shortClipHost,
                        shortClipId,
                        post.url,
                        cancellable,
                        object : FetchVideoLinkListener {
                            override fun onFetchShortClipVideoLinkSuccess(videoUrl: String) {
                                post.videoDownloadUrl = videoUrl
                                post.videoUrl = videoUrl
                                post.isLoadedStreamableVideoAlready = true
                                if (post === getPost()) {
                                    rebindResolvedVideo()
                                }
                            }

                            override fun failed(messageRes: Int?) {
                                if (post === getPost()) {
                                    demoteToLinkPost(post)
                                }
                            }
                        },
                    )
                }
            } else {
                val url = post.videoUrl ?: post.videoFallBackDirectUrl
                if (url != null) {
                    bindVideoUri(Uri.parse(url))
                } else {
                    mediaUri = null
                    release()
                    errorLoadingRedgifsImageView.visibility = View.VISIBLE
                }
            }
        }

        /**
         * Rebinds the row now that its video URL is known.
         *
         * Rebinding rather than writing the URI onto the holder the fetch was dispatched from,
         * which may since have been recycled or rebound. A rebind runs the same branch that serves
         * a post whose URL was already known, so a resolved clip and a cached one take one code
         * path, and Toro starts playback the way it does for every other row. It also matches the
         * failure path, which rebinds to swap in the link card.
         */
        fun rebindResolvedVideo() {
            val position = getAdapterPosition()
            if (position != RecyclerView.NO_POSITION) {
                notifyItemChanged(position)
            }
        }

        /**
         * Renders `post` as the link card it was parsed from, after its video could not
         * be resolved.
         *
         * Runs from a fetch callback, which is a later main-loop turn than the bind that started
         * it -- notifyItemChanged during a layout pass throws. getItemViewType reads the post type
         * live, so re-binding is all it takes to swap in the link holder.
         *
         * The feed is a paging adapter, so this lasts until the next PagingData submission and
         * then has to happen again. That is the right trade: making it durable would mean writing a
         * host's outage into the post cache.
         */
        fun demoteToLinkPost(post: Post) {
            post.demoteToLinkPost()
            val position = getAdapterPosition()
            if (position != RecyclerView.NO_POSITION) {
                notifyItemChanged(position)
            }
        }

        fun loadFallbackDirectVideo() {
            val post = getPost() ?: return
            val fallback = post.videoFallBackDirectUrl ?: return
            if (fallback.isNotEmpty()) {
                post.videoDownloadUrl = fallback
                post.videoUrl = fallback
                post.isLoadedStreamableVideoAlready = true
                switchSource(Uri.parse(fallback))
            }
        }

        /**
         * Rebinds this card to `uri` after its current source failed, and starts it.
         *
         * The container is held across the rebind: binding a different URI lets go of the
         * player that just failed, and a released player has no container to ask for the pass
         * that starts the replacement.
         */
        fun switchSource(uri: Uri) {
            val settled = container
            bindVideoUri(uri)
            if (settled != null) {
                settled.onScrollStateChanged(RecyclerView.SCROLL_STATE_IDLE)
            }
        }

        override fun getPlayerView(): View = videoPlayer

        override fun getCurrentPlaybackInfo(): PlaybackInfo = helper?.takeIf { mediaUri != null }?.getLatestPlaybackInfo() ?: PlaybackInfo()

        override fun initialize(
            container: Container,
            playbackInfo: PlaybackInfo,
        ) {
            if (this.container == null) {
                this.container = container
                container.playerSelector = multiPlayPlayerSelector
            }
            val uri = mediaUri ?: return
            // A finished clip is already set up and resting on its last frame, and re-initializing it
            // does harm: onCompleted() leaves SCRAP in the playback cache, so the PlaybackInfo passed
            // here is the fragment initializer's, which is muted. Since a finished clip no longer
            // counts as playing, the Container re-initializes it on every selection pass -- including
            // the one onPlaybackFinished() triggers -- so a clip the reader had unmuted would come back
            // silent when they pressed play.
            if (helper?.isEnded() == true) {
                return
            }
            if (helper == null) {
                val activeHelper = ExoPlayerViewHelper(this, uri, null, mExoCreator)
                helper = activeHelper
                initializedUri = uri
                activeHelper.addEventListener(
                    object : Playable.DefaultEventListener() {
                        override fun onEvents(
                            player: Player,
                            events: Player.Events,
                        ) {
                            if (helper !== activeHelper || mediaUri != uri) return
                            if (events.containsAny(
                                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                                    Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED,
                                )
                            ) {
                                playPauseButton.setImageDrawable(if (Util.shouldShowPlayButton(player)) playDrawable else pauseDrawable)
                            }
                            if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) &&
                                player.getPlaybackState() == Player.STATE_ENDED
                            ) {
                                onPlaybackFinished()
                            }
                        }

                        override fun onTracksChanged(tracks: Tracks) {
                            if (helper !== activeHelper || mediaUri != uri) return
                            val groups = tracks.groups
                            if (groups.isEmpty()) {
                                muteButton.visibility = View.GONE
                                return
                            }

                            if (getPost()?.isNormalVideo == true) {
                                videoQualityButton.visibility = View.VISIBLE
                                if (!setDefaultResolutionAlready) {
                                    videoPlayer.player?.let { player ->
                                        setDefaultResolutionAlready = true
                                        applyPreferredResolution(player, tracks)
                                    }
                                }
                            }

                            for (group in groups) {
                                if (group.length == 0) continue
                                val mimeType = group.getTrackFormat(0).sampleMimeType
                                if (mimeType?.contains("audio") != true) continue
                                mFragment.getMasterMutingOption()?.let { muted -> volume = if (muted) 0f else 1f }
                                activeHelper.setVolume(volume)
                                muteButton.visibility = View.VISIBLE
                                val icon = if (volume != 0f) R.drawable.ic_unmute_24dp else R.drawable.ic_mute_24dp
                                muteButton.setImageDrawable(ContextCompat.getDrawable(mActivity, icon))
                                break
                            }
                        }

                        override fun onRenderedFirstFrame() {
                            if (helper !== activeHelper || mediaUri != uri) return
                            // Only the clip this card is bound to now may take its still down. This
                            // listener outlives the post it was made for: a player released on a
                            // posted pass, or one under a holder rebound off the scrap list, can put
                            // a frame of the previous post's video up after the card has moved on,
                            // and hiding the still for it leaves a video card showing nothing until
                            // the new clip starts -- the blank preview that came and went while
                            // scrolling a feed of videos.
                            if (mediaUri == null || mediaUri != initializedUri) {
                                return
                            }
                            // Don't clear the preview image - just hide it
                            // This allows it to be shown again if the player is released while scrolling
                            previewImageView.visibility = View.GONE
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            if (helper !== activeHelper || mediaUri != uri) return
                            VideoHttpErrorLog.log("feed", error)
                            // A Reddit video whose HLS playlist is missing still has its DASH
                            // manifest. Never offered for DASH itself, so a failure there carries on
                            // to the direct-URL fallback below.
                            val dashUri = RedditDashFallback.fallbackFor("feed", mediaUri)
                            if (dashUri != null) {
                                switchSource(dashUri)
                                return
                            }
                            val post = getPost() ?: return
                            if (post.videoFallBackDirectUrl == null || post.videoFallBackDirectUrl.equals(uri.toString())) {
                                errorLoadingRedgifsImageView.visibility = View.VISIBLE
                            } else {
                                loadFallbackDirectVideo()
                            }
                        }
                    },
                )
            }
            helper?.initialize(container, playbackInfo)
        }

        override fun play() {
            val helper = helper ?: return
            if (mediaUri != null) {
                if (!isPlaying() && isManuallyPaused) {
                    helper.play()
                    pause()
                    helper.setVolume(volume)
                } else {
                    helper.play()
                }
            }
        }

        override fun pause() {
            helper?.pause()
        }

        /**
         * Hands the autoplay slot on once this clip has run out.
         *
         * Finishing releases the slot -- wantsToPlay() stops asking for it -- but nothing
         * re-runs the selection, and the Container only re-selects when the feed scrolls. Without
         * this the reader who sits still after a video ends is left with a feed where nothing
         * plays at all, which is no better than the finished clip holding the slot.
         *
         * Posted rather than called here: this arrives inside an ExoPlayer callback, and the
         * re-selection starts and stops other players. Only while the feed is at rest, because a
         * forced idle pass during a fling would start a player that is on its way off screen.
         */
        private fun onPlaybackFinished() {
            val settled = container
            if (settled == null) {
                return
            }
            settled.post({
                if (settled.getScrollState() == RecyclerView.SCROLL_STATE_IDLE) {
                    settled.onScrollStateChanged(RecyclerView.SCROLL_STATE_IDLE)
                    // The Container's own dispatch does not reach the adapter's scroll listener,
                    // so the gif cards are told separately.
                    scheduleGifAutoplayUpdate()
                }
            })
        }

        override fun isPlaying(): Boolean = helper?.isPlaying() == true

        override fun release() {
            val released = helper
            helper = null
            released?.release()
            initializedUri = null
            // Show the preview image again when player is released
            previewImageView.visibility = View.VISIBLE
            isManuallyPaused = false
            container = null
        }

        override fun wantsToPlay(): Boolean {
            // A clip that has run out stops asking for the slot, so the next card down gets it.
            // Otherwise, with looping off, one finished video at the top of the screen held the
            // only autoplay slot and nothing below it ever started. It keeps its last frame -- the
            // Container leaves a player it did not select alone -- and the play button restarts it,
            // because play() re-prepares a finished player.
            if (helper?.isEnded() == true) {
                return false
            }
            return canPlayVideo && mediaUri != null &&
                ToroUtil.visibleAreaOffset(this, itemView.getParent()) >= mStartAutoplayVisibleAreaOffset
        }

        abstract fun getAdapterPosition(): Int

        abstract fun getPost(): Post?

        abstract fun markPostRead(
            post: Post,
            changePostItemColor: Boolean,
        )
    }

    abstract inner class PostBaseViewHolder : PostViewHolder {
        lateinit var subredditTextView: TextView
        lateinit var userTextView: TextView

        @JvmField var preview: Post.Preview? = null

        constructor(itemView: View) : super(itemView)

        fun setBaseView(
            iconGifImageView: AspectRatioGifImageView,
            subredditTextView: TextView,
            userTextView: TextView,
            stickiedPostImageView: ImageView,
            postTimeTextView: TextView,
            titleTextView: TextView,
            typeTextView: CustomTextView?,
            archivedImageView: ImageView?,
            lockedImageView: ImageView?,
            crosspostImageView: ImageView?,
            nsfwTextView: CustomTextView?,
            spoilerTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            bottomConstraintLayout: ConstraintLayout,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton,
            saveButton: MaterialButton,
            shareButton: MaterialButton,
        ) {
            super.setBaseView(
                iconGifImageView,
                subredditTextView,
                userTextView,
                stickiedPostImageView,
                postTimeTextView,
                titleTextView,
                typeTextView,
                archivedImageView,
                lockedImageView,
                crosspostImageView,
                nsfwTextView,
                spoilerTextView,
                flairTextView,
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )

            this.subredditTextView = subredditTextView
            this.userTextView = userTextView

            if (mVoteButtonsOnTheRight) {
                val constraintSet = ConstraintSet()
                constraintSet.clone(bottomConstraintLayout)
                constraintSet.clear(upvoteButton.id, ConstraintSet.START)
                constraintSet.clear(scoreTextView.id, ConstraintSet.START)
                constraintSet.clear(downvoteButton.id, ConstraintSet.START)
                constraintSet.clear(saveButton.id, ConstraintSet.END)
                constraintSet.clear(shareButton.id, ConstraintSet.END)
                constraintSet.connect(upvoteButton.id, ConstraintSet.END, scoreTextView.id, ConstraintSet.START)
                constraintSet.connect(scoreTextView.id, ConstraintSet.END, downvoteButton.id, ConstraintSet.START)
                constraintSet.connect(downvoteButton.id, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                constraintSet.connect(commentsCountButton.id, ConstraintSet.START, saveButton.id, ConstraintSet.END)
                constraintSet.connect(commentsCountButton.id, ConstraintSet.END, upvoteButton.id, ConstraintSet.START)
                constraintSet.connect(saveButton.id, ConstraintSet.START, shareButton.id, ConstraintSet.END)
                constraintSet.connect(shareButton.id, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                constraintSet.setHorizontalBias(commentsCountButton.id, 0f)
                constraintSet.applyTo(bottomConstraintLayout)
            }

            setItemViewBackgroundColor(false)

            if (mActivity.typeface != null) {
                subredditTextView.setTypeface(mActivity.typeface)
                userTextView.setTypeface(mActivity.typeface)
                postTimeTextView.setTypeface(mActivity.typeface)
                if (typeTextView != null) {
                    typeTextView.setTypeface(mActivity.typeface)
                }
                if (spoilerTextView != null) {
                    spoilerTextView.setTypeface(mActivity.typeface)
                }
                if (nsfwTextView != null) {
                    nsfwTextView.setTypeface(mActivity.typeface)
                }
                if (flairTextView != null) {
                    flairTextView.setTypeface(mActivity.typeface)
                }
                upvoteButton.setTypeface(mActivity.typeface)
                commentsCountButton.setTypeface(mActivity.typeface)
            }
            if (mActivity.titleTypeface != null) {
                titleTextView.setTypeface(mActivity.titleTypeface)
            }

            subredditTextView.setTextColor(mSubredditColor)
            userTextView.setTextColor(mUsernameColor)
            postTimeTextView.setTextColor(mSecondaryTextColor)
            titleTextView.setTextColor(mPostTitleColor)
            stickiedPostImageView.setColorFilter(mStickiedPostIconTint, PorterDuff.Mode.SRC_IN)

            if (typeTextView != null) {
                typeTextView.setTextColor(mPostTypeTextColor)
            }

            if (spoilerTextView != null) {
                spoilerTextView.setBackgroundColor(mSpoilerBackgroundColor)
                spoilerTextView.setBorderColor(mSpoilerBackgroundColor)
                spoilerTextView.setTextColor(mSpoilerTextColor)
            }

            if (nsfwTextView != null) {
                nsfwTextView.setBackgroundColor(mNSFWBackgroundColor)
                nsfwTextView.setBorderColor(mNSFWBackgroundColor)
                nsfwTextView.setTextColor(mNSFWTextColor)
            }

            if (flairTextView != null) {
                flairTextView.setBackgroundColor(mFlairBackgroundColor)
                flairTextView.setBorderColor(mFlairBackgroundColor)
                flairTextView.setTextColor(mFlairTextColor)
            }

            if (archivedImageView != null) {
                archivedImageView.setColorFilter(mArchivedIconTint, PorterDuff.Mode.SRC_IN)
            }

            if (lockedImageView != null) {
                lockedImageView.setColorFilter(mLockedIconTint, PorterDuff.Mode.SRC_IN)
            }

            if (crosspostImageView != null) {
                crosspostImageView.setColorFilter(mCrosspostIconTint, PorterDuff.Mode.SRC_IN)
            }

            upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            scoreTextView.setTextColor(mPostIconAndInfoColor)
            downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            commentsCountButton.setTextColor(mPostIconAndInfoColor)
            commentsCountButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            saveButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            shareButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))

            itemView.setOnLongClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                val post = getItemByPosition(bindingAdapterPosition)
                if (post == null || mLongPressPostNonMediaAreaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_NONE)) {
                    return@click false
                }

                if (mLongPressPostNonMediaAreaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS)) {
                    if (post.postType == Post.GALLERY_TYPE && this is PostBaseGalleryTypeViewHolder) {
                        val layoutManager = this.galleryRecyclerView.layoutManager
                        if (layoutManager is LinearLayoutManagerBugFixed) {
                            showPostOptions(layoutManager.findFirstVisibleItemPosition())
                        } else {
                            showPostOptions(-1)
                        }
                    } else {
                        showPostOptions(-1)
                    }
                } else if (mLongPressPostNonMediaAreaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_PREVIEW_IN_FULLSCREEN)) {
                    markPostRead(post, true)
                    openMedia(post, true)
                }
                return@click true
            }
        }

        fun showPostOptions(currentGalleryItemPosition: Int) {
            val position = bindingAdapterPosition
            val post = getItemByPosition(position) ?: return
            val postOptionsBottomSheetFragment: PostOptionsBottomSheetFragment
            if (post.postType == Post.GALLERY_TYPE && this is PostBaseGalleryTypeViewHolder && currentGalleryItemPosition >= 0) {
                postOptionsBottomSheetFragment =
                    PostOptionsBottomSheetFragment.newInstance(
                        post,
                        position,
                        currentGalleryItemPosition,
                        true,
                    )
            } else {
                postOptionsBottomSheetFragment = PostOptionsBottomSheetFragment.newInstance(post, position, true)
            }
            postOptionsBottomSheetFragment.show(mFragment.getChildFragmentManager(), postOptionsBottomSheetFragment.getTag())
        }

        override fun markPostRead(
            post: Post,
            changePostItemColor: Boolean,
        ) {
            if (!mHandleReadPost) {
                return
            }

            if (!post.isRead && mMarkPostsAsRead) {
                post.markAsRead()
                if (changePostItemColor) {
                    setItemViewBackgroundColor(true)
                    titleTextView.setTextColor(mReadPostTitleColor)
                    if (this is PostTextTypeViewHolder) {
                        this.contentTextView.setTextColor(mReadPostContentColor)
                    }
                }
                if (mActivity is MarkPostAsReadInterface) {
                    ((mActivity as MarkPostAsReadInterface)).markPostAsRead(post)
                }
            }
        }
    }

    abstract inner class PostBaseVideoAutoplayViewHolder :
        PostBaseViewHolder,
        ToroPlayer {
        @JvmField var toroPlayer: VideoAutoplayImpl

        constructor(
            rootView: View,
            iconGifImageView: AspectRatioGifImageView,
            subredditTextView: TextView,
            userTextView: TextView,
            stickiedPostImageView: ImageView,
            postTimeTextView: TextView,
            titleTextView: TextView,
            typeTextView: CustomTextView?,
            crosspostImageView: ImageView?,
            archivedImageView: ImageView?,
            lockedImageView: ImageView?,
            nsfwTextView: CustomTextView?,
            spoilerTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            previewFrameLayout: MaxHeightSquareFrameLayout,
            aspectRatioFrameLayout: AspectRatioFrameLayout,
            previewImageView: GifImageView,
            errorLoadingRedgifsImageView: ImageView,
            videoPlayer: PlayerView,
            videoQualityButton: ImageView,
            muteButton: ImageView,
            fullscreenButton: ImageView,
            playPauseButton: ImageView,
            progressBar: DefaultTimeBar,
            bottomConstraintLayout: ConstraintLayout,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton,
            saveButton: MaterialButton,
            shareButton: MaterialButton,
        ) : super(rootView) {
            setBaseView(
                iconGifImageView,
                subredditTextView,
                userTextView,
                stickiedPostImageView,
                postTimeTextView,
                titleTextView,
                typeTextView,
                archivedImageView,
                lockedImageView,
                crosspostImageView,
                nsfwTextView,
                spoilerTextView,
                flairTextView,
                bottomConstraintLayout,
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )

            toroPlayer =
                object : VideoAutoplayImpl(
                    rootView,
                    previewFrameLayout,
                    aspectRatioFrameLayout,
                    previewImageView,
                    errorLoadingRedgifsImageView,
                    videoPlayer,
                    videoQualityButton,
                    muteButton,
                    fullscreenButton,
                    playPauseButton,
                    progressBar,
                    AppCompatResources.getDrawable(mActivity, R.drawable.ic_play_arrow_24dp),
                    AppCompatResources.getDrawable(mActivity, R.drawable.ic_pause_24dp),
                ) {
                    override fun getPlayerOrder(): Int = bindingAdapterPosition

                    override fun getAdapterPosition(): Int = bindingAdapterPosition

                    override fun getPost(): Post? = post

                    override fun markPostRead(
                        post: Post,
                        changePostItemColor: Boolean,
                    ) {
                        this@PostBaseVideoAutoplayViewHolder.markPostRead(post, changePostItemColor)
                    }
                }
        }

        override fun getPlayerView(): View = toroPlayer.getPlayerView()

        override fun getCurrentPlaybackInfo(): PlaybackInfo = toroPlayer.getCurrentPlaybackInfo()

        override fun initialize(
            container: Container,
            playbackInfo: PlaybackInfo,
        ) {
            toroPlayer.initialize(container, playbackInfo)
        }

        override fun play() {
            toroPlayer.play()
        }

        override fun pause() {
            toroPlayer.pause()
        }

        override fun isPlaying(): Boolean = toroPlayer.isPlaying()

        override fun release() {
            toroPlayer.release()
        }

        override fun wantsToPlay(): Boolean = toroPlayer.wantsToPlay()

        override fun getPlayerOrder(): Int = toroPlayer.getPlayerOrder()
    }

    inner class PostVideoAutoplayViewHolder : PostBaseVideoAutoplayViewHolder {
        constructor(binding: ItemPostVideoTypeAutoplayBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostVideoTypeAutoplay,
            binding.subredditNameTextViewItemPostVideoTypeAutoplay,
            binding.userTextViewItemPostVideoTypeAutoplay,
            binding.stickiedPostImageViewItemPostVideoTypeAutoplay,
            binding.postTimeTextViewItemPostVideoTypeAutoplay,
            binding.titleTextViewItemPostVideoTypeAutoplay,
            binding.typeTextViewItemPostVideoTypeAutoplay,
            binding.crosspostImageViewItemPostVideoTypeAutoplay,
            binding.archivedImageViewItemPostVideoTypeAutoplay,
            binding.lockedImageViewItemPostVideoTypeAutoplay,
            binding.nsfwTextViewItemPostVideoTypeAutoplay,
            binding.spoilerCustomTextViewItemPostVideoTypeAutoplay,
            binding.flairCustomTextViewItemPostVideoTypeAutoplay,
            binding.previewFrameLayoutItemPostVideoTypeAutoplay,
            binding.aspectRatioFrameLayoutItemPostVideoTypeAutoplay,
            binding.previewImageViewItemPostVideoTypeAutoplay,
            binding.errorLoadingVideoImageViewItemPostVideoTypeAutoplay,
            binding.playerViewItemPostVideoTypeAutoplay,
            binding.root.findViewById(R.id.video_quality_exo_playback_control_view),
            binding.root.findViewById(R.id.mute_exo_playback_control_view),
            binding.root.findViewById(R.id.fullscreen_exo_playback_control_view),
            binding.root.findViewById(R.id.exo_play),
            binding.root.findViewById(R.id.exo_progress),
            binding.bottomConstraintLayoutItemPostVideoTypeAutoplay,
            binding.upvoteButtonItemPostVideoTypeAutoplay,
            binding.scoreTextViewItemPostVideoTypeAutoplay,
            binding.downvoteButtonItemPostVideoTypeAutoplay,
            binding.commentsCountButtonItemPostVideoTypeAutoplay,
            binding.saveButtonItemPostVideoTypeAutoplay,
            binding.shareButtonItemPostVideoTypeAutoplay,
        )

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor),
            )
        }
    }

    inner class PostVideoAutoplayLegacyControllerViewHolder : PostBaseVideoAutoplayViewHolder {
        constructor(binding: ItemPostVideoTypeAutoplayLegacyControllerBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostVideoTypeAutoplay,
            binding.subredditNameTextViewItemPostVideoTypeAutoplay,
            binding.userTextViewItemPostVideoTypeAutoplay,
            binding.stickiedPostImageViewItemPostVideoTypeAutoplay,
            binding.postTimeTextViewItemPostVideoTypeAutoplay,
            binding.titleTextViewItemPostVideoTypeAutoplay,
            binding.typeTextViewItemPostVideoTypeAutoplay,
            binding.crosspostImageViewItemPostVideoTypeAutoplay,
            binding.archivedImageViewItemPostVideoTypeAutoplay,
            binding.lockedImageViewItemPostVideoTypeAutoplay,
            binding.nsfwTextViewItemPostVideoTypeAutoplay,
            binding.spoilerCustomTextViewItemPostVideoTypeAutoplay,
            binding.flairCustomTextViewItemPostVideoTypeAutoplay,
            binding.previewFrameLayoutItemPostVideoTypeAutoplay,
            binding.aspectRatioFrameLayoutItemPostVideoTypeAutoplay,
            binding.previewImageViewItemPostVideoTypeAutoplay,
            binding.errorLoadingVideoImageViewItemPostVideoTypeAutoplay,
            binding.playerViewItemPostVideoTypeAutoplay,
            binding.root.findViewById(R.id.video_quality_exo_playback_control_view),
            binding.root.findViewById(R.id.mute_exo_playback_control_view),
            binding.root.findViewById(R.id.fullscreen_exo_playback_control_view),
            binding.root.findViewById(R.id.exo_play),
            binding.root.findViewById(R.id.exo_progress),
            binding.bottomConstraintLayoutItemPostVideoTypeAutoplay,
            binding.upvoteButtonItemPostVideoTypeAutoplay,
            binding.scoreTextViewItemPostVideoTypeAutoplay,
            binding.downvoteButtonItemPostVideoTypeAutoplay,
            binding.commentsCountButtonItemPostVideoTypeAutoplay,
            binding.saveButtonItemPostVideoTypeAutoplay,
            binding.shareButtonItemPostVideoTypeAutoplay,
        )

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor),
            )
        }
    }

    open inner class PostWithPreviewTypeViewHolder : PostBaseViewHolder {
        val previewLayoutListener: View.OnLayoutChangeListener = this@PostRecyclerViewAdapter.previewLayoutListener(this)
        lateinit var linkTextView: TextView
        lateinit var imageViewNoPreviewGallery: ImageView
        lateinit var loadingIndicator: LoadingIndicator
        lateinit var videoOrGifIndicator: ImageView
        lateinit var loadImageErrorTextView: TextView

        @JvmField var imageWrapperFrameLayout: FrameLayout? = null
        lateinit var imageView: AspectRatioGifImageView

        // Selftext snippet, shown only for text posts that also carry a preview image: the words
        // before the image, with contentTextViewBelowPreview holding the ones after it. A preview
        // Reddit made out of a link in the body has no words before it -- it is not in the body --
        // so that snippet goes in the slot below and this one stays hidden.
        @JvmField var contentTextView: TextView? = null

        // The words that follow the image, below the preview. Card 1 only: cards 2 and 3 draw the
        // preview at the top of the card, above the title, so there is nothing "before the image"
        // for them to hold and their one slot takes the whole snippet.
        @JvmField var contentTextViewBelowPreview: TextView? = null
        lateinit var glideRequestListener: RequestListener<Drawable>

        /** Whether this card is currently showing the animation rather than the still. */
        @JvmField var animatingGif: Boolean = false

        constructor(itemView: View) : super(itemView)

        constructor(binding: ItemPostWithPreviewBinding) : super(binding.root) {
            setBaseView(
                binding.iconGifImageViewItemPostWithPreview,
                binding.subredditNameTextViewItemPostWithPreview,
                binding.userTextViewItemPostWithPreview,
                binding.stickiedPostImageViewItemPostWithPreview,
                binding.postTimeTextViewItemPostWithPreview,
                binding.titleTextViewItemPostWithPreview,
                binding.typeTextViewItemPostWithPreview,
                binding.archivedImageViewItemPostWithPreview,
                binding.lockedImageViewItemPostWithPreview,
                binding.crosspostImageViewItemPostWithPreview,
                binding.nsfwTextViewItemPostWithPreview,
                binding.spoilerCustomTextViewItemPostWithPreview,
                binding.flairCustomTextViewItemPostWithPreview,
                binding.bottomConstraintLayoutItemPostWithPreview,
                binding.upvoteButtonItemPostWithPreview,
                binding.scoreTextViewItemPostWithPreview,
                binding.downvoteButtonItemPostWithPreview,
                binding.commentsCountButtonItemPostWithPreview,
                binding.saveButtonItemPostWithPreview,
                binding.shareButtonItemPostWithPreview,
                binding.linkTextViewItemPostWithPreview,
                binding.imageViewNoPreviewGalleryItemPostWithPreview,
                binding.progressBarItemPostWithPreview,
                binding.videoOrGifIndicatorImageViewItemPostWithPreview,
                binding.loadImageErrorTextViewItemPostWithPreview,
                binding.imageWrapperRelativeLayoutItemPostWithPreview,
                binding.imageViewItemPostWithPreview,
            )
            contentTextView = binding.contentTextViewItemPostWithPreview
            contentTextViewBelowPreview = binding.contentTextViewBelowPreviewItemPostWithPreview
        }

        fun setBaseView(
            iconGifImageView: AspectRatioGifImageView,
            subredditTextView: TextView,
            userTextView: TextView,
            stickiedPostImageView: ImageView,
            postTimeTextView: TextView,
            titleTextView: TextView,
            typeTextView: CustomTextView?,
            archivedImageView: ImageView?,
            lockedImageView: ImageView?,
            crosspostImageView: ImageView?,
            nsfwTextView: CustomTextView?,
            spoilerTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            bottomConstraintLayout: ConstraintLayout,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton,
            saveButton: MaterialButton,
            shareButton: MaterialButton,
            linkTextView: TextView,
            imageViewNoPreviewGallery: ImageView,
            loadingIndicator: LoadingIndicator,
            videoOrGifIndicator: ImageView,
            loadImageErrorTextView: TextView,
            imageWrapperFrameLayout: FrameLayout?,
            imageView: AspectRatioGifImageView,
        ) {
            super.setBaseView(
                iconGifImageView,
                subredditTextView,
                userTextView,
                stickiedPostImageView,
                postTimeTextView,
                titleTextView,
                typeTextView,
                archivedImageView,
                lockedImageView,
                crosspostImageView,
                nsfwTextView,
                spoilerTextView,
                flairTextView,
                bottomConstraintLayout,
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )

            this.linkTextView = linkTextView
            this.imageViewNoPreviewGallery = imageViewNoPreviewGallery
            this.loadingIndicator = loadingIndicator
            this.videoOrGifIndicator = videoOrGifIndicator
            this.loadImageErrorTextView = loadImageErrorTextView
            this.imageWrapperFrameLayout = imageWrapperFrameLayout
            this.imageView = imageView

            if (mActivity.typeface != null) {
                linkTextView.setTypeface(mActivity.typeface)
                loadImageErrorTextView.setTypeface(mActivity.typeface)
            }
            linkTextView.setTextColor(mSecondaryTextColor)
            imageViewNoPreviewGallery.setBackgroundColor(mNoPreviewPostTypeBackgroundColor)
            imageViewNoPreviewGallery.setColorFilter(mNoPreviewPostTypeIconTint, android.graphics.PorterDuff.Mode.SRC_IN)
            loadingIndicator.setIndicatorColor(mColorAccent)
            videoOrGifIndicator.setColorFilter(mMediaIndicatorIconTint, PorterDuff.Mode.SRC_IN)
            videoOrGifIndicator.setBackgroundTintList(ColorStateList.valueOf(mMediaIndicatorBackgroundColor))
            loadImageErrorTextView.setTextColor(mPrimaryTextColor)

            imageView.setOnClickListener click@{
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) {
                    return@click
                }
                val post = getItemByPosition(position)
                if (post != null) {
                    markPostRead(post, true)
                    if (post.postType == Post.TEXT_TYPE) {
                        // Preview image on a self/text post; open the post like tapping the card.
                        openViewPostDetailActivity(post, position)
                    } else {
                        openMedia(post)
                    }
                }
            }

            imageView.setOnLongClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                val post = post ?: return@click false
                if (mLongPressPostMediaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS)) {
                    showPostOptions(-1)
                    return@click true
                } else if (mLongPressPostMediaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_PREVIEW_IN_FULLSCREEN)) {
                    markPostRead(post, true)
                    openMedia(post, true)
                    return@click true
                }
                return@click false
            }

            imageViewNoPreviewGallery.setOnClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                imageView.performClick()
            }

            imageViewNoPreviewGallery.setOnLongClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                imageView.performLongClick()
            }

            glideRequestListener =
                object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: Target<Drawable>,
                        isFirstResource: Boolean,
                    ): Boolean {
                        loadingIndicator.visibility = View.GONE
                        // A link post's preview is supplementary, and reddit-link previews can be
                        // unavailable. When one fails, collapse the oversized ratio-reserved box to the
                        // compact no-preview link tile instead of leaving a giant black rectangle. Media
                        // posts keep the box (the preview is the content, and failures there are usually
                        // transient), preserving the previous behaviour for them.
                        val position = bindingAdapterPosition
                        val post = getItemByPosition(position)
                        if (post != null && (post.postType == Post.LINK_TYPE || post.postType == Post.NO_PREVIEW_LINK_TYPE)) {
                            if (imageWrapperFrameLayout != null) {
                                imageWrapperFrameLayout.visibility = View.GONE
                            }
                            imageView.visibility = View.GONE
                            imageViewNoPreviewGallery.setImageResource(R.drawable.ic_link_day_night_24dp)
                            imageViewNoPreviewGallery.visibility = View.VISIBLE
                        }
                        return false
                    }

                    override fun onResourceReady(
                        resource: Drawable,
                        model: Any,
                        target: Target<Drawable>,
                        dataSource: DataSource,
                        isFirstResource: Boolean,
                    ): Boolean {
                        loadImageErrorTextView.visibility = View.GONE
                        loadingIndicator.visibility = View.GONE
                        // Re-correct the reserved aspect ratio from the actual drawable: the preview
                        // metadata ratio can differ from the bitmap Reddit actually serves, which would
                        // otherwise letterbox the image with black against the card background. Only do
                        // this when the preview was sized from its own dimensions; a square
                        // fixed-height preview is deliberately not the drawable's shape, and
                        // center-crops to fill instead (or, for an autoplaying gif, sits letterboxed in
                        // it -- see setSquarePreview).
                        val preview = preview
                        val ratioMode =
                            !mFixedHeightPreviewInCard && preview != null &&
                                preview.previewWidth > 0 && preview.previewHeight > 0
                        if (ratioMode && resource.getIntrinsicWidth() > 0 && resource.getIntrinsicHeight() > 0) {
                            imageView.setRatio(resource.getIntrinsicHeight().toFloat() / resource.getIntrinsicWidth())
                        }
                        if (Utils.previewLikelyHasTransparentBackground(resource)) {
                            imageView.setBackgroundResource(R.drawable.transparent_image_backdrop)
                        }
                        return false
                    }
                }
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor),
            )
        }
    }

    /**
     * Read live rather than cached at construction. These gallery touch listeners disable the
     * activity's pager for the duration of a gesture and restore it afterwards, so a value cached
     * here would overwrite whatever the activity's preference observer had set -- silently undoing
     * the user's "Disable Swiping Between Tabs" choice on the next gallery touch, until the feed
     * was rebuilt.
     */
    private fun isSwipingBetweenTabsDisabled(): Boolean =
        mSharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_SWIPING_BETWEEN_TABS, false)

    abstract inner class PostBaseGalleryTypeViewHolder :
        PostBaseViewHolder,
        ToroPlayer {
        /** The album scrape behind an image-host gallery, so a recycled row stops paying for it. */
        @JvmField var fetchAlbumCancellable: FetchImageHostMedia.Cancellable? = null

        /**
         * Whether the user has moved this carousel themselves. A rebind must not drag one out from
         * under a finger, but a carousel that is merely settling after a programmatic scroll or a
         * layout is not under anyone's finger -- it is just not where it has been told to be yet.
         */
        @JvmField var galleryTouchedByUser: Boolean = false

        @JvmField var frameLayout: FrameLayout

        @JvmField var galleryRecyclerView: RecyclerView

        @JvmField var imageIndexTextView: CustomTextView

        @JvmField var noPreviewImageView: ImageView

        @JvmField var adapter: PostGalleryTypeImageRecyclerViewAdapter

        @JvmField var toroPlayer: GalleryGifAutoplay
        private var swipeLocked: Boolean = false

        constructor(
            rootView: View,
            iconGifImageView: AspectRatioGifImageView,
            subredditTextView: TextView,
            userTextView: TextView,
            stickiedPostImageView: ImageView,
            postTimeTextView: TextView,
            titleTextView: TextView,
            typeTextView: CustomTextView?,
            archivedImageView: ImageView?,
            lockedImageView: ImageView?,
            crosspostImageView: ImageView?,
            nsfwTextView: CustomTextView?,
            spoilerTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            frameLayout: FrameLayout,
            galleryRecyclerView: RecyclerView,
            imageIndexTextView: CustomTextView,
            noPreviewImageView: ImageView,
            bottomConstraintLayout: ConstraintLayout,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton,
            saveButton: MaterialButton,
            shareButton: MaterialButton,
        ) : super(rootView) {
            setBaseView(
                iconGifImageView,
                subredditTextView,
                userTextView,
                stickiedPostImageView,
                postTimeTextView,
                titleTextView,
                typeTextView,
                archivedImageView,
                lockedImageView,
                crosspostImageView,
                nsfwTextView,
                spoilerTextView,
                flairTextView,
                bottomConstraintLayout,
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )

            this.frameLayout = frameLayout
            this.galleryRecyclerView = galleryRecyclerView
            this.imageIndexTextView = imageIndexTextView
            this.noPreviewImageView = noPreviewImageView

            imageIndexTextView.setTextColor(mMediaIndicatorIconTint)
            imageIndexTextView.setBackgroundColor(mMediaIndicatorBackgroundColor)
            imageIndexTextView.setBorderColor(mMediaIndicatorBackgroundColor)
            if (mHideImageCountInGallery) {
                imageIndexTextView.visibility = View.GONE
            }
            if (mActivity.typeface != null) {
                imageIndexTextView.setTypeface(mActivity.typeface)
            }

            noPreviewImageView.setBackgroundColor(mNoPreviewPostTypeBackgroundColor)
            noPreviewImageView.setColorFilter(mNoPreviewPostTypeIconTint, android.graphics.PorterDuff.Mode.SRC_IN)

            adapter =
                PostGalleryTypeImageRecyclerViewAdapter(
                    mGlide,
                    mActivity.typeface,
                    mSaveMemoryCenterInsideDownsampleStrategy,
                    mColorAccent,
                    mPrimaryTextColor,
                )
            toroPlayer =
                object : GalleryGifAutoplay(rootView, galleryRecyclerView, adapter) {
                    override fun canPlay(): Boolean = canPlayVideo

                    override fun visibleAreaThreshold(): Double = mStartAutoplayVisibleAreaOffset

                    override fun playerSelector(): PlayerSelector? = multiPlayPlayerSelector

                    override fun getPlayerOrder(): Int = bindingAdapterPosition
                }
            galleryRecyclerView.setAdapter(adapter)
            PagerSnapHelper().attachToRecyclerView(galleryRecyclerView)
            galleryRecyclerView.setRecycledViewPool(mGalleryRecycledViewPool)
            // Keep neighbouring gallery pages attached so swiping one over and back doesn't recycle
            // (and glide.clear()) the previous image, which forces a reload. Default is 2.
            galleryRecyclerView.setItemViewCacheSize(3)
            val layoutManager = LinearLayoutManagerBugFixed(mActivity, RecyclerView.HORIZONTAL, false)
            galleryRecyclerView.setLayoutManager(layoutManager)
            val itemDecoration = PostGalleryGridLayoutItemDecoration(mActivity, R.dimen.staggeredLayoutManagerItemOffset, 2)
            galleryRecyclerView.addItemDecoration(itemDecoration)

            galleryRecyclerView.addOnScrollListener(
                object : RecyclerView.OnScrollListener() {
                    override fun onScrollStateChanged(
                        recyclerView: RecyclerView,
                        newState: Int,
                    ) {
                        super.onScrollStateChanged(recyclerView, newState)
                        if (newState != RecyclerView.SCROLL_STATE_IDLE) {
                            return
                        }
                        val layoutManager = recyclerView.layoutManager
                        if (layoutManager is LinearLayoutManagerBugFixed) {
                            val settled =
                                layoutManager
                                    .findFirstVisibleItemPosition()
                            toroPlayer.onGalleryPageSettled(settled)
                            // Written back to the post, which is what survives this holder being
                            // recycled and what the feed cache records for the next launch. Not while
                            // the card is drawing the single placeholder tile an unread image-host
                            // album is seeded with: a one-tile carousel settles on tile zero the moment
                            // it is laid out, which is not the user moving it and must not overwrite
                            // the image they had swiped to.
                            val post = post ?: return
                            if (settled != RecyclerView.NO_POSITION &&
                                !(post.isImageHostAlbum && !post.isImageHostGalleryResolved)
                            ) {
                                post.galleryPageIndex = settled
                            }
                        }
                    }

                    override fun onScrolled(
                        recyclerView: RecyclerView,
                        dx: Int,
                        dy: Int,
                    ) {
                        super.onScrolled(recyclerView, dx, dy)
                        val post = post ?: return
                        val layoutManager = recyclerView.layoutManager
                        if (layoutManager is LinearLayoutManagerBugFixed) {
                            imageIndexTextView.setText(
                                mActivity.getString(
                                    R.string.image_index_in_gallery,
                                    layoutManager.findFirstVisibleItemPosition() + 1,
                                    post.gallery.size,
                                ),
                            )
                        }
                    }
                },
            )
            galleryRecyclerView.addOnItemTouchListener(
                object : RecyclerView.OnItemTouchListener {
                    private var downX: Float = 0f
                    private var downY: Float = 0f
                    private var dragged: Boolean = false
                    private var downTime: Long = 0L
                    private val minTouchSlop: Int = ViewConfiguration.get(mActivity).getScaledTouchSlop()
                    private val longClickThreshold: Int = ViewConfiguration.getLongPressTimeout()
                    private var longPressed: Boolean = false

                    override fun onInterceptTouchEvent(
                        rv: RecyclerView,
                        e: MotionEvent,
                    ): Boolean {
                        val action = e.actionMasked
                        val position = bindingAdapterPosition
                        val post = post
                        // Always release the parent gesture lock on UP/CANCEL, including after detach.
                        if ((position == RecyclerView.NO_POSITION || post == null) &&
                            action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL
                        ) {
                            return false
                        }
                        when (action) {
                            MotionEvent.ACTION_DOWN -> {
                                downX = e.getRawX()
                                downY = e.getRawY()
                                downTime = System.currentTimeMillis()
                                galleryTouchedByUser = true

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(true)
                                mActivity.mViewPager2?.setUserInputEnabled(false)
                                mActivity.lockSwipeRightToGoBack()
                                swipeLocked = true
                            }

                            MotionEvent.ACTION_MOVE -> {
                                if (Math.abs(e.getRawX() - downX) > minTouchSlop || Math.abs(e.getRawY() - downY) > minTouchSlop) {
                                    dragged = true
                                }

                                if (!dragged && !longPressed && post != null) {
                                    if (System.currentTimeMillis() - downTime >= longClickThreshold) {
                                        val itemView = galleryRecyclerView.findChildViewUnder(e.getX(), e.getY())
                                        var currentItemPosition = -1
                                        if (itemView != null) {
                                            currentItemPosition = galleryRecyclerView.getChildAdapterPosition(itemView)
                                        }
                                        if (mLongPressPostMediaAction.equals(
                                                SharedPreferencesUtils.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS,
                                            )
                                        ) {
                                            galleryRecyclerView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            showPostOptions(currentItemPosition)
                                            longPressed = true
                                        } else if (mLongPressPostMediaAction.equals(
                                                SharedPreferencesUtils.LONG_PRESS_POST_VALUE_PREVIEW_IN_FULLSCREEN,
                                            )
                                        ) {
                                            galleryRecyclerView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            if (currentItemPosition >= 0) {
                                                markPostRead(post, true)
                                                openMedia(post, currentItemPosition, true)
                                            } else {
                                                showPostOptions(currentItemPosition)
                                            }
                                            longPressed = true
                                        }
                                    }
                                }

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(true)
                                mActivity.mViewPager2?.setUserInputEnabled(false)
                                mActivity.lockSwipeRightToGoBack()
                                swipeLocked = true
                            }

                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                if (action == MotionEvent.ACTION_UP && !dragged && position != RecyclerView.NO_POSITION && post != null) {
                                    if (System.currentTimeMillis() - downTime < longClickThreshold) {
                                        markPostRead(post, true)
                                        val child = galleryRecyclerView.findChildViewUnder(e.x, e.y)
                                        val page =
                                            child?.let(galleryRecyclerView::getChildAdapterPosition)
                                                ?: RecyclerView.NO_POSITION
                                        if (page >= 0) {
                                            openMedia(post, page, false)
                                        } else {
                                            openViewPostDetailActivity(post, position)
                                        }
                                    }
                                }

                                downX = 0f
                                downY = 0f
                                dragged = false
                                longPressed = false

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(false)

                                mActivity.mViewPager2?.setUserInputEnabled(!isSwipingBetweenTabsDisabled())
                                mActivity.unlockSwipeRightToGoBack()
                                swipeLocked = false
                            }
                        }
                        return false
                    }

                    override fun onTouchEvent(
                        rv: RecyclerView,
                        e: MotionEvent,
                    ) {
                    }

                    override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
                    }
                },
            )

            noPreviewImageView.setOnClickListener click@{
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                val post = post
                if (post != null) {
                    markPostRead(post, true)
                    openMedia(post, 0)
                }
            }

            noPreviewImageView.setOnLongClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                val post = post ?: return@click false
                if (mLongPressPostMediaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS)) {
                    showPostOptions(-1)
                    return@click true
                } else if (mLongPressPostMediaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_PREVIEW_IN_FULLSCREEN)) {
                    markPostRead(post, true)
                    openMedia(post, true)
                    return@click true
                }
                return@click false
            }
        }

        fun isSwipeLocked(): Boolean = swipeLocked

        override fun getPlayerView(): View = toroPlayer.getPlayerView()

        override fun getCurrentPlaybackInfo(): PlaybackInfo = toroPlayer.getCurrentPlaybackInfo()

        override fun initialize(
            container: Container,
            playbackInfo: PlaybackInfo,
        ) {
            toroPlayer.initialize(container, playbackInfo)
        }

        override fun play() {
            toroPlayer.play()
        }

        override fun pause() {
            toroPlayer.pause()
        }

        override fun isPlaying(): Boolean = toroPlayer.isPlaying()

        override fun release() {
            toroPlayer.release()
        }

        override fun wantsToPlay(): Boolean = toroPlayer.wantsToPlay()

        override fun getPlayerOrder(): Int = toroPlayer.getPlayerOrder()
    }

    inner class PostGalleryTypeViewHolder : PostBaseGalleryTypeViewHolder {
        constructor(binding: ItemPostGalleryTypeBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostGalleryType,
            binding.subredditNameTextViewItemPostGalleryType,
            binding.userTextViewItemPostGalleryType,
            binding.stickiedPostImageViewItemPostGalleryType,
            binding.postTimeTextViewItemPostGalleryType,
            binding.titleTextViewItemPostGalleryType,
            binding.typeTextViewItemPostGalleryType,
            binding.archivedImageViewItemPostGalleryType,
            binding.lockedImageViewItemPostGalleryType,
            binding.crosspostImageViewItemPostGalleryType,
            binding.nsfwTextViewItemPostGalleryType,
            binding.spoilerTextViewItemPostGalleryType,
            binding.flairTextViewItemPostGalleryType,
            binding.galleryFrameLayoutItemPostGalleryType,
            binding.galleryRecyclerViewItemPostGalleryType,
            binding.imageIndexTextViewItemPostGalleryType,
            binding.noPreviewImageViewItemPostGalleryType,
            binding.bottomConstraintLayoutItemPostGalleryType,
            binding.upvoteButtonItemPostGalleryType,
            binding.scoreTextViewItemPostGalleryType,
            binding.downvoteButtonItemPostGalleryType,
            binding.commentsCountButtonItemPostGalleryType,
            binding.saveButtonItemPostGalleryType,
            binding.shareButtonItemPostGalleryType,
        )

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor),
            )
        }
    }

    open inner class PostTextTypeViewHolder : PostBaseViewHolder {
        lateinit var contentTextView: TextView

        constructor(itemView: View) : super(itemView)

        constructor(binding: ItemPostTextBinding) : super(binding.root) {
            setBaseView(
                binding.iconGifImageViewItemPostTextType,
                binding.subredditNameTextViewItemPostTextType,
                binding.userTextViewItemPostTextType,
                binding.stickiedPostImageViewItemPostTextType,
                binding.postTimeTextViewItemPostTextType,
                binding.titleTextViewItemPostTextType,
                binding.typeTextViewItemPostTextType,
                binding.archivedImageViewItemPostTextType,
                binding.lockedImageViewItemPostTextType,
                binding.crosspostImageViewItemPostTextType,
                binding.nsfwTextViewItemPostTextType,
                binding.spoilerCustomTextViewItemPostTextType,
                binding.flairCustomTextViewItemPostTextType,
                binding.bottomConstraintLayoutItemPostTextType,
                binding.upvoteButtonItemPostTextType,
                binding.scoreTextViewItemPostTextType,
                binding.downvoteButtonItemPostTextType,
                binding.commentsCountButtonItemPostTextType,
                binding.saveButtonItemPostTextType,
                binding.shareButtonItemPostTextType,
                binding.contentTextViewItemPostTextType,
            )
        }

        fun setBaseView(
            iconGifImageView: AspectRatioGifImageView,
            subredditTextView: TextView,
            userTextView: TextView,
            stickiedPostImageView: ImageView,
            postTimeTextView: TextView,
            titleTextView: TextView,
            typeTextView: CustomTextView?,
            archivedImageView: ImageView?,
            lockedImageView: ImageView?,
            crosspostImageView: ImageView?,
            nsfwTextView: CustomTextView?,
            spoilerTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            bottomConstraintLayout: ConstraintLayout,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton,
            saveButton: MaterialButton,
            shareButton: MaterialButton,
            contentTextView: TextView,
        ) {
            super.setBaseView(
                iconGifImageView,
                subredditTextView,
                userTextView,
                stickiedPostImageView,
                postTimeTextView,
                titleTextView,
                typeTextView,
                archivedImageView,
                lockedImageView,
                crosspostImageView,
                nsfwTextView,
                spoilerTextView,
                flairTextView,
                bottomConstraintLayout,
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )

            this.contentTextView = contentTextView

            if (mActivity.contentTypeface != null) {
                contentTextView.setTypeface(mActivity.titleTypeface)
            }
            contentTextView.setTextColor(mPostContentColor)
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor),
            )
        }
    }

    open inner class PostCompactBaseViewHolder : PostViewHolder {
        lateinit var nameTextView: BadgedNameTextView
        lateinit var usernameTextView: BadgedNameTextView

        @JvmField var linkTextView: TextView? = null
        lateinit var relativeLayout: RelativeLayout
        lateinit var loadingIndicator: LoadingIndicator
        lateinit var imageView: ImageView
        lateinit var playButtonImageView: ImageView
        lateinit var noPreviewPostImageFrameLayout: FrameLayout
        lateinit var noPreviewPostImageView: ImageView

        @JvmField var bottomConstraintLayout: ConstraintLayout? = null

        @JvmField var postTypeIndicatorView: PostTypeIndicatorView? = null

        @JvmField var noPreviewPostTypeIndicatorView: PostTypeIndicatorView? = null
        lateinit var divider: View
        lateinit var requestListener: RequestListener<Drawable>

        @JvmField var itemViewBackground: GradientDrawable? = null

        @JvmField var thumbnailRoundedEdgeBackground: Drawable? = null

        constructor(itemView: View) : super(itemView)

        /**
         * Moves the thumbnail down to meet the title's capital letters (issue #500). Called after
         * [setBaseView], which applies the title typeface the offset is measured from; the
         * title's size and typeface never change after that, so one offset serves every post the
         * holder binds. Compact and Compact 2 only: the Card 2 compact-link rows extend this holder
         * too, but they centre the thumbnail instead of pinning it to the top, so a top margin would
         * move theirs by half the offset.
         */
        fun alignThumbnailToTitle() {
            CompactTitleAlignment.alignThumbnailsToTitle(
                titleTextView,
                relativeLayout,
                noPreviewPostImageFrameLayout,
            )
        }

        fun setupUsernameView(usernameTextView: BadgedNameTextView) {
            this.usernameTextView = usernameTextView

            if (mActivity.typeface != null) {
                usernameTextView.setTypeface(mActivity.typeface)
            }

            usernameTextView.setOnClickListener click@{
                if (!canStartActivity) {
                    return@click
                }
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) {
                    return@click
                }
                val post = getItemByPosition(position)
                if (post == null || post.isAuthorDeleted) {
                    return@click
                }
                canStartActivity = false
                val intent = Intent(mActivity, ViewUserDetailActivity::class.java)
                intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, post.author)
                mActivity.startActivity(intent)
            }
        }

        fun setBaseView(
            iconGifImageView: AspectRatioGifImageView,
            nameTextView: BadgedNameTextView,
            stickiedPostImageView: ImageView,
            postTimeTextView: TextView,
            titleTextView: TextView,
            typeTextView: CustomTextView?,
            archivedImageView: ImageView?,
            lockedImageView: ImageView?,
            crosspostImageView: ImageView?,
            nsfwTextView: CustomTextView?,
            spoilerTextView: CustomTextView?,
            flairTextView: CustomTextView?,
            linkTextView: TextView?,
            relativeLayout: RelativeLayout,
            loadingIndicator: LoadingIndicator,
            imageView: ImageView,
            playButtonImageView: ImageView,
            noPreviewLinkImageFrameLayout: FrameLayout,
            noPreviewLinkImageView: ImageView,
            bottomConstraintLayout: ConstraintLayout?,
            upvoteButton: MaterialButton,
            scoreTextView: TextView,
            downvoteButton: MaterialButton,
            commentsCountButton: MaterialButton?,
            saveButton: MaterialButton?,
            shareButton: MaterialButton?,
            divider: View,
        ) {
            super.setBaseView(
                iconGifImageView,
                nameTextView,
                stickiedPostImageView,
                postTimeTextView,
                titleTextView,
                typeTextView,
                archivedImageView,
                lockedImageView,
                crosspostImageView,
                nsfwTextView,
                spoilerTextView,
                flairTextView,
                upvoteButton,
                scoreTextView,
                downvoteButton,
                commentsCountButton,
                saveButton,
                shareButton,
            )

            this.nameTextView = nameTextView
            this.linkTextView = linkTextView
            this.relativeLayout = relativeLayout
            this.loadingIndicator = loadingIndicator
            this.imageView = imageView
            this.playButtonImageView = playButtonImageView
            this.noPreviewPostImageFrameLayout = noPreviewLinkImageFrameLayout
            this.noPreviewPostImageView = noPreviewLinkImageView
            this.bottomConstraintLayout = bottomConstraintLayout
            this.divider = divider

            // The layouts inflate at @dimen/post_compact_thumbnail_size; the preference overrides it
            // here so all six compact variants follow one setting. Both boxes are sized: the preview
            // wrapper and the no-preview link fallback, exactly one of which is ever shown.
            val imageParams = relativeLayout.layoutParams
            imageParams.width = mCompactThumbnailBoxSizePx
            imageParams.height = mCompactThumbnailBoxSizePx
            relativeLayout.layoutParams = imageParams
            val noPreviewParams = noPreviewLinkImageView.layoutParams
            noPreviewParams.width = mCompactThumbnailBoxSizePx
            noPreviewParams.height = mCompactThumbnailBoxSizePx
            noPreviewLinkImageView.layoutParams = noPreviewParams

            if (mVoteButtonsOnTheRight && saveButton != null && shareButton != null && commentsCountButton != null) {
                if (bottomConstraintLayout != null) {
                    val constraintSet = ConstraintSet()
                    constraintSet.clone(bottomConstraintLayout)
                    constraintSet.clear(upvoteButton.id, ConstraintSet.START)
                    constraintSet.clear(scoreTextView.id, ConstraintSet.START)
                    constraintSet.clear(downvoteButton.id, ConstraintSet.START)
                    constraintSet.clear(saveButton.id, ConstraintSet.END)
                    constraintSet.clear(shareButton.id, ConstraintSet.END)
                    constraintSet.connect(upvoteButton.id, ConstraintSet.END, scoreTextView.id, ConstraintSet.START)
                    constraintSet.connect(scoreTextView.id, ConstraintSet.END, downvoteButton.id, ConstraintSet.START)
                    constraintSet.connect(downvoteButton.id, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                    constraintSet.connect(commentsCountButton.id, ConstraintSet.START, saveButton.id, ConstraintSet.END)
                    constraintSet.connect(commentsCountButton.id, ConstraintSet.END, upvoteButton.id, ConstraintSet.START)
                    constraintSet.connect(saveButton.id, ConstraintSet.START, shareButton.id, ConstraintSet.END)
                    constraintSet.connect(shareButton.id, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                    constraintSet.setHorizontalBias(commentsCountButton.id, 0f)
                    constraintSet.applyTo(bottomConstraintLayout)
                }
            }

            (itemView as? ViewGroup)?.layoutTransition?.setAnimateParentHierarchy(false)

            if (mActivity.typeface != null) {
                nameTextView.setTypeface(mActivity.typeface)
                postTimeTextView.setTypeface(mActivity.typeface)
                if (typeTextView != null) {
                    typeTextView.setTypeface(mActivity.typeface)
                }
                if (spoilerTextView != null) {
                    spoilerTextView.setTypeface(mActivity.typeface)
                }
                if (nsfwTextView != null) {
                    nsfwTextView.setTypeface(mActivity.typeface)
                }
                if (flairTextView != null) {
                    flairTextView.setTypeface(mActivity.typeface)
                }
                if (linkTextView != null) {
                    linkTextView.setTypeface(mActivity.typeface)
                }
                upvoteButton.setTypeface(mActivity.typeface)
                if (commentsCountButton != null) {
                    commentsCountButton.setTypeface(mActivity.typeface)
                }
            }
            if (mActivity.titleTypeface != null) {
                titleTextView.setTypeface(mActivity.titleTypeface)
            }

            applyCompactItemLayoutParams()
            applyCompactItemBackground(false)
            postTimeTextView.setTextColor(mSecondaryTextColor)
            titleTextView.setTextColor(mPostTitleColor)
            stickiedPostImageView.setColorFilter(mStickiedPostIconTint, PorterDuff.Mode.SRC_IN)
            if (typeTextView != null) {
                typeTextView.setTextColor(mPostTypeTextColor)
            }
            if (spoilerTextView != null) {
                spoilerTextView.setBackgroundColor(mSpoilerBackgroundColor)
                spoilerTextView.setBorderColor(mSpoilerBackgroundColor)
                spoilerTextView.setTextColor(mSpoilerTextColor)
            }
            if (nsfwTextView != null) {
                nsfwTextView.setBackgroundColor(mNSFWBackgroundColor)
                nsfwTextView.setBorderColor(mNSFWBackgroundColor)
                nsfwTextView.setTextColor(mNSFWTextColor)
            }
            if (flairTextView != null) {
                flairTextView.setBackgroundColor(mFlairBackgroundColor)
                flairTextView.setBorderColor(mFlairBackgroundColor)
                flairTextView.setTextColor(mFlairTextColor)
            }
            if (archivedImageView != null) {
                archivedImageView.setColorFilter(mArchivedIconTint, PorterDuff.Mode.SRC_IN)
            }
            if (lockedImageView != null) {
                lockedImageView.setColorFilter(mLockedIconTint, PorterDuff.Mode.SRC_IN)
            }
            if (crosspostImageView != null) {
                crosspostImageView.setColorFilter(mCrosspostIconTint, PorterDuff.Mode.SRC_IN)
            }
            if (linkTextView != null) {
                linkTextView.setTextColor(mSecondaryTextColor)
            }
            playButtonImageView.setColorFilter(mMediaIndicatorIconTint, PorterDuff.Mode.SRC_IN)
            playButtonImageView.setBackgroundTintList(ColorStateList.valueOf(mMediaIndicatorBackgroundColor))
            loadingIndicator.setIndicatorColor(mColorAccent)
            loadingIndicator.visibility = View.GONE
            noPreviewLinkImageFrameLayout.setBackground(
                createRoundedBackground(
                    mNoPreviewPostTypeBackgroundColor,
                    if (mPostLayout ==
                        SharedPreferencesUtils.POST_LAYOUT_CARD
                    ) {
                        16f
                    } else if (mPostLayout ==
                        SharedPreferencesUtils.POST_LAYOUT_CARD_3
                    ) {
                        12f
                    } else {
                        8f
                    },
                ),
            )
            noPreviewLinkImageView.setBackground(null)
            noPreviewLinkImageView.setColorFilter(mNoPreviewPostTypeIconTint, android.graphics.PorterDuff.Mode.SRC_IN)
            upvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            scoreTextView.setTextColor(mPostIconAndInfoColor)
            downvoteButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            if (commentsCountButton != null) {
                commentsCountButton.setTextColor(mPostIconAndInfoColor)
                commentsCountButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            }
            if (saveButton != null) {
                saveButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            }
            if (shareButton != null) {
                shareButton.setIconTint(ColorStateList.valueOf(mPostIconAndInfoColor))
            }
            divider.setBackgroundColor(mDividerColor)

            imageView.setClipToOutline(true)
            noPreviewLinkImageFrameLayout.setClipToOutline(true)

            itemView.setOnLongClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                val post = post ?: return@click false
                if (bottomConstraintLayout != null && mLongPressToHideToolbarInCompactLayout) {
                    if (bottomConstraintLayout.layoutParams.height == 0) {
                        val params = bottomConstraintLayout.layoutParams
                        params.height = LinearLayout.LayoutParams.WRAP_CONTENT
                        bottomConstraintLayout.layoutParams = params
                        mCallback.delayTransition()
                    } else {
                        mCallback.delayTransition()
                        val params = bottomConstraintLayout.layoutParams
                        params.height = 0
                        bottomConstraintLayout.layoutParams = params
                    }
                    return@click true
                } else if (mLongPressPostNonMediaAreaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS)) {
                    showPostOptions()
                    return@click true
                } else if (mLongPressPostNonMediaAreaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_PREVIEW_IN_FULLSCREEN)) {
                    markPostRead(post, true)
                    openMedia(post, true)
                    return@click true
                }
                return@click false
            }

            imageView.setOnClickListener click@{
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) {
                    return@click
                }
                val post = getItemByPosition(position)
                if (post != null) {
                    markPostRead(post, true)
                    if (post.postType == Post.TEXT_TYPE) {
                        // Preview thumbnail on a self/text post; open the post like tapping the row.
                        openViewPostDetailActivity(post, position)
                    } else {
                        openMedia(post)
                    }
                }
            }

            imageView.setOnLongClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                val post = post ?: return@click false
                if (mLongPressPostMediaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_SHOW_POST_OPTIONS)) {
                    showPostOptions()
                    return@click true
                } else if (mLongPressPostMediaAction.equals(SharedPreferencesUtils.LONG_PRESS_POST_VALUE_PREVIEW_IN_FULLSCREEN)) {
                    markPostRead(post, true)
                    openMedia(post, true)
                    return@click true
                }
                return@click false
            }

            noPreviewLinkImageFrameLayout.setOnClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                imageView.performClick()
            }

            noPreviewLinkImageFrameLayout.setOnLongClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                imageView.performLongClick()
            }

            requestListener =
                object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: Target<Drawable>,
                        isFirstResource: Boolean,
                    ): Boolean {
                        loadingIndicator.visibility = View.GONE
                        return false
                    }

                    override fun onResourceReady(
                        resource: Drawable,
                        model: Any,
                        target: Target<Drawable>,
                        dataSource: DataSource,
                        isFirstResource: Boolean,
                    ): Boolean {
                        loadingIndicator.visibility = View.GONE
                        if (Utils.previewLikelyHasTransparentBackground(resource)) {
                            imageView.setBackgroundResource(R.drawable.transparent_image_backdrop)
                        }
                        return false
                    }
                }
        }

        fun applyCompactItemLayoutParams() {
            val params = itemView.layoutParams
            if (params !is ViewGroup.MarginLayoutParams) {
                return
            }

            val horizontalMargin: Int = if (mPostLayout == SharedPreferencesUtils.POST_LAYOUT_CARD_3) (16 * mScale).toInt() else 0
            val verticalMargin: Int = if (mPostLayout == SharedPreferencesUtils.POST_LAYOUT_CARD_3) (8 * mScale).toInt() else 0
            val marginLayoutParams = params

            if (marginLayoutParams.leftMargin == horizontalMargin &&
                marginLayoutParams.rightMargin == horizontalMargin &&
                marginLayoutParams.topMargin == verticalMargin &&
                marginLayoutParams.bottomMargin == verticalMargin
            ) {
                return
            }

            marginLayoutParams.setMargins(horizontalMargin, verticalMargin, horizontalMargin, verticalMargin)
            itemView.layoutParams = marginLayoutParams
        }

        fun applyCompactItemBackground(isReadPost: Boolean) {
            if (mPostLayout == SharedPreferencesUtils.POST_LAYOUT_CARD) {
                val backgroundColor: Int = if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor
                setRoundedItemViewBackground(backgroundColor, 16f)
            } else if (mPostLayout == SharedPreferencesUtils.POST_LAYOUT_CARD_3) {
                val backgroundColor: Int = if (isReadPost) mReadPostFilledCardViewBackgroundColor else mFilledCardViewBackgroundColor
                setRoundedItemViewBackground(backgroundColor, 12f)
            } else {
                itemView.setClipToOutline(false)
                val backgroundColor: Int = if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor
                itemView.setBackgroundColor(backgroundColor)
            }
        }

        private fun setRoundedItemViewBackground(
            color: Int,
            cornerRadiusDp: Float,
        ) {
            // Reuse a single GradientDrawable per holder and only swap its color, so we don't
            // allocate a new drawable on every bind/recycle while scrolling. The corner radius is
            // fixed for the lifetime of the holder because mPostLayout never changes.
            if (itemViewBackground == null) {
                itemViewBackground = createRoundedBackground(color, cornerRadiusDp)
                itemView.setBackground(itemViewBackground)
                itemView.setClipToOutline(true)
            } else {
                itemViewBackground?.setColor(color)
            }
        }

        fun showPostOptions() {
            val position = bindingAdapterPosition
            val post = getItemByPosition(position)
            if (post == null) {
                return
            }

            val postOptionsBottomSheetFragment: PostOptionsBottomSheetFragment
            postOptionsBottomSheetFragment = PostOptionsBottomSheetFragment.newInstance(post, position, true)
            postOptionsBottomSheetFragment.show(mFragment.getChildFragmentManager(), postOptionsBottomSheetFragment.getTag())
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            applyCompactItemBackground(isReadPost)
        }

        override fun markPostRead(
            post: Post,
            changePostItemColor: Boolean,
        ) {
            if (!mHandleReadPost) {
                return
            }

            if (!post.isRead && mMarkPostsAsRead) {
                post.markAsRead()
                if (changePostItemColor) {
                    applyCompactItemBackground(true)
                    titleTextView.setTextColor(mReadPostTitleColor)
                }
                if (mActivity is MarkPostAsReadInterface) {
                    ((mActivity as MarkPostAsReadInterface)).markPostAsRead(post)
                }
            }
        }
    }

    inner class PostCompactLeftThumbnailViewHolder : PostCompactBaseViewHolder {
        constructor(binding: ItemPostCompactBinding) : super(binding.root) {
            postTypeIndicatorView = binding.postTypeIndicatorViewItemPostCompact
            noPreviewPostTypeIndicatorView = binding.postTypeIndicatorViewNoPreviewItemPostCompact

            setBaseView(
                binding.iconGifImageViewItemPostCompact,
                binding.nameTextViewItemPostCompact,
                binding.stickiedPostImageViewItemPostCompact,
                binding.postTimeTextViewItemPostCompact,
                binding.titleTextViewItemPostCompact,
                binding.typeTextViewItemPostCompact,
                binding.archivedImageViewItemPostCompact,
                binding.lockedImageViewItemPostCompact,
                binding.crosspostImageViewItemPostCompact,
                binding.nsfwTextViewItemPostCompact,
                binding.spoilerCustomTextViewItemPostCompact,
                binding.flairCustomTextViewItemPostCompact,
                binding.linkTextViewItemPostCompact,
                binding.imageViewWrapperItemPostCompact,
                binding.progressBarItemPostCompact,
                binding.imageViewItemPostCompact,
                binding.playButtonImageViewItemPostCompact,
                binding.frameLayoutImageViewNoPreviewLinkItemPostCompact,
                binding.imageViewNoPreviewLinkItemPostCompact,
                binding.bottomConstraintLayoutItemPostCompact,
                binding.upvoteButtonItemPostCompact,
                binding.scoreTextViewItemPostCompact,
                binding.downvoteButtonItemPostCompact,
                binding.commentsCountButtonItemPostCompact,
                binding.saveButtonItemPostCompact,
                binding.shareButtonItemPostCompact,
                binding.dividerItemPostCompact,
            )
            setupUsernameView(binding.usernameTextViewItemPostCompact)
            alignThumbnailToTitle()
        }
    }

    inner class PostCompactRightThumbnailViewHolder : PostCompactBaseViewHolder {
        constructor(binding: ItemPostCompactRightThumbnailBinding) : super(binding.root) {
            postTypeIndicatorView = binding.postTypeIndicatorViewItemPostCompactRightThumbnail
            noPreviewPostTypeIndicatorView = binding.postTypeIndicatorViewNoPreviewItemPostCompactRightThumbnail

            setBaseView(
                binding.iconGifImageViewItemPostCompactRightThumbnail,
                binding.nameTextViewItemPostCompactRightThumbnail,
                binding.stickiedPostImageViewItemPostCompactRightThumbnail,
                binding.postTimeTextViewItemPostCompactRightThumbnail,
                binding.titleTextViewItemPostCompactRightThumbnail,
                binding.typeTextViewItemPostCompactRightThumbnail,
                binding.archivedImageViewItemPostCompactRightThumbnail,
                binding.lockedImageViewItemPostCompactRightThumbnail,
                binding.crosspostImageViewItemPostCompactRightThumbnail,
                binding.nsfwTextViewItemPostCompactRightThumbnail,
                binding.spoilerCustomTextViewItemPostCompactRightThumbnail,
                binding.flairCustomTextViewItemPostCompactRightThumbnail,
                binding.linkTextViewItemPostCompactRightThumbnail,
                binding.imageViewWrapperItemPostCompactRightThumbnail,
                binding.progressBarItemPostCompactRightThumbnail,
                binding.imageViewItemPostCompactRightThumbnail,
                binding.playButtonImageViewItemPostCompactRightThumbnail,
                binding.frameLayoutImageViewNoPreviewLinkItemPostCompactRightThumbnail,
                binding.imageViewNoPreviewLinkItemPostCompactRightThumbnail,
                binding.bottomConstraintLayoutItemPostCompactRightThumbnail,
                binding.upvoteButtonItemPostCompactRightThumbnail,
                binding.scoreTextViewItemPostCompactRightThumbnail,
                binding.downvoteButtonItemPostCompactRightThumbnail,
                binding.commentsCountButtonItemPostCompactRightThumbnail,
                binding.saveButtonItemPostCompactRightThumbnail,
                binding.shareButtonItemPostCompactRightThumbnail,
                binding.dividerItemPostCompactRightThumbnail,
            )
            setupUsernameView(binding.usernameTextViewItemPostCompactRightThumbnail)
            alignThumbnailToTitle()
        }
    }

    inner class PostCard2CompactLinkRightThumbnailViewHolder : PostCompactBaseViewHolder {
        constructor(binding: ItemPostCard2CompactLinkRightThumbnailBinding) : super(binding.root) {
            postTypeIndicatorView = binding.postTypeIndicatorViewItemPostCard2CompactLinkRightThumbnail
            noPreviewPostTypeIndicatorView = binding.postTypeIndicatorViewNoPreviewItemPostCard2CompactLinkRightThumbnail

            setBaseView(
                binding.iconGifImageViewItemPostCard2CompactLinkRightThumbnail,
                binding.nameTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.stickiedPostImageViewItemPostCard2CompactLinkRightThumbnail,
                binding.postTimeTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.titleTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.typeTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.archivedImageViewItemPostCard2CompactLinkRightThumbnail,
                binding.lockedImageViewItemPostCard2CompactLinkRightThumbnail,
                binding.crosspostImageViewItemPostCard2CompactLinkRightThumbnail,
                binding.nsfwTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.spoilerCustomTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.flairCustomTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.linkTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.imageViewWrapperItemPostCard2CompactLinkRightThumbnail,
                binding.progressBarItemPostCard2CompactLinkRightThumbnail,
                binding.imageViewItemPostCard2CompactLinkRightThumbnail,
                binding.playButtonImageViewItemPostCard2CompactLinkRightThumbnail,
                binding.frameLayoutImageViewNoPreviewLinkItemPostCard2CompactLinkRightThumbnail,
                binding.imageViewNoPreviewLinkItemPostCard2CompactLinkRightThumbnail,
                binding.bottomConstraintLayoutItemPostCard2CompactLinkRightThumbnail,
                binding.upvoteButtonItemPostCard2CompactLinkRightThumbnail,
                binding.scoreTextViewItemPostCard2CompactLinkRightThumbnail,
                binding.downvoteButtonItemPostCard2CompactLinkRightThumbnail,
                binding.commentsCountButtonItemPostCard2CompactLinkRightThumbnail,
                binding.saveButtonItemPostCard2CompactLinkRightThumbnail,
                binding.shareButtonItemPostCard2CompactLinkRightThumbnail,
                binding.dividerItemPostCard2CompactLinkRightThumbnail,
            )
            setupUsernameView(binding.usernameTextViewItemPostCard2CompactLinkRightThumbnail)
        }
    }

    inner class PostCard2CompactLinkLeftThumbnailViewHolder : PostCompactBaseViewHolder {
        constructor(binding: ItemPostCard2CompactLinkBinding) : super(binding.root) {
            postTypeIndicatorView = binding.postTypeIndicatorViewItemPostCard2CompactLink
            noPreviewPostTypeIndicatorView = binding.postTypeIndicatorViewNoPreviewItemPostCard2CompactLink

            setBaseView(
                binding.iconGifImageViewItemPostCard2CompactLink,
                binding.nameTextViewItemPostCard2CompactLink,
                binding.stickiedPostImageViewItemPostCard2CompactLink,
                binding.postTimeTextViewItemPostCard2CompactLink,
                binding.titleTextViewItemPostCard2CompactLink,
                binding.typeTextViewItemPostCard2CompactLink,
                binding.archivedImageViewItemPostCard2CompactLink,
                binding.lockedImageViewItemPostCard2CompactLink,
                binding.crosspostImageViewItemPostCard2CompactLink,
                binding.nsfwTextViewItemPostCard2CompactLink,
                binding.spoilerCustomTextViewItemPostCard2CompactLink,
                binding.flairCustomTextViewItemPostCard2CompactLink,
                binding.linkTextViewItemPostCard2CompactLink,
                binding.imageViewWrapperItemPostCard2CompactLink,
                binding.progressBarItemPostCard2CompactLink,
                binding.imageViewItemPostCard2CompactLink,
                binding.playButtonImageViewItemPostCard2CompactLink,
                binding.frameLayoutImageViewNoPreviewLinkItemPostCard2CompactLink,
                binding.imageViewNoPreviewLinkItemPostCard2CompactLink,
                binding.bottomConstraintLayoutItemPostCard2CompactLink,
                binding.upvoteButtonItemPostCard2CompactLink,
                binding.scoreTextViewItemPostCard2CompactLink,
                binding.downvoteButtonItemPostCard2CompactLink,
                binding.commentsCountButtonItemPostCard2CompactLink,
                binding.saveButtonItemPostCard2CompactLink,
                binding.shareButtonItemPostCard2CompactLink,
                binding.dividerItemPostCard2CompactLink,
            )
            setupUsernameView(binding.usernameTextViewItemPostCard2CompactLink)
        }
    }

    inner class PostCompact2LeftThumbnailViewHolder : PostCompactBaseViewHolder {
        constructor(binding: ItemPostCompact2Binding) : super(binding.root) {
            postTypeIndicatorView = binding.postTypeIndicatorViewItemPostCompact2
            noPreviewPostTypeIndicatorView = binding.postTypeIndicatorViewNoPreviewItemPostCompact2

            setBaseView(
                binding.iconGifImageViewItemPostCompact2,
                binding.nameTextViewItemPostCompact2,
                binding.stickiedPostImageViewItemPostCompact2,
                binding.postTimeTextViewItemPostCompact2,
                binding.titleTextViewItemPostCompact2,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                binding.imageViewWrapperItemPostCompact2,
                binding.progressBarItemPostCompact2,
                binding.imageViewItemPostCompact2,
                binding.playButtonImageViewItemPostCompact2,
                binding.frameLayoutImageViewNoPreviewLinkItemPostCompact2,
                binding.imageViewNoPreviewLinkItemPostCompact2,
                null,
                binding.upvoteButtonItemPostCompact2,
                binding.scoreTextViewItemPostCompact2,
                binding.downvoteButtonItemPostCompact2,
                null,
                null,
                null,
                binding.dividerItemPostCompact2,
            )
            setupUsernameView(binding.usernameTextViewItemPostCompact2)
            alignThumbnailToTitle()
        }
    }

    inner class PostCompact2RightThumbnailViewHolder : PostCompactBaseViewHolder {
        constructor(binding: ItemPostCompact2RightThumbnailBinding) : super(binding.root) {
            postTypeIndicatorView = binding.postTypeIndicatorViewItemPostCompact2RightThumbnail
            noPreviewPostTypeIndicatorView = binding.postTypeIndicatorViewNoPreviewItemPostCompact2RightThumbnail

            setBaseView(
                binding.iconGifImageViewItemPostCompact2RightThumbnail,
                binding.nameTextViewItemPostCompact2RightThumbnail,
                binding.stickiedPostImageViewItemPostCompact2RightThumbnail,
                binding.postTimeTextViewItemPostCompact2RightThumbnail,
                binding.titleTextViewItemPostCompact2RightThumbnail,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                binding.imageViewWrapperItemPostCompact2RightThumbnail,
                binding.progressBarItemPostCompact2RightThumbnail,
                binding.imageViewItemPostCompact2RightThumbnail,
                binding.playButtonImageViewItemPostCompact2RightThumbnail,
                binding.frameLayoutImageViewNoPreviewLinkItemPostCompact2RightThumbnail,
                binding.imageViewNoPreviewLinkItemPostCompact2RightThumbnail,
                null,
                binding.upvoteButtonItemPostCompact2RightThumbnail,
                binding.scoreTextViewItemPostCompact2RightThumbnail,
                binding.downvoteButtonItemPostCompact2RightThumbnail,
                null,
                null,
                null,
                binding.dividerItemPostCompact2RightThumbnail,
            )
            setupUsernameView(binding.usernameTextViewItemPostCompact2RightThumbnail)
            alignThumbnailToTitle()
        }
    }

    inner class PostGalleryViewHolder : RecyclerView.ViewHolder {
        val previewLayoutListener: View.OnLayoutChangeListener = this@PostRecyclerViewAdapter.previewLayoutListener(this)

        @JvmField var binding: ItemPostGalleryBinding

        @JvmField var requestListener: RequestListener<Drawable>

        @JvmField var post: Post? = null

        @JvmField var preview: Post.Preview? = null

        /** Whether this card is currently showing the animation rather than the still. */
        @JvmField var animatingGif: Boolean = false

        constructor(binding: ItemPostGalleryBinding) : super(binding.root) {
            this.binding = binding

            if (mActivity.typeface != null) {
                binding.loadImageErrorTextViewItemGallery.setTypeface(mActivity.typeface)
            }
            if (mActivity.titleTypeface != null) {
                binding.titleTextViewItemPostGallery.setTypeface(mActivity.titleTypeface)
            }
            itemView.setBackgroundTintList(ColorStateList.valueOf(mCardViewBackgroundColor))
            binding.titleTextViewItemPostGallery.setTextColor(mPostTitleColor)
            binding.progressBarItemPostGallery.setIndicatorColor(mColorAccent)
            binding.progressBarItemPostGallery.visibility = View.GONE
            binding.imageViewNoPreviewItemPostGallery.setBackgroundColor(mNoPreviewPostTypeBackgroundColor)
            binding.imageViewNoPreviewItemPostGallery.setColorFilter(mNoPreviewPostTypeIconTint, android.graphics.PorterDuff.Mode.SRC_IN)
            binding.videoOrGifIndicatorImageViewItemPostGallery.setColorFilter(mMediaIndicatorIconTint, PorterDuff.Mode.SRC_IN)
            binding.videoOrGifIndicatorImageViewItemPostGallery.setBackgroundTintList(
                ColorStateList.valueOf(mMediaIndicatorBackgroundColor),
            )
            binding.loadImageErrorTextViewItemGallery.setTextColor(mPrimaryTextColor)

            itemView.setOnClickListener click@{
                val position = bindingAdapterPosition
                if (position >= 0 && canStartActivity) {
                    val post = getItemByPosition(position)
                    if (post != null) {
                        markPostRead(post, true)

                        if (post.postType == Post.TEXT_TYPE ||
                            !mSharedPreferences.getBoolean(SharedPreferencesUtils.CLICK_TO_SHOW_MEDIA_IN_GALLERY_LAYOUT, true)
                        ) {
                            openViewPostDetailActivity(post, position)
                        } else {
                            openMedia(post)
                        }
                    }
                }
            }

            itemView.setOnLongClickListener click@{
                val position = bindingAdapterPosition
                if (position >= 0 && canStartActivity) {
                    val post = getItemByPosition(position)
                    if (post != null) {
                        markPostRead(post, true)

                        if (post.postType == Post.TEXT_TYPE ||
                            mSharedPreferences.getBoolean(SharedPreferencesUtils.CLICK_TO_SHOW_MEDIA_IN_GALLERY_LAYOUT, true)
                        ) {
                            openViewPostDetailActivity(post, position)
                        } else {
                            openMedia(post)
                        }
                    }
                }

                return@click true
            }

            binding.imageViewNoPreviewItemPostGallery.setOnClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                itemView.performClick()
            }

            requestListener =
                object : RequestListener<Drawable> {
                    override fun onLoadFailed(
                        e: GlideException?,
                        model: Any?,
                        target: Target<Drawable>,
                        isFirstResource: Boolean,
                    ): Boolean {
                        binding.progressBarItemPostGallery.visibility = View.GONE
                        return false
                    }

                    override fun onResourceReady(
                        resource: Drawable,
                        model: Any,
                        target: Target<Drawable>,
                        dataSource: DataSource,
                        isFirstResource: Boolean,
                    ): Boolean {
                        binding.loadImageErrorTextViewItemGallery.visibility = View.GONE
                        binding.progressBarItemPostGallery.visibility = View.GONE
                        if (Utils.previewLikelyHasTransparentBackground(resource)) {
                            binding.imageViewItemPostGallery.setBackgroundResource(R.drawable.transparent_image_backdrop)
                        }
                        return false
                    }
                }
        }

        fun markPostRead(
            post: Post,
            changePostItemColor: Boolean,
        ) {
            if (!mHandleReadPost) {
                return
            }

            if (!post.isRead && mMarkPostsAsRead) {
                post.markAsRead()
                if (changePostItemColor) {
                    itemView.setBackgroundTintList(ColorStateList.valueOf(mReadPostCardViewBackgroundColor))
                    binding.titleTextViewItemPostGallery.setTextColor(mReadPostTitleColor)
                }
                if (mActivity is MarkPostAsReadInterface) {
                    ((mActivity as MarkPostAsReadInterface)).markPostAsRead(post)
                }
            }
        }
    }

    open inner class PostGalleryBaseGalleryTypeViewHolder :
        RecyclerView.ViewHolder,
        ToroPlayer {
        @JvmField var frameLayout: FrameLayout

        @JvmField var recyclerView: RecyclerView

        @JvmField var imageIndexTextView: CustomTextView

        @JvmField var noPreviewImageView: ImageView

        /** The album scrape behind an image-host gallery, so a recycled row stops paying for it. */
        @JvmField var fetchAlbumCancellable: FetchImageHostMedia.Cancellable? = null

        @JvmField var adapter: PostGalleryTypeImageRecyclerViewAdapter

        @JvmField var toroPlayer: GalleryGifAutoplay
        private val layoutManager: LinearLayoutManagerBugFixed

        @JvmField var post: Post? = null

        @JvmField var preview: Post.Preview? = null

        constructor(
            itemView: View,
            frameLayout: FrameLayout,
            recyclerView: RecyclerView,
            imageIndexTextView: CustomTextView,
            noPreviewImageView: ImageView,
        ) : super(itemView) {

            this.frameLayout = frameLayout
            this.recyclerView = recyclerView
            this.imageIndexTextView = imageIndexTextView
            this.noPreviewImageView = noPreviewImageView

            if (mActivity.typeface != null) {
                imageIndexTextView.setTypeface(mActivity.typeface)
            }

            itemView.setBackgroundTintList(ColorStateList.valueOf(mCardViewBackgroundColor))
            noPreviewImageView.setBackgroundColor(mNoPreviewPostTypeBackgroundColor)
            noPreviewImageView.setColorFilter(mNoPreviewPostTypeIconTint, android.graphics.PorterDuff.Mode.SRC_IN)

            imageIndexTextView.setTextColor(mMediaIndicatorIconTint)
            imageIndexTextView.setBackgroundColor(mMediaIndicatorBackgroundColor)
            imageIndexTextView.setBorderColor(mMediaIndicatorBackgroundColor)
            if (mHideImageCountInGallery) {
                imageIndexTextView.visibility = View.GONE
            }

            adapter =
                PostGalleryTypeImageRecyclerViewAdapter(
                    mGlide,
                    mActivity.typeface,
                    mSaveMemoryCenterInsideDownsampleStrategy,
                    mColorAccent,
                    mPrimaryTextColor,
                )
            toroPlayer =
                object : GalleryGifAutoplay(itemView, recyclerView, adapter) {
                    override fun canPlay(): Boolean = canPlayVideo

                    override fun visibleAreaThreshold(): Double = mStartAutoplayVisibleAreaOffset

                    override fun playerSelector(): PlayerSelector? = multiPlayPlayerSelector

                    override fun getPlayerOrder(): Int = bindingAdapterPosition
                }
            recyclerView.setAdapter(adapter)
            PagerSnapHelper().attachToRecyclerView(recyclerView)
            recyclerView.setRecycledViewPool(mGalleryRecycledViewPool)
            // Keep neighbouring gallery pages attached so swiping one over and back doesn't recycle
            // (and glide.clear()) the previous image, which forces a reload. Default is 2.
            recyclerView.setItemViewCacheSize(3)
            layoutManager = LinearLayoutManagerBugFixed(mActivity, RecyclerView.HORIZONTAL, false)
            recyclerView.setLayoutManager(layoutManager)
            recyclerView.addOnScrollListener(
                object : RecyclerView.OnScrollListener() {
                    override fun onScrollStateChanged(
                        recyclerView: RecyclerView,
                        newState: Int,
                    ) {
                        super.onScrollStateChanged(recyclerView, newState)
                        if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                            toroPlayer.onGalleryPageSettled(layoutManager.findFirstVisibleItemPosition())
                        }
                    }

                    override fun onScrolled(
                        recyclerView: RecyclerView,
                        dx: Int,
                        dy: Int,
                    ) {
                        super.onScrolled(recyclerView, dx, dy)
                        val post = post ?: return
                        imageIndexTextView.setText(
                            mActivity.getString(
                                R.string.image_index_in_gallery,
                                layoutManager.findFirstVisibleItemPosition() + 1,
                                post.gallery.size,
                            ),
                        )
                    }
                },
            )
            recyclerView.addOnItemTouchListener(
                object : RecyclerView.OnItemTouchListener {
                    private var downX: Float = 0f
                    private var downY: Float = 0f
                    private var dragged: Boolean = false
                    private var downTime: Long = 0L
                    private val minTouchSlop: Int = ViewConfiguration.get(mActivity).getScaledTouchSlop()
                    private val longClickThreshold: Int = ViewConfiguration.getLongPressTimeout()
                    private var longPressed: Boolean = false

                    override fun onInterceptTouchEvent(
                        rv: RecyclerView,
                        e: MotionEvent,
                    ): Boolean {
                        val action = e.actionMasked
                        val position = bindingAdapterPosition
                        val post = post
                        // Always release the parent gesture lock on UP/CANCEL, including after detach.
                        if ((position == RecyclerView.NO_POSITION || post == null) &&
                            action != MotionEvent.ACTION_UP && action != MotionEvent.ACTION_CANCEL
                        ) {
                            return false
                        }
                        when (action) {
                            MotionEvent.ACTION_DOWN -> {
                                downX = e.getRawX()
                                downY = e.getRawY()
                                downTime = System.currentTimeMillis()

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(true)
                                mActivity.mViewPager2?.setUserInputEnabled(false)
                                mActivity.lockSwipeRightToGoBack()
                            }

                            MotionEvent.ACTION_MOVE -> {
                                if (Math.abs(e.getRawX() - downX) > minTouchSlop || Math.abs(e.getRawY() - downY) > minTouchSlop) {
                                    dragged = true
                                }
                                if (!dragged && !longPressed && post != null) {
                                    if (System.currentTimeMillis() - downTime >= longClickThreshold) {
                                        onLongClick()
                                        longPressed = true
                                    }
                                }

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(true)
                                mActivity.mViewPager2?.setUserInputEnabled(false)
                                mActivity.lockSwipeRightToGoBack()
                            }

                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                if (action == MotionEvent.ACTION_UP && !dragged && position != RecyclerView.NO_POSITION && post != null) {
                                    if (System.currentTimeMillis() - downTime < longClickThreshold) {
                                        onClick()
                                    }
                                }
                                downX = 0f
                                downY = 0f
                                dragged = false
                                longPressed = false

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(false)

                                mActivity.mViewPager2?.setUserInputEnabled(!isSwipingBetweenTabsDisabled())
                                mActivity.unlockSwipeRightToGoBack()
                            }
                        }
                        return false
                    }

                    override fun onTouchEvent(
                        rv: RecyclerView,
                        e: MotionEvent,
                    ) {
                    }

                    override fun onRequestDisallowInterceptTouchEvent(disallowIntercept: Boolean) {
                    }
                },
            )

            noPreviewImageView.setOnClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                onClick()
            }

            noPreviewImageView.setOnLongClickListener click@{
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                onLongClick()
            }
        }

        fun onClick() {
            val position = bindingAdapterPosition
            if (position >= 0 && canStartActivity) {
                val post = getItemByPosition(position)
                if (post != null) {
                    markPostRead(post, true)

                    if (post.postType == Post.TEXT_TYPE ||
                        !mSharedPreferences.getBoolean(SharedPreferencesUtils.CLICK_TO_SHOW_MEDIA_IN_GALLERY_LAYOUT, true)
                    ) {
                        openViewPostDetailActivity(post, position)
                    } else {
                        openMedia(post, layoutManager.findFirstVisibleItemPosition(), false)
                    }
                }
            }
        }

        fun onLongClick(): Boolean {
            val position = bindingAdapterPosition
            if (position >= 0 && canStartActivity) {
                val post = getItemByPosition(position)
                if (post != null) {
                    markPostRead(post, true)

                    if (post.postType == Post.TEXT_TYPE ||
                        mSharedPreferences.getBoolean(SharedPreferencesUtils.CLICK_TO_SHOW_MEDIA_IN_GALLERY_LAYOUT, true)
                    ) {
                        openViewPostDetailActivity(post, position)
                    } else {
                        openMedia(post, layoutManager.findFirstVisibleItemPosition(), false)
                    }
                }
            }

            return true
        }

        fun markPostRead(
            post: Post,
            changePostItemColor: Boolean,
        ) {
            if (!mHandleReadPost) {
                return
            }

            if (!post.isRead && mMarkPostsAsRead) {
                post.markAsRead()
                if (changePostItemColor) {
                    itemView.setBackgroundTintList(ColorStateList.valueOf(mReadPostCardViewBackgroundColor))
                }
                if (mActivity is MarkPostAsReadInterface) {
                    ((mActivity as MarkPostAsReadInterface)).markPostAsRead(post)
                }
            }
        }

        override fun getPlayerView(): View = toroPlayer.getPlayerView()

        override fun getCurrentPlaybackInfo(): PlaybackInfo = toroPlayer.getCurrentPlaybackInfo()

        override fun initialize(
            container: Container,
            playbackInfo: PlaybackInfo,
        ) {
            toroPlayer.initialize(container, playbackInfo)
        }

        override fun play() {
            toroPlayer.play()
        }

        override fun pause() {
            toroPlayer.pause()
        }

        override fun isPlaying(): Boolean = toroPlayer.isPlaying()

        override fun release() {
            toroPlayer.release()
        }

        override fun wantsToPlay(): Boolean = toroPlayer.wantsToPlay()

        override fun getPlayerOrder(): Int = toroPlayer.getPlayerOrder()
    }

    inner class PostGalleryGalleryTypeViewHolder : PostGalleryBaseGalleryTypeViewHolder {
        constructor(binding: ItemPostGalleryGalleryTypeBinding) : super(
            binding.root,
            binding.galleryFrameLayoutItemPostGalleryGalleryType,
            binding.galleryRecyclerViewItemPostGalleryGalleryType,
            binding.imageIndexTextViewItemPostGalleryGalleryType,
            binding.imageViewNoPreviewItemPostGalleryGalleryType,
        )
    }

    inner class PostCard2VideoAutoplayViewHolder : PostBaseVideoAutoplayViewHolder {
        constructor(binding: ItemPostCard2VideoAutoplayBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostCard2VideoAutoplay,
            binding.subredditNameTextViewItemPostCard2VideoAutoplay,
            binding.userTextViewItemPostCard2VideoAutoplay,
            binding.stickiedPostImageViewItemPostCard2VideoAutoplay,
            binding.postTimeTextViewItemPostCard2VideoAutoplay,
            binding.titleTextViewItemPostCard2VideoAutoplay,
            binding.typeTextViewItemPostCard2VideoAutoplay,
            binding.crosspostImageViewItemPostCard2VideoAutoplay,
            binding.archivedImageViewItemPostCard2VideoAutoplay,
            binding.lockedImageViewItemPostCard2VideoAutoplay,
            binding.nsfwTextViewItemPostCard2VideoAutoplay,
            binding.spoilerCustomTextViewItemPostCard2VideoAutoplay,
            binding.flairCustomTextViewItemPostCard2VideoAutoplay,
            binding.previewFrameLayoutItemPostCard2VideoAutoplay,
            binding.aspectRatioFrameLayoutItemPostCard2VideoAutoplay,
            binding.previewImageViewItemPostCard2VideoAutoplay,
            binding.errorLoadingVideoImageViewItemPostCard2VideoAutoplay,
            binding.playerViewItemPostCard2VideoAutoplay,
            binding.root.findViewById(R.id.video_quality_exo_playback_control_view),
            binding.root.findViewById(R.id.mute_exo_playback_control_view),
            binding.root.findViewById(R.id.fullscreen_exo_playback_control_view),
            binding.root.findViewById(R.id.exo_play),
            binding.root.findViewById(R.id.exo_progress),
            binding.bottomConstraintLayoutItemPostCard2VideoAutoplay,
            binding.upvoteButtonItemPostCard2VideoAutoplay,
            binding.scoreTextViewItemPostCard2VideoAutoplay,
            binding.downvoteButtonItemPostCard2VideoAutoplay,
            binding.commentsCountButtonItemPostCard2VideoAutoplay,
            binding.saveButtonItemPostCard2VideoAutoplay,
            binding.shareButtonItemPostCard2VideoAutoplay,
        ) {

            binding.dividerItemPostCard2VideoAutoplay.setBackgroundColor(mDividerColor)
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundColor(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor)
        }
    }

    inner class PostCard2VideoAutoplayLegacyControllerViewHolder : PostBaseVideoAutoplayViewHolder {
        constructor(binding: ItemPostCard2VideoAutoplayLegacyControllerBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostCard2VideoAutoplay,
            binding.subredditNameTextViewItemPostCard2VideoAutoplay,
            binding.userTextViewItemPostCard2VideoAutoplay,
            binding.stickiedPostImageViewItemPostCard2VideoAutoplay,
            binding.postTimeTextViewItemPostCard2VideoAutoplay,
            binding.titleTextViewItemPostCard2VideoAutoplay,
            binding.typeTextViewItemPostCard2VideoAutoplay,
            binding.crosspostImageViewItemPostCard2VideoAutoplay,
            binding.archivedImageViewItemPostCard2VideoAutoplay,
            binding.lockedImageViewItemPostCard2VideoAutoplay,
            binding.nsfwTextViewItemPostCard2VideoAutoplay,
            binding.spoilerCustomTextViewItemPostCard2VideoAutoplay,
            binding.flairCustomTextViewItemPostCard2VideoAutoplay,
            binding.previewFrameLayoutItemPostCard2VideoAutoplay,
            binding.aspectRatioFrameLayoutItemPostCard2VideoAutoplay,
            binding.previewImageViewItemPostCard2VideoAutoplay,
            binding.errorLoadingVideoImageViewItemPostCard2VideoAutoplay,
            binding.playerViewItemPostCard2VideoAutoplay,
            binding.root.findViewById(R.id.video_quality_exo_playback_control_view),
            binding.root.findViewById(R.id.mute_exo_playback_control_view),
            binding.root.findViewById(R.id.fullscreen_exo_playback_control_view),
            binding.root.findViewById(R.id.exo_play),
            binding.root.findViewById(R.id.exo_progress),
            binding.bottomConstraintLayoutItemPostCard2VideoAutoplay,
            binding.upvoteButtonItemPostCard2VideoAutoplay,
            binding.scoreTextViewItemPostCard2VideoAutoplay,
            binding.downvoteButtonItemPostCard2VideoAutoplay,
            binding.commentsCountButtonItemPostCard2VideoAutoplay,
            binding.saveButtonItemPostCard2VideoAutoplay,
            binding.shareButtonItemPostCard2VideoAutoplay,
        ) {

            binding.dividerItemPostCard2VideoAutoplay.setBackgroundColor(mDividerColor)
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundColor(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor)
        }
    }

    inner class PostCard2WithPreviewViewHolder : PostWithPreviewTypeViewHolder {
        constructor(binding: ItemPostCard2WithPreviewBinding) : super(binding.root) {
            setBaseView(
                binding.iconGifImageViewItemPostCard2WithPreview,
                binding.subredditNameTextViewItemPostCard2WithPreview,
                binding.userTextViewItemPostCard2WithPreview,
                binding.stickiedPostImageViewItemPostCard2WithPreview,
                binding.postTimeTextViewItemPostCard2WithPreview,
                binding.titleTextViewItemPostCard2WithPreview,
                binding.typeTextViewItemPostCard2WithPreview,
                binding.archivedImageViewItemPostCard2WithPreview,
                binding.lockedImageViewItemPostCard2WithPreview,
                binding.crosspostImageViewItemPostCard2WithPreview,
                binding.nsfwTextViewItemPostCard2WithPreview,
                binding.spoilerCustomTextViewItemPostCard2WithPreview,
                binding.flairCustomTextViewItemPostCard2WithPreview,
                binding.bottomConstraintLayoutItemPostCard2WithPreview,
                binding.upvoteButtonItemPostCard2WithPreview,
                binding.scoreTextViewItemPostCard2WithPreview,
                binding.downvoteButtonItemPostCard2WithPreview,
                binding.commentsCountButtonItemPostCard2WithPreview,
                binding.saveButtonItemPostCard2WithPreview,
                binding.shareButtonItemPostCard2WithPreview,
                binding.linkTextViewItemPostCard2WithPreview,
                binding.imageViewNoPreviewGalleryItemPostCard2WithPreview,
                binding.progressBarItemPostCard2WithPreview,
                binding.videoOrGifIndicatorImageViewItemPostCard2WithPreview,
                binding.loadImageErrorTextViewItemPostCard2WithPreview,
                null,
                binding.imageViewItemPostCard2WithPreview,
            )
            contentTextView = binding.contentTextViewItemPostCard2WithPreview

            binding.dividerItemPostCard2WithPreview.setBackgroundColor(mDividerColor)
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundColor(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor)
        }
    }

    inner class PostCard2GalleryTypeViewHolder : PostBaseGalleryTypeViewHolder {
        constructor(binding: ItemPostCard2GalleryTypeBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostCard2GalleryType,
            binding.subredditNameTextViewItemPostCard2GalleryType,
            binding.userTextViewItemPostCard2GalleryType,
            binding.stickiedPostImageViewItemPostCard2GalleryType,
            binding.postTimeTextViewItemPostCard2GalleryType,
            binding.titleTextViewItemPostCard2GalleryType,
            binding.typeTextViewItemPostCard2GalleryType,
            binding.archivedImageViewItemPostCard2GalleryType,
            binding.lockedImageViewItemPostCard2GalleryType,
            binding.crosspostImageViewItemPostCard2GalleryType,
            binding.nsfwTextViewItemPostCard2GalleryType,
            binding.spoilerCustomTextViewItemPostCard2GalleryType,
            binding.flairCustomTextViewItemPostCard2GalleryType,
            binding.galleryFrameLayoutItemPostCard2GalleryType,
            binding.galleryRecyclerViewItemPostCard2GalleryType,
            binding.imageIndexTextViewItemPostCard2GalleryType,
            binding.noPreviewImageViewItemPostCard2GalleryType,
            binding.bottomConstraintLayoutItemPostCard2GalleryType,
            binding.upvoteButtonItemPostCard2GalleryType,
            binding.scoreTextViewItemPostCard2GalleryType,
            binding.downvoteButtonItemPostCard2GalleryType,
            binding.commentsCountButtonItemPostCard2GalleryType,
            binding.saveButtonItemPostCard2GalleryType,
            binding.shareButtonItemPostCard2GalleryType,
        ) {

            binding.mediaCardViewItemPostCard2GalleryType.setBackgroundTintList(ColorStateList.valueOf(mCardViewBackgroundColor))
            binding.dividerItemPostCard2GalleryType.setBackgroundColor(mDividerColor)
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundColor(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor)
        }
    }

    inner class PostCard2TextTypeViewHolder : PostTextTypeViewHolder {
        constructor(binding: ItemPostCard2TextBinding) : super(binding.root) {

            setBaseView(
                binding.iconGifImageViewItemPostCard2Text,
                binding.subredditNameTextViewItemPostCard2Text,
                binding.userTextViewItemPostCard2Text,
                binding.stickiedPostImageViewItemPostCard2Text,
                binding.postTimeTextViewItemPostCard2Text,
                binding.titleTextViewItemPostCard2Text,
                binding.typeTextViewItemPostCard2Text,
                binding.archivedImageViewItemPostCard2Text,
                binding.lockedImageViewItemPostCard2Text,
                binding.crosspostImageViewItemPostCard2Text,
                binding.nsfwTextViewItemPostCard2Text,
                binding.spoilerCustomTextViewItemPostCard2Text,
                binding.flairCustomTextViewItemPostCard2Text,
                binding.bottomConstraintLayoutItemPostCard2Text,
                binding.upvoteButtonItemPostCard2Text,
                binding.scoreTextViewItemPostCard2Text,
                binding.downvoteButtonItemPostCard2Text,
                binding.commentsCountButtonItemPostCard2Text,
                binding.saveButtonItemPostCard2Text,
                binding.shareButtonItemPostCard2Text,
                binding.contentTextViewItemPostCard2Text,
            )

            binding.dividerItemPostCard2Text.setBackgroundColor(mDividerColor)
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundColor(if (isReadPost) mReadPostCardViewBackgroundColor else mCardViewBackgroundColor)
        }
    }

    inner class PostMaterial3CardVideoAutoplayViewHolder : PostBaseVideoAutoplayViewHolder {
        constructor(binding: ItemPostCard3VideoTypeAutoplayBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostCard3VideoTypeAutoplay,
            binding.subredditNameTextViewItemPostCard3VideoTypeAutoplay,
            binding.userTextViewItemPostCard3VideoTypeAutoplay,
            binding.stickiedPostImageViewItemPostCard3VideoTypeAutoplay,
            binding.postTimeTextViewItemPostCard3VideoTypeAutoplay,
            binding.titleTextViewItemPostCard3VideoTypeAutoplay,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            binding.previewFrameLayoutItemPostCard3VideoTypeAutoplay,
            binding.aspectRatioFrameLayoutItemPostCard3VideoTypeAutoplay,
            binding.previewImageViewItemPostCard3VideoTypeAutoplay,
            binding.errorLoadingVideoImageViewItemPostCard3VideoTypeAutoplay,
            binding.playerViewItemPostCard3VideoTypeAutoplay,
            binding.root.findViewById(R.id.video_quality_exo_playback_control_view),
            binding.root.findViewById(R.id.mute_exo_playback_control_view),
            binding.root.findViewById(R.id.fullscreen_exo_playback_control_view),
            binding.root.findViewById(R.id.exo_play),
            binding.root.findViewById(R.id.exo_progress),
            binding.bottomConstraintLayoutItemPostCard3VideoTypeAutoplay,
            binding.upvoteButtonItemPostCard3VideoTypeAutoplay,
            binding.scoreTextViewItemPostCard3VideoTypeAutoplay,
            binding.downvoteButtonItemPostCard3VideoTypeAutoplay,
            binding.commentsCountButtonItemPostCard3VideoTypeAutoplay,
            binding.saveButtonItemPostCard3VideoTypeAutoplay,
            binding.shareButtonItemPostCard3VideoTypeAutoplay,
        )

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostFilledCardViewBackgroundColor else mFilledCardViewBackgroundColor),
            )
        }
    }

    inner class PostMaterial3CardVideoAutoplayLegacyControllerViewHolder : PostBaseVideoAutoplayViewHolder {
        constructor(binding: ItemPostCard3VideoTypeAutoplayLegacyControllerBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostCard3VideoTypeAutoplay,
            binding.subredditNameTextViewItemPostCard3VideoTypeAutoplay,
            binding.userTextViewItemPostCard3VideoTypeAutoplay,
            binding.stickiedPostImageViewItemPostCard3VideoTypeAutoplay,
            binding.postTimeTextViewItemPostCard3VideoTypeAutoplay,
            binding.titleTextViewItemPostCard3VideoTypeAutoplay,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            binding.previewFrameLayoutItemPostCard3VideoTypeAutoplay,
            binding.aspectRatioFrameLayoutItemPostCard3VideoTypeAutoplay,
            binding.previewImageViewItemPostCard3VideoTypeAutoplay,
            binding.errorLoadingVideoImageViewItemPostCard3VideoTypeAutoplay,
            binding.playerViewItemPostCard3VideoTypeAutoplay,
            binding.root.findViewById(R.id.video_quality_exo_playback_control_view),
            binding.root.findViewById(R.id.mute_exo_playback_control_view),
            binding.root.findViewById(R.id.fullscreen_exo_playback_control_view),
            binding.root.findViewById(R.id.exo_play),
            binding.root.findViewById(R.id.exo_progress),
            binding.bottomConstraintLayoutItemPostCard3VideoTypeAutoplay,
            binding.upvoteButtonItemPostCard3VideoTypeAutoplay,
            binding.scoreTextViewItemPostCard3VideoTypeAutoplay,
            binding.downvoteButtonItemPostCard3VideoTypeAutoplay,
            binding.commentsCountButtonItemPostCard3VideoTypeAutoplay,
            binding.saveButtonItemPostCard3VideoTypeAutoplay,
            binding.shareButtonItemPostCard3VideoTypeAutoplay,
        )

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostFilledCardViewBackgroundColor else mFilledCardViewBackgroundColor),
            )
        }
    }

    inner class PostMaterial3CardWithPreviewViewHolder : PostWithPreviewTypeViewHolder {
        constructor(binding: ItemPostCard3WithPreviewBinding) : super(binding.root) {
            setBaseView(
                binding.iconGifImageViewItemPostCard3WithPreview,
                binding.subredditNameTextViewItemPostCard3WithPreview,
                binding.userTextViewItemPostCard3WithPreview,
                binding.stickiedPostImageViewItemPostCard3WithPreview,
                binding.postTimeTextViewItemPostCard3WithPreview,
                binding.titleTextViewItemPostCard3WithPreview,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                binding.bottomConstraintLayoutItemPostCard3WithPreview,
                binding.upvoteButtonItemPostCard3WithPreview,
                binding.scoreTextViewItemPostCard3WithPreview,
                binding.downvoteButtonItemPostCard3WithPreview,
                binding.commentsCountButtonItemPostCard3WithPreview,
                binding.saveButtonItemPostCard3WithPreview,
                binding.shareButtonItemPostCard3WithPreview,
                binding.linkTextViewItemPostCard3WithPreview,
                binding.imageViewNoPreviewGalleryItemPostCard3WithPreview,
                binding.progressBarItemPostCard3WithPreview,
                binding.videoOrGifIndicatorImageViewItemPostCard3WithPreview,
                binding.loadImageErrorTextViewItemPostCard3WithPreview,
                binding.imageWrapperRelativeLayoutItemPostCard3WithPreview,
                binding.imageViewItemPostCard3WithPreview,
            )
            contentTextView = binding.contentTextViewItemPostCard3WithPreview
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostFilledCardViewBackgroundColor else mFilledCardViewBackgroundColor),
            )
        }
    }

    inner class PostMaterial3CardGalleryTypeViewHolder : PostBaseGalleryTypeViewHolder {
        constructor(binding: ItemPostCard3GalleryTypeBinding) : super(
            binding.root,
            binding.iconGifImageViewItemPostCard3GalleryType,
            binding.subredditNameTextViewItemPostCard3GalleryType,
            binding.userTextViewItemPostCard3GalleryType,
            binding.stickiedPostImageViewItemPostCard3GalleryType,
            binding.postTimeTextViewItemPostCard3GalleryType,
            binding.titleTextViewItemPostCard3GalleryType,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            binding.galleryFrameLayoutItemPostCard3GalleryType,
            binding.galleryRecyclerViewItemPostCard3GalleryType,
            binding.imageIndexTextViewItemPostCard3GalleryType,
            binding.noPreviewImageViewItemPostCard3GalleryType,
            binding.bottomConstraintLayoutItemPostCard3GalleryType,
            binding.upvoteButtonItemPostCard3GalleryType,
            binding.scoreTextViewItemPostCard3GalleryType,
            binding.downvoteButtonItemPostCard3GalleryType,
            binding.commentsCountButtonItemPostCard3GalleryType,
            binding.saveButtonItemPostCard3GalleryType,
            binding.shareButtonItemPostCard3GalleryType,
        )

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostFilledCardViewBackgroundColor else mFilledCardViewBackgroundColor),
            )
        }
    }

    inner class PostMaterial3CardTextTypeViewHolder : PostTextTypeViewHolder {
        constructor(binding: ItemPostCard3TextBinding) : super(binding.root) {
            setBaseView(
                binding.iconGifImageViewItemPostCard3TextType,
                binding.subredditNameTextViewItemPostCard3TextType,
                binding.userTextViewItemPostCard3TextType,
                binding.stickiedPostImageViewItemPostCard3TextType,
                binding.postTimeTextViewItemPostCard3TextType,
                binding.titleTextViewItemPostCard3TextType,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                binding.bottomConstraintLayoutItemPostCard3TextType,
                binding.upvoteButtonItemPostCard3TextType,
                binding.scoreTextViewItemPostCard3TextType,
                binding.downvoteButtonItemPostCard3TextType,
                binding.commentsCountButtonItemPostCard3TextType,
                binding.saveButtonItemPostCard3TextType,
                binding.shareButtonItemPostCard3TextType,
                binding.contentTextViewItemPostCard3TextType,
            )
        }

        override fun setItemViewBackgroundColor(isReadPost: Boolean) {
            itemView.setBackgroundTintList(
                ColorStateList.valueOf(if (isReadPost) mReadPostFilledCardViewBackgroundColor else mFilledCardViewBackgroundColor),
            )
        }
    }
}
