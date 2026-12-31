package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Spanned
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.content.res.AppCompatResources
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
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
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.RequestManager
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.RequestOptions
import com.bumptech.glide.request.target.Target
import com.google.android.material.button.MaterialButton
import com.google.common.collect.ImmutableList
import com.libRG.CustomTextView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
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
import ml.docilealligator.infinityforreddit.activities.ViewImageOrGifActivity
import ml.docilealligator.infinityforreddit.activities.ViewImgurMediaActivity
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewRedditGalleryActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewUserDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewVideoActivity
import ml.docilealligator.infinityforreddit.apis.StreamableAPI
import ml.docilealligator.infinityforreddit.asynctasks.LoadSubredditIcon
import ml.docilealligator.infinityforreddit.asynctasks.LoadUserData
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CopyTextBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.PostOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.ShareBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.AspectRatioGifImageView
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.customviews.RebindInPlaceItemAnimator
import ml.docilealligator.infinityforreddit.customviews.SwipeLockInterface
import ml.docilealligator.infinityforreddit.customviews.SwipeLockLinearLayoutManager
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailGalleryBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailImageAndGifAutoplayBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailLinkBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailNoPreviewBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailTextBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailVideoAndGifPreviewBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailVideoAutoplayBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostDetailVideoAutoplayLegacyControllerBinding
import ml.docilealligator.infinityforreddit.fragments.ViewPostDetailFragmentNew
import ml.docilealligator.infinityforreddit.localsaved.LocalSaved
import ml.docilealligator.infinityforreddit.managers.VideoMuteManager
import ml.docilealligator.infinityforreddit.markdown.CustomMarkwonAdapter
import ml.docilealligator.infinityforreddit.markdown.EvenBetterLinkMovementMethod
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.emote.EmotePlugin
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifPlugin
import ml.docilealligator.infinityforreddit.markdown.video.VideoEntry
import ml.docilealligator.infinityforreddit.markdown.video.VideoPlugin
import ml.docilealligator.infinityforreddit.post.FetchImageHostMedia
import ml.docilealligator.infinityforreddit.post.FetchShortClipVideo
import ml.docilealligator.infinityforreddit.post.FetchStreamableVideo
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.post.PostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostModification
import ml.docilealligator.infinityforreddit.readpost.ReadPostType
import ml.docilealligator.infinityforreddit.readpost.ReadPostsUtils
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.thing.SaveThing
import ml.docilealligator.infinityforreddit.thing.StreamableVideo
import ml.docilealligator.infinityforreddit.thing.VoteThing
import ml.docilealligator.infinityforreddit.user.UserMarks
import ml.docilealligator.infinityforreddit.user.UserTags
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SavedPostCacheNotifier
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.UserMarkIcon
import ml.docilealligator.infinityforreddit.utils.UserTagChip
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.VideoHttpErrorLog
import ml.docilealligator.infinityforreddit.video.FetchVideoLinkListener
import ml.docilealligator.infinityforreddit.video.RedditDashFallback
import ml.docilealligator.infinityforreddit.video.videoautoplay.CacheManager
import ml.docilealligator.infinityforreddit.video.videoautoplay.ExoCreator
import ml.docilealligator.infinityforreddit.video.videoautoplay.ExoPlayerViewHelper
import ml.docilealligator.infinityforreddit.video.videoautoplay.Playable
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroPlayer
import ml.docilealligator.infinityforreddit.video.videoautoplay.ToroUtil
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.PlaybackInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.media.VolumeInfo
import ml.docilealligator.infinityforreddit.video.videoautoplay.widget.Container
import okhttp3.OkHttpClient
import pl.droidsonroids.gif.GifImageView
import retrofit2.Call
import retrofit2.Retrofit
import java.util.Locale
import java.util.concurrent.Executor
import java.util.function.Supplier
import javax.inject.Provider

@OptIn(UnstableApi::class)
class PostDetailRecyclerViewAdapterNew(
    activity: BaseActivity,
    fragment: ViewPostDetailFragmentNew,
    executor: Executor,
    customThemeWrapper: CustomThemeWrapper,
    oauthRetrofit: Retrofit,
    retrofit: Retrofit,
    redgifsRetrofit: Retrofit,
    streamableApiProvider: Provider<StreamableAPI>,
    shortClipOkHttpClient: OkHttpClient,
    imageHostOkHttpClient: OkHttpClient,
    redditDataRoomDatabase: RedditDataRoomDatabase,
    glide: RequestManager,
    videoMuteManager: VideoMuteManager,
    separatePostAndComments: Boolean,
    accessToken: String?,
    accountName: String,
    post: Post?,
    locale: Locale,
    sharedPreferences: SharedPreferences,
    currentAccountSharedPreferences: SharedPreferences,
    nsfwAndSpoilerSharedPreferences: SharedPreferences,
    postDetailsSharedPreferences: SharedPreferences,
    postHistorySharedPreferences: SharedPreferences,
    exoCreator: ExoCreator,
    postDetailRecyclerViewAdapterCallback: PostDetailRecyclerViewAdapterCallback,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(),
    CacheManager {
    companion object {
        private const val VIEW_TYPE_POST_DETAIL_VIDEO_AUTOPLAY = 1
        private const val VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW = 2
        private const val VIEW_TYPE_POST_DETAIL_IMAGE = 3
        private const val VIEW_TYPE_POST_DETAIL_GIF_AUTOPLAY = 4
        private const val VIEW_TYPE_POST_DETAIL_LINK = 5
        private const val VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK = 6
        private const val VIEW_TYPE_POST_DETAIL_GALLERY = 7
        private const val VIEW_TYPE_POST_DETAIL_TEXT_TYPE = 8
    }

    private val mActivity: BaseActivity
    private val mFragment: ViewPostDetailFragmentNew
    private val mExecutor: Executor
    private val mRetrofit: Retrofit
    private val mOauthRetrofit: Retrofit
    private val mStreamableApiProvider: Provider<StreamableAPI>
    private val mShortClipOkHttpClient: OkHttpClient
    private val mImageHostOkHttpClient: OkHttpClient
    private val mRedditDataRoomDatabase: RedditDataRoomDatabase
    private val mPostHistorySharedPreferences: SharedPreferences
    private val mVideoMuteManager: VideoMuteManager
    private val mGlide: RequestManager
    private val mSaveMemoryCenterInsideDownsampleStrategy: SaveMemoryCenterInisdeDownsampleStrategy
    private val mEmoteCloseBracketInlineProcessor: EmoteCloseBracketInlineProcessor
    private val mEmotePlugin: EmotePlugin
    private val mCommentFaces: CommentFaces
    private val mImageAndGifPlugin: ImageAndGifPlugin
    private val mVideoPlugin: VideoPlugin
    private val mPostDetailMarkwon: Markwon
    private val mImageAndGifEntry: ImageAndGifEntry
    private val mVideoEntry: VideoEntry
    private val mMarkwonAdapter: CustomMarkwonAdapter
    private val mAccessToken: String?
    private val mAccountName: String
    private var mPost: Post? = null
    private val mLocale: Locale
    private var mNeedBlurNsfw: Boolean = false
    private var mDoNotBlurNsfwInNsfwSubreddits: Boolean = false
    private var mNeedBlurSpoiler: Boolean = false
    private val mVoteButtonsOnTheRight: Boolean
    private val mShowElapsedTime: Boolean
    private val mTimeFormatPattern: String
    private val mShowAbsoluteNumberOfVotes: Boolean
    private var mAutoplay: Boolean = false
    private val mAutoplayNsfwVideos: Boolean
    private val mMuteAutoplayingVideos: Boolean
    private val mStartAutoplayVisibleAreaOffset: Double
    private val mMuteNSFWVideo: Boolean
    private var mDataSavingMode: Boolean = false
    private val mDisableImagePreview: Boolean
    private val mOnlyDisablePreviewInVideoAndGifPosts: Boolean
    private val mHidePostType: Boolean
    private val mHidePostFlair: Boolean
    private val mHideUpvoteRatio: Boolean
    private val mHideSubredditAndUserPrefix: Boolean
    private val mHideTheNumberOfVotes: Boolean
    private val mHideTheNumberOfComments: Boolean
    private val mShowGalleryMediaAsGrid: Boolean
    private val mSeparatePostAndComments: Boolean
    private val mLegacyAutoplayVideoControllerUI: Boolean
    private val mEasierToWatchInFullScreen: Boolean
    private val mDisableProfileAvatarAnimation: Boolean
    private val mShowToolbarItemsBasedOnSpace: Boolean
    private val mDataSavingModeDefaultResolution: Int
    private val mNonDataSavingModeDefaultResolution: Int
    private val mMaxResolution: Int
    private val mPostDetailRecyclerViewAdapterCallback: PostDetailRecyclerViewAdapterCallback
    private var mCommentsSupplier: Supplier<ArrayList<Comment>?>? = null
    private var itemWidth: Int = 0

    private val mColorAccent: Int
    private val mCardViewColor: Int
    private val mSecondaryTextColor: Int
    private val mPostTitleColor: Int
    private val mPrimaryTextColor: Int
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
    private val mAuthorFlairTextColor: Int
    private val mSpoilerBackgroundColor: Int
    private val mSpoilerTextColor: Int
    private val mFlairBackgroundColor: Int
    private val mFlairTextColor: Int
    private val mNSFWBackgroundColor: Int
    private val mNSFWTextColor: Int
    private val mRecoveredBackgroundColor: Int
    private val mRecoveredTextColor: Int
    private val mArchivedTintColor: Int
    private val mLockedTintColor: Int
    private val mCrosspostTintColor: Int
    private val mMediaIndicatorIconTint: Int
    private val mMediaIndicatorBackgroundColor: Int
    private val mUpvoteRatioTintColor: Int
    private val mNoPreviewPostTypeBackgroundColor: Int
    private val mNoPreviewPostTypeIconTint: Int
    private val mUpvotedColor: Int
    private val mDownvotedColor: Int
    private val mVoteAndReplyUnavailableVoteButtonColor: Int
    private val mPostIconAndInfoColor: Int
    private val mCommentColor: Int

    private val mScale: Float
    private val mExoCreator: ExoCreator
    private var canStartActivity: Boolean = true
    private var canPlayVideo: Boolean = true

    init {
        mActivity = activity
        mFragment = fragment
        mExecutor = executor
        mRetrofit = retrofit
        mOauthRetrofit = oauthRetrofit
        mStreamableApiProvider = streamableApiProvider
        mShortClipOkHttpClient = shortClipOkHttpClient
        mImageHostOkHttpClient = imageHostOkHttpClient
        mRedditDataRoomDatabase = redditDataRoomDatabase
        mVideoMuteManager = videoMuteManager
        mGlide = glide
        mMaxResolution = SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.POST_FEED_MAX_RESOLUTION, "5000000")
        mSaveMemoryCenterInsideDownsampleStrategy = SaveMemoryCenterInisdeDownsampleStrategy(mMaxResolution)
        mSecondaryTextColor = customThemeWrapper.secondaryTextColor
        val markdownColor = customThemeWrapper.postContentColor
        val postSpoilerBackgroundColor = markdownColor or 0xFF000000.toInt()
        val linkColor = customThemeWrapper.linkColor

        mSeparatePostAndComments = separatePostAndComments
        mLegacyAutoplayVideoControllerUI = sharedPreferences.getBoolean(SharedPreferencesUtils.LEGACY_AUTOPLAY_VIDEO_CONTROLLER_UI, false)
        mEasierToWatchInFullScreen = sharedPreferences.getBoolean(SharedPreferencesUtils.EASIER_TO_WATCH_IN_FULL_SCREEN, false)
        mShowToolbarItemsBasedOnSpace =
            sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_POST_AND_COMMENT_TOOLBAR_ITEMS_BASED_ON_SPACE, false)
        mDataSavingModeDefaultResolution =
            SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.REDDIT_VIDEO_DEFAULT_RESOLUTION, "360")
        mNonDataSavingModeDefaultResolution =
            SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.REDDIT_VIDEO_DEFAULT_RESOLUTION_NO_DATA_SAVING, "0")

        mAccessToken = accessToken
        mAccountName = accountName
        mPost = post
        mLocale = locale

        mNeedBlurNsfw =
            nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(mAccountName, SharedPreferencesUtils.BLUR_NSFW_BASE), true)
        mDoNotBlurNsfwInNsfwSubreddits =
            nsfwAndSpoilerSharedPreferences.getBoolean(
                AccountScope.key(mAccountName, SharedPreferencesUtils.DO_NOT_BLUR_NSFW_IN_NSFW_SUBREDDITS),
                false,
            )
        mNeedBlurSpoiler =
            nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(mAccountName, SharedPreferencesUtils.BLUR_SPOILER_BASE), false)
        mVoteButtonsOnTheRight = sharedPreferences.getBoolean(SharedPreferencesUtils.VOTE_BUTTONS_ON_THE_RIGHT_KEY, false)
        mShowElapsedTime = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ELAPSED_TIME_KEY, false)
        mTimeFormatPattern =
            sharedPreferences.getString(SharedPreferencesUtils.TIME_FORMAT_KEY, SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE)
                ?: SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE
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

        mHidePostType = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_POST_TYPE, false)
        mHidePostFlair = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_POST_FLAIR, false)
        mHideUpvoteRatio = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_UPVOTE_RATIO, false)
        mHideSubredditAndUserPrefix = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_SUBREDDIT_AND_USER_PREFIX, false)
        mHideTheNumberOfVotes = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_THE_NUMBER_OF_VOTES, false)
        mHideTheNumberOfComments = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_THE_NUMBER_OF_COMMENTS, false)
        mShowGalleryMediaAsGrid = postDetailsSharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_GALLERY_MEDIA_AS_GRID, true)

        mPostHistorySharedPreferences = postHistorySharedPreferences

        mPostDetailRecyclerViewAdapterCallback = postDetailRecyclerViewAdapterCallback
        mScale = resources.displayMetrics.density

        mColorAccent = customThemeWrapper.colorAccent
        mCardViewColor = customThemeWrapper.cardViewBackgroundColor
        mPostTitleColor = customThemeWrapper.postTitleColor
        mPrimaryTextColor = customThemeWrapper.primaryTextColor
        mTextTypeBackgroundColor = customThemeWrapper.textTypeBackgroundColor
        mImageTypeBackgroundColor = customThemeWrapper.imageTypeBackgroundColor
        mLinkTypeBackgroundColor = customThemeWrapper.linkTypeBackgroundColor
        mVideoTypeBackgroundColor = customThemeWrapper.videoTypeBackgroundColor
        mGifTypeBackgroundColor = customThemeWrapper.gifTypeBackgroundColor
        mGalleryTypeBackgroundColor = customThemeWrapper.galleryTypeBackgroundColor
        mPostTypeTextColor = customThemeWrapper.postTypeTextColor
        mAuthorFlairTextColor = customThemeWrapper.authorFlairTextColor
        mSpoilerBackgroundColor = customThemeWrapper.spoilerBackgroundColor
        mSpoilerTextColor = customThemeWrapper.spoilerTextColor
        mNSFWBackgroundColor = customThemeWrapper.nsfwBackgroundColor
        mNSFWTextColor = customThemeWrapper.nsfwTextColor
        // The archive-recovery marker has no theme entry of its own; see RecoveredFlair for why it
        // borrows the NSFW chip's.
        mRecoveredBackgroundColor = customThemeWrapper.nsfwBackgroundColor
        mRecoveredTextColor = customThemeWrapper.nsfwTextColor
        mArchivedTintColor = customThemeWrapper.archivedIconTint
        mLockedTintColor = customThemeWrapper.lockedIconTint
        mCrosspostTintColor = customThemeWrapper.crosspostIconTint
        mMediaIndicatorIconTint = customThemeWrapper.mediaIndicatorIconColor
        mMediaIndicatorBackgroundColor = customThemeWrapper.mediaIndicatorBackgroundColor
        mUpvoteRatioTintColor = customThemeWrapper.upvoteRatioIconTint
        mNoPreviewPostTypeBackgroundColor = customThemeWrapper.noPreviewPostTypeBackgroundColor
        mNoPreviewPostTypeIconTint = customThemeWrapper.noPreviewPostTypeIconTint
        mFlairBackgroundColor = customThemeWrapper.flairBackgroundColor
        mFlairTextColor = customThemeWrapper.flairTextColor
        mSubredditColor = customThemeWrapper.subreddit
        mUsernameColor = customThemeWrapper.username
        mModeratorColor = customThemeWrapper.moderator
        mUpvotedColor = customThemeWrapper.upvoted
        mDownvotedColor = customThemeWrapper.downvoted
        mVoteAndReplyUnavailableVoteButtonColor = customThemeWrapper.voteAndReplyUnavailableButtonColor
        mPostIconAndInfoColor = customThemeWrapper.postIconAndInfoColor
        mCommentColor = customThemeWrapper.commentColor

        mExoCreator = exoCreator

        val miscPlugin =
            object : AbstractMarkwonPlugin() {
                override fun beforeSetText(
                    textView: TextView,
                    markdown: Spanned,
                ) {
                    if (mActivity.contentTypeface != null) {
                        textView.typeface = mActivity.contentTypeface
                    }
                    textView.setTextColor(markdownColor)
                    textView.setHighlightColor(Color.TRANSPARENT)
                    textView.setOnLongClickListener callback@{ view ->
                        if (!hasBoundPostHolder(view)) return@callback false
                        val currentPost = mPost ?: return@callback false
                        if (textView.selectionStart == -1 && textView.selectionEnd == -1) {
                            CopyTextBottomSheetFragment.show(
                                mFragment.childFragmentManager,
                                currentPost.selfTextPlain,
                                currentPost.selfText,
                            )
                            return@callback true
                        }
                        return@callback false
                    }
                }

                override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                    builder.linkResolver(
                        callback@{ view, link ->
                            val currentPost = mPost ?: return@callback
                            val intent = Intent(mActivity, LinkResolverActivity::class.java)
                            val uri = Uri.parse(link)
                            intent.setData(uri)
                            intent.putExtra(LinkResolverActivity.EXTRA_IS_NSFW, currentPost.isNSFW)
                            // Carried through to the Imgur/media viewers, which name downloads after the
                            // post and file them under the subreddit. Without these the feed's link path
                            // supplies them and the post detail's does not, so the same media saves to a
                            // different place and under a different name depending on where it was opened.
                            intent.putExtra(LinkResolverActivity.EXTRA_SUBREDDIT_NAME, currentPost.subredditName)
                            intent.putExtra(LinkResolverActivity.EXTRA_POST_TITLE_KEY, currentPost.title)
                            mActivity.startActivity(intent)
                        },
                    )
                }

                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder.linkColor(linkColor)
                }
            }
        val onLinkLongClickListener =
            EvenBetterLinkMovementMethod.OnLinkLongClickListener callback@{ textView, url ->
                if (!activity.isDestroyed && !activity.isFinishing) {
                    val urlMenuBottomSheetFragment = UrlMenuBottomSheetFragment()
                    val bundle = Bundle()
                    bundle.putString(UrlMenuBottomSheetFragment.EXTRA_URL, url)
                    urlMenuBottomSheetFragment.arguments = bundle
                    urlMenuBottomSheetFragment.show(fragment.childFragmentManager, urlMenuBottomSheetFragment.tag)
                }
                return@callback true
            }
        mEmoteCloseBracketInlineProcessor = EmoteCloseBracketInlineProcessor()
        mEmotePlugin =
            EmotePlugin.create(
                activity,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                mDataSavingMode,
                mDisableImagePreview,
                callback@{ mediaMetadata ->
                    val currentPost = mPost ?: return@callback
                    val intent = Intent(activity, ViewImageOrGifActivity::class.java)
                    if (mediaMetadata.isGIF) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, mediaMetadata.original.url)
                    } else {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, mediaMetadata.original.url)
                    }
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, currentPost.isNSFW)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, currentPost.subredditName)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mediaMetadata.fileName)
                    if (canStartActivity) {
                        canStartActivity = false
                        activity.startActivity(intent)
                    }
                },
            )
        // The post body's own Embedded Media Type, the one its images and GIFs follow.
        mCommentFaces =
            CommentFaces.create(
                activity,
                SharedPreferencesUtils.getInt(postDetailsSharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                mDataSavingMode,
                mDisableImagePreview,
            )
        mCommentFaces.prefetch(post?.subredditName)
        mCommentFaces.observe(activity, ::onCommentFacesLoaded)
        mImageAndGifPlugin = ImageAndGifPlugin()
        mVideoPlugin = VideoPlugin()
        mPostDetailMarkwon =
            MarkdownUtils.createFullRedditMarkwon(
                mActivity,
                miscPlugin,
                mEmoteCloseBracketInlineProcessor,
                mEmotePlugin,
                mCommentFaces.plugin,
                mImageAndGifPlugin,
                mVideoPlugin,
                markdownColor,
                postSpoilerBackgroundColor,
                onLinkLongClickListener,
            )
        mImageAndGifEntry =
            ImageAndGifEntry(
                activity,
                mGlide,
                SharedPreferencesUtils.getInt(postDetailsSharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                mDataSavingMode,
                mDisableImagePreview,
                (post != null && post.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())) ||
                    (post != null && post.isSpoiler && mNeedBlurSpoiler),
                callback@{ mediaMetadata, commentId, postId, postTitle ->
                    val currentPost = mPost ?: return@callback
                    val intent = Intent(activity, ViewImageOrGifActivity::class.java)
                    if (mediaMetadata.isGIF) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, mediaMetadata.original.url)
                    } else {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, mediaMetadata.original.url)
                    }
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, currentPost.isNSFW)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, currentPost.subredditName)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mediaMetadata.fileName)
                    // Without these the name falls back to a bare "reddit_image", which collides
                    // across every post.
                    if (!postTitle.isNullOrEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, postTitle)
                    }
                    if (!postId.isNullOrEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, postId)
                    }
                    if (!commentId.isNullOrEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_COMMENT_ID_KEY, commentId)
                    }
                    if (canStartActivity) {
                        canStartActivity = false
                        activity.startActivity(intent)
                    }
                },
            )
        mVideoEntry =
            VideoEntry(
                activity,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                object : VideoEntry.OnItemClickListener {
                    override fun onItemClick(
                        mediaMetadata: MediaMetadata?,
                        commentId: String?,
                        postId: String?,
                        postTitle: String?,
                    ) {
                        val currentPost = mPost
                        if (canStartActivity) {
                            if (mediaMetadata == null) return
                            canStartActivity = false

                            val intent = Intent(activity, ViewVideoActivity::class.java)
                            intent.setData(Uri.parse(mediaMetadata.original.url))
                            intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_MARKDOWN_PARSED)
                            intent.putExtra(
                                ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL,
                                MediaMetadata.getDownloadUrlForMarkdownParsedVideo(mediaMetadata.original.url),
                            )
                            // mPost, not the constructor's post: the fragment builds this adapter
                            // before the post arrives and fills it in later via updatePost, so the
                            // captured parameter stays null on a post opened from a link. getItemCount
                            // is 0 until mPost is set, so a body embed cannot be tapped before then.
                            intent.putExtra(ViewVideoActivity.EXTRA_SUBREDDIT, currentPost?.subredditName ?: "Unknown")
                            if (currentPost != null) {
                                intent.putExtra(ViewVideoActivity.EXTRA_IS_NSFW, currentPost.isNSFW)
                                intent.putExtra(ViewVideoActivity.EXTRA_POST, currentPost)
                            }
                            if (!postTitle.isNullOrEmpty()) {
                                intent.putExtra(ViewVideoActivity.EXTRA_POST_TITLE, postTitle)
                            }
                            if (!postId.isNullOrEmpty()) {
                                intent.putExtra(ViewVideoActivity.EXTRA_POST_ID, postId)
                            }
                            if (!commentId.isNullOrEmpty()) {
                                intent.putExtra(ViewVideoActivity.EXTRA_COMMENT_ID, commentId)
                            }
                            intent.putExtra(ViewVideoActivity.EXTRA_ID, mediaMetadata.id)
                            activity.startActivity(intent)
                        }
                    }
                },
            )
        mMarkwonAdapter = MarkdownUtils.createCustomTablesAndImagesAdapter(mActivity, mImageAndGifEntry, mVideoEntry)
    }

    fun setCommentsSupplier(supplier: Supplier<ArrayList<Comment>?>) {
        mCommentsSupplier = supplier
    }

    fun setCanStartActivity(canStartActivity: Boolean) {
        this.canStartActivity = canStartActivity
    }

    override fun getItemViewType(position: Int): Int {
        val currentPost = mPost
        if (currentPost == null) {
            return VIEW_TYPE_POST_DETAIL_TEXT_TYPE
        }

        when (currentPost.postType) {
            Post.VIDEO_TYPE -> {
                if (mAutoplay && !mSeparatePostAndComments) {
                    if ((!mAutoplayNsfwVideos && currentPost.isNSFW) || currentPost.isSpoiler) {
                        return VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW
                    }
                    return VIEW_TYPE_POST_DETAIL_VIDEO_AUTOPLAY
                } else {
                    return VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW
                }
            }

            Post.GIF_TYPE -> {
                if (mAutoplay) {
                    if ((!mAutoplayNsfwVideos && currentPost.isNSFW) || currentPost.isSpoiler) {
                        return VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK
                    }
                    return VIEW_TYPE_POST_DETAIL_GIF_AUTOPLAY
                } else {
                    if ((currentPost.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())) ||
                        (currentPost.isSpoiler && mNeedBlurSpoiler)
                    ) {
                        return VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK
                    }
                    return VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW
                }
            }

            Post.IMAGE_TYPE -> {
                return VIEW_TYPE_POST_DETAIL_IMAGE
            }

            Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> {
                if (getSuitablePreview(currentPost.previews) != null) {
                    return VIEW_TYPE_POST_DETAIL_LINK
                } else {
                    return VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK
                }
            }

            Post.GALLERY_TYPE -> {
                return VIEW_TYPE_POST_DETAIL_GALLERY
            }

            else -> {
                if (getSuitablePreview(currentPost.previews) != null && !currentPost.embedsInlineBodyMedia()) {
                    return VIEW_TYPE_POST_DETAIL_LINK
                }
                return VIEW_TYPE_POST_DETAIL_TEXT_TYPE
            }
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        when (viewType) {
            VIEW_TYPE_POST_DETAIL_VIDEO_AUTOPLAY -> {
                if (mDataSavingMode) {
                    if (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts) {
                        return PostDetailNoPreviewViewHolder(
                            ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                        )
                    }
                    return PostDetailVideoAndGifPreviewHolder(
                        ItemPostDetailVideoAndGifPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                    )
                }

                if (mLegacyAutoplayVideoControllerUI) {
                    return PostDetailVideoAutoplayLegacyControllerViewHolder(
                        ItemPostDetailVideoAutoplayLegacyControllerBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                    )
                } else {
                    return PostDetailVideoAutoplayViewHolder(
                        ItemPostDetailVideoAutoplayBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                    )
                }
            }

            VIEW_TYPE_POST_DETAIL_VIDEO_AND_GIF_PREVIEW -> {
                if (mDataSavingMode && (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts)) {
                    return PostDetailNoPreviewViewHolder(
                        ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                    )
                }
                return PostDetailVideoAndGifPreviewHolder(
                    ItemPostDetailVideoAndGifPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                )
            }

            VIEW_TYPE_POST_DETAIL_IMAGE -> {
                if (mDataSavingMode && mDisableImagePreview) {
                    return PostDetailNoPreviewViewHolder(
                        ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                    )
                }
                return PostDetailImageAndGifAutoplayViewHolder(
                    ItemPostDetailImageAndGifAutoplayBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                )
            }

            VIEW_TYPE_POST_DETAIL_GIF_AUTOPLAY -> {
                if (mDataSavingMode && (mDisableImagePreview || mOnlyDisablePreviewInVideoAndGifPosts)) {
                    return PostDetailNoPreviewViewHolder(
                        ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                    )
                }
                return PostDetailImageAndGifAutoplayViewHolder(
                    ItemPostDetailImageAndGifAutoplayBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                )
            }

            VIEW_TYPE_POST_DETAIL_LINK -> {
                if (mDataSavingMode && mDisableImagePreview) {
                    return PostDetailNoPreviewViewHolder(
                        ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                    )
                }
                return PostDetailLinkViewHolder(ItemPostDetailLinkBinding.inflate(LayoutInflater.from(parent.context), parent, false))
            }

            VIEW_TYPE_POST_DETAIL_NO_PREVIEW_LINK -> {
                return PostDetailNoPreviewViewHolder(
                    ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                )
            }

            VIEW_TYPE_POST_DETAIL_GALLERY -> {
                if (mDataSavingMode && mDisableImagePreview) {
                    return PostDetailNoPreviewViewHolder(
                        ItemPostDetailNoPreviewBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                    )
                }
                return PostDetailGalleryViewHolder(ItemPostDetailGalleryBinding.inflate(LayoutInflater.from(parent.context), parent, false))
            }

            else -> {
                return PostDetailTextViewHolder(ItemPostDetailTextBinding.inflate(LayoutInflater.from(parent.context), parent, false))
            }
        }
    }

    // Markdown blocks are children of a nested RecyclerView. Walk up only on a long press.
    private fun hasBoundPostHolder(view: View): Boolean {
        var parent = view.parent
        while (parent != null) {
            if (parent is RecyclerView) {
                val holder = parent.findContainingViewHolder(view) ?: return false
                if (holder.bindingAdapterPosition == RecyclerView.NO_POSITION) return false
                if (holder is PostDetailBaseViewHolder) return true
            }
            parent = parent.parent
        }
        return false
    }

    private val iconCorners = RoundedCornersTransformation(72, 0)
    private val mainHandler = Handler(Looper.getMainLooper())

    private fun bindIcon(
        holder: PostDetailBaseViewHolder,
        post: Post,
    ) {
        val profile = post.subredditNamePrefixed.startsWith("u/")
        val url = if (profile) post.authorIconUrl else post.subredditIconUrl
        if (url != null) {
            showIcon(holder, url)
        } else if (profile) {
            val author = if (post.isAuthorDeleted) post.subredditNamePrefixed.drop(2) else post.author
            LoadUserData.loadUserData(
                mExecutor,
                mainHandler,
                mRedditDataRoomDatabase,
                mAccessToken,
                author,
                mOauthRetrofit,
                mRetrofit,
            ) { icon ->
                if (mPost === post && holder.bindingAdapterPosition != RecyclerView.NO_POSITION) {
                    post.authorIconUrl = icon
                    showIcon(holder, icon)
                }
            }
        } else {
            LoadSubredditIcon.loadSubredditIcon(
                mExecutor,
                mainHandler,
                mRedditDataRoomDatabase,
                post.subredditNamePrefixed.drop(2),
                mAccessToken,
                mAccountName,
                mOauthRetrofit,
                mRetrofit,
            ) { icon ->
                if (mPost === post && holder.bindingAdapterPosition != RecyclerView.NO_POSITION) {
                    post.subredditIconUrl = icon
                    showIcon(holder, icon)
                }
            }
        }
    }

    private fun showIcon(
        holder: PostDetailBaseViewHolder,
        url: String?,
    ) {
        if (mActivity.isDestroyed) return
        val fallback = mGlide.load(R.drawable.subreddit_default_icon).transform(iconCorners)
        when {
            url.isNullOrEmpty() -> {
                fallback.into(holder.iconGifImageView)
            }

            mDisableProfileAvatarAnimation -> {
                mGlide
                    .asBitmap()
                    .load(url)
                    .transform(iconCorners)
                    .error(fallback)
                    .into(holder.iconGifImageView)
            }

            else -> {
                mGlide
                    .load(url)
                    .transform(iconCorners)
                    .error(fallback)
                    .into(holder.iconGifImageView)
            }
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        val currentPost = mPost
        if (holder is PostDetailBaseViewHolder) {
            if (currentPost == null) return
            resetRowDecoration(holder)
            holder.titleTextView.text = currentPost.title
            applyTypeColor(holder.typeTextView, currentPost.postType)
            bindIcon(holder, currentPost)

            if (currentPost.authorFlairHTML.isNotEmpty()) {
                holder.authorFlairTextView.visibility = View.VISIBLE
                Utils.setHTMLWithImageToTextView(holder.authorFlairTextView, currentPost.authorFlairHTML, true)
            } else if (currentPost.authorFlair.isNotEmpty()) {
                holder.authorFlairTextView.visibility = View.VISIBLE
                holder.authorFlairTextView.text = currentPost.authorFlair
            } else {
                // The one holder here is rebound in place when a user tag changes, so a line that
                // held only the tag has to be put away again once the tag is gone.
                holder.authorFlairTextView.visibility = View.GONE
            }

            // The tag leads the flair line, as it does under a comment; see UserTagChip.
            val userTag = UserTags.get(currentPost.author)
            if (userTag != null) {
                val authorFlairTextView = holder.authorFlairTextView
                val flair = if (authorFlairTextView.visibility == View.VISIBLE) authorFlairTextView.text else null
                authorFlairTextView.text = UserTagChip.prependTo(mActivity, userTag, flair, mFlairBackgroundColor, mFlairTextColor)
                authorFlairTextView.visibility = View.VISIBLE
            }

            when (currentPost.voteType) {
                1 -> {
                    holder.upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                    holder.upvoteButton.iconTint = ColorStateList.valueOf(mUpvotedColor)
                    holder.scoreTextView.setTextColor(mUpvotedColor)
                }

                -1 -> {
                    holder.downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                    holder.downvoteButton.iconTint = ColorStateList.valueOf(mDownvotedColor)
                    holder.scoreTextView.setTextColor(mDownvotedColor)
                }

                0 -> {
                    holder.upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                    holder.upvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
                    holder.scoreTextView.setTextColor(mPostIconAndInfoColor)
                    holder.downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                    holder.downvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
                }
            }

            if (currentPost.isArchived) {
                holder.archivedImageView.visibility = View.VISIBLE
                holder.upvoteButton.iconTint = ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor)
                holder.scoreTextView.setTextColor(mVoteAndReplyUnavailableVoteButtonColor)
                holder.downvoteButton.iconTint = ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor)
            }

            if (currentPost.isCrosspost) {
                holder.crosspostImageView.visibility = View.VISIBLE
            }

            // Settled before the name is written: the followed/saved marker beside it is drawn in
            // the author's colour (issue #415).
            val userColor = if (currentPost.isModerator) mModeratorColor else mUsernameColor
            val userName = if (mHideSubredditAndUserPrefix) currentPost.author else currentPost.authorNamePrefixed
            if (!mHideSubredditAndUserPrefix) {
                holder.subredditTextView.text = "r/" + currentPost.subredditName
            } else {
                holder.subredditTextView.text = currentPost.subredditName
            }
            holder.userTextView.setText(UserMarkIcon.appendTo(mActivity, userName, mUserMarks.of(currentPost.author), userColor))

            if (currentPost.isModerator) {
                holder.userTextView.setTextColor(userColor)
                val moderatorDrawable = Utils.getTintedDrawable(mActivity, R.drawable.ic_verified_user_14dp, userColor)
                holder.userTextView.setCompoundDrawablesWithIntrinsicBounds(moderatorDrawable, null, null, null)
            }

            val postTime =
                if (mShowElapsedTime) {
                    Utils.getElapsedTime(
                        mActivity,
                        currentPost.postTimeMillis,
                    )
                } else {
                    Utils.getFormattedTime(mLocale, currentPost.postTimeMillis, mTimeFormatPattern)
                }
            // The marker stays wordless because this text view only gets 40% of the header width
            // the edit time itself is a tap away, as it is on a comment.
            holder.postTimeTextView.text = if (currentPost.isEdited) mActivity.getString(R.string.post_time_edited, postTime) else postTime
            // The tap handler is attached once at construction, so without this every post's
            // timestamp would be announced as activatable by TalkBack while doing nothing.
            holder.postTimeTextView.setClickable(currentPost.isEdited)

            if (currentPost.isLocked) {
                holder.lockedImageView.visibility = View.VISIBLE
            }

            if (currentPost.isSpoiler) {
                holder.spoilerTextView.visibility = View.VISIBLE
            }

            if (!mHidePostFlair && currentPost.flair.isNotEmpty()) {
                holder.flairTextView.visibility = View.VISIBLE
                Utils.setHTMLWithImageToTextView(holder.flairTextView, currentPost.flair, false)
            }

            // Explicit else, the way the NSFW chip above does it: bind must decide the chip either
            // way, because onViewRecycled only runs when a holder actually goes back to the pool.
            if (currentPost.isRecovered) {
                holder.recoveredTextView.visibility = View.VISIBLE
            } else {
                holder.recoveredTextView.visibility = View.GONE
            }

            if (mHideUpvoteRatio) {
                holder.upvoteRatioTextView.visibility = View.GONE
            } else {
                holder.upvoteRatioTextView.text = currentPost.upvoteRatio.toString() + "%"
            }

            if (currentPost.isNSFW) {
                holder.nsfwTextView.visibility = View.VISIBLE
            } else {
                holder.nsfwTextView.visibility = View.GONE
            }

            if (!mHideTheNumberOfVotes) {
                holder.scoreTextView.text = Utils.getNVotes(mShowAbsoluteNumberOfVotes, currentPost.score + currentPost.voteType)
            } else {
                holder.scoreTextView.text = mActivity.getString(R.string.vote)
            }

            holder.commentsCountButton.text = currentPost.nComments.toString()

            if (currentPost.isSaved) {
                holder.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
            } else {
                holder.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
            }

            val selfText = currentPost.selfText
            if (!selfText.isNullOrEmpty()) {
                holder.contentMarkdownView.visibility = View.VISIBLE
                holder.contentMarkdownView.setAdapter(mMarkwonAdapter)
                mEmoteCloseBracketInlineProcessor.setMediaMetadataMap(currentPost.mediaMetadataMap)
                mEmoteCloseBracketInlineProcessor.setCommentFaceLookup(
                    mCommentFaces.lookup(currentPost.subredditName, CommentFaceContext.POST),
                )
                mImageAndGifPlugin.setMediaMetadataMap(currentPost.mediaMetadataMap)
                mVideoPlugin.setMediaMetadataMap(currentPost.mediaMetadataMap)
                // A post body embed has no comment id; the name is title + post id.
                mImageAndGifEntry.setCurrentCommentId(null)
                mImageAndGifEntry.setCurrentPostId(currentPost.id)
                mImageAndGifEntry.setCurrentPostTitle(currentPost.title)
                mVideoEntry.setCurrentCommentId(null)
                mVideoEntry.setCurrentPostId(currentPost.id)
                mVideoEntry.setCurrentPostTitle(currentPost.title)
                mMarkwonAdapter.setMarkdown(mPostDetailMarkwon, selfText)

                mMarkwonAdapter.notifyDataSetChanged()
            }

            if (holder is PostDetailBaseVideoAutoplayViewHolder) {
                holder.bindPost(currentPost.id)
                // Only while there is nothing underneath to cover. Putting the still back over a
                // player that is already painting is the flash of the first frame in issue #423,
                // and this row is rebound for every change to the post's own state.
                if (!holder.hasRenderedFirstFrame) {
                    holder.previewImageView.visibility = View.VISIBLE
                    val preview = getSuitablePreview(currentPost.previews)
                    if (preview != null) {
                        holder.aspectRatioFrameLayout.setAspectRatio(preview.previewWidth.toFloat() / preview.previewHeight)
                        // Restated because a rebound holder may carry the centred scale type the
                        // placeholder below sets, which would crop a real preview.
                        holder.previewImageView.setScaleType(ImageView.ScaleType.FIT_CENTER)
                        mGlide
                            .load(
                                preview.previewUrl,
                            ).centerInside()
                            .downsample(mSaveMemoryCenterInsideDownsampleStrategy)
                            .into(holder.previewImageView)
                    } else {
                        // No still to show. Without this the row is a black square with the player's
                        // buffering spinner on it: see showNoPreviewPlaceholder in
                        // PostRecyclerViewAdapter for why Reddit sometimes has no preview at all.
                        holder.aspectRatioFrameLayout.setAspectRatio(1f)
                        mGlide.clear(holder.previewImageView)
                        holder.previewImageView.setScaleType(ImageView.ScaleType.CENTER)
                        holder.previewImageView.setImageResource(R.drawable.ic_video_day_night_24dp)
                    }
                }
                val manuallyMuted = holder.manuallyMuted
                if (manuallyMuted != null) {
                    // The reader tapped mute on this clip, and that outranks the preference for as
                    // long as the clip is on screen: re-reading the preference on a rebind is what
                    // silently re-muted a video they had just unmuted.
                    holder.setVolume(if (manuallyMuted) 0f else 1f)
                } else if (!holder.isManuallyPaused) {
                    if (mVideoMuteManager.rememberMuteOption) {
                        holder.setVolume(if (mVideoMuteManager.isMuted) 0f else 1f)
                    } else {
                        holder.setVolume(if ((mMuteAutoplayingVideos || (currentPost.isNSFW && mMuteNSFWVideo))) 0f else 1f)
                    }
                }

                if (currentPost.isStreamable && !currentPost.isLoadedStreamableVideoAlready) {
                    val streamableShortCode = currentPost.streamableShortCode
                    if (streamableShortCode != null) {
                        val call = mStreamableApiProvider.get().getStreamableData(streamableShortCode)
                        holder.fetchRedgifsOrStreamableVideoCall = call
                        FetchStreamableVideo.fetchStreamableVideoInRecyclerViewAdapter(
                            mExecutor,
                            mainHandler,
                            call,
                            object : FetchVideoLinkListener {
                                override fun onFetchStreamableVideoLinkSuccess(streamableVideo: StreamableVideo) {
                                    if (mPost !== currentPost) return
                                    val media = streamableVideo.mp4 ?: streamableVideo.mp4Mobile ?: return
                                    currentPost.videoDownloadUrl = media.url
                                    currentPost.videoUrl = media.url
                                    currentPost.isLoadedStreamableVideoAlready = true
                                    notifyItemChanged(0)
                                }

                                override fun failed(messageRes: Int?) {
                                    if (mPost === currentPost && holder.bindingAdapterPosition != RecyclerView.NO_POSITION) {
                                        holder.loadFallbackDirectVideo()
                                    }
                                }
                            },
                        )
                    }
                } else if (currentPost.isShortClip && !currentPost.isLoadedStreamableVideoAlready) {
                    val shortClipHost = currentPost.shortClipHost
                    val shortClipId = currentPost.shortClipId
                    if (shortClipHost != null && shortClipId != null) {
                        // Ignore results for a replaced instance. Post equality compares only IDs.
                        val fetchedPost = currentPost
                        // Nothing cancels this one: see onViewRecycled, where cancelling is what
                        // stopped every resolve on this screen from ever finishing. A fresh handle
                        // each time keeps the resolver's signature honest without pretending there
                        // is a cancellation point.
                        FetchShortClipVideo.fetchShortClipVideoInRecyclerViewAdapter(
                            mExecutor,
                            mainHandler,
                            mShortClipOkHttpClient,
                            shortClipHost,
                            shortClipId,
                            fetchedPost.url,
                            FetchShortClipVideo.Cancellable(),
                            object : FetchVideoLinkListener {
                                override fun onFetchShortClipVideoLinkSuccess(videoUrl: String) {
                                    val currentPost = mPost
                                    if (currentPost !== fetchedPost) return
                                    currentPost.videoDownloadUrl = videoUrl
                                    currentPost.videoUrl = videoUrl
                                    currentPost.isLoadedStreamableVideoAlready = true
                                    // Rebind rather than writing the URI onto the holder that
                                    // started the fetch, which loading a post detail recycles
                                    // and rebinds two or three times in a few hundred
                                    // milliseconds. A rebind runs the same branch that serves a
                                    // post whose URL was already known, so it cannot act on a
                                    // stale holder, and Toro starts playback the way it does
                                    // for any other row.
                                    notifyItemChanged(0)
                                }

                                override fun failed(messageRes: Int?) {
                                    val currentPost = mPost
                                    // Clip hosts purge and rotate constantly, so this is the
                                    // ordinary outcome for an older post. Fall back to the link
                                    // card rather than leaving an empty player on screen.
                                    if (currentPost !== fetchedPost) return
                                    currentPost.demoteToLinkPost()
                                    notifyItemChanged(0)
                                }
                            },
                        )
                    }
                } else {
                    currentPost.videoUrl?.let { holder.bindVideoUri(Uri.parse(it)) }
                }
            } else if (holder is PostDetailVideoAndGifPreviewHolder) {
                if (!mHidePostType) {
                    if (currentPost.postType == Post.GIF_TYPE) {
                        holder.binding.typeTextViewItemPostDetailVideoAndGifPreview.text = mActivity.getString(R.string.gif)
                    } else {
                        holder.binding.typeTextViewItemPostDetailVideoAndGifPreview.text = mActivity.getString(R.string.video)
                    }
                }
                val preview = getSuitablePreview(currentPost.previews)
                if (preview != null) {
                    holder.binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.visibility = View.GONE
                    holder.binding.imageViewItemPostDetailVideoAndGifPreview.visibility = View.VISIBLE
                    holder.binding.imageViewItemPostDetailVideoAndGifPreview.setRatio(
                        preview.previewHeight.toFloat() / preview.previewWidth.toFloat(),
                    )
                    loadImage(holder, preview)
                } else {
                    // Reddit generates no preview for some video hosts at all -- an r/baseball MLB
                    // highlight is one, and a subreddit that switched thumbnails off can be another.
                    // Draw the same glyph the link and compact cards use in place of a preview, so
                    // the row is a tappable placeholder rather than an empty slot.
                    mGlide.clear(holder.binding.imageViewItemPostDetailVideoAndGifPreview)
                    holder.binding.imageViewItemPostDetailVideoAndGifPreview.visibility = View.GONE
                    holder.binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setImageResource(
                        if (currentPost.postType ==
                            Post.GIF_TYPE
                        ) {
                            R.drawable.ic_image_day_night_24dp
                        } else {
                            R.drawable.ic_video_day_night_24dp
                        },
                    )
                    holder.binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.visibility = View.VISIBLE
                }
            } else if (holder is PostDetailImageAndGifAutoplayViewHolder) {
                if (!mHidePostType) {
                    if (currentPost.postType == Post.IMAGE_TYPE) {
                        holder.binding.typeTextViewItemPostDetailImageAndGifAutoplay.setText(R.string.image)
                    } else {
                        holder.binding.typeTextViewItemPostDetailImageAndGifAutoplay.setText(R.string.gif)
                    }
                }

                val preview = getSuitablePreview(currentPost.previews)
                if (preview != null) {
                    if (preview.previewWidth <= 0 || preview.previewHeight <= 0) {
                        val height = (400 * mScale).toInt()
                        holder.binding.imageViewItemPostDetailImageAndGifAutoplay.setScaleType(ImageView.ScaleType.CENTER_CROP)
                        holder.binding.imageViewItemPostDetailImageAndGifAutoplay.layoutParams.height = height
                    } else {
                        holder.binding.imageViewItemPostDetailImageAndGifAutoplay.setRatio(
                            preview.previewHeight.toFloat() / preview.previewWidth.toFloat(),
                        )
                    }
                    loadImage(holder, preview)
                }
            } else if (holder is PostDetailLinkViewHolder) {
                if (currentPost.postType == Post.TEXT_TYPE) {
                    // Self/text post showing its Reddit preview: keep the text chip and don't show a
                    // domain line (the post url is just the self permalink).
                    if (!mHidePostType) {
                        holder.binding.typeTextViewItemPostDetailLink.setText(R.string.text)
                    }
                    holder.binding.linkTextViewItemPostDetailLink.visibility = View.GONE
                } else {
                    val domain = currentPost.url?.let(Uri::parse)?.host
                    holder.binding.linkTextViewItemPostDetailLink.text = domain
                }
                val preview = getSuitablePreview(currentPost.previews)
                if (preview != null) {
                    holder.binding.imageViewItemPostDetailLink.setRatio(preview.previewHeight.toFloat() / preview.previewWidth.toFloat())
                    loadImage(holder, preview)
                }
            } else if (holder is PostDetailNoPreviewViewHolder) {
                if (currentPost.postType == Post.LINK_TYPE || currentPost.postType == Post.NO_PREVIEW_LINK_TYPE) {
                    if (!mHidePostType) {
                        holder.binding.typeTextViewItemPostDetailNoPreview.setText(R.string.link)
                    }
                    val noPreviewLinkDomain = currentPost.url?.let(Uri::parse)?.host
                    holder.binding.linkTextViewItemPostDetailNoPreview.visibility = View.VISIBLE
                    holder.binding.linkTextViewItemPostDetailNoPreview.text = noPreviewLinkDomain
                    holder.binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(R.drawable.ic_link_day_night_24dp)
                } else {
                    holder.binding.linkTextViewItemPostDetailNoPreview.visibility = View.GONE
                    when (currentPost.postType) {
                        Post.VIDEO_TYPE -> {
                            if (!mHidePostType) {
                                holder.binding.typeTextViewItemPostDetailNoPreview.setText(R.string.video)
                            }
                            holder.binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(
                                R.drawable.ic_video_day_night_24dp,
                            )
                        }

                        Post.IMAGE_TYPE -> {
                            if (!mHidePostType) {
                                holder.binding.typeTextViewItemPostDetailNoPreview.setText(R.string.image)
                            }
                            holder.binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(
                                R.drawable.ic_image_day_night_24dp,
                            )
                        }

                        Post.GIF_TYPE -> {
                            if (!mHidePostType) {
                                holder.binding.typeTextViewItemPostDetailNoPreview.setText(R.string.gif)
                            }
                            holder.binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(
                                R.drawable.ic_image_day_night_24dp,
                            )
                        }

                        Post.GALLERY_TYPE -> {
                            if (!mHidePostType) {
                                holder.binding.typeTextViewItemPostDetailNoPreview.setText(R.string.gallery)
                            }
                            holder.binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setImageResource(
                                R.drawable.ic_gallery_day_night_24dp,
                            )
                        }
                    }
                }
            } else if (holder is PostDetailGalleryViewHolder) {
                val gallerySize = currentPost.gallery.size
                if (mDataSavingMode && mDisableImagePreview) {
                    holder.binding.noPreviewPostTypeImageViewItemPostDetailGallery.visibility = View.VISIBLE
                    holder.binding.noPreviewPostTypeImageViewItemPostDetailGallery.setImageResource(R.drawable.ic_gallery_day_night_24dp)
                } else {
                    holder.binding.galleryFrameLayoutItemPostDetailGallery.visibility = View.VISIBLE
                    // The image the user swiped to, not image one -- the feed records it on the
                    // post and so does this screen, so opening a post from a gallery card lands on
                    // the picture that was showing, and a resume comes back to it.
                    val galleryPage = Math.max(0, Math.min(currentGalleryPage(), gallerySize - 1))
                    holder.binding.imageIndexTextViewItemPostDetailGallery.setText(
                        mActivity.getString(R.string.image_index_in_gallery, galleryPage + 1, gallerySize),
                    )
                    val preview = getSuitablePreview(currentPost.previews)
                    if (preview != null) {
                        if (preview.previewWidth <= 0 || preview.previewHeight <= 0) {
                            holder.adapter.setMaxPreviewHeight(mActivity.resources.displayMetrics.heightPixels / 2)
                            holder.adapter.setRatio(1f)
                        } else {
                            holder.adapter.setMaxPreviewHeight(0)
                            holder.adapter.setRatio(preview.previewHeight.toFloat() / preview.previewWidth)
                        }
                    } else {
                        holder.adapter.setMaxPreviewHeight(mActivity.resources.displayMetrics.heightPixels / 2)
                        holder.adapter.setRatio(1f)
                    }
                    val blurGallery =
                        (currentPost.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())) ||
                            (currentPost.isSpoiler && mNeedBlurSpoiler)
                    holder.adapter.setBlurImage(blurGallery)
                    // No tile box here: the header's tiles size themselves from their views once
                    // laid out, and pick their still from that width -- never the original upload
                    // under data saving.
                    holder.adapter.setDataSavingMode(mDataSavingMode)
                    // Same rule the feed follows for gallery gifs (issue #382): Video Autoplay on,
                    // not an autoplay-skipped NSFW/spoiler post, not blurred, not the grid layout.
                    holder.adapter.setAutoplayGif(
                        mAutoplay && !blurGallery && !mShowGalleryMediaAsGrid &&
                            !((!mAutoplayNsfwVideos && currentPost.isNSFW) || currentPost.isSpoiler) &&
                            currentPost.hasGalleryGif(),
                    )
                    val gallery = currentPost.gallery
                    val galleryList =
                        holder
                            .binding.galleryRecyclerViewItemPostDetailGallery
                    // Asked before the images are handed over, because afterwards the answer is
                    // always yes. See the scroll below for what it decides.
                    val sameImages =
                        holder.adapter
                            .showsImages(gallery)
                    // Images and page together, in that order and in one pass. Replacing the images
                    // lays the carousel out from item zero, so a page applied before them is
                    // discarded by the layout that follows -- which is how the split view, where
                    // the images are deferred, lost a resumed page.
                    val applyImagesAndPage =
                        Runnable {
                            if (mPost !== currentPost) return@Runnable
                            holder.adapter.setGalleryImages(gallery)
                            // One rule for this and the feed card, in GalleryPagePlacement: they draw
                            // the same carousel from the same recorded page, and while the condition
                            // lived inline in both binds it drifted apart.
                            val galleryLayout = galleryList.layoutManager
                            val atRightPage =
                                galleryLayout is LinearLayoutManagerBugFixed &&
                                    galleryLayout
                                        .findFirstVisibleItemPosition() == galleryPage
                            if (!mShowGalleryMediaAsGrid &&
                                GalleryPagePlacement.shouldApplyPage(
                                    !sameImages,
                                    atRightPage,
                                    holder.galleryTouchedByUser,
                                    galleryList.scrollState == RecyclerView.SCROLL_STATE_IDLE,
                                )
                            ) {
                                if (galleryLayout is LinearLayoutManagerBugFixed) {
                                    // With an offset of zero, so the tile lands flush at the leading
                                    // edge in the layout pass that follows. Plain scrollToPosition only
                                    // asks for the tile to be visible, which leaves it off-snap and
                                    // lets PagerSnapHelper animate the rest -- the shift from one image
                                    // to another that a restored page must not have.
                                    galleryLayout
                                        .scrollToPositionWithOffset(galleryPage, 0)
                                } else {
                                    galleryList.scrollToPosition(galleryPage)
                                }
                            }
                        }
                    // Deferred until the gallery RecyclerView has been laid out with its final
                    // width. In the split post/comments view it may have width=0 during the initial
                    // bind, because the weighted LinearLayout has not distributed widths yet, and
                    // tiles bound at that size decode at it -- the severe pixelation this avoids.
                    if (galleryList.width > 0) {
                        applyImagesAndPage.run()
                    } else {
                        galleryList.post(applyImagesAndPage)
                    }
                    resolveImageHostGallery(holder)
                }

                val layoutManager = holder.binding.galleryRecyclerViewItemPostDetailGallery.layoutManager
                if (layoutManager is GridLayoutManager) {
                    applyGalleryGridSpan(holder, gallerySize)

                    val padding = (8 * mScale).toInt()
                    holder.binding.galleryRecyclerViewItemPostDetailGallery.setPadding(
                        0,
                        0,
                        padding,
                        0,
                    )
                    holder.adapter.setIsGridLayout(true)
                    holder.binding.imageIndexTextViewItemPostDetailGallery.visibility = View.GONE
                } else if (layoutManager is LinearLayoutManagerBugFixed) {
                    holder.binding.galleryRecyclerViewItemPostDetailGallery.setPadding(0, 0, 0, 0)
                    holder.binding.imageIndexTextViewItemPostDetailGallery.visibility = View.VISIBLE
                }
            }

            val availableWidth = if (mShowToolbarItemsBasedOnSpace) itemWidth else Int.MAX_VALUE
            holder.commentsCountButton.visibility = if (availableWidth < 420) View.GONE else View.VISIBLE
            holder.saveButton.visibility = if (availableWidth < 250) View.GONE else View.VISIBLE
            holder.shareButton.visibility = if (availableWidth < 316) View.GONE else View.VISIBLE
        }
    }

    private fun getSuitablePreview(previews: List<Post.Preview>): Post.Preview? {
        val currentPost = mPost
        var preview: Post.Preview
        if (previews.isNotEmpty()) {
            val previewIndex = if (mDataSavingMode && previews.size > 2) previews.size / 2 else 0
            preview = previews[previewIndex]
            if (preview.previewWidth.toLong() * preview.previewHeight > mMaxResolution) {
                for (i in previews.size - 1 downTo 1) {
                    preview = previews[i]
                    if (preview.previewWidth.toLong() * preview.previewHeight <= mMaxResolution) {
                        return preview
                    }
                }
            }

            return preview
        }

        // Thumbnail fallback for post detail view (e.g. crossposts without previews). Reddit's
        // `thumbnail` is at most 140px wide, so a preview synthesised from it gets stretched to the
        // full card width; skip it when the body already embeds its own media, where that upscale
        // would sit above content that renders itself. Same rule as issue #317, applied once here
        // rather than one holder at a time -- it still catches shapes that reach no other guard,
        // such as a crosspost that kept its own thumbnail while inheriting a parent's inline media.
        // A gallery post is exempt: its holder draws the gallery and only reads this preview to
        // bound the tile height.
        if (currentPost != null && currentPost.embedsInlineBodyMedia() && currentPost.postType != Post.GALLERY_TYPE) {
            return null
        }

        val thumbnailUrl = currentPost?.thumbnailUrl
        if (thumbnailUrl != null && thumbnailUrl.startsWith("http")) {
            return Post.Preview(thumbnailUrl, 0, 0, "", "")
        }

        return null
    }

    private fun loadImage(
        holder: PostDetailBaseViewHolder,
        preview: Post.Preview,
    ) {
        val currentPost = mPost ?: return

        // Each layout declares its indicator gone, so that a bind path which loads nothing --
        // a video post Reddit generated no preview for -- cannot leave one spinning over an empty
        // slot forever. Starting a load is what turns it on, and that happens here.
        if (holder is PostDetailImageAndGifAutoplayViewHolder) {
            holder.binding.progressBarItemPostDetailImageAndGifAutoplay.visibility = View.VISIBLE
            val blurImage =
                (
                    currentPost.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit()) &&
                        !(currentPost.postType == Post.GIF_TYPE && mAutoplayNsfwVideos)
                ) ||
                    (currentPost.isSpoiler && mNeedBlurSpoiler)
            val url = if (currentPost.postType == Post.IMAGE_TYPE || blurImage) preview.previewUrl else currentPost.url
            val imageRequestBuilder =
                mGlide
                    .load(url)
                    .listener(
                        object : RequestListener<Drawable> {
                            override fun onLoadFailed(
                                e: GlideException?,
                                model: Any?,
                                target: Target<Drawable>,
                                isFirstResource: Boolean,
                            ): Boolean {
                                holder.binding.progressBarItemPostDetailImageAndGifAutoplay.visibility = View.GONE
                                holder.binding.loadImageErrorTextViewItemPostDetailImageAndGifAutoplay.visibility = View.VISIBLE
                                holder.binding.loadImageErrorTextViewItemPostDetailImageAndGifAutoplay.setOnClickListener retry@{ _ ->
                                    if (holder.bindingAdapterPosition == RecyclerView.NO_POSITION || mPost !== currentPost) return@retry
                                    holder.binding.progressBarItemPostDetailImageAndGifAutoplay.visibility = View.VISIBLE
                                    holder.binding.loadImageErrorTextViewItemPostDetailImageAndGifAutoplay.visibility = View.GONE
                                    loadImage(holder, preview)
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
                                holder.binding.loadWrapperItemPostDetailImageAndGifAutoplay.visibility = View.GONE
                                // Re-correct the reserved aspect ratio from the actual drawable: the preview
                                // metadata ratio can differ from the bitmap Reddit actually serves, which would
                                // otherwise letterbox the image with black against the card background. Skip
                                // when the preview had no dimensions, since bindView intentionally uses a
                                // fixed-height CENTER_CROP layout in that case.
                                if (preview.previewWidth > 0 && preview.previewHeight > 0 &&
                                    resource.intrinsicWidth > 0 && resource.intrinsicHeight > 0
                                ) {
                                    holder.binding.imageViewItemPostDetailImageAndGifAutoplay.setRatio(
                                        resource.intrinsicHeight.toFloat() / resource.intrinsicWidth,
                                    )
                                }
                                return false
                            }
                        },
                    )

            if (blurImage) {
                imageRequestBuilder
                    .apply(
                        RequestOptions.bitmapTransform(BlurTransformation(50, 10)),
                    ).into(holder.binding.imageViewItemPostDetailImageAndGifAutoplay)
            } else {
                imageRequestBuilder
                    .centerInside()
                    .downsample(
                        mSaveMemoryCenterInsideDownsampleStrategy,
                    ).into(holder.binding.imageViewItemPostDetailImageAndGifAutoplay)
            }
        } else if (holder is PostDetailVideoAndGifPreviewHolder) {
            holder.binding.progressBarItemPostDetailVideoAndGifPreview.visibility = View.VISIBLE
            val imageRequestBuilder =
                mGlide
                    .load(preview.previewUrl)
                    .listener(
                        object : RequestListener<Drawable> {
                            override fun onLoadFailed(
                                e: GlideException?,
                                model: Any?,
                                target: Target<Drawable>,
                                isFirstResource: Boolean,
                            ): Boolean {
                                holder.binding.progressBarItemPostDetailVideoAndGifPreview.visibility = View.GONE
                                holder.binding.loadImageErrorTextViewItemPostDetailVideoAndGifPreview.visibility = View.VISIBLE
                                holder.binding.loadImageErrorTextViewItemPostDetailVideoAndGifPreview.setOnClickListener retry@{ _ ->
                                    if (holder.bindingAdapterPosition == RecyclerView.NO_POSITION || mPost !== currentPost) return@retry
                                    holder.binding.progressBarItemPostDetailVideoAndGifPreview.visibility = View.VISIBLE
                                    holder.binding.loadImageErrorTextViewItemPostDetailVideoAndGifPreview.visibility = View.GONE
                                    loadImage(holder, preview)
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
                                holder.binding.loadWrapperItemPostDetailVideoAndGifPreview.visibility = View.GONE
                                // Re-correct the reserved aspect ratio from the actual drawable: the preview
                                // metadata ratio can differ from the bitmap Reddit actually serves, which would
                                // otherwise letterbox the image with black against the card background.
                                if (resource.intrinsicWidth > 0 && resource.intrinsicHeight > 0) {
                                    holder.binding.imageViewItemPostDetailVideoAndGifPreview.setRatio(
                                        resource.intrinsicHeight.toFloat() / resource.intrinsicWidth,
                                    )
                                }
                                return false
                            }
                        },
                    )

            if ((currentPost.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())) ||
                (currentPost.isSpoiler && mNeedBlurSpoiler)
            ) {
                imageRequestBuilder
                    .apply(RequestOptions.bitmapTransform(BlurTransformation(50, 10)))
                    .into(holder.binding.imageViewItemPostDetailVideoAndGifPreview)
            } else {
                imageRequestBuilder
                    .centerInside()
                    .downsample(
                        mSaveMemoryCenterInsideDownsampleStrategy,
                    ).into(holder.binding.imageViewItemPostDetailVideoAndGifPreview)
            }
        } else if (holder is PostDetailLinkViewHolder) {
            holder.binding.progressBarItemPostDetailLink.visibility = View.VISIBLE
            val imageRequestBuilder =
                mGlide
                    .load(preview.previewUrl)
                    .listener(
                        object : RequestListener<Drawable> {
                            override fun onLoadFailed(
                                e: GlideException?,
                                model: Any?,
                                target: Target<Drawable>,
                                isFirstResource: Boolean,
                            ): Boolean {
                                holder.binding.progressBarItemPostDetailLink.visibility = View.GONE
                                holder.binding.loadImageErrorTextViewItemPostDetailLink.visibility = View.VISIBLE
                                holder.binding.loadImageErrorTextViewItemPostDetailLink.setOnClickListener retry@{ _ ->
                                    if (holder.bindingAdapterPosition == RecyclerView.NO_POSITION || mPost !== currentPost) return@retry
                                    holder.binding.progressBarItemPostDetailLink.visibility = View.VISIBLE
                                    holder.binding.loadImageErrorTextViewItemPostDetailLink.visibility = View.GONE
                                    loadImage(holder, preview)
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
                                holder.binding.loadWrapperItemPostDetailLink.visibility = View.GONE
                                // Re-correct the reserved aspect ratio from the actual drawable: the preview
                                // metadata ratio can differ from the bitmap Reddit actually serves, which would
                                // otherwise letterbox the image with black against the card background.
                                if (resource.intrinsicWidth > 0 && resource.intrinsicHeight > 0) {
                                    holder.binding.imageViewItemPostDetailLink.setRatio(
                                        resource.intrinsicHeight.toFloat() / resource.intrinsicWidth,
                                    )
                                }
                                return false
                            }
                        },
                    )

            if ((currentPost.isNSFW && mNeedBlurNsfw && !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())) ||
                (currentPost.isSpoiler && mNeedBlurSpoiler)
            ) {
                imageRequestBuilder
                    .apply(RequestOptions.bitmapTransform(BlurTransformation(50, 10)))
                    .into(holder.binding.imageViewItemPostDetailLink)
            } else {
                imageRequestBuilder
                    .centerInside()
                    .downsample(
                        mSaveMemoryCenterInsideDownsampleStrategy,
                    ).into(holder.binding.imageViewItemPostDetailLink)
            }
        }
    }

    fun updatePost(post: Post) {
        // The fragment calls this on every emission of the view model's data state, including the
        // ones that only moved the comment list -- collapsing a comment, a reply landing. Those
        // carry the very Post instance the row is already showing, and rebinding for one restarts
        // the video on it (issue #423). A replacement instance with the same ID must still bind.
        if (mPost === post) {
            return
        }
        val hadPost = mPost != null
        mPost = post
        mCommentFaces.prefetch(post.subredditName)
        if (hadPost) {
            // The one row changes in place, so it keeps the ExoPlayer attached to it: see
            // RebindInPlaceItemAnimator. notifyDataSetChanged() would mark the holder invalid,
            // which recycles the view and releases the player with it.
            notifyItemChanged(0, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE)
        } else {
            // getItemCount() was 0 until now, so the row is appearing rather than changing.
            notifyItemInserted(0)
        }
        mImageAndGifEntry.setBlurImage(
            (
                post.isNSFW && mNeedBlurNsfw &&
                    !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())
            ) ||
                (post.isSpoiler && mNeedBlurSpoiler),
        )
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

    fun setAutoplay(autoplay: Boolean): Boolean {
        if (mAutoplay != autoplay) {
            mAutoplay = autoplay
            return true
        }

        return false
    }

    fun setDataSavingMode(dataSavingMode: Boolean): Boolean {
        if (mDataSavingMode != dataSavingMode) {
            mDataSavingMode = dataSavingMode
            mEmotePlugin.setDataSavingMode(dataSavingMode)
            mImageAndGifEntry.setDataSavingMode(dataSavingMode)
            mCommentFaces.setDataSavingMode(dataSavingMode)

            return true
        }

        return false
    }

    /** Rebinds the post body if it may hold a face from `subreddit`, whose stylesheet just arrived. */
    private fun onCommentFacesLoaded(subreddit: String) {
        val currentPost = mPost
        if (currentPost != null && itemCount > 0 && subreddit.equals(currentPost.subredditName, ignoreCase = true) &&
            CommentFaces.mayContainFace(currentPost.selfText)
        ) {
            notifyItemChanged(0, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE)
        }
    }

    fun setAutoplayCommentGif(autoplayCommentGif: Boolean) {
        mImageAndGifEntry.setAutoplayCommentGif(autoplayCommentGif)
        mEmotePlugin.setAutoplayCommentGif(autoplayCommentGif)
    }

    fun addOneComment() {
        val currentPost = mPost
        if (currentPost != null) {
            currentPost.nComments = currentPost.nComments + 1
            notifyItemChanged(0)
        }
    }

    private fun applyTypeColor(
        typeTextView: CustomTextView,
        postType: Int,
    ) {
        val color: Int
        when (postType) {
            Post.VIDEO_TYPE -> {
                color = mVideoTypeBackgroundColor
            }

            Post.GIF_TYPE -> {
                color = mGifTypeBackgroundColor
            }

            Post.IMAGE_TYPE -> {
                color = mImageTypeBackgroundColor
            }

            Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> {
                color = mLinkTypeBackgroundColor
            }

            Post.GALLERY_TYPE -> {
                color = mGalleryTypeBackgroundColor
            }

            Post.TEXT_TYPE -> {
                color = mTextTypeBackgroundColor
            }

            else -> {
                color = mTextTypeBackgroundColor
            }
        }
        typeTextView.setBackgroundColor(color)
        typeTextView.setBorderColor(color)
    }

    /**
     * The image the carousel should be on, from the fragment that owns it.
     *
     * Not from the post: this screen's post object is replaced on every update, so reading it there
     * would put the carousel back to image one the first time the user voted.
     */
    private fun currentGalleryPage(): Int = mFragment.currentGalleryPage

    /**
     * Whether the carousel is drawing the single placeholder tile an image-host album is seeded
     * with, rather than the album itself.
     *
     * A one-tile carousel reports settling on tile zero as soon as it is laid out, and that is not
     * the user moving it. Taken as one it overwrites the page they were actually on -- which is
     * every time the post object is replaced, because the replacement is a fresh parse that has not
     * read the album page.
     */
    private fun showingSeededAlbum(): Boolean {
        val post = mPost
        return post != null && post.isImageHostAlbum && !post.isImageHostGalleryResolved
    }

    /**
     * Fills a seeded image-host album in with its real images, the post-detail half of what the feed
     * card does; see `PostRecyclerViewAdapter.resolveImageHostGallery`.
     *
     * There is one post on this screen and it lives as long as the screen does, so there is no
     * holder to recycle and no request to cancel -- the flag on the post is what stops it scraping
     * twice, and the shared cache means arriving here from the feed costs nothing at all.
     */
    private fun resolveImageHostGallery(holder: PostDetailGalleryViewHolder) {
        val post = mPost
        if (post == null || post.isImageHostGalleryResolved) {
            return
        }
        val imageHost = post.imageHost
        val pageUrl = post.url
        if (imageHost == null || pageUrl == null) {
            return
        }

        FetchImageHostMedia.fetchAlbumInRecyclerViewAdapter(
            mExecutor,
            mainHandler,
            mImageHostOkHttpClient,
            imageHost,
            pageUrl,
            FetchImageHostMedia.Cancellable(),
            { media ->
                post.setResolvedImageHostGallery(
                    FetchImageHostMedia.toGallery(media, post.subredditName, post.id),
                )
                if (mPost === post) {
                    // The grid was given its columns for the single cover tile it was seeded with.
                    applyGalleryGridSpan(holder, post.gallery.size)
                    holder.adapter.setGalleryImages(post.gallery)
                    // The remembered page, not page one: the seeded card held a single tile, so
                    // resolving it would otherwise snap a resumed album back to its cover.
                    val size = post.gallery.size
                    val page = Math.max(0, Math.min(currentGalleryPage(), size - 1))
                    holder.binding.imageIndexTextViewItemPostDetailGallery.setText(
                        mActivity.getString(R.string.image_index_in_gallery, page + 1, size),
                    )
                    // Not under a finger: the album landing while the user is already swiping
                    // the cover must not pull the carousel back.
                    if (page > 0 && !mShowGalleryMediaAsGrid &&
                        holder.binding.galleryRecyclerViewItemPostDetailGallery.scrollState
                        == RecyclerView.SCROLL_STATE_IDLE
                    ) {
                        holder.binding.galleryRecyclerViewItemPostDetailGallery.scrollToPosition(page)
                    }
                }
            },
        )
    }

    /**
     * Gives the header's gallery grid its columns for `gallerySize` images (GalleryGridCell),
     * the item decoration agreeing; nothing for the pager. On every bind, and again when an
     * image-host album arrives after the header was bound with its cover.
     */
    private fun applyGalleryGridSpan(
        holder: PostDetailGalleryViewHolder,
        gallerySize: Int,
    ) {
        val galleryList = holder.binding.galleryRecyclerViewItemPostDetailGallery
        val layoutManager = galleryList.layoutManager as? GridLayoutManager ?: return
        val spanCount = GalleryGridCell.spanCount(gallerySize)
        layoutManager.spanCount = spanCount
        if (galleryList.itemDecorationCount > 0) {
            val itemDecoration = galleryList.getItemDecorationAt(0)
            if (itemDecoration is PostGalleryGridLayoutItemDecoration) {
                itemDecoration.spanCount = spanCount
            }
        }
    }

    fun provideItemWidth(width: Int) {
        itemWidth = width
    }

    private fun openMedia(post: Post?) {
        openMedia(post, 0)
    }

    private fun openMedia(
        post: Post?,
        galleryItemIndex: Int,
    ) {
        openMedia(post, galleryItemIndex, -1)
    }

    private fun openMedia(
        post: Post?,
        videoProgress: Long,
    ) {
        openMedia(post, 0, videoProgress)
    }

    private fun openMedia(
        post: Post?,
        galleryItemIndex: Int,
        videoProgress: Long,
    ) {
        if (post == null || mActivity.isDestroyed || mActivity.isFinishing) return
        if ((post.postType == Post.LINK_TYPE || post.postType == Post.NO_PREVIEW_LINK_TYPE) && post.url == null) return
        if (canStartActivity) {
            canStartActivity = false
            if (post.postType == Post.VIDEO_TYPE) {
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
                val intent = Intent(mActivity, LinkResolverActivity::class.java)
                val uri = post.url?.let(Uri::parse) ?: return
                intent.setData(uri)
                intent.putExtra(LinkResolverActivity.EXTRA_IS_NSFW, post.isNSFW)
                intent.putExtra(LinkResolverActivity.EXTRA_SUBREDDIT_NAME, post.subredditName)
                intent.putExtra(LinkResolverActivity.EXTRA_POST_TITLE_KEY, post.title)
                mActivity.startActivity(intent)
            } else if (post.postType == Post.GALLERY_TYPE) {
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
            }
        }
    }

    /**
     * Rebinds the one row when the post's author is `username`, whose tag has just changed,
     * or when `username` is null and every tag went. A rebind reloads the header's avatar
     * and flair, so another user's tag changing is not a reason for one.
     */
    fun notifyUserTagChanged(username: String?) {
        val currentPost = mPost
        // No post yet means no row to rebind; the bind that comes with the post reads the tag.
        if (currentPost == null) {
            return
        }
        if (username == null || username.equals(currentPost.author, ignoreCase = true)) {
            // In place, so a tag changing does not restart the video on the row. See updatePost.
            notifyItemChanged(0, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE)
        }
    }

    /**
     * Takes the new list of followed, saved and favourited users, and rebinds the header only when
     * this post's author is one of the users that moved between them.
     */
    fun setUserMarks(userMarks: UserMarks) {
        val currentPost = mPost
        val changes = userMarks.changedFrom(mUserMarks)
        mUserMarks = userMarks
        if (currentPost != null && changes.affects(currentPost.author)) {
            // In place, so a mark changing does not restart the video on the row. See updatePost.
            notifyItemChanged(0, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE)
        }
    }

    /**
     * Puts the row's conditional decoration back to bare, so a bind only has to say what this post
     * does carry.
     *
     * <p>Runs at the top of every bind as well as on a recycle. A rebind in place -- which is how
     * the post's own state reaches the row, see [updatePost] -- never passes through the
     * pool, so anything left standing from the previous state would stay on the row: the filled
     * arrow of a vote that has since been switched, a lock or spoiler chip a moderator has just
     * taken off, the body of a self post whose text was removed.
     */
    private fun resetRowDecoration(holder: PostDetailBaseViewHolder) {
        holder.userTextView.setTextColor(mUsernameColor)
        holder.userTextView.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null)
        holder.upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
        holder.upvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
        holder.scoreTextView.setTextColor(mPostIconAndInfoColor)
        holder.downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
        holder.downvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
        holder.flairTextView.visibility = View.GONE
        holder.recoveredTextView.visibility = View.GONE
        holder.lockedImageView.visibility = View.GONE
        holder.spoilerTextView.visibility = View.GONE
        holder.nsfwTextView.visibility = View.GONE
        holder.contentMarkdownView.visibility = View.GONE
        holder.archivedImageView.visibility = View.GONE
        holder.crosspostImageView.visibility = View.GONE
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is PostDetailBaseViewHolder) {
            resetRowDecoration(holder)

            if (holder is PostDetailBaseVideoAutoplayViewHolder) {
                holder.fetchRedgifsOrStreamableVideoCall?.cancel()
                holder.fetchRedgifsOrStreamableVideoCall = null
                // Deliberately not cancelled here. This adapter holds one row for one post, and
                // loading a post detail rebinds it two or three times in a few hundred
                // milliseconds -- each clip URL that resolves notifies the row again, which
                // recycles the holder and binds it straight back. Cancelling on recycle killed
                // each resolve a few milliseconds after it started, so no fetch ever finished and
                // the clip sat on its preview image forever. A recycle here means "rebinding the
                // same post" (updatePost is exempt: it rebinds in place and never reaches this),
                // not "the reader scrolled away", which is what the feed's cancellation is for.
                // The repeat
                // binds are cheap because FetchShortClipVideo caches by host and clip id, and a
                // result that arrives for a superseded post is dropped by the identity guard.
                holder.errorLoadingRedgifsImageView.visibility = View.GONE
                holder.videoQualityButton.visibility = View.GONE
                holder.muteButton.visibility = View.GONE
                if (!holder.isManuallyPaused) {
                    holder.resetVolume()
                }
                mGlide.clear(holder.previewImageView)
                holder.previewImageView.visibility = View.GONE
                holder.setDefaultResolutionAlready = false
            } else if (holder is PostDetailVideoAndGifPreviewHolder) {
                mGlide.clear(holder.binding.imageViewItemPostDetailVideoAndGifPreview)
            } else if (holder is PostDetailImageAndGifAutoplayViewHolder) {
                mGlide.clear(holder.binding.imageViewItemPostDetailImageAndGifAutoplay)
            } else if (holder is PostDetailLinkViewHolder) {
                mGlide.clear(holder.binding.imageViewItemPostDetailLink)
            } else if (holder is PostDetailGalleryViewHolder) {
                holder.binding.galleryFrameLayoutItemPostDetailGallery.visibility = View.GONE
                holder.binding.noPreviewPostTypeImageViewItemPostDetailGallery.visibility = View.GONE
            }
        }
    }

    override fun getItemCount(): Int = if (mPost == null) 0 else 1

    override fun getKeyForOrder(order: Int): Any? = mPost

    override fun getOrderForKey(key: Any): Int? = 0

    fun setCanPlayVideo(canPlayVideo: Boolean) {
        this.canPlayVideo = canPlayVideo
    }

    fun interface PostDetailRecyclerViewAdapterCallback {
        fun updatePost(post: Post)
    }

    open inner class PostDetailBaseViewHolder(
        itemView: View,
        val iconGifImageView: AspectRatioGifImageView,
        val subredditTextView: TextView,
        val userTextView: TextView,
        val authorFlairTextView: TextView,
        val postTimeTextView: TextView,
        val titleTextView: TextView,
        val typeTextView: CustomTextView,
        val crosspostImageView: ImageView,
        val archivedImageView: ImageView,
        val lockedImageView: ImageView,
        val nsfwTextView: CustomTextView,
        val spoilerTextView: CustomTextView,
        val flairTextView: CustomTextView,
        val recoveredTextView: CustomTextView,
        val upvoteRatioTextView: TextView,
        val contentMarkdownView: RecyclerView,
        val bottomConstraintLayout: ConstraintLayout,
        val upvoteButton: MaterialButton,
        val scoreTextView: TextView,
        val downvoteButton: MaterialButton,
        val commentsCountButton: MaterialButton,
        val saveButton: MaterialButton,
        val shareButton: MaterialButton,
    ) : RecyclerView.ViewHolder(itemView) {
        init {
            itemView.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                val currentPost = mPost ?: return@click false
                val postOptionsBottomSheetFragment: PostOptionsBottomSheetFragment
                if (currentPost.postType == Post.GALLERY_TYPE && this is PostDetailGalleryViewHolder) {
                    val layoutManager = this.binding.galleryRecyclerViewItemPostDetailGallery.layoutManager
                    if (layoutManager is LinearLayoutManagerBugFixed) {
                        postOptionsBottomSheetFragment =
                            PostOptionsBottomSheetFragment.newInstance(
                                currentPost,
                                mFragment.postListPosition,
                                layoutManager.findFirstVisibleItemPosition(),
                                false,
                            )
                    } else {
                        postOptionsBottomSheetFragment =
                            PostOptionsBottomSheetFragment.newInstance(currentPost, mFragment.postListPosition, false)
                    }
                } else {
                    postOptionsBottomSheetFragment =
                        PostOptionsBottomSheetFragment.newInstance(currentPost, mFragment.postListPosition, false)
                }
                postOptionsBottomSheetFragment.show(mFragment.childFragmentManager, postOptionsBottomSheetFragment.tag)
                return@click true
            }

            iconGifImageView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                subredditTextView.performClick()
            }

            subredditTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click
                val intent: Intent
                intent = Intent(mActivity, ViewSubredditDetailActivity::class.java)
                intent.putExtra(
                    ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY,
                    currentPost.subredditName,
                )
                mActivity.startActivity(intent)
            }

            userTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost
                if (currentPost == null || currentPost.isAuthorDeleted) {
                    return@click
                }
                val intent = Intent(mActivity, ViewUserDetailActivity::class.java)
                intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, currentPost.author)
                mActivity.startActivity(intent)
            }

            authorFlairTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                userTextView.performClick()
            }

            postTimeTextView.setOnClickListener click@{ view ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost
                if (currentPost == null || !currentPost.isEdited) {
                    return@click
                }
                Toast
                    .makeText(
                        view.context,
                        view.context.getString(
                            R.string.edited_time,
                            if (mShowElapsedTime) {
                                Utils.getElapsedTime(
                                    mActivity,
                                    currentPost.editedTimeMillis,
                                )
                            } else {
                                Utils.getFormattedTime(mLocale, currentPost.editedTimeMillis, mTimeFormatPattern)
                            },
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
            }
            // A clickable child consumes the touch, so without this the timestamp would swallow the
            // long press that opens the post options sheet -- on every post, edited or not, since
            // the listener above is attached once at construction.
            postTimeTextView.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                itemView.performLongClick()
            }

            crosspostImageView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click
                val crosspostIntent = Intent(mActivity, ViewPostDetailActivity::class.java)
                crosspostIntent.putExtra(ViewPostDetailActivity.EXTRA_POST_ID, currentPost.crosspostParentId)
                mActivity.startActivity(crosspostIntent)
            }

            if (!mHidePostType) {
                typeTextView.setOnClickListener click@{ _ ->
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                    val currentPost = mPost ?: return@click
                    val intent = Intent(mActivity, FilteredPostsActivity::class.java)
                    intent.putExtra(FilteredPostsActivity.EXTRA_NAME, currentPost.subredditNamePrefixed.substring(2))
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.SUBREDDIT)
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE_FILTER, currentPost.postType)
                    mActivity.startActivity(intent)
                }
            } else {
                typeTextView.visibility = View.GONE
            }

            if (!mHidePostFlair) {
                flairTextView.setOnClickListener click@{ _ ->
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                    val currentPost = mPost ?: return@click
                    val intent = Intent(mActivity, FilteredPostsActivity::class.java)
                    intent.putExtra(FilteredPostsActivity.EXTRA_NAME, currentPost.subredditNamePrefixed.substring(2))
                    intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.SUBREDDIT)
                    intent.putExtra(FilteredPostsActivity.EXTRA_CONTAIN_FLAIR, currentPost.flair)
                    mActivity.startActivity(intent)
                }
            } else {
                flairTextView.visibility = View.GONE
            }

            nsfwTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click
                val intent = Intent(mActivity, FilteredPostsActivity::class.java)
                intent.putExtra(FilteredPostsActivity.EXTRA_NAME, currentPost.subredditNamePrefixed.substring(2))
                intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE, PostType.SUBREDDIT)
                intent.putExtra(FilteredPostsActivity.EXTRA_POST_TYPE_FILTER, Post.NSFW_TYPE)
                mActivity.startActivity(intent)
            }

            contentMarkdownView.setLayoutManager(
                SwipeLockLinearLayoutManager(
                    mActivity,
                    object : SwipeLockInterface {
                        override fun lockSwipe() {
                            mActivity.lockSwipeRightToGoBack()
                        }

                        override fun unlockSwipe() {
                            mActivity.unlockSwipeRightToGoBack()
                        }
                    },
                ),
            )

            mMarkwonAdapter.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                val currentPost = mPost ?: return@click false
                CopyTextBottomSheetFragment.show(
                    mFragment.childFragmentManager,
                    currentPost.selfTextPlain,
                    currentPost.selfText,
                )
                return@click true
            }

            upvoteButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click

                if (!Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                    if (currentPost.isArchived) {
                        Toast.makeText(mActivity, R.string.archived_post_vote_unavailable, Toast.LENGTH_SHORT).show()
                        return@click
                    }
                }

                val previousUpvoteButtonIconTint = upvoteButton.iconTint
                val previousDownvoteButtonIconTint = downvoteButton.iconTint
                val previousScoreTextViewColor = scoreTextView.currentTextColor
                val previousUpvoteButtonDrawable = upvoteButton.icon
                val previousDownvoteButtonDrawable = downvoteButton.icon

                val previousVoteType = currentPost.voteType
                val newVoteType: String

                downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                downvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)

                if (previousVoteType != 1) {
                    // Not upvoted before
                    currentPost.voteType = 1
                    newVoteType = APIUtils.DIR_UPVOTE
                    upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                    upvoteButton.iconTint = ColorStateList.valueOf(mUpvotedColor)
                    scoreTextView.setTextColor(mUpvotedColor)
                } else {
                    // Upvoted before
                    currentPost.voteType = 0
                    newVoteType = APIUtils.DIR_UNVOTE
                    upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                    upvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
                    scoreTextView.setTextColor(mPostIconAndInfoColor)
                }

                if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                    if (previousVoteType == 1) {
                        ReadPostModification.deleteReadPost(
                            mRedditDataRoomDatabase,
                            mExecutor,
                            mActivity.accountName,
                            currentPost.id,
                            ReadPostType.ANONYMOUS_UPVOTED_POSTS,
                        )
                    } else {
                        ReadPostModification.insertReadPost(
                            mRedditDataRoomDatabase,
                            mExecutor,
                            mActivity.accountName,
                            currentPost.id,
                            ReadPostType.ANONYMOUS_UPVOTED_POSTS,
                            ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences),
                        )
                    }
                    mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                    return@click
                } else {
                    if (!mHideTheNumberOfVotes) {
                        scoreTextView.setText(
                            Utils.getNVotes(
                                mShowAbsoluteNumberOfVotes,
                                currentPost.score + currentPost.voteType,
                            ),
                        )
                    }
                }

                VoteThing.voteThing(
                    mActivity,
                    mOauthRetrofit,
                    mAccessToken,
                    object : VoteThing.VoteThingWithoutPositionListener {
                        override fun onVoteThingSuccess() {
                            val currentPost = mPost ?: return
                            if (newVoteType == APIUtils.DIR_UPVOTE) {
                                currentPost.voteType = 1
                                upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                                upvoteButton.iconTint = ColorStateList.valueOf(mUpvotedColor)
                                scoreTextView.setTextColor(mUpvotedColor)
                            } else {
                                currentPost.voteType = 0
                                upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                                upvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
                                scoreTextView.setTextColor(mPostIconAndInfoColor)
                            }

                            downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                            downvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
                            if (!mHideTheNumberOfVotes) {
                                scoreTextView.setText(
                                    Utils.getNVotes(
                                        mShowAbsoluteNumberOfVotes,
                                        currentPost.score + currentPost.voteType,
                                    ),
                                )
                            }

                            mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                        }

                        override fun onVoteThingFail() {
                            val currentPost = mPost ?: return
                            Toast.makeText(mActivity, R.string.vote_failed, Toast.LENGTH_SHORT).show()
                            currentPost.voteType = previousVoteType
                            if (!mHideTheNumberOfVotes) {
                                scoreTextView.setText(
                                    Utils.getNVotes(
                                        mShowAbsoluteNumberOfVotes,
                                        currentPost.score + previousVoteType,
                                    ),
                                )
                            }
                            upvoteButton.setIcon(previousUpvoteButtonDrawable)
                            upvoteButton.setIconTint(previousUpvoteButtonIconTint)
                            scoreTextView.setTextColor(previousScoreTextViewColor)
                            downvoteButton.setIcon(previousDownvoteButtonDrawable)
                            downvoteButton.setIconTint(previousDownvoteButtonIconTint)

                            mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                        }
                    },
                    currentPost.fullName,
                    newVoteType,
                )
            }

            scoreTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                upvoteButton.performClick()
            }

            downvoteButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click

                if (!Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                    if (currentPost.isArchived) {
                        Toast.makeText(mActivity, R.string.archived_post_vote_unavailable, Toast.LENGTH_SHORT).show()
                        return@click
                    }
                }

                val previousUpvoteButtonIconTint = upvoteButton.iconTint
                val previousDownvoteButtonIconTint = downvoteButton.iconTint
                val previousScoreTextViewColor = scoreTextView.currentTextColor
                val previousUpvoteButtonDrawable = upvoteButton.icon
                val previousDownvoteButtonDrawable = downvoteButton.icon

                val previousVoteType = currentPost.voteType
                val newVoteType: String

                upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                upvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)

                if (previousVoteType != -1) {
                    // Not downvoted before
                    currentPost.voteType = -1
                    newVoteType = APIUtils.DIR_DOWNVOTE
                    downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                    downvoteButton.iconTint = ColorStateList.valueOf(mDownvotedColor)
                    scoreTextView.setTextColor(mDownvotedColor)
                } else {
                    // Downvoted before
                    currentPost.voteType = 0
                    newVoteType = APIUtils.DIR_UNVOTE
                    downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                    downvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
                    scoreTextView.setTextColor(mPostIconAndInfoColor)
                }

                if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                    if (previousVoteType == -1) {
                        ReadPostModification.deleteReadPost(
                            mRedditDataRoomDatabase,
                            mExecutor,
                            mActivity.accountName,
                            currentPost.id,
                            ReadPostType.ANONYMOUS_DOWNVOTED_POSTS,
                        )
                    } else {
                        ReadPostModification.insertReadPost(
                            mRedditDataRoomDatabase,
                            mExecutor,
                            mActivity.accountName,
                            currentPost.id,
                            ReadPostType.ANONYMOUS_DOWNVOTED_POSTS,
                            ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences),
                        )
                    }
                    mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                    return@click
                } else {
                    if (!mHideTheNumberOfVotes) {
                        scoreTextView.setText(
                            Utils.getNVotes(
                                mShowAbsoluteNumberOfVotes,
                                currentPost.score + currentPost.voteType,
                            ),
                        )
                    }
                }

                VoteThing.voteThing(
                    mActivity,
                    mOauthRetrofit,
                    mAccessToken,
                    object : VoteThing.VoteThingWithoutPositionListener {
                        override fun onVoteThingSuccess() {
                            val currentPost = mPost ?: return
                            if (newVoteType == APIUtils.DIR_DOWNVOTE) {
                                currentPost.voteType = -1
                                downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                                downvoteButton.iconTint = ColorStateList.valueOf(mDownvotedColor)
                                scoreTextView.setTextColor(mDownvotedColor)
                            } else {
                                currentPost.voteType = 0
                                downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                                downvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
                                scoreTextView.setTextColor(mPostIconAndInfoColor)
                            }

                            upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                            upvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
                            if (!mHideTheNumberOfVotes) {
                                scoreTextView.setText(
                                    Utils.getNVotes(
                                        mShowAbsoluteNumberOfVotes,
                                        currentPost.score + currentPost.voteType,
                                    ),
                                )
                            }

                            mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                        }

                        override fun onVoteThingFail() {
                            val currentPost = mPost ?: return
                            Toast.makeText(mActivity, R.string.vote_failed, Toast.LENGTH_SHORT).show()
                            currentPost.voteType = previousVoteType
                            if (!mHideTheNumberOfVotes) {
                                scoreTextView.setText(
                                    Utils.getNVotes(
                                        mShowAbsoluteNumberOfVotes,
                                        currentPost.score + previousVoteType,
                                    ),
                                )
                            }
                            upvoteButton.setIcon(previousUpvoteButtonDrawable)
                            upvoteButton.setIconTint(previousUpvoteButtonIconTint)
                            scoreTextView.setTextColor(previousScoreTextViewColor)
                            downvoteButton.setIcon(previousDownvoteButtonDrawable)
                            downvoteButton.setIconTint(previousDownvoteButtonIconTint)

                            mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                        }
                    },
                    currentPost.fullName,
                    newVoteType,
                )
            }

            if (!mHideTheNumberOfComments) {
                this.commentsCountButton.setOnClickListener click@{ _ ->
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                    val currentPost = mPost ?: return@click

                    if (currentPost.isArchived) {
                        Toast.makeText(mActivity, R.string.archived_post_comment_unavailable, Toast.LENGTH_SHORT).show()
                        return@click
                    }

                    if (currentPost.isLocked) {
                        Toast.makeText(mActivity, R.string.locked_post_comment_unavailable, Toast.LENGTH_SHORT).show()
                        return@click
                    }

                    if (mAccountName.equals(Account.ANONYMOUS_ACCOUNT)) {
                        Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show()
                        return@click
                    }

                    val intent = Intent(mActivity, CommentActivity::class.java)
                    intent.putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, currentPost.fullName)
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_AUTHOR_KEY, currentPost.author)
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_TITLE_KEY, currentPost.title)
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, currentPost.selfText)
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_KEY, currentPost.selfTextPlain)
                    intent.putExtra(CommentActivity.EXTRA_SUBREDDIT_NAME_KEY, currentPost.subredditName)
                    intent.putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, false)
                    intent.putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, 0)
                    mActivity.startActivityForResult(intent, CommentActivity.WRITE_COMMENT_REQUEST_CODE)
                }
            } else {
                this.commentsCountButton.visibility = View.GONE
            }

            this.saveButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click

                if (currentPost.isSaved) {
                    this.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
                    if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                        ReadPostModification.deleteReadPost(
                            mRedditDataRoomDatabase,
                            mExecutor,
                            mActivity.accountName,
                            currentPost.id,
                            ReadPostType.ANONYMOUS_SAVED_POSTS,
                        )
                        currentPost.isSaved = false
                        Toast.makeText(mActivity, R.string.post_unsaved_success, Toast.LENGTH_SHORT).show()
                        mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                    } else {
                        SaveThing.unsaveThing(
                            mOauthRetrofit,
                            mAccessToken,
                            currentPost.fullName,
                            object : SaveThing.SaveThingListener {
                                override fun success() {
                                    val currentPost = mPost ?: return
                                    currentPost.isSaved = false
                                    LocalSaved.onUnsaved(
                                        mRedditDataRoomDatabase,
                                        mExecutor,
                                        mAccountName,
                                        currentPost.fullName,
                                    )
                                    SavedPostCacheNotifier.onSavedPostChanged()
                                    this@PostDetailBaseViewHolder.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
                                    Toast.makeText(mActivity, R.string.post_unsaved_success, Toast.LENGTH_SHORT).show()
                                    mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                                }

                                override fun failed() {
                                    val currentPost = mPost ?: return
                                    currentPost.isSaved = true
                                    this@PostDetailBaseViewHolder.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
                                    Toast.makeText(mActivity, R.string.post_unsaved_failed, Toast.LENGTH_SHORT).show()
                                    mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                                }
                            },
                        )
                    }
                } else {
                    this.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
                    if (Account.ANONYMOUS_ACCOUNT.equals(mAccountName)) {
                        ReadPostModification.insertReadPost(
                            mRedditDataRoomDatabase,
                            mExecutor,
                            mActivity.accountName,
                            currentPost.id,
                            ReadPostType.ANONYMOUS_SAVED_POSTS,
                            ReadPostsUtils.GetReadPostsLimit(mActivity.accountName, mPostHistorySharedPreferences),
                        )
                        currentPost.isSaved = true
                        Toast.makeText(mActivity, R.string.post_saved_success, Toast.LENGTH_SHORT).show()
                        mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                    } else {
                        SaveThing.saveThing(
                            mOauthRetrofit,
                            mAccessToken,
                            currentPost.fullName,
                            object : SaveThing.SaveThingListener {
                                override fun success() {
                                    val currentPost = mPost ?: return
                                    currentPost.isSaved = true
                                    LocalSaved.onSaved(
                                        mRedditDataRoomDatabase,
                                        mExecutor,
                                        mOauthRetrofit,
                                        mAccessToken,
                                        mAccountName,
                                        currentPost.fullName,
                                    )
                                    SavedPostCacheNotifier.onSavedPostChanged()
                                    this@PostDetailBaseViewHolder.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
                                    Toast.makeText(mActivity, R.string.post_saved_success, Toast.LENGTH_SHORT).show()
                                    mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                                }

                                override fun failed() {
                                    val currentPost = mPost ?: return
                                    currentPost.isSaved = false
                                    this@PostDetailBaseViewHolder.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
                                    Toast.makeText(mActivity, R.string.post_saved_failed, Toast.LENGTH_SHORT).show()
                                    mPostDetailRecyclerViewAdapterCallback.updatePost(currentPost)
                                }
                            },
                        )
                    }
                }
            }

            this.shareButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click

                val bundle = Bundle()
                bundle.putString(ShareBottomSheetFragment.EXTRA_POST_LINK, currentPost.permalink)
                if (currentPost.postType != Post.TEXT_TYPE) {
                    bundle.putInt(ShareBottomSheetFragment.EXTRA_MEDIA_TYPE, currentPost.postType)
                    when (currentPost.postType) {
                        Post.IMAGE_TYPE, Post.GIF_TYPE, Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> {
                            bundle.putString(ShareBottomSheetFragment.EXTRA_MEDIA_LINK, currentPost.url)
                        }

                        Post.VIDEO_TYPE -> {
                            bundle.putString(ShareBottomSheetFragment.EXTRA_MEDIA_LINK, currentPost.videoDownloadUrl)
                        }
                    }
                }
                bundle.putParcelable(ShareBottomSheetFragment.EXTRA_POST, currentPost)
                if (mCommentsSupplier != null) {
                    val comments = mCommentsSupplier?.get()
                    if (!comments.isNullOrEmpty()) {
                        val topComments = ArrayList(comments.subList(0, Math.min(10, comments.size)))
                        bundle.putParcelableArrayList(ShareBottomSheetFragment.EXTRA_COMMENTS, topComments)
                    }
                }
                val shareBottomSheetFragment = ShareBottomSheetFragment()
                shareBottomSheetFragment.arguments = bundle
                shareBottomSheetFragment.show(mFragment.childFragmentManager, shareBottomSheetFragment.tag)
            }

            this.shareButton.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                val currentPost = mPost ?: return@click false

                mActivity.copyLink(currentPost.permalink)
                return@click true
            }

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

            if (mActivity.typeface != null) {
                subredditTextView.typeface = mActivity.typeface
                userTextView.typeface = mActivity.typeface
                authorFlairTextView.typeface = mActivity.typeface
                postTimeTextView.typeface = mActivity.typeface
                typeTextView.typeface = mActivity.typeface
                spoilerTextView.typeface = mActivity.typeface
                nsfwTextView.typeface = mActivity.typeface
                flairTextView.typeface = mActivity.typeface
                upvoteRatioTextView.typeface = mActivity.typeface
                upvoteButton.typeface = mActivity.typeface
                commentsCountButton.typeface = mActivity.typeface
            }
            if (mActivity.titleTypeface != null) {
                titleTextView.typeface = mActivity.typeface
            }
            itemView.setBackgroundColor(mCardViewColor)
            subredditTextView.setTextColor(mSubredditColor)
            userTextView.setTextColor(mUsernameColor)
            authorFlairTextView.setTextColor(mAuthorFlairTextColor)
            postTimeTextView.setTextColor(mSecondaryTextColor)
            titleTextView.setTextColor(mPostTitleColor)
            typeTextView.setTextColor(mPostTypeTextColor)
            spoilerTextView.setBackgroundColor(mSpoilerBackgroundColor)
            spoilerTextView.setBorderColor(mSpoilerBackgroundColor)
            spoilerTextView.setTextColor(mSpoilerTextColor)
            nsfwTextView.setBackgroundColor(mNSFWBackgroundColor)
            nsfwTextView.setBorderColor(mNSFWBackgroundColor)
            nsfwTextView.setTextColor(mNSFWTextColor)
            flairTextView.setBackgroundColor(mFlairBackgroundColor)
            flairTextView.setBorderColor(mFlairBackgroundColor)
            flairTextView.setTextColor(mFlairTextColor)
            recoveredTextView.setBackgroundColor(mRecoveredBackgroundColor)
            recoveredTextView.setBorderColor(mRecoveredBackgroundColor)
            recoveredTextView.setTextColor(mRecoveredTextColor)
            archivedImageView.setColorFilter(mArchivedTintColor, PorterDuff.Mode.SRC_IN)
            lockedImageView.setColorFilter(mLockedTintColor, PorterDuff.Mode.SRC_IN)
            crosspostImageView.setColorFilter(mCrosspostTintColor, PorterDuff.Mode.SRC_IN)
            val upvoteRatioDrawable = Utils.getTintedDrawable(mActivity, R.drawable.ic_upvote_ratio_18dp, mUpvoteRatioTintColor)
            upvoteRatioTextView.setCompoundDrawablesWithIntrinsicBounds(upvoteRatioDrawable, null, null, null)
            upvoteRatioTextView.setTextColor(mSecondaryTextColor)
            upvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
            scoreTextView.setTextColor(mPostIconAndInfoColor)
            downvoteButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
            commentsCountButton.setTextColor(mPostIconAndInfoColor)
            commentsCountButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
            saveButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
            shareButton.iconTint = ColorStateList.valueOf(mPostIconAndInfoColor)
        }
    }

    open inner class PostDetailBaseVideoAutoplayViewHolder(
        itemView: View,
        iconGifImageView: AspectRatioGifImageView,
        subredditTextView: TextView,
        userTextView: TextView,
        authorFlairTextView: TextView,
        postTimeTextView: TextView,
        titleTextView: TextView,
        typeTextView: CustomTextView,
        crosspostImageView: ImageView,
        archivedImageView: ImageView,
        lockedImageView: ImageView,
        nsfwTextView: CustomTextView,
        spoilerTextView: CustomTextView,
        flairTextView: CustomTextView,
        recoveredTextView: CustomTextView,
        upvoteRatioTextView: TextView,
        val aspectRatioFrameLayout: AspectRatioFrameLayout,
        private val videoPlayerView: PlayerView,
        val previewImageView: GifImageView,
        val errorLoadingRedgifsImageView: ImageView,
        val videoQualityButton: ImageView,
        val muteButton: ImageView,
        val fullscreenButton: ImageView,
        val playPauseButton: ImageView,
        val progressBar: DefaultTimeBar,
        contentMarkdownView: RecyclerView,
        bottomConstraintLayout: ConstraintLayout,
        upvoteButton: MaterialButton,
        scoreTextView: TextView,
        downvoteButton: MaterialButton,
        commentsCountButton: MaterialButton,
        saveButton: MaterialButton,
        shareButton: MaterialButton,
    ) : PostDetailBaseViewHolder(
            itemView,
            iconGifImageView,
            subredditTextView,
            userTextView,
            authorFlairTextView,
            postTimeTextView,
            titleTextView,
            typeTextView,
            crosspostImageView,
            archivedImageView,
            lockedImageView,
            nsfwTextView,
            spoilerTextView,
            flairTextView,
            recoveredTextView,
            upvoteRatioTextView,
            contentMarkdownView,
            bottomConstraintLayout,
            upvoteButton,
            scoreTextView,
            downvoteButton,
            commentsCountButton,
            saveButton,
            shareButton,
        ),
        ToroPlayer {
        @JvmField var fetchRedgifsOrStreamableVideoCall: Call<String>? = null
        var container: Container? = null
        var helper: ExoPlayerViewHelper? = null
        private var mediaUri: Uri? = null
        private var volume: Float = 0f
        internal var isManuallyPaused: Boolean = false
        private val playDrawable: Drawable?
        private val pauseDrawable: Drawable?
        internal var setDefaultResolutionAlready: Boolean = false

        /** The post this holder is showing, so a rebind can tell a new clip from the same one. */
        private var boundPostId: String? = null

        /**
         * What the reader chose with the mute button, null until they touch it. Kept for as long as
         * the holder shows this post, so a rebind -- which happens whenever the post's score, save
         * state or author tag moves -- does not put the "Mute autoplaying videos" preference back
         * over their choice. Whether the choice outlives the post is a different question, and the
         * one Settings > Video > "Remember muting option" answers; that is VideoMuteManager's job.
         */
        internal var manuallyMuted: Boolean? = null

        /** Whether the player has painted, i.e. whether the preview still is covering anything. */
        internal var hasRenderedFirstFrame: Boolean = false

        init {

            playDrawable = AppCompatResources.getDrawable(mActivity, R.drawable.ic_play_arrow_24dp)
            pauseDrawable = AppCompatResources.getDrawable(mActivity, R.drawable.ic_pause_24dp)

            aspectRatioFrameLayout.setOnClickListener(null)

            muteButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val activeHelper = helper
                if (activeHelper != null) {
                    if (activeHelper.getVolume() != 0f) {
                        muteButton.setImageDrawable(AppCompatResources.getDrawable(mActivity, R.drawable.ic_mute_24dp))
                        setVolume(0f)
                        manuallyMuted = true
                        mVideoMuteManager.isMuted = true
                    } else {
                        muteButton.setImageDrawable(AppCompatResources.getDrawable(mActivity, R.drawable.ic_unmute_24dp))
                        setVolume(1f)
                        manuallyMuted = false
                        mVideoMuteManager.isMuted = false
                    }
                }
            }

            fullscreenButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val activeHelper = helper
                if (activeHelper != null) {
                    openMedia(mPost, activeHelper.getLatestPlaybackInfo().resumePosition)
                } else {
                    openMedia(mPost)
                }
            }

            playPauseButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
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
                        if (!canceled) {
                            savePlaybackInfo(getPlayerOrder(), getCurrentPlaybackInfo())
                        }
                    }
                },
            )

            previewImageView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                fullscreenButton.performClick()
            }
            videoPlayerView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                if (mEasierToWatchInFullScreen && videoPlayerView.isControllerFullyVisible) {
                    fullscreenButton.performClick()
                }
            }
        }

        fun bindVideoUri(videoUri: Uri) {
            // A Reddit video that has already fallen back to DASH binds to DASH; see
            // RedditDashFallback.
            mediaUri = RedditDashFallback.playbackUri(videoUri)
        }

        /**
         * Points the holder at `postId`, dropping what belonged to the clip it was showing
         * before. A rebind for the same post keeps all of it, which is what lets a playing video
         * survive one.
         */
        fun bindPost(postId: String) {
            if (postId == boundPostId) return
            release()
            mediaUri = null
            isManuallyPaused = false
            setDefaultResolutionAlready = false
            boundPostId = postId
            manuallyMuted = null
            hasRenderedFirstFrame = false
        }

        fun setVolume(volume: Float) {
            this.volume = volume
            // Straight through to the clip as well. A bind used to be preceded by the player being
            // released and re-created, so onTracksChanged applied this field for us; a rebind in
            // place leaves the player alone, and nothing else would carry the new value to it.
            // Marking the post NSFW with "Mute NSFW videos" on is the case that reaches here with a
            // value the clip does not already have.
            //
            // setVolumeInfo, not setVolume: the helper prepares lazily, so between initialize() and
            // the first play() there is no player yet and Playable#setVolume throws on one. This
            // records the volume on the playback info either way and applies it when there is a
            // player, which is also what makes it stick for a clip that has not started.
            helper?.setVolumeInfo(VolumeInfo(volume == 0f, volume))
        }

        fun resetVolume() {
            volume = 0f
        }

        private fun savePlaybackInfo(
            order: Int,
            playbackInfo: PlaybackInfo?,
        ) {
            container?.savePlaybackInfo(order, playbackInfo)
        }

        fun loadFallbackDirectVideo() {
            val currentPost = mPost ?: return
            currentPost.videoFallBackDirectUrl?.let { fallback ->
                currentPost.videoDownloadUrl = fallback
                currentPost.videoUrl = fallback
                currentPost.isLoadedStreamableVideoAlready = true
                switchSource(Uri.parse(fallback))
            }
        }

        /**
         * Rebinds this row to `uri` after its current source failed, and starts it.
         *
         * <p>The player that failed is let go here rather than in [bindVideoUri]: a helper
         * keeps the source it was built for, so without it the switch went on replaying the one
         * that just failed. bindVideoUri must not do it, since updatePost rebinds this row in
         * place with a freshly parsed post whose video URL differs in its signature, and the
         * video playing on it has to survive that. The container is held across the release,
         * because a released player has no container to ask for the pass that starts the
         * replacement.
         */
        fun switchSource(uri: Uri) {
            val settled = container
            release()
            bindVideoUri(uri)
            if (settled != null) {
                settled.onScrollStateChanged(RecyclerView.SCROLL_STATE_IDLE)
            }
        }

        override fun getPlayerView(): View = videoPlayerView

        override fun getCurrentPlaybackInfo(): PlaybackInfo =
            if (mediaUri != null) helper?.getLatestPlaybackInfo() ?: PlaybackInfo() else PlaybackInfo()

        override fun initialize(
            container: Container,
            playbackInfo: PlaybackInfo,
        ) {
            val uri = mediaUri ?: return
            if (this.container == null) {
                this.container = container
            }
            // A finished clip is already set up and resting on its last frame, and re-initializing it
            // does harm: onCompleted() leaves SCRAP in the playback cache, so the PlaybackInfo passed
            // here is the fragment initializer's, which is muted. Since a finished clip no longer
            // counts as playing, the Container re-initializes it on every selection pass, so a clip
            // the reader had unmuted would come back silent when they pressed play.
            if (helper?.isEnded() == true) {
                return
            }
            if (helper == null) {
                val newHelper = ExoPlayerViewHelper(this, uri, null, mExoCreator)
                helper = newHelper
                newHelper.addEventListener(
                    object : Playable.DefaultEventListener() {
                        override fun onEvents(
                            player: Player,
                            events: Player.Events,
                        ) {
                            if (helper !== newHelper) return
                            if (events.containsAny(
                                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                                    Player.EVENT_PLAYBACK_SUPPRESSION_REASON_CHANGED,
                                )
                            ) {
                                playPauseButton.setImageDrawable(if (Util.shouldShowPlayButton(player)) playDrawable else pauseDrawable)
                            }
                        }

                        override fun onTracksChanged(tracks: Tracks) {
                            val currentPost = mPost ?: return
                            if (helper !== newHelper) return

                            val trackGroups = tracks.groups
                            if (trackGroups.isNotEmpty()) {
                                if (currentPost.isNormalVideo) {
                                    videoQualityButton.visibility = View.VISIBLE
                                    videoQualityButton.setOnClickListener callback@{ _ ->
                                        if (bindingAdapterPosition == RecyclerView.NO_POSITION || helper !== newHelper) return@callback
                                        val player = videoPlayerView.player ?: return@callback
                                        val builder =
                                            TrackSelectionDialogBuilder(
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
                                            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(mPrimaryTextColor)
                                            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(mPrimaryTextColor)
                                        }
                                    }

                                    if (!setDefaultResolutionAlready) {
                                        var desiredResolution = 0
                                        if (mDataSavingMode) {
                                            if (mDataSavingModeDefaultResolution > 0) {
                                                desiredResolution = mDataSavingModeDefaultResolution
                                            }
                                        } else if (mNonDataSavingModeDefaultResolution > 0) {
                                            desiredResolution = mNonDataSavingModeDefaultResolution
                                        }

                                        if (desiredResolution > 0) {
                                            var trackSelectionOverride: TrackSelectionOverride? = null
                                            var bestTrackIndex = -1
                                            var bestResolution = -1
                                            var worstResolution = Integer.MAX_VALUE
                                            var worstTrackIndex = -1
                                            var bestTrackGroup: Tracks.Group? = null
                                            var worstTrackGroup: Tracks.Group? = null
                                            for (trackGroup in tracks.groups) {
                                                if (trackGroup.type == C.TRACK_TYPE_VIDEO) {
                                                    for (trackIndex in 0 until trackGroup.length) {
                                                        val trackResolution =
                                                            Math.min(
                                                                trackGroup.getTrackFormat(trackIndex).height,
                                                                trackGroup.getTrackFormat(trackIndex).width,
                                                            )
                                                        if (trackResolution <= desiredResolution && trackResolution > bestResolution) {
                                                            bestTrackIndex = trackIndex
                                                            bestResolution = trackResolution
                                                            bestTrackGroup = trackGroup
                                                        }
                                                        if (trackResolution < worstResolution) {
                                                            worstTrackIndex = trackIndex
                                                            worstResolution = trackResolution
                                                            worstTrackGroup = trackGroup
                                                        }
                                                    }
                                                }
                                            }

                                            if (bestTrackIndex != -1 && bestTrackGroup != null) {
                                                trackSelectionOverride =
                                                    TrackSelectionOverride(
                                                        bestTrackGroup.mediaTrackGroup,
                                                        ImmutableList.of(bestTrackIndex),
                                                    )
                                            } else if (worstTrackIndex != -1 && worstTrackGroup != null) {
                                                trackSelectionOverride =
                                                    TrackSelectionOverride(
                                                        worstTrackGroup.mediaTrackGroup,
                                                        ImmutableList.of(worstTrackIndex),
                                                    )
                                            }

                                            if (trackSelectionOverride != null) {
                                                val player = newHelper.getPlayer()
                                                player.setTrackSelectionParameters(
                                                    player.trackSelectionParameters
                                                        .buildUpon()
                                                        .addOverride(trackSelectionOverride)
                                                        .build(),
                                                )
                                            }
                                        }
                                        setDefaultResolutionAlready = true
                                    }
                                }

                                for (i in 0 until trackGroups.size) {
                                    val group = trackGroups[i]
                                    if (group.length == 0) continue
                                    val mimeType = group.getTrackFormat(0).sampleMimeType
                                    if (mimeType != null && mimeType.contains("audio")) {
                                        mVideoMuteManager.getMasterMutingOption()?.let { muted ->
                                            volume = if (muted) 0f else 1f
                                        }
                                        newHelper.setVolume(volume)
                                        muteButton.visibility = View.VISIBLE
                                        if (volume != 0f) {
                                            muteButton.setImageDrawable(mActivity.getDrawable(R.drawable.ic_unmute_24dp))
                                        } else {
                                            muteButton.setImageDrawable(mActivity.getDrawable(R.drawable.ic_mute_24dp))
                                        }
                                        break
                                    }
                                }
                            } else {
                                muteButton.visibility = View.GONE
                            }
                        }

                        override fun onRenderedFirstFrame() {
                            if (helper !== newHelper) return
                            hasRenderedFirstFrame = true
                            mGlide.clear(previewImageView)
                            previewImageView.visibility = View.GONE
                        }

                        override fun onPlayerError(error: PlaybackException) {
                            if (helper !== newHelper) return
                            val currentPost = mPost
                            VideoHttpErrorLog.log("post detail", error)
                            if (currentPost == null) {
                                return
                            }

                            // A Reddit video whose HLS playlist is missing still has its DASH
                            // manifest. Never offered for DASH itself, so a failure there carries on
                            // to the direct-URL fallback below.
                            val dashUri = RedditDashFallback.fallbackFor("post detail", mediaUri)
                            if (dashUri != null) {
                                switchSource(dashUri)
                                return
                            }

                            if (currentPost.videoFallBackDirectUrl == null ||
                                currentPost.videoFallBackDirectUrl.equals(mediaUri.toString())
                            ) {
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
            val activeHelper = helper ?: return
            if (mediaUri != null) {
                if (!isPlaying() && isManuallyPaused) {
                    activeHelper.play()
                    pause()
                    activeHelper.setVolume(volume)
                } else {
                    activeHelper.play()
                }
            }
        }

        override fun pause() {
            helper?.pause()
        }

        override fun isPlaying(): Boolean = helper?.isPlaying() == true

        override fun release() {
            val released = helper
            helper = null
            released?.release()
            container = null
            // Nothing is painting the row any more, so the next bind has to put the still back up.
            hasRenderedFirstFrame = false
        }

        override fun wantsToPlay(): Boolean {
            // A clip that has run out stops asking for the slot. The detail page shows one post, so
            // there is rarely another Container player to hand it to; this is here so that a finished
            // clip is treated the same way as in the feed -- it keeps its last frame, is not
            // re-initialized behind the reader's back, and the play button restarts it.
            if (helper?.isEnded() == true) {
                return false
            }
            return canPlayVideo && mediaUri != null && ToroUtil.visibleAreaOffset(this, itemView.parent) >= mStartAutoplayVisibleAreaOffset
        }

        override fun getPlayerOrder(): Int = 0
    }

    inner class PostDetailVideoAutoplayViewHolder(
        binding: ItemPostDetailVideoAutoplayBinding,
    ) : PostDetailBaseVideoAutoplayViewHolder(
            binding.root,
            binding.iconGifImageViewItemPostDetailVideoAutoplay,
            binding.subredditTextViewItemPostDetailVideoAutoplay,
            binding.userTextViewItemPostDetailVideoAutoplay,
            binding.authorFlairTextViewItemPostDetailVideoAutoplay,
            binding.postTimeTextViewItemPostDetailVideoAutoplay,
            binding.titleTextViewItemPostDetailVideoAutoplay,
            binding.typeTextViewItemPostDetailVideoAutoplay,
            binding.crosspostImageViewItemPostDetailVideoAutoplay,
            binding.archivedImageViewItemPostDetailVideoAutoplay,
            binding.lockedImageViewItemPostDetailVideoAutoplay,
            binding.nsfwTextViewItemPostDetailVideoAutoplay,
            binding.spoilerCustomTextViewItemPostDetailVideoAutoplay,
            binding.flairCustomTextViewItemPostDetailVideoAutoplay,
            binding.recoveredCustomTextViewItemPostDetailVideoAutoplay,
            binding.upvoteRatioTextViewItemPostDetailVideoAutoplay,
            binding.aspectRatioFrameLayoutItemPostDetailVideoAutoplay,
            binding.playerViewItemPostDetailVideoAutoplay,
            binding.previewImageViewItemPostDetailVideoAutoplay,
            binding.errorLoadingVideoImageViewItemPostDetailVideoAutoplay,
            binding.root.findViewById(R.id.video_quality_exo_playback_control_view),
            binding.root.findViewById(R.id.mute_exo_playback_control_view),
            binding.root.findViewById(R.id.fullscreen_exo_playback_control_view),
            binding.root.findViewById(R.id.exo_play),
            binding.root.findViewById(R.id.exo_progress),
            binding.contentMarkdownViewItemPostDetailVideoAutoplay,
            binding.bottomConstraintLayoutItemPostDetailVideoAutoplay,
            binding.upvoteButtonItemPostDetailVideoAutoplay,
            binding.scoreTextViewItemPostDetailVideoAutoplay,
            binding.downvoteButtonItemPostDetailVideoAutoplay,
            binding.commentsCountButtonItemPostDetailVideoAutoplay,
            binding.saveButtonItemPostDetailVideoAutoplay,
            binding.shareButtonItemPostDetailVideoAutoplay,
        )

    inner class PostDetailVideoAutoplayLegacyControllerViewHolder(
        binding: ItemPostDetailVideoAutoplayLegacyControllerBinding,
    ) : PostDetailBaseVideoAutoplayViewHolder(
            binding.root,
            binding.iconGifImageViewItemPostDetailVideoAutoplay,
            binding.subredditTextViewItemPostDetailVideoAutoplay,
            binding.userTextViewItemPostDetailVideoAutoplay,
            binding.authorFlairTextViewItemPostDetailVideoAutoplay,
            binding.postTimeTextViewItemPostDetailVideoAutoplay,
            binding.titleTextViewItemPostDetailVideoAutoplay,
            binding.typeTextViewItemPostDetailVideoAutoplay,
            binding.crosspostImageViewItemPostDetailVideoAutoplay,
            binding.archivedImageViewItemPostDetailVideoAutoplay,
            binding.lockedImageViewItemPostDetailVideoAutoplay,
            binding.nsfwTextViewItemPostDetailVideoAutoplay,
            binding.spoilerCustomTextViewItemPostDetailVideoAutoplay,
            binding.flairCustomTextViewItemPostDetailVideoAutoplay,
            binding.recoveredCustomTextViewItemPostDetailVideoAutoplay,
            binding.upvoteRatioTextViewItemPostDetailVideoAutoplay,
            binding.aspectRatioFrameLayoutItemPostDetailVideoAutoplay,
            binding.playerViewItemPostDetailVideoAutoplay,
            binding.previewImageViewItemPostDetailVideoAutoplay,
            binding.errorLoadingVideoImageViewItemPostDetailVideoAutoplay,
            binding.root.findViewById(R.id.video_quality_exo_playback_control_view),
            binding.root.findViewById(R.id.mute_exo_playback_control_view),
            binding.root.findViewById(R.id.fullscreen_exo_playback_control_view),
            binding.root.findViewById(R.id.exo_play),
            binding.root.findViewById(R.id.exo_progress),
            binding.contentMarkdownViewItemPostDetailVideoAutoplay,
            binding.bottomConstraintLayoutItemPostDetailVideoAutoplay,
            binding.upvoteButtonItemPostDetailVideoAutoplay,
            binding.scoreTextViewItemPostDetailVideoAutoplay,
            binding.downvoteButtonItemPostDetailVideoAutoplay,
            binding.commentsCountButtonItemPostDetailVideoAutoplay,
            binding.saveButtonItemPostDetailVideoAutoplay,
            binding.shareButtonItemPostDetailVideoAutoplay,
        )

    inner class PostDetailVideoAndGifPreviewHolder(
        val binding: ItemPostDetailVideoAndGifPreviewBinding,
    ) : PostDetailBaseViewHolder(
            binding.root,
            binding.iconGifImageViewItemPostDetailVideoAndGifPreview,
            binding.subredditTextViewItemPostDetailVideoAndGifPreview,
            binding.userTextViewItemPostDetailVideoAndGifPreview,
            binding.authorFlairTextViewItemPostDetailVideoAndGifPreview,
            binding.postTimeTextViewItemPostDetailVideoAndGifPreview,
            binding.titleTextViewItemPostDetailVideoAndGifPreview,
            binding.typeTextViewItemPostDetailVideoAndGifPreview,
            binding.crosspostImageViewItemPostDetailVideoAndGifPreview,
            binding.archivedImageViewItemPostDetailVideoAndGifPreview,
            binding.lockedImageViewItemPostDetailVideoAndGifPreview,
            binding.nsfwTextViewItemPostDetailVideoAndGifPreview,
            binding.spoilerCustomTextViewItemPostDetailVideoAndGifPreview,
            binding.flairCustomTextViewItemPostDetailVideoAndGifPreview,
            binding.recoveredCustomTextViewItemPostDetailVideoAndGifPreview,
            binding.upvoteRatioTextViewItemPostDetailVideoAndGifPreview,
            binding.contentMarkdownViewItemPostDetailVideoAndGifPreview,
            binding.bottomConstraintLayoutItemPostDetailVideoAndGifPreview,
            binding.upvoteButtonItemPostDetailVideoAndGifPreview,
            binding.scoreTextViewItemPostDetailVideoAndGifPreview,
            binding.downvoteButtonItemPostDetailVideoAndGifPreview,
            binding.commentsCountButtonItemPostDetailVideoAndGifPreview,
            binding.saveButtonItemPostDetailVideoAndGifPreview,
            binding.shareButtonItemPostDetailVideoAndGifPreview,
        ) {
        init {

            binding.videoOrGifIndicatorImageViewItemPostDetail.setColorFilter(mMediaIndicatorIconTint, PorterDuff.Mode.SRC_IN)
            binding.videoOrGifIndicatorImageViewItemPostDetail.setBackgroundTintList(ColorStateList.valueOf(mMediaIndicatorBackgroundColor))
            binding.progressBarItemPostDetailVideoAndGifPreview.setIndicatorColor(mColorAccent)
            binding.loadImageErrorTextViewItemPostDetailVideoAndGifPreview.setTextColor(mPrimaryTextColor)
            binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setBackgroundColor(mNoPreviewPostTypeBackgroundColor)
            binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setColorFilter(mNoPreviewPostTypeIconTint, PorterDuff.Mode.SRC_IN)

            binding.imageViewItemPostDetailVideoAndGifPreview.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                openMedia(mPost)
            }

            binding.imageViewItemPostDetailVideoAndGifPreview.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                itemView.performLongClick()
                return@click true
            }

            // The placeholder stands in for the preview, so it has to answer the same gestures --
            // otherwise a post with no preview is one that cannot be opened by tapping it.
            binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                openMedia(mPost)
            }

            binding.imageViewNoPreviewItemPostDetailVideoAndGifPreview.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                itemView.performLongClick()
                return@click true
            }
        }
    }

    inner class PostDetailImageAndGifAutoplayViewHolder(
        val binding: ItemPostDetailImageAndGifAutoplayBinding,
    ) : PostDetailBaseViewHolder(
            binding.root,
            binding.iconGifImageViewItemPostDetailImageAndGifAutoplay,
            binding.subredditTextViewItemPostDetailImageAndGifAutoplay,
            binding.userTextViewItemPostDetailImageAndGifAutoplay,
            binding.authorFlairTextViewItemPostDetailImageAndGifAutoplay,
            binding.postTimeTextViewItemPostDetailImageAndGifAutoplay,
            binding.titleTextViewItemPostDetailImageAndGifAutoplay,
            binding.typeTextViewItemPostDetailImageAndGifAutoplay,
            binding.crosspostImageViewItemPostDetailImageAndGifAutoplay,
            binding.archivedImageViewItemPostDetailImageAndGifAutoplay,
            binding.lockedImageViewItemPostDetailImageAndGifAutoplay,
            binding.nsfwTextViewItemPostDetailImageAndGifAutoplay,
            binding.spoilerCustomTextViewItemPostDetailImageAndGifAutoplay,
            binding.flairCustomTextViewItemPostDetailImageAndGifAutoplay,
            binding.recoveredCustomTextViewItemPostDetailImageAndGifAutoplay,
            binding.upvoteRatioTextViewItemPostDetailImageAndGifAutoplay,
            binding.contentMarkdownViewItemPostDetailImageAndGifAutoplay,
            binding.bottomConstraintLayoutItemPostDetailImageAndGifAutoplay,
            binding.upvoteButtonItemPostDetailImageAndGifAutoplay,
            binding.scoreTextViewItemPostDetailImageAndGifAutoplay,
            binding.downvoteButtonItemPostDetailImageAndGifAutoplay,
            binding.commentsCountButtonItemPostDetailImageAndGifAutoplay,
            binding.saveButtonItemPostDetailImageAndGifAutoplay,
            binding.shareButtonItemPostDetailImageAndGifAutoplay,
        ) {
        init {

            binding.progressBarItemPostDetailImageAndGifAutoplay.setIndicatorColor(mColorAccent)
            binding.loadImageErrorTextViewItemPostDetailImageAndGifAutoplay.setTextColor(mPrimaryTextColor)

            binding.imageViewItemPostDetailImageAndGifAutoplay.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                openMedia(mPost)
            }

            binding.imageViewItemPostDetailImageAndGifAutoplay.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                itemView.performLongClick()
                return@click true
            }
        }
    }

    inner class PostDetailLinkViewHolder(
        val binding: ItemPostDetailLinkBinding,
    ) : PostDetailBaseViewHolder(
            binding.root,
            binding.iconGifImageViewItemPostDetailLink,
            binding.subredditTextViewItemPostDetailLink,
            binding.userTextViewItemPostDetailLink,
            binding.authorFlairTextViewItemPostDetailLink,
            binding.postTimeTextViewItemPostDetailLink,
            binding.titleTextViewItemPostDetailLink,
            binding.typeTextViewItemPostDetailLink,
            binding.crosspostImageViewItemPostDetailLink,
            binding.archivedImageViewItemPostDetailLink,
            binding.lockedImageViewItemPostDetailLink,
            binding.nsfwTextViewItemPostDetailLink,
            binding.spoilerCustomTextViewItemPostDetailLink,
            binding.flairCustomTextViewItemPostDetailLink,
            binding.recoveredCustomTextViewItemPostDetailLink,
            binding.upvoteRatioTextViewItemPostDetailLink,
            binding.contentMarkdownViewItemPostDetailLink,
            binding.bottomConstraintLayoutItemPostDetailLink,
            binding.upvoteButtonItemPostDetailLink,
            binding.scoreTextViewItemPostDetailLink,
            binding.downvoteButtonItemPostDetailLink,
            binding.commentsCountButtonItemPostDetailLink,
            binding.saveButtonItemPostDetailLink,
            binding.shareButtonItemPostDetailLink,
        ) {
        init {

            if (mActivity.typeface != null) {
                binding.linkTextViewItemPostDetailLink.typeface = mActivity.typeface
            }
            binding.linkTextViewItemPostDetailLink.setTextColor(mSecondaryTextColor)
            binding.progressBarItemPostDetailLink.setIndicatorColor(mColorAccent)
            binding.loadImageErrorTextViewItemPostDetailLink.setTextColor(mPrimaryTextColor)

            binding.imageViewItemPostDetailLink.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click

                if (currentPost.postType == Post.TEXT_TYPE) {
                    // Self/text post: the url is the self permalink, so open the preview image itself
                    // rather than resolving a link.
                    val preview = getSuitablePreview(currentPost.previews)
                    if (preview != null) {
                        val imageIntent = Intent(mActivity, ViewImageOrGifActivity::class.java)
                        imageIntent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, preview.previewUrl)
                        imageIntent.putExtra(
                            ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY,
                            currentPost.subredditName + "-" + currentPost.id + ".jpg",
                        )
                        imageIntent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, currentPost.subredditName)
                        imageIntent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, currentPost.isNSFW)
                        mActivity.startActivity(imageIntent)
                    }
                    return@click
                }

                val intent = Intent(mActivity, LinkResolverActivity::class.java)
                val uri = currentPost.url?.let(Uri::parse) ?: return@click
                intent.setData(uri)
                intent.putExtra(LinkResolverActivity.EXTRA_IS_NSFW, currentPost.isNSFW)
                intent.putExtra(LinkResolverActivity.EXTRA_SUBREDDIT_NAME, currentPost.subredditName)
                intent.putExtra(LinkResolverActivity.EXTRA_POST_TITLE_KEY, currentPost.title)
                mActivity.startActivity(intent)
            }

            binding.imageViewItemPostDetailLink.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                itemView.performLongClick()
                return@click true
            }
        }
    }

    inner class PostDetailNoPreviewViewHolder(
        val binding: ItemPostDetailNoPreviewBinding,
    ) : PostDetailBaseViewHolder(
            binding.root,
            binding.iconGifImageViewItemPostDetailNoPreview,
            binding.subredditTextViewItemPostDetailNoPreview,
            binding.userTextViewItemPostDetailNoPreview,
            binding.authorFlairTextViewItemPostDetailNoPreview,
            binding.postTimeTextViewItemPostDetailNoPreview,
            binding.titleTextViewItemPostDetailNoPreview,
            binding.typeTextViewItemPostDetailNoPreview,
            binding.crosspostImageViewItemPostDetailNoPreview,
            binding.archivedImageViewItemPostDetailNoPreview,
            binding.lockedImageViewItemPostDetailNoPreview,
            binding.nsfwTextViewItemPostDetailNoPreview,
            binding.spoilerCustomTextViewItemPostDetailNoPreview,
            binding.flairCustomTextViewItemPostDetailNoPreview,
            binding.recoveredCustomTextViewItemPostDetailNoPreview,
            binding.upvoteRatioTextViewItemPostDetailNoPreview,
            binding.contentMarkdownViewItemPostDetailNoPreview,
            binding.bottomConstraintLayoutItemPostDetailNoPreview,
            binding.upvoteButtonItemPostDetailNoPreview,
            binding.scoreTextViewItemPostDetailNoPreview,
            binding.downvoteButtonItemPostDetailNoPreview,
            binding.commentsCountButtonItemPostDetailNoPreview,
            binding.saveButtonItemPostDetailNoPreview,
            binding.shareButtonItemPostDetailNoPreview,
        ) {
        init {

            if (mActivity.typeface != null) {
                binding.linkTextViewItemPostDetailNoPreview.typeface = mActivity.typeface
            }
            binding.linkTextViewItemPostDetailNoPreview.setTextColor(mSecondaryTextColor)
            binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setBackgroundColor(mNoPreviewPostTypeBackgroundColor)
            binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setColorFilter(mNoPreviewPostTypeIconTint, PorterDuff.Mode.SRC_IN)

            binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                openMedia(mPost)
            }

            binding.imageViewNoPreviewPostTypeItemPostDetailNoPreview.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                itemView.performLongClick()
                return@click true
            }
        }
    }

    inner class PostDetailGalleryViewHolder(
        binding: ItemPostDetailGalleryBinding,
    ) : PostDetailBaseViewHolder(
            binding.root,
            binding.iconGifImageViewItemPostDetailGallery,
            binding.subredditTextViewItemPostDetailGallery,
            binding.userTextViewItemPostDetailGallery,
            binding.authorFlairTextViewItemPostDetailGallery,
            binding.postTimeTextViewItemPostDetailGallery,
            binding.titleTextViewItemPostDetailGallery,
            binding.typeTextViewItemPostDetailGallery,
            binding.crosspostImageViewItemPostDetailGallery,
            binding.archivedImageViewItemPostDetailGallery,
            binding.lockedImageViewItemPostDetailGallery,
            binding.nsfwTextViewItemPostDetailGallery,
            binding.spoilerCustomTextViewItemPostDetailGallery,
            binding.flairCustomTextViewItemPostDetailGallery,
            binding.recoveredCustomTextViewItemPostDetailGallery,
            binding.upvoteRatioTextViewItemPostDetailGallery,
            binding.contentMarkdownViewItemPostDetailGallery,
            binding.bottomConstraintLayoutItemPostDetailGallery,
            binding.upvoteButtonItemPostDetailGallery,
            binding.scoreTextViewItemPostDetailGallery,
            binding.downvoteButtonItemPostDetailGallery,
            binding.commentsCountButtonItemPostDetailGallery,
            binding.saveButtonItemPostDetailGallery,
            binding.shareButtonItemPostDetailGallery,
        ),
        ToroPlayer {
        /**
         * Whether the user has moved this carousel themselves.
         *
         * A rebind must not drag a carousel out from under a finger, but "under a finger" is not the
         * same as "not at rest": a carousel settles after a programmatic scroll and after a layout
         * too, and one that has never been touched is simply not where it has been told to be. That
         * distinction is the difference between a resumed gallery landing on its image and sitting
         * on image one.
         */
        var galleryTouchedByUser: Boolean = false
        val binding: ItemPostDetailGalleryBinding
        val adapter: PostGalleryTypeImageRecyclerViewAdapter
        val toroPlayer: GalleryGifAutoplay

        init {
            this.binding = binding

            if (mActivity.typeface != null) {
                binding.imageIndexTextViewItemPostDetailGallery.typeface = mActivity.typeface
            }

            binding.imageIndexTextViewItemPostDetailGallery.setTextColor(mMediaIndicatorIconTint)
            binding.imageIndexTextViewItemPostDetailGallery.setBackgroundColor(mMediaIndicatorBackgroundColor)
            binding.imageIndexTextViewItemPostDetailGallery.setBorderColor(mMediaIndicatorBackgroundColor)
            binding.noPreviewPostTypeImageViewItemPostDetailGallery.setBackgroundColor(mNoPreviewPostTypeBackgroundColor)
            binding.noPreviewPostTypeImageViewItemPostDetailGallery.setColorFilter(mNoPreviewPostTypeIconTint, PorterDuff.Mode.SRC_IN)

            adapter =
                PostGalleryTypeImageRecyclerViewAdapter(
                    mGlide,
                    mActivity.typeface,
                    mPostDetailMarkwon,
                    mSaveMemoryCenterInsideDownsampleStrategy,
                    mColorAccent,
                    mPrimaryTextColor,
                    mCardViewColor,
                    mCommentColor,
                )
            toroPlayer =
                object : GalleryGifAutoplay(
                    binding.root,
                    binding.galleryRecyclerViewItemPostDetailGallery,
                    adapter,
                ) {
                    override fun canPlay(): Boolean = canPlayVideo

                    override fun visibleAreaThreshold(): Double = mStartAutoplayVisibleAreaOffset

                    override fun getPlayerOrder(): Int = bindingAdapterPosition
                }
            binding.galleryRecyclerViewItemPostDetailGallery.setAdapter(adapter)
            PagerSnapHelper().attachToRecyclerView(binding.galleryRecyclerViewItemPostDetailGallery)
            val layoutManager: RecyclerView.LayoutManager
            if (mShowGalleryMediaAsGrid) {
                adapter.setIsGridLayout(true)
                layoutManager = GridLayoutManager(mActivity, 3)
                val itemDecoration = PostGalleryGridLayoutItemDecoration(mActivity, R.dimen.staggeredLayoutManagerItemOffset, 2)
                binding.galleryRecyclerViewItemPostDetailGallery.addItemDecoration(itemDecoration)
            } else {
                layoutManager = LinearLayoutManagerBugFixed(mActivity, RecyclerView.HORIZONTAL, false)
            }
            binding.galleryRecyclerViewItemPostDetailGallery.setLayoutManager(layoutManager)
            binding.galleryRecyclerViewItemPostDetailGallery.addOnScrollListener(
                object : RecyclerView.OnScrollListener() {
                    override fun onScrollStateChanged(
                        recyclerView: RecyclerView,
                        newState: Int,
                    ) {
                        super.onScrollStateChanged(recyclerView, newState)
                        if (newState == RecyclerView.SCROLL_STATE_IDLE &&
                            layoutManager is LinearLayoutManagerBugFixed
                        ) {
                            val settled =
                                layoutManager
                                    .findFirstVisibleItemPosition()
                            toroPlayer.onGalleryPageSettled(settled)
                            // Reported to the fragment, which owns it: the post this adapter holds is
                            // replaced on every update, so a value written only there is lost the next
                            // time the user votes, saves, or the thread refreshes.
                            if (settled != RecyclerView.NO_POSITION &&
                                !showingSeededAlbum()
                            ) {
                                mFragment.onGalleryPageSettled(settled)
                            }
                        }
                    }

                    override fun onScrolled(
                        recyclerView: RecyclerView,
                        dx: Int,
                        dy: Int,
                    ) {
                        val currentPost = mPost
                        super.onScrolled(recyclerView, dx, dy)
                        if (currentPost == null) {
                            return
                        }
                        if (layoutManager is LinearLayoutManagerBugFixed) {
                            binding.imageIndexTextViewItemPostDetailGallery.text =
                                mActivity.getString(
                                    R.string.image_index_in_gallery,
                                    layoutManager.findFirstVisibleItemPosition() + 1,
                                    currentPost.gallery.size,
                                )
                        }
                    }
                },
            )
            binding.galleryRecyclerViewItemPostDetailGallery.addOnItemTouchListener(
                object : RecyclerView.OnItemTouchListener {
                    private var downX: Float = 0f
                    private var downY: Float = 0f
                    private var dragged: Boolean = false
                    private var downTime: Long = 0L
                    private val minTouchSlop: Int = ViewConfiguration.get(mActivity).scaledTouchSlop
                    private val longClickThreshold: Int = ViewConfiguration.getLongPressTimeout()
                    private var longPressed: Boolean = false

                    override fun onInterceptTouchEvent(
                        rv: RecyclerView,
                        e: MotionEvent,
                    ): Boolean {
                        val action = e.action
                        when (action) {
                            MotionEvent.ACTION_DOWN -> {
                                downX = e.rawX
                                downY = e.rawY
                                downTime = System.currentTimeMillis()
                                galleryTouchedByUser = true

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(true)
                                mActivity.mViewPager2?.setUserInputEnabled(false)
                                mActivity.lockSwipeRightToGoBack()
                            }

                            MotionEvent.ACTION_MOVE -> {
                                if (Math.abs(e.rawX - downX) > minTouchSlop || Math.abs(e.rawY - downY) > minTouchSlop) {
                                    dragged = true
                                }
                                if (!dragged && !longPressed) {
                                    if (System.currentTimeMillis() - downTime >= longClickThreshold) {
                                        itemView.performLongClick()
                                        longPressed = true
                                    }
                                }

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(true)
                                mActivity.mViewPager2?.setUserInputEnabled(false)
                                mActivity.lockSwipeRightToGoBack()
                            }

                            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                if (e.actionMasked == MotionEvent.ACTION_UP && !dragged) {
                                    if (System.currentTimeMillis() - downTime < longClickThreshold) {
                                        val position = bindingAdapterPosition
                                        if (position != RecyclerView.NO_POSITION) {
                                            if (mPost != null) {
                                                val itemView = binding.galleryRecyclerViewItemPostDetailGallery.findChildViewUnder(e.x, e.y)
                                                var currentItemPosition = -1
                                                if (itemView != null) {
                                                    currentItemPosition =
                                                        binding.galleryRecyclerViewItemPostDetailGallery.getChildAdapterPosition(itemView)
                                                }
                                                openMedia(mPost, Math.max(0, currentItemPosition))
                                            }
                                        }
                                    }
                                }

                                downX = 0f
                                downY = 0f
                                dragged = false
                                longPressed = false

                                mActivity.mSliderPanel?.requestDisallowInterceptTouchEvent(false)

                                mActivity.mViewPager2?.setUserInputEnabled(true)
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

            binding.noPreviewPostTypeImageViewItemPostDetailGallery.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                openMedia(mPost)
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

    inner class PostDetailTextViewHolder(
        val binding: ItemPostDetailTextBinding,
    ) : PostDetailBaseViewHolder(
            binding.root,
            binding.iconGifImageViewItemPostDetailText,
            binding.subredditTextViewItemPostDetailText,
            binding.userTextViewItemPostDetailText,
            binding.authorFlairTextViewItemPostDetailText,
            binding.postTimeTextViewItemPostDetailText,
            binding.titleTextViewItemPostDetailText,
            binding.typeTextViewItemPostDetailText,
            binding.crosspostImageViewItemPostDetailText,
            binding.archivedImageViewItemPostDetailText,
            binding.lockedImageViewItemPostDetailText,
            binding.nsfwTextViewItemPostDetailText,
            binding.spoilerCustomTextViewItemPostDetailText,
            binding.flairCustomTextViewItemPostDetailText,
            binding.recoveredCustomTextViewItemPostDetailText,
            binding.upvoteRatioTextViewItemPostDetailText,
            binding.contentMarkdownViewItemPostDetailText,
            binding.bottomConstraintLayoutItemPostDetailText,
            binding.upvoteButtonItemPostDetailText,
            binding.scoreTextViewItemPostDetailText,
            binding.downvoteButtonItemPostDetailText,
            binding.commentsCountButtonItemPostDetailText,
            binding.saveButtonItemPostDetailText,
            binding.shareButtonItemPostDetailText,
        ) {
        init {
        }
    }
}
