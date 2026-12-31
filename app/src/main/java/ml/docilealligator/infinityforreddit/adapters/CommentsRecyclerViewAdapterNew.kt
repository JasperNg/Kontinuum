package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.net.Uri
import android.os.Bundle
import android.text.Spanned
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.media3.common.util.UnstableApi
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.RequestManager
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SaveMemoryCenterInisdeDownsampleStrategy
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.CommentActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.SetReminderActivity
import ml.docilealligator.infinityforreddit.activities.ViewImageOrGifActivity
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewUserDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewVideoActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CommentMoreBottomSheetFragment
import ml.docilealligator.infinityforreddit.bottomsheetfragments.UrlMenuBottomSheetFragment
import ml.docilealligator.infinityforreddit.comment.AnonymousSavedComments
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.CommentToolbar
import ml.docilealligator.infinityforreddit.customviews.RebindInPlaceItemAnimator
import ml.docilealligator.infinityforreddit.customviews.SpoilerOnClickTextView
import ml.docilealligator.infinityforreddit.customviews.SwipeLockInterface
import ml.docilealligator.infinityforreddit.customviews.SwipeLockLinearLayoutManager
import ml.docilealligator.infinityforreddit.databinding.ItemCommentBinding
import ml.docilealligator.infinityforreddit.databinding.ItemCommentFullyCollapsedBinding
import ml.docilealligator.infinityforreddit.databinding.ItemLoadMoreCommentsPlaceholderBinding
import ml.docilealligator.infinityforreddit.fragments.ViewPostDetailFragmentNew
import ml.docilealligator.infinityforreddit.localsaved.LocalSaved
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
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.thing.SaveThing
import ml.docilealligator.infinityforreddit.thing.VoteThing
import ml.docilealligator.infinityforreddit.user.UserMarks
import ml.docilealligator.infinityforreddit.user.UserProfileImagesBatchLoader
import ml.docilealligator.infinityforreddit.user.UserTags
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.RecoveredFlair
import ml.docilealligator.infinityforreddit.utils.SavedCommentCacheNotifier
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.UserMarkIcon
import ml.docilealligator.infinityforreddit.utils.UserTagChip
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.shareCommentAsScreenshot
import ml.docilealligator.infinityforreddit.utils.sharePostWithCommentsAsScreenshot
import retrofit2.Retrofit
import java.util.Locale

@OptIn(UnstableApi::class)
class CommentsRecyclerViewAdapterNew(
    activity: BaseActivity,
    fragment: ViewPostDetailFragmentNew,
    customThemeWrapper: CustomThemeWrapper,
    oauthRetrofit: Retrofit,
    accessToken: String?,
    accountName: String,
    post: Post?,
    locale: Locale,
    singleCommentId: String?,
    sharedPreferences: SharedPreferences,
    nsfwAndSpoilerSharedPreferences: SharedPreferences,
    commentRecyclerViewAdapterCallback: CommentRecyclerViewAdapterCallback,
) : ListAdapter<Comment, RecyclerView.ViewHolder>(DIFF_CALLBACK) {
    companion object {
        const val DIVIDER_NORMAL = 0
        const val DIVIDER_PARENT = 1
        private const val VIEW_TYPE_COMMENT = 12
        private const val VIEW_TYPE_COMMENT_FULLY_COLLAPSED = 13
        private const val VIEW_TYPE_LOAD_MORE_CHILD_COMMENTS = 14

        private fun sameMedia(
            old: Map<String, MediaMetadata>?,
            new: Map<String, MediaMetadata>?,
        ): Boolean {
            if (old === new) return true
            if (old == null || new == null || old.size != new.size) return false
            return old.all { (key, before) ->
                val after = new[key] ?: return@all false
                before === after || (
                    before.id == after.id && before.e == after.e && before.fileName == after.fileName &&
                        before.caption == after.caption && before.isGIF == after.isGIF &&
                        before.original.sameContent(after.original) && before.downscaled.sameContent(after.downscaled)
                    )
            }
        }

        private fun MediaMetadata.MediaItem.sameContent(other: MediaMetadata.MediaItem): Boolean =
            x == other.x && y == other.y && url == other.url && mp4Url == other.mp4Url

        @JvmField val DIFF_CALLBACK: DiffUtil.ItemCallback<Comment> =
            object : DiffUtil.ItemCallback<Comment>() {
                override fun areItemsTheSame(
                    oldComment: Comment,
                    newComment: Comment,
                ): Boolean = (oldComment.id == newComment.id)

                override fun areContentsTheSame(
                    oldComment: Comment,
                    newComment: Comment,
                ): Boolean =
                    (oldComment.commentMarkdown == newComment.commentMarkdown) &&
                        (oldComment.author == newComment.author) &&
                        (oldComment.authorFlair == newComment.authorFlair) &&
                        (oldComment.authorFlairHTML == newComment.authorFlairHTML) &&
                        (oldComment.approvedBy == newComment.approvedBy) &&
                        (oldComment.moreChildrenIds == newComment.moreChildrenIds) &&
                        sameMedia(oldComment.mediaMetadataMap, newComment.mediaMetadataMap) &&
                        oldComment.voteType == newComment.voteType &&
                        oldComment.isExpanded == newComment.isExpanded &&
                        oldComment.isAdmin == newComment.isAdmin &&
                        oldComment.isEdited == newComment.isEdited &&
                        oldComment.isLocked == newComment.isLocked &&
                        oldComment.isRemoved == newComment.isRemoved &&
                        oldComment.isRecovered == newComment.isRecovered &&
                        oldComment.isApproved == newComment.isApproved &&
                        oldComment.hasReply() == newComment.hasReply() &&
                        oldComment.childCount == newComment.childCount &&
                        oldComment.isSaved == newComment.isSaved &&
                        oldComment.isSpam == newComment.isSpam &&
                        oldComment.isLoadingMoreChildren == newComment.isLoadingMoreChildren &&
                        oldComment.isLoadMoreChildrenFailed == newComment.isLoadMoreChildrenFailed
            }
    }

    private val mActivity: BaseActivity
    private val mFragment: ViewPostDetailFragmentNew
    private val mOauthRetrofit: Retrofit
    private val mEmoteCloseBracketInlineProcessor: EmoteCloseBracketInlineProcessor
    private val mEmotePlugin: EmotePlugin
    private val mCommentFaces: CommentFaces
    private val mImageAndGifPlugin: ImageAndGifPlugin
    private val mVideoPlugin: VideoPlugin
    private val mCommentMarkwon: Markwon
    private val mImageAndGifEntry: ImageAndGifEntry
    private val mVideoEntry: VideoEntry
    private val mAccessToken: String?
    private val mAccountName: String
    private var mPost: Post? = null
    private val mLocale: Locale
    private val mGlide: RequestManager
    private val recycledViewPool: RecyclerView.RecycledViewPool
    private val mSingleCommentId: String?
    private val mVoteButtonsOnTheRight: Boolean
    private val mShowElapsedTime: Boolean
    private val mTimeFormatPattern: String
    private val mCommentToolbarHidden: Boolean
    private val mCommentToolbarHideOnClick: Boolean
    private val mSwapTapAndLong: Boolean
    private val mShowCommentDivider: Boolean
    private val mShowCommentTopPadding: Boolean
    private val mCommentTopPaddingPx: Int
    private val mDividerType: Int
    private val mShowAbsoluteNumberOfVotes: Boolean
    private val mFullyCollapseComment: Boolean
    private val mShowOnlyOneCommentLevelIndicator: Boolean
    private val mShowAuthorAvatar: Boolean
    private val mDisableProfileAvatarAnimation: Boolean
    private val mShowUserPrefix: Boolean
    private val mHideTheNumberOfVotes: Boolean
    private var mNeedBlurNsfw: Boolean = false
    private var mDoNotBlurNsfwInNsfwSubreddits: Boolean = false
    private var mNeedBlurSpoiler: Boolean = false
    private val mCommentRecyclerViewAdapterCallback: CommentRecyclerViewAdapterCallback
    private val expandDrawable: Drawable?
    private val collapseDrawable: Drawable?

    private val mSecondaryTextColor: Int
    private val mPrimaryTextColor: Int
    private val mCommentTextColor: Int
    private val mCommentBackgroundColor: Int
    private val mDividerColor: Int
    private val mUsernameColor: Int

    /** The account's followed, saved and favourited users; see [UserMarkIcon]. */
    private var mUserMarks: UserMarks = UserMarks.EMPTY
    private val mSubmitterColor: Int
    private val mModeratorColor: Int
    private val mCurrentUserColor: Int
    private val mAuthorFlairTextColor: Int
    private val mRecoveredBackgroundColor: Int
    private val mRecoveredTextColor: Int
    private val mFlairBackgroundColor: Int
    private val mFlairTextColor: Int
    private val mUpvotedColor: Int
    private val mDownvotedColor: Int
    private val mSingleCommentThreadBackgroundColor: Int
    private val mVoteAndReplyUnavailableVoteButtonColor: Int
    private val mCommentIconAndInfoColor: Int
    private val mFullyCollapsedCommentBackgroundColor: Int
    private val verticalBlockColors: IntArray

    var searchedPosition: Int = RecyclerView.NO_POSITION
        private set

    private var canStartActivity: Boolean = true

    init {
        mActivity = activity
        mFragment = fragment
        mOauthRetrofit = oauthRetrofit
        mAccessToken = accessToken
        mAccountName = accountName
        mGlide = Glide.with(activity)
        mSecondaryTextColor = customThemeWrapper.secondaryTextColor
        mCommentTextColor = customThemeWrapper.commentColor
        val commentSpoilerBackgroundColor = mCommentTextColor or 0xFF000000.toInt()
        val linkColor = customThemeWrapper.linkColor
        val miscPlugin =
            object : AbstractMarkwonPlugin() {
                override fun beforeSetText(
                    textView: TextView,
                    markdown: Spanned,
                ) {
                    if (mActivity.contentTypeface != null) {
                        textView.typeface = mActivity.contentTypeface
                    }
                    textView.setTextColor(mCommentTextColor)
                    textView.setHighlightColor(Color.TRANSPARENT)
                }

                override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                    builder.linkResolver({ view, link ->
                        val currentPost = mPost
                        val intent = Intent(mActivity, LinkResolverActivity::class.java)
                        val uri = Uri.parse(link)
                        intent.setData(uri)
                        intent.putExtra(LinkResolverActivity.EXTRA_IS_NSFW, currentPost?.isNSFW == true)
                        mActivity.startActivity(intent)
                    })
                }

                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder.linkColor(linkColor)
                }
            }
        val onLinkLongClickListener =
            EvenBetterLinkMovementMethod.OnLinkLongClickListener callback@{ textView, url ->
                if (!activity.isDestroyed && !activity.isFinishing) {
                    val urlMenuBottomSheetFragment = UrlMenuBottomSheetFragment.newInstance(url)
                    urlMenuBottomSheetFragment.show(activity.supportFragmentManager, null)
                }
                return@callback true
            }
        mEmoteCloseBracketInlineProcessor = EmoteCloseBracketInlineProcessor()
        mEmotePlugin =
            EmotePlugin.create(
                activity,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                { mediaMetadata ->
                    val currentPost = mPost
                    val intent = Intent(activity, ViewImageOrGifActivity::class.java)
                    if (mediaMetadata.isGIF) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, mediaMetadata.original.url)
                    } else {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, mediaMetadata.original.url)
                    }
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, currentPost?.isNSFW == true)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, currentPost?.subredditName ?: "Unknown")
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mediaMetadata.fileName)
                    if (currentPost != null) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, currentPost.title)
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, currentPost.id)
                    }
                    if (canStartActivity) {
                        canStartActivity = false
                        activity.startActivity(intent)
                    }
                },
            )
        mCommentFaces =
            CommentFaces.create(
                activity,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
            )
        mImageAndGifPlugin = ImageAndGifPlugin()
        mVideoPlugin = VideoPlugin()
        mCommentMarkwon =
            MarkdownUtils.createFullRedditMarkwon(
                mActivity,
                miscPlugin,
                mEmoteCloseBracketInlineProcessor,
                mEmotePlugin,
                mCommentFaces.plugin,
                mImageAndGifPlugin,
                mVideoPlugin,
                mCommentTextColor,
                commentSpoilerBackgroundColor,
                onLinkLongClickListener,
            )

        mNeedBlurNsfw =
            nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(mAccountName, SharedPreferencesUtils.BLUR_NSFW_BASE), true)
        mDoNotBlurNsfwInNsfwSubreddits =
            nsfwAndSpoilerSharedPreferences.getBoolean(
                AccountScope.key(mAccountName, SharedPreferencesUtils.DO_NOT_BLUR_NSFW_IN_NSFW_SUBREDDITS),
                false,
            )
        mNeedBlurSpoiler =
            nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(mAccountName, SharedPreferencesUtils.BLUR_SPOILER_BASE), false)
        mImageAndGifEntry =
            ImageAndGifEntry(
                activity,
                mGlide,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                false,
                { mediaMetadata, commentId, postId, postTitle ->
                    val currentPost = mPost
                    val intent = Intent(activity, ViewImageOrGifActivity::class.java)
                    if (mediaMetadata.isGIF) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, mediaMetadata.original.url)
                    } else {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, mediaMetadata.original.url)
                    }
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_IS_NSFW, currentPost?.isNSFW == true)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, currentPost?.subredditName ?: "Unknown")
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mediaMetadata.fileName)
                    if (!postTitle.isNullOrEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, postTitle)
                    }
                    if (!commentId.isNullOrEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_COMMENT_ID_KEY, commentId)
                    }
                    if (!postId.isNullOrEmpty()) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, postId)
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
                        if (canStartActivity && mediaMetadata != null) {
                            canStartActivity = false

                            val intent = Intent(activity, ViewVideoActivity::class.java)
                            intent.setData(Uri.parse(mediaMetadata.original.url))
                            intent.putExtra(ViewVideoActivity.EXTRA_VIDEO_TYPE, ViewVideoActivity.VIDEO_TYPE_MARKDOWN_PARSED)
                            intent.putExtra(
                                ViewVideoActivity.EXTRA_VIDEO_DOWNLOAD_URL,
                                MediaMetadata.getDownloadUrlForMarkdownParsedVideo(mediaMetadata.original.url),
                            )
                            // mPost, not the constructor's post: the fragment builds this adapter before
                            // the post arrives and fills it in later via updatePost, so the captured
                            // parameter stays null on a post opened from a link.
                            if (currentPost != null) {
                                intent.putExtra(ViewVideoActivity.EXTRA_SUBREDDIT, currentPost.subredditName)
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
        recycledViewPool = RecyclerView.RecycledViewPool()
        mPost = post
        if (post != null) {
            mCommentFaces.prefetch(post.subredditName)
        }
        mCommentFaces.observe(activity, ::onCommentFacesLoaded)
        mLocale = locale
        mSingleCommentId = singleCommentId

        mVoteButtonsOnTheRight = sharedPreferences.getBoolean(SharedPreferencesUtils.VOTE_BUTTONS_ON_THE_RIGHT_KEY, false)
        mShowElapsedTime = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ELAPSED_TIME_KEY, false)
        mTimeFormatPattern =
            sharedPreferences.getString(SharedPreferencesUtils.TIME_FORMAT_KEY, SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE)
                ?: SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE
        mCommentToolbarHidden = sharedPreferences.getBoolean(SharedPreferencesUtils.COMMENT_TOOLBAR_HIDDEN, true)
        mCommentToolbarHideOnClick = sharedPreferences.getBoolean(SharedPreferencesUtils.COMMENT_TOOLBAR_HIDE_ON_CLICK, true)
        mSwapTapAndLong = sharedPreferences.getBoolean(SharedPreferencesUtils.SWAP_TAP_AND_LONG_COMMENTS, true)
        mShowCommentDivider = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_COMMENT_DIVIDER, false)
        mShowCommentTopPadding = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_COMMENT_TOP_PADDING, false)
        mCommentTopPaddingPx = Utils.convertDpToPixel(8f, activity).toInt()
        mDividerType = SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.COMMENT_DIVIDER_TYPE, "0")
        mShowAbsoluteNumberOfVotes = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ABSOLUTE_NUMBER_OF_VOTES, true)
        mFullyCollapseComment = sharedPreferences.getBoolean(SharedPreferencesUtils.FULLY_COLLAPSE_COMMENT, false)
        mShowOnlyOneCommentLevelIndicator =
            sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ONLY_ONE_COMMENT_LEVEL_INDICATOR, false)
        mShowAuthorAvatar = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_AUTHOR_AVATAR, false)
        mDisableProfileAvatarAnimation = sharedPreferences.getBoolean(SharedPreferencesUtils.DISABLE_PROFILE_AVATAR_ANIMATION, false)
        mShowUserPrefix = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_USER_PREFIX, false)
        mHideTheNumberOfVotes = sharedPreferences.getBoolean(SharedPreferencesUtils.HIDE_THE_NUMBER_OF_VOTES_IN_COMMENTS, false)
        // mDepthThreshold = sharedPreferences.getInt(SharedPreferencesUtils.SHOW_FEWER_TOOLBAR_OPTIONS_THRESHOLD, 5)

        mCommentRecyclerViewAdapterCallback = commentRecyclerViewAdapterCallback

        expandDrawable = Utils.getTintedDrawable(activity, R.drawable.ic_expand_more_grey_24dp, customThemeWrapper.commentIconAndInfoColor)
        collapseDrawable =
            Utils.getTintedDrawable(activity, R.drawable.ic_expand_less_grey_24dp, customThemeWrapper.commentIconAndInfoColor)

        mPrimaryTextColor = customThemeWrapper.primaryTextColor
        mDividerColor = customThemeWrapper.dividerColor
        mCommentBackgroundColor = customThemeWrapper.commentBackgroundColor
        mSubmitterColor = customThemeWrapper.submitter
        mModeratorColor = customThemeWrapper.moderator
        mCurrentUserColor = customThemeWrapper.currentUser
        mAuthorFlairTextColor = customThemeWrapper.authorFlairTextColor
        // The archive-recovery marker has no theme entry of its own; see RecoveredFlair for why it
        // borrows the NSFW chip's.
        mRecoveredBackgroundColor = customThemeWrapper.nsfwBackgroundColor
        mRecoveredTextColor = customThemeWrapper.nsfwTextColor
        // A user tag is drawn as a chip in the flair colours; see UserTagChip.
        mFlairBackgroundColor = customThemeWrapper.flairBackgroundColor
        mFlairTextColor = customThemeWrapper.flairTextColor
        mUsernameColor = customThemeWrapper.username
        mUpvotedColor = customThemeWrapper.upvoted
        mDownvotedColor = customThemeWrapper.downvoted
        mSingleCommentThreadBackgroundColor = customThemeWrapper.singleCommentThreadBackgroundColor
        mVoteAndReplyUnavailableVoteButtonColor = customThemeWrapper.voteAndReplyUnavailableButtonColor
        mCommentIconAndInfoColor = customThemeWrapper.commentIconAndInfoColor
        mFullyCollapsedCommentBackgroundColor = customThemeWrapper.fullyCollapsedCommentBackgroundColor

        verticalBlockColors =
            intArrayOf(
                customThemeWrapper.commentVerticalBarColor1,
                customThemeWrapper.commentVerticalBarColor2,
                customThemeWrapper.commentVerticalBarColor3,
                customThemeWrapper.commentVerticalBarColor4,
                customThemeWrapper.commentVerticalBarColor5,
                customThemeWrapper.commentVerticalBarColor6,
                customThemeWrapper.commentVerticalBarColor7,
            )
    }

    override fun getItemViewType(position: Int): Int {
        val comment = currentList.getOrNull(position) ?: return VIEW_TYPE_COMMENT
        if (comment.placeholderType == Comment.NOT_PLACEHOLDER) {
            if ((mFullyCollapseComment && !comment.isExpanded && comment.hasExpandedBefore()) ||
                (comment.isFilteredOut && !comment.hasExpandedBefore())
            ) {
                return VIEW_TYPE_COMMENT_FULLY_COLLAPSED
            }
            return VIEW_TYPE_COMMENT
        } else {
            return VIEW_TYPE_LOAD_MORE_CHILD_COMMENTS
        }
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        when (viewType) {
            VIEW_TYPE_COMMENT_FULLY_COLLAPSED -> {
                return CommentFullyCollapsedViewHolder(
                    ItemCommentFullyCollapsedBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                )
            }

            VIEW_TYPE_LOAD_MORE_CHILD_COMMENTS -> {
                return LoadMoreChildCommentsViewHolder(
                    ItemLoadMoreCommentsPlaceholderBinding.inflate(LayoutInflater.from(parent.context), parent, false),
                )
            }

            else -> {
                return CommentViewHolder(ItemCommentBinding.inflate(LayoutInflater.from(parent.context), parent, false))
            }
        }
    }

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        val currentPost = mPost
        val comment = currentList.getOrNull(position) ?: return
        mCommentRecyclerViewAdapterCallback.beforeBind(comment)

        if (holder is CommentBaseViewHolder) {
            if (comment.id == mSingleCommentId) {
                holder.itemView.setBackgroundColor(mSingleCommentThreadBackgroundColor)
            }

            var authorText = comment.author
            if (mShowUserPrefix) { // adding prefix
                authorText = "u/" + authorText
            }

            // Who the author is decides their colour, and the colour is settled before the
            // name is written because the followed/saved marker beside it is drawn in it.
            // Submitter, moderator and "you" are exclusive and in that order, as they were
            // when this sat below the flair; the else is what clears the previous comment's
            // colour and badge from a holder rebound in place, which every collapse, expand
            // and "load more" does without recycling it.
            val authorColor: Int
            val authorBadge: Int
            if (comment.isSubmitter) {
                authorColor = mSubmitterColor
                authorBadge = R.drawable.ic_mic_14dp
            } else if (comment.isModerator) {
                authorColor = mModeratorColor
                authorBadge = R.drawable.ic_verified_user_14dp
            } else if (comment.author == mAccountName) {
                authorColor = mCurrentUserColor
                authorBadge = R.drawable.ic_current_user_14dp
            } else {
                authorColor = mUsernameColor
                authorBadge = 0
            }

            val authorTextView = holder.authorTextView
            // An author-less comment keeps showing nothing, as it did.
            authorTextView.setText(
                if (authorText == null) {
                    null
                } else {
                    UserMarkIcon.appendTo(
                        mActivity,
                        authorText,
                        mUserMarks.of(comment.author),
                        authorColor,
                    )
                },
            )
            authorTextView.setTextColor(authorColor)
            authorTextView.setCompoundDrawablesWithIntrinsicBounds(
                if (authorBadge == 0) null else Utils.getTintedDrawable(mActivity, authorBadge, authorColor),
                null,
                null,
                null,
            )

            if (!comment.authorFlairHTML.isNullOrEmpty()) {
                holder.authorFlairTextView.visibility = View.VISIBLE
                Utils.setHTMLWithImageToTextView(holder.authorFlairTextView, comment.authorFlairHTML.orEmpty(), true)
                if (comment.isRecovered) {
                    // Read back after the HTML pass rather than parsed twice: the flair may carry
                    // inline emoji images that only setHTMLWithImageToTextView knows how to build.
                    val flairTextView = holder.authorFlairTextView
                    flairTextView.setText(
                        RecoveredFlair.prependTo(
                            mActivity,
                            flairTextView.text,
                            mRecoveredBackgroundColor,
                            mRecoveredTextColor,
                        ),
                    )
                }
            } else if (!comment.authorFlair.isNullOrEmpty()) {
                holder.authorFlairTextView.visibility = View.VISIBLE
                holder.authorFlairTextView.setText(
                    if (comment.isRecovered) {
                        RecoveredFlair.prependTo(
                            mActivity,
                            comment.authorFlair,
                            mRecoveredBackgroundColor,
                            mRecoveredTextColor,
                        )
                    } else {
                        comment.authorFlair
                    },
                )
            } else if (comment.isRecovered) {
                holder.authorFlairTextView.visibility = View.VISIBLE
                holder.authorFlairTextView.setText(
                    RecoveredFlair.label(
                        mActivity,
                        mRecoveredBackgroundColor,
                        mRecoveredTextColor,
                    ),
                )
            } else {
                // A holder is rebound to a different comment without being recycled whenever a
                // row shifts — which is every collapse, expand and "load more" — so onViewRecycled
                // is not enough to clear this. Without the else, the previous comment's flair
                // stays on screen, and now that a recovered comment shows its marker here, that
                // means a Recovered badge on a comment that was never recovered.
                holder.authorFlairTextView.visibility = View.GONE
            }

            // The tag goes at the front of the flair line, ahead of the Recovered marker and
            // the flair, once both have had their say about what the line holds — including
            // whether it is shown at all, which is why this is read back rather than rebuilt.
            val userTag = UserTags.get(comment.author)
            if (userTag != null) {
                val flairTextView = holder.authorFlairTextView
                val flair = if (flairTextView.visibility == View.VISIBLE) flairTextView.text else null
                flairTextView.text = UserTagChip.prependTo(mActivity, userTag, flair, mFlairBackgroundColor, mFlairTextColor)
                flairTextView.visibility = View.VISIBLE
            }

            if (mShowAuthorAvatar) bindAvatar(holder, holder.authorIconImageView, comment, position)

            if (mShowElapsedTime) {
                holder.commentTimeTextView.setText(Utils.getElapsedTime(mActivity, comment.commentTimeMillis))
            } else {
                holder.commentTimeTextView.text = Utils.getFormattedTime(mLocale, comment.commentTimeMillis, mTimeFormatPattern)
            }

            if (mCommentToolbarHidden) {
                holder.bottomConstraintLayout.layoutParams.height = 0
                // Assigned in both directions: leaving it untouched when votes are hidden left
                // the recycled row's visibility and score text in place, so a comment could
                // show the previous occupant's score.
                holder.topScoreTextView.setVisibility(if (mHideTheNumberOfVotes) View.GONE else View.VISIBLE)
            } else {
                holder.bottomConstraintLayout.layoutParams.height = LinearLayout.LayoutParams.WRAP_CONTENT
                holder.topScoreTextView.visibility = View.GONE
            }

            mEmoteCloseBracketInlineProcessor.setMediaMetadataMap(comment.mediaMetadataMap)
            mEmoteCloseBracketInlineProcessor.setCommentFaceLookup(mCommentFaces.lookup(comment.subredditName, CommentFaceContext.COMMENT))
            mImageAndGifPlugin.setMediaMetadataMap(comment.mediaMetadataMap)
            mImageAndGifEntry.setCurrentCommentId(comment.id)
            mImageAndGifEntry.setCurrentPostId(comment.linkId)
            // A thread response carries no link_title, so fall back to the post this screen
            // already holds.
            val linkTitle = comment.linkTitle ?: currentPost?.title
            mImageAndGifEntry.setCurrentPostTitle(linkTitle)
            mVideoEntry.setCurrentCommentId(comment.id)
            mVideoEntry.setCurrentPostId(comment.linkId)
            mVideoEntry.setCurrentPostTitle(linkTitle)
            mVideoPlugin.setMediaMetadataMap(comment.mediaMetadataMap)
            holder.mMarkwonAdapter.setMarkdown(mCommentMarkwon, comment.commentMarkdown.orEmpty())

            holder.mMarkwonAdapter.notifyDataSetChanged()

            if (!mHideTheNumberOfVotes) {
                val commentText: String
                // The header carries the same string as the fully-collapsed row, which a
                // comment switches to when collapsed. Leaving this empty for a score-hidden
                // comment dropped the word the collapsed row shows, and the badge next to it
                // then anchored somewhere else, so the pair jumped on collapse.
                val topScoreText: String
                if (comment.isScoreHidden) {
                    commentText = mActivity.getString(R.string.hidden)
                    topScoreText = commentText
                } else {
                    commentText =
                        Utils.getNVotes(
                            mShowAbsoluteNumberOfVotes,
                            comment.score + comment.voteType,
                        )
                    topScoreText = mActivity.getString(R.string.top_score, commentText)
                }
                holder.scoreTextView.text = commentText
                holder.topScoreTextView.text = topScoreText
            } else {
                holder.scoreTextView.text = mActivity.getString(R.string.vote)
            }

            // Child comment count badge next to the score when the comment is collapsed.
            // Kept independent of mHideTheNumberOfVotes so hiding votes does not hide the
            // child count (issue #219). The top badge belongs to the collapsed top row
            // (toolbar hidden), the bottom badge to the comment toolbar.
            // A comment that has children holds the badge's slot for its whole life and only
            // toggles INVISIBLE, never GONE. The slot no longer decides where the score sits -
            // the badge is anchored outside the vote group for that (issue #385) - but
            // CommentToolbar.requiredWidth() counts everything that is not GONE, so releasing
            // the slot would shrink the row's required width on expand and grow it again on
            // collapse. A row that is already close to its limit would then cross a compaction
            // level in one direction and back in the other, dropping and restoring the save
            // button or the chevron as the user toggles. childCount does not change when a
            // comment expands, so the reserved width is the width the badge comes back at.
            if (comment.hasReply() && comment.childCount > 0) {
                val childCountString = "+" + comment.childCount
                holder.topChildCountTextView.text = childCountString
                holder.childCountTextView.text = childCountString
                val slotVisibility = if (comment.isExpanded) View.INVISIBLE else View.VISIBLE
                holder.topChildCountTextView.visibility = if (mCommentToolbarHidden) slotVisibility else View.GONE
                holder.childCountTextView.visibility = if (mCommentToolbarHidden) View.GONE else slotVisibility
            } else {
                holder.topChildCountTextView.visibility = View.GONE
                holder.childCountTextView.visibility = View.GONE
            }

            if (comment.isEdited) {
                holder.editedTextView.visibility = View.VISIBLE
            } else {
                holder.editedTextView.visibility = View.GONE
            }

            holder.commentIndentationView.setShowOnlyOneDivider(mShowOnlyOneCommentLevelIndicator)
            holder.commentIndentationView.setLevelAndColors(comment.depth, verticalBlockColors)
            // The reply button is never hidden. When the row runs out of room CommentToolbar
            // drops the options that are also reachable from the overflow sheet and then shrinks
            // the icons, so there is nothing left for a depth threshold to decide.
            holder.replyButton.visibility = View.VISIBLE

            if (comment.hasReply()) {
                if (comment.isExpanded) {
                    holder.expandButton.setCompoundDrawablesWithIntrinsicBounds(collapseDrawable, null, null, null)
                } else {
                    holder.expandButton.setCompoundDrawablesWithIntrinsicBounds(expandDrawable, null, null, null)
                }
            }
            holder.bottomConstraintLayout.setOptionalVisibility(true, comment.hasReply())

            when (comment.voteType) {
                Comment.VOTE_TYPE_UPVOTE -> {
                    holder.upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                    holder.upvoteButton.iconTint = ColorStateList.valueOf(mUpvotedColor)
                    holder.scoreTextView.setTextColor(mUpvotedColor)
                    holder.topScoreTextView.setTextColor(mUpvotedColor)
                }

                Comment.VOTE_TYPE_DOWNVOTE -> {
                    holder.downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                    holder.downvoteButton.iconTint = ColorStateList.valueOf(mDownvotedColor)
                    holder.scoreTextView.setTextColor(mDownvotedColor)
                    holder.topScoreTextView.setTextColor(mDownvotedColor)
                }
            }

            if (currentPost?.isArchived == true) {
                holder.replyButton.iconTint = ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor)
                holder.upvoteButton.iconTint = ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor)
                holder.scoreTextView.setTextColor(mVoteAndReplyUnavailableVoteButtonColor)
                holder.downvoteButton.iconTint = ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor)
            }

            if (currentPost?.isLocked == true || comment.isLocked) {
                holder.replyButton.iconTint = ColorStateList.valueOf(mVoteAndReplyUnavailableVoteButtonColor)
            }

            if (comment.isSaved) {
                holder.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
            } else {
                holder.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
            }

            if (position == searchedPosition) {
                holder.itemView.setBackgroundColor(Color.parseColor("#03A9F4"))
            }

            applyParentDividerTopMargin(holder.itemView, comment)
        } else if (holder is CommentFullyCollapsedViewHolder) {
            var authorText = comment.author
            if (mShowUserPrefix) { // adding prefix
                authorText = "u/" + authorText
            }
            // No flair line in this row, so the marker and the tag follow the name on its one
            // line. An author-less comment keeps showing nothing, as it did.
            holder.binding.userNameTextViewItemCommentFullyCollapsed.setText(
                if (authorText == null) {
                    null
                } else {
                    UserTagChip.appendTo(
                        mActivity,
                        UserMarkIcon.appendTo(
                            mActivity,
                            authorText,
                            mUserMarks.of(comment.author),
                            mUsernameColor,
                        ),
                        comment.author,
                        mFlairBackgroundColor,
                        mFlairTextColor,
                    )
                },
            )

            if (mShowAuthorAvatar) bindAvatar(holder, holder.binding.authorIconImageViewItemCommentFullyCollapsed, comment, position)

            if (comment.childCount > 0) {
                holder.binding.childCountTextViewItemCommentFullyCollapsed.text = "+" + comment.childCount
            }
            // CollapsedCommentHeader drops the trailing metadata from the measure pass when the
            // row runs out of room, so the child count's own visibility is its to decide.
            holder.binding.headerLinearLayoutItemCommentFullyCollapsed
                .setOptionalVisibility(comment.childCount > 0)
            if (mShowElapsedTime) {
                holder.binding.timeTextViewItemCommentFullyCollapsed.text = Utils.getElapsedTime(mActivity, comment.commentTimeMillis)
            } else {
                holder.binding.timeTextViewItemCommentFullyCollapsed.text =
                    Utils.getFormattedTime(mLocale, comment.commentTimeMillis, mTimeFormatPattern)
            }
            // Mirrors the full row's header, which a comment switches away from when it
            // collapses into this one. That row shows no score at all once vote counts are
            // hidden, so "Vote" here - a call to action with no vote buttons beside it - both
            // says nothing and moves the child count badge, which anchors to the score.
            if (mHideTheNumberOfVotes) {
                holder.binding.scoreTextViewItemCommentFullyCollapsed.visibility = View.GONE
            } else {
                holder.binding.scoreTextViewItemCommentFullyCollapsed.visibility = View.VISIBLE
                holder.binding.scoreTextViewItemCommentFullyCollapsed.setText(
                    if (comment.isScoreHidden) {
                        mActivity.getString(R.string.hidden)
                    } else {
                        mActivity.getString(
                            R.string.top_score,
                            Utils.getNVotes(mShowAbsoluteNumberOfVotes, comment.score + comment.voteType),
                        )
                    },
                )
            }
            holder.binding.verticalBlockIndentationItemCommentFullyCollapsed.setShowOnlyOneDivider(mShowOnlyOneCommentLevelIndicator)
            holder.binding.verticalBlockIndentationItemCommentFullyCollapsed.setLevelAndColors(comment.depth, verticalBlockColors)

            applyParentDividerTopMargin(holder.itemView, comment)
        } else if (holder is LoadMoreChildCommentsViewHolder) {
            val placeholder = comment
            holder.binding.verticalBlockIndentationItemLoadMoreCommentsPlaceholder.setShowOnlyOneDivider(mShowOnlyOneCommentLevelIndicator)
            holder.binding.verticalBlockIndentationItemLoadMoreCommentsPlaceholder.setLevelAndColors(placeholder.depth, verticalBlockColors)

            if (placeholder.placeholderType == Comment.PLACEHOLDER_LOAD_MORE_COMMENTS) {
                if (placeholder.isLoadingMoreChildren) {
                    holder.binding.placeholderTextViewItemLoadMoreComments.setText(R.string.loading)
                } else if (placeholder.isLoadMoreChildrenFailed) {
                    holder.binding.placeholderTextViewItemLoadMoreComments.setText(R.string.comment_load_more_comments_failed)
                } else {
                    holder.binding.placeholderTextViewItemLoadMoreComments.setText(R.string.comment_load_more_comments)
                }
            } else {
                holder.binding.placeholderTextViewItemLoadMoreComments.setText(R.string.comment_continue_thread)
            }
        }
    }

    private val avatarCorners = RoundedCornersTransformation(72, 0)

    private fun bindAvatar(
        holder: RecyclerView.ViewHolder,
        image: ImageView,
        comment: Comment,
        position: Int,
    ) {
        val url = comment.authorIconUrl
        if (url != null || comment.authorFullName.isNullOrEmpty()) {
            showAvatar(image, url)
            return
        }
        val comments = currentList
        if (position !in comments.indices) return
        val end = minOf(comments.size, position + UserProfileImagesBatchLoader.BATCH_SIZE)
        mFragment.loadIcon(comments.subList(position, end)) { authorFullName, iconUrl ->
            val current = currentList.getOrNull(holder.bindingAdapterPosition) ?: return@loadIcon
            if (authorFullName == comment.authorFullName) comment.authorIconUrl = iconUrl
            if (authorFullName == current.authorFullName && !mActivity.isDestroyed) showAvatar(image, iconUrl)
        }
    }

    private fun showAvatar(
        image: ImageView,
        url: String?,
    ) {
        val fallback = mGlide.load(R.drawable.subreddit_default_icon).transform(avatarCorners)
        if (mDisableProfileAvatarAnimation) {
            mGlide
                .asBitmap()
                .load(url)
                .transform(avatarCorners)
                .error(fallback)
                .into(image)
        } else {
            mGlide
                .load(url)
                .transform(avatarCorners)
                .error(fallback)
                .into(image)
        }
    }

    fun setCanStartActivity(canStartActivity: Boolean) {
        this.canStartActivity = canStartActivity
    }

    val visibleComments: ArrayList<Comment>
        get() = ArrayList(currentList)

    fun initiallyLoading() {
        resetSearchedPosition(false)
    }

    /**
     * A comment and the replies below it, deepest first and capped at ten, which is what the
     * share-as-image-with-thread picture is made of. The list is in display order, so the thread
     * is the run of rows after this one that are indented further than it.
     */
    private fun threadUnder(
        comment: Comment,
        position: Int,
    ): ArrayList<Comment> {
        val comments = currentList
        val thread = ArrayList<Comment>(10)
        thread.add(comment)
        for (i in position + 1 until comments.size) {
            if (thread.size >= 10) break
            val child = comments[i]
            if (child == null) break
            if (child.depth <= comment.depth) break
            thread.add(child)
        }
        return thread
    }

    /**
     * Runs the action a swipe landed on. Which of the direction's three levels was reached is the
     * fragment's decision; by the time it gets here it is one action on one comment.
     */
    fun onItemSwipe(
        viewHolder: RecyclerView.ViewHolder,
        action: Int,
    ) {
        if (viewHolder !is CommentBaseViewHolder) {
            return
        }
        val holder = viewHolder
        val position = holder.bindingAdapterPosition
        if (position == RecyclerView.NO_POSITION) {
            return
        }
        val comment = currentList.getOrNull(position)
        if (comment == null) {
            return
        }

        when (action) {
            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_UPVOTE -> {
                holder.upvoteButton.performClick()
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_DOWNVOTE -> {
                holder.downvoteButton.performClick()
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SAVE -> {
                holder.saveButton.performClick()
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_REPLY -> {
                if (holder.replyButton.visibility == View.VISIBLE) {
                    holder.replyButton.performClick()
                }
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SHARE -> {
                val permalink = comment.permalink
                if (permalink != null) {
                    mActivity.shareLink(permalink)
                }
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_PROFILE -> {
                val intent = Intent(mActivity, ViewUserDetailActivity::class.java)
                intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, comment.author)
                mActivity.startActivity(intent)
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SHARE_AS_IMAGE -> {
                shareCommentAsScreenshot(mActivity, comment)
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SHARE_AS_IMAGE_WITH_THREAD -> {
                val currentPost = mPost
                if (currentPost == null) {
                    // No post to head the picture with, so the comment on its own is all of it.
                    shareCommentAsScreenshot(mActivity, comment)
                } else {
                    sharePostWithCommentsAsScreenshot(
                        mActivity,
                        currentPost,
                        threadUnder(comment, position),
                        mActivity.customThemeWrapper,
                        mActivity.resources.configuration.locales[0],
                        mActivity.defaultSharedPreferences.getString(
                            SharedPreferencesUtils.TIME_FORMAT_KEY,
                            SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE,
                        ) ?: SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE,
                        SaveMemoryCenterInisdeDownsampleStrategy(
                            SharedPreferencesUtils.getInt(
                                mActivity.defaultSharedPreferences,
                                SharedPreferencesUtils.POST_FEED_MAX_RESOLUTION,
                                "5000000",
                            ),
                        ),
                    )
                }
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SET_REMINDER -> {
                val linkId = comment.linkId
                if (linkId != null) {
                    SetReminderActivity.startReminderActivity(mActivity, linkId, comment)
                }
            }
        }
    }

    fun highlightSearchResult(searchedPosition: Int) {
        this.searchedPosition = searchedPosition
        if (searchedPosition in currentList.indices) notifyItemChanged(searchedPosition)
    }

    fun resetSearchedPosition(notifyOldSearchedPosition: Boolean) {
        if (notifyOldSearchedPosition && searchedPosition in currentList.indices) {
            notifyItemChanged(searchedPosition)
        }
        searchedPosition = RecyclerView.NO_POSITION
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is CommentBaseViewHolder) {
            holder.itemView.setBackgroundColor(mCommentBackgroundColor)
            holder.authorTextView.setTextColor(mUsernameColor)
            holder.authorFlairTextView.visibility = View.GONE
            holder.authorTextView.setCompoundDrawablesWithIntrinsicBounds(null, null, null, null)
            mGlide.clear(holder.authorIconImageView)
            holder.topScoreTextView.setTextColor(mSecondaryTextColor)
            holder.expandButton.visibility = View.GONE
            holder.upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
            holder.upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            holder.scoreTextView.setTextColor(mCommentIconAndInfoColor)
            holder.downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
            holder.downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            holder.expandButton.text = ""
            holder.topChildCountTextView.visibility = View.GONE
            holder.childCountTextView.visibility = View.GONE
            holder.replyButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            val params = holder.itemView.layoutParams as RecyclerView.LayoutParams
            params.setMargins(0, 0, 0, 0)
        }
    }

    fun setDataSavingMode(dataSavingMode: Boolean): Boolean {
        // Each plugin must see the new mode, even when an earlier one changed.
        val emotesChanged = mEmotePlugin.setDataSavingMode(dataSavingMode)
        val imagesChanged = mImageAndGifEntry.setDataSavingMode(dataSavingMode)
        val facesChanged = mCommentFaces.setDataSavingMode(dataSavingMode)
        return emotesChanged || imagesChanged || facesChanged
    }

    /**
     * Rebinds the comments from `subreddit` that may hold a face, now that its stylesheet
     * has arrived. Only those: a rebind restarts a comment's autoplaying GIFs.
     */
    private fun onCommentFacesLoaded(subreddit: String) {
        val comments = currentList
        for (i in comments.indices) {
            val comment = comments[i]
            if (comment != null && subreddit.equals(comment.subredditName, ignoreCase = true) &&
                CommentFaces.mayContainFace(comment.commentMarkdown)
            ) {
                notifyItemChanged(i, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE)
            }
        }
    }

    /**
     * Rebinds the comments by `username`, whose tag has just changed — or every comment
     * when `username` is null, which is every tag going at once. Only those: a rebind
     * restarts a comment's autoplaying GIFs, and the other comments have nothing new to show.
     */
    fun notifyUserTagChanged(username: String?) {
        if (username == null) {
            notifyDataSetChanged()
            return
        }
        val comments = currentList
        for (i in comments.indices) {
            val comment = comments[i]
            if (comment != null && username.equals(comment.author, ignoreCase = true)) {
                notifyItemChanged(i)
            }
        }
    }

    /**
     * Takes the new list of followed, saved and favourited users and rebinds the comments whose
     * author moved between them, leaving the rest of the thread where it is.
     */
    fun setUserMarks(userMarks: UserMarks) {
        val changes = userMarks.changedFrom(mUserMarks)
        mUserMarks = userMarks
        if (changes.isEmpty) {
            return
        }
        val comments = currentList
        for (i in comments.indices) {
            val comment = comments[i]
            if (comment != null && changes.affects(comment.author)) {
                notifyItemChanged(i)
            }
        }
    }

    fun setAutoplayCommentGif(autoplayCommentGif: Boolean) {
        mImageAndGifEntry.setAutoplayCommentGif(autoplayCommentGif)
        mEmotePlugin.setAutoplayCommentGif(autoplayCommentGif)
    }

    fun updatePost(post: Post) {
        val previousPost = mPost
        mPost = post
        mCommentFaces.prefetch(post.subredditName)
        applyImageBlur()

        // Bound rows read isArchived()/isLocked() for the vote and reply tint, and applyImageBlur()
        // decides the blur used while rendering comment images, so those four have to reach the
        // rows that are already on screen. Nothing else notifies for them: the caller runs this on
        // every data emission, and the full ConcatAdapter invalidation that used to cover it is
        // gone now that the status adapter only notifies when its own state moves.
        if (previousPost == null ||
            previousPost.isArchived != post.isArchived ||
            previousPost.isLocked != post.isLocked ||
            previousPost.isNSFW != post.isNSFW ||
            previousPost.isSpoiler != post.isSpoiler
        ) {
            notifyItemRangeChanged(0, itemCount)
        }
    }

    fun setBlurNsfwAndDoNotBlurNsfwInNsfwSubreddits(
        needBlurNsfw: Boolean,
        doNotBlurNsfwInNsfwSubreddits: Boolean,
    ) {
        mNeedBlurNsfw = needBlurNsfw
        mDoNotBlurNsfwInNsfwSubreddits = doNotBlurNsfwInNsfwSubreddits
        applyImageBlur()
    }

    fun setBlurSpoiler(needBlurSpoiler: Boolean) {
        mNeedBlurSpoiler = needBlurSpoiler
        applyImageBlur()
    }

    private fun applyImageBlur() {
        val post = mPost
        if (post == null) {
            return
        }
        mImageAndGifEntry.setBlurImage(
            (
                post.isNSFW && mNeedBlurNsfw &&
                    !(mDoNotBlurNsfwInNsfwSubreddits && mFragment.getIsNsfwSubreddit())
            ) ||
                (post.isSpoiler && mNeedBlurSpoiler),
        )
    }

    interface CommentRecyclerViewAdapterCallback {
        fun toggleExpandComment(position: Int): Boolean

        fun collapseComment(position: Int)

        fun fetchMoreChildComments(position: Int)

        /**
         * Called for a comment about to be bound, so an archived body that arrived after the list
         * was drawn can be written in at the one moment its row is not on screen.
         */
        fun beforeBind(comment: Comment)
    }

    open inner class CommentBaseViewHolder(
        val binding: ItemCommentBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        val linearLayout = binding.linearLayoutItemComment
        val authorIconImageView = binding.authorIconImageViewItemPostComment
        val authorTextView = binding.authorTextViewItemPostComment
        val authorFlairTextView = binding.authorFlairTextViewItemPostComment
        val commentTimeTextView = binding.commentTimeTextViewItemPostComment
        val topScoreTextView = binding.topScoreTextViewItemPostComment
        val topChildCountTextView = binding.topChildCountTextViewItemPostComment
        val childCountTextView = binding.childCountTextViewItemPostComment
        val commentMarkdownView = binding.commentMarkdownViewItemPostComment
        val editedTextView = binding.editedTextViewItemPostComment
        val bottomConstraintLayout = binding.bottomConstraintLayoutItemPostComment
        val upvoteButton = binding.upvoteButtonItemPostComment
        val scoreTextView = binding.scoreTextViewItemPostComment
        val downvoteButton = binding.downvoteButtonItemPostComment
        val placeholder = binding.placeholderItemPostComment
        val moreButton = binding.moreButtonItemPostComment
        val saveButton = binding.saveButtonItemPostComment
        val expandButton = binding.expandButtonItemPostComment
        val replyButton = binding.replyButtonItemPostComment
        val commentIndentationView = binding.verticalBlockIndentationItemComment
        val commentDivider = binding.dividerItemComment
        val mMarkwonAdapter: CustomMarkwonAdapter

        init {
            val commentTopMargin = if (mShowCommentTopPadding) mCommentTopPaddingPx else 0
            applyCommentTopMargin(linearLayout)
            val markdownLayoutParams = commentMarkdownView.layoutParams as ViewGroup.MarginLayoutParams
            markdownLayoutParams.topMargin = commentTopMargin
            commentMarkdownView.setLayoutParams(markdownLayoutParams)

            if (mVoteButtonsOnTheRight) {
                val constraintSet = ConstraintSet()
                constraintSet.clone(bottomConstraintLayout)
                constraintSet.clear(upvoteButton.id, ConstraintSet.START)
                constraintSet.clear(upvoteButton.id, ConstraintSet.END)
                constraintSet.clear(childCountTextView.id, ConstraintSet.START)
                constraintSet.clear(childCountTextView.id, ConstraintSet.END)
                constraintSet.clear(scoreTextView.id, ConstraintSet.START)
                constraintSet.clear(scoreTextView.id, ConstraintSet.END)
                constraintSet.clear(downvoteButton.id, ConstraintSet.START)
                constraintSet.clear(downvoteButton.id, ConstraintSet.END)
                constraintSet.clear(expandButton.id, ConstraintSet.START)
                constraintSet.clear(expandButton.id, ConstraintSet.END)
                constraintSet.clear(saveButton.id, ConstraintSet.START)
                constraintSet.clear(saveButton.id, ConstraintSet.END)
                constraintSet.clear(replyButton.id, ConstraintSet.START)
                constraintSet.clear(replyButton.id, ConstraintSet.END)
                constraintSet.clear(moreButton.id, ConstraintSet.START)
                constraintSet.clear(moreButton.id, ConstraintSet.END)
                // Mirror of the XML order, so the badge stays on the placeholder side of the vote
                // group here too and the score keeps the centre line between the two arrows: the
                // group reads placeholder, badge, upvote, score, downvote against the end edge.
                constraintSet.connect(upvoteButton.id, ConstraintSet.END, scoreTextView.id, ConstraintSet.START)
                constraintSet.connect(upvoteButton.id, ConstraintSet.START, childCountTextView.id, ConstraintSet.END)
                constraintSet.connect(childCountTextView.id, ConstraintSet.START, placeholder.id, ConstraintSet.END)
                constraintSet.connect(childCountTextView.id, ConstraintSet.END, upvoteButton.id, ConstraintSet.START)
                constraintSet.connect(scoreTextView.id, ConstraintSet.END, downvoteButton.id, ConstraintSet.START)
                constraintSet.connect(scoreTextView.id, ConstraintSet.START, upvoteButton.id, ConstraintSet.END)
                constraintSet.connect(downvoteButton.id, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                constraintSet.connect(downvoteButton.id, ConstraintSet.START, scoreTextView.id, ConstraintSet.END)
                constraintSet.connect(placeholder.id, ConstraintSet.END, childCountTextView.id, ConstraintSet.START)
                constraintSet.connect(placeholder.id, ConstraintSet.START, moreButton.id, ConstraintSet.END)
                constraintSet.connect(moreButton.id, ConstraintSet.START, expandButton.id, ConstraintSet.END)
                constraintSet.connect(moreButton.id, ConstraintSet.END, placeholder.id, ConstraintSet.START)
                constraintSet.connect(expandButton.id, ConstraintSet.START, saveButton.id, ConstraintSet.END)
                constraintSet.connect(expandButton.id, ConstraintSet.END, moreButton.id, ConstraintSet.START)
                constraintSet.connect(saveButton.id, ConstraintSet.START, replyButton.id, ConstraintSet.END)
                constraintSet.connect(saveButton.id, ConstraintSet.END, expandButton.id, ConstraintSet.START)
                constraintSet.connect(replyButton.id, ConstraintSet.START, ConstraintSet.PARENT_ID, ConstraintSet.START)
                constraintSet.connect(replyButton.id, ConstraintSet.END, saveButton.id, ConstraintSet.START)
                constraintSet.applyTo(bottomConstraintLayout)
            }

            if (linearLayout.layoutTransition != null) {
                linearLayout.layoutTransition.setAnimateParentHierarchy(false)
            }

            if (mShowCommentDivider) {
                if (mDividerType == DIVIDER_NORMAL) {
                    commentDivider.setBackgroundColor(mDividerColor)
                    commentDivider.visibility = View.VISIBLE
                }
            }

            if (mActivity.typeface != null) {
                authorTextView.typeface = mActivity.typeface
                commentTimeTextView.typeface = mActivity.typeface
                authorFlairTextView.typeface = mActivity.typeface
                topScoreTextView.typeface = mActivity.typeface
                editedTextView.typeface = mActivity.typeface
                scoreTextView.typeface = mActivity.typeface
                expandButton.typeface = mActivity.typeface
            }

            if (mShowAuthorAvatar) {
                authorIconImageView.visibility = View.VISIBLE
            } else {
                (authorTextView.layoutParams as ConstraintLayout.LayoutParams).leftMargin = 0
                (authorFlairTextView.layoutParams as ConstraintLayout.LayoutParams).leftMargin = 0
            }

            commentMarkdownView.setRecycledViewPool(recycledViewPool)
            val linearLayoutManager =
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
                )
            commentMarkdownView.setLayoutManager(linearLayoutManager)
            mMarkwonAdapter = MarkdownUtils.createCustomTablesAndImagesAdapter(mActivity, mImageAndGifEntry, mVideoEntry)
            commentMarkdownView.setAdapter(mMarkwonAdapter)

            itemView.setBackgroundColor(mCommentBackgroundColor)
            authorTextView.setTextColor(mUsernameColor)
            commentTimeTextView.setTextColor(mSecondaryTextColor)
            authorFlairTextView.setTextColor(mAuthorFlairTextColor)
            topScoreTextView.setTextColor(mSecondaryTextColor)
            editedTextView.setTextColor(mSecondaryTextColor)
            commentDivider.setBackgroundColor(mDividerColor)
            upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            scoreTextView.setTextColor(mCommentIconAndInfoColor)
            downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            moreButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            expandButton.setTextColor(mCommentIconAndInfoColor)
            saveButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            replyButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)

            // Style the child comment count badges as rounded bubbles.
            for (childCountBadge in arrayOf(topChildCountTextView, childCountTextView)) {
                styleChildCountBadge(childCountBadge)
            }

            authorFlairTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                authorTextView.performClick()
            }

            editedTextView.setOnClickListener click@{ view ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val comment = currentList.getOrNull(bindingAdapterPosition)
                if (comment != null) {
                    Toast
                        .makeText(
                            view.context,
                            view.context.getString(
                                R.string.edited_time,
                                if (mShowElapsedTime) {
                                    Utils.getElapsedTime(
                                        mActivity,
                                        comment.editedTimeMillis,
                                    )
                                } else {
                                    Utils.getFormattedTime(mLocale, comment.editedTimeMillis, mTimeFormatPattern)
                                },
                            ),
                            Toast.LENGTH_SHORT,
                        ).show()
                }
            }

            moreButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost
                val comment = currentList.getOrNull(bindingAdapterPosition)
                if (comment != null) {
                    val bundle = Bundle()
                    if (currentPost != null && !currentPost.isArchived && !currentPost.isLocked && (comment.author == mAccountName)) {
                        bundle.putBoolean(CommentMoreBottomSheetFragment.EXTRA_EDIT_AND_DELETE_AVAILABLE, true)
                    }
                    bundle.putParcelable(CommentMoreBottomSheetFragment.EXTRA_COMMENT, comment)
                    bundle.putInt(CommentMoreBottomSheetFragment.EXTRA_POSITION, bindingAdapterPosition)
                    bundle.putBoolean(CommentMoreBottomSheetFragment.EXTRA_IS_NSFW, currentPost?.isNSFW == true)
                    bundle.putBoolean(
                        CommentMoreBottomSheetFragment.EXTRA_SHOW_REPLY_OPTION,
                        currentPost != null && !currentPost.isArchived && !currentPost.isLocked && !comment.isLocked,
                    )
                    bundle.putParcelable(CommentMoreBottomSheetFragment.EXTRA_POST, currentPost)
                    bundle.putParcelableArrayList(
                        CommentMoreBottomSheetFragment.EXTRA_THREAD_COMMENTS,
                        threadUnder(comment, bindingAdapterPosition),
                    )
                    val commentMoreBottomSheetFragment = CommentMoreBottomSheetFragment()
                    commentMoreBottomSheetFragment.arguments = bundle
                    commentMoreBottomSheetFragment.show(mFragment.childFragmentManager, commentMoreBottomSheetFragment.tag)
                }
            }

            replyButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost

                if (mAccountName == Account.ANONYMOUS_ACCOUNT) {
                    Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show()
                    return@click
                }

                if (currentPost == null) return@click

                if (currentPost.isArchived) {
                    Toast.makeText(mActivity, R.string.archived_post_reply_unavailable, Toast.LENGTH_SHORT).show()
                    return@click
                }

                if (currentPost.isLocked) {
                    Toast.makeText(mActivity, R.string.locked_post_reply_unavailable, Toast.LENGTH_SHORT).show()
                    return@click
                }

                val comment = currentList.getOrNull(bindingAdapterPosition)
                if (comment != null) {
                    if (comment.isLocked) {
                        Toast.makeText(mActivity, R.string.locked_comment_reply_unavailable, Toast.LENGTH_SHORT).show()
                        return@click
                    }

                    val intent = Intent(mActivity, CommentActivity::class.java)
                    intent.putExtra(CommentActivity.EXTRA_PARENT_DEPTH_KEY, comment.depth + 1)
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_AUTHOR_KEY, comment.author)
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_MARKDOWN_KEY, comment.commentMarkdown)
                    intent.putExtra(CommentActivity.EXTRA_COMMENT_PARENT_BODY_KEY, comment.commentRawText)
                    intent.putExtra(CommentActivity.EXTRA_PARENT_FULLNAME_KEY, comment.fullName)
                    intent.putExtra(CommentActivity.EXTRA_SUBREDDIT_NAME_KEY, currentPost.subredditName)
                    intent.putExtra(CommentActivity.EXTRA_IS_REPLYING_KEY, true)

                    intent.putExtra(CommentActivity.EXTRA_PARENT_POSITION_KEY, bindingAdapterPosition)
                    mFragment.startActivityForResult(intent, CommentActivity.WRITE_COMMENT_REQUEST_CODE)
                }
            }

            upvoteButton.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click
                if (currentPost.isArchived) {
                    Toast.makeText(mActivity, R.string.archived_post_vote_unavailable, Toast.LENGTH_SHORT).show()
                    return@click
                }

                if (mAccountName == Account.ANONYMOUS_ACCOUNT) {
                    Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show()
                    return@click
                }

                val comment = currentList.getOrNull(bindingAdapterPosition)
                if (comment != null) {
                    val previousVoteType = comment.voteType
                    val newVoteType: String

                    downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                    downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)

                    if (previousVoteType != Comment.VOTE_TYPE_UPVOTE) {
                        // Not upvoted before
                        comment.voteType = Comment.VOTE_TYPE_UPVOTE
                        newVoteType = APIUtils.DIR_UPVOTE
                        upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                        upvoteButton.iconTint = ColorStateList.valueOf(mUpvotedColor)
                        scoreTextView.setTextColor(mUpvotedColor)
                        topScoreTextView.setTextColor(mUpvotedColor)
                    } else {
                        // Upvoted before
                        comment.voteType = Comment.VOTE_TYPE_NO_VOTE
                        newVoteType = APIUtils.DIR_UNVOTE
                        upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                        upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                        scoreTextView.setTextColor(mCommentIconAndInfoColor)
                        topScoreTextView.setTextColor(mSecondaryTextColor)
                    }

                    if (!comment.isScoreHidden && !mHideTheNumberOfVotes) {
                        scoreTextView.setText(
                            Utils.getNVotes(
                                mShowAbsoluteNumberOfVotes,
                                comment.score + comment.voteType,
                            ),
                        )
                        topScoreTextView.setText(
                            mActivity.getString(
                                R.string.top_score,
                                Utils.getNVotes(
                                    mShowAbsoluteNumberOfVotes,
                                    comment.score + comment.voteType,
                                ),
                            ),
                        )
                    }

                    VoteThing.voteThing(
                        mActivity,
                        mOauthRetrofit,
                        mAccessToken,
                        object : VoteThing.VoteThingListener {
                            override fun onVoteThingSuccess(position: Int) {
                                val currentPosition = bindingAdapterPosition
                                if (newVoteType == APIUtils.DIR_UPVOTE) {
                                    comment.voteType = Comment.VOTE_TYPE_UPVOTE
                                    if (currentPosition == position && currentList.getOrNull(position) === comment) {
                                        upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                                        upvoteButton.iconTint = ColorStateList.valueOf(mUpvotedColor)
                                        scoreTextView.setTextColor(mUpvotedColor)
                                        topScoreTextView.setTextColor(mUpvotedColor)
                                    }
                                } else {
                                    comment.voteType = Comment.VOTE_TYPE_NO_VOTE
                                    if (currentPosition == position && currentList.getOrNull(position) === comment) {
                                        upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                                        upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                                        scoreTextView.setTextColor(mCommentIconAndInfoColor)
                                        topScoreTextView.setTextColor(mSecondaryTextColor)
                                    }
                                }

                                if (currentPosition == position && currentList.getOrNull(position) === comment) {
                                    downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                                    downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                                    if (!comment.isScoreHidden && !mHideTheNumberOfVotes) {
                                        scoreTextView.setText(
                                            Utils.getNVotes(
                                                mShowAbsoluteNumberOfVotes,
                                                comment.score + comment.voteType,
                                            ),
                                        )
                                        topScoreTextView.setText(
                                            mActivity.getString(
                                                R.string.top_score,
                                                Utils.getNVotes(
                                                    mShowAbsoluteNumberOfVotes,
                                                    comment.score + comment.voteType,
                                                ),
                                            ),
                                        )
                                    }
                                }
                            }

                            override fun onVoteThingFail(position: Int) {
                            }
                        },
                        comment.fullName,
                        newVoteType,
                        bindingAdapterPosition,
                    )
                }
            }

            scoreTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                upvoteButton.performClick()
            }

            downvoteButton.setOnClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                val currentPost = mPost ?: return@click
                if (currentPost.isArchived) {
                    Toast.makeText(mActivity, R.string.archived_post_vote_unavailable, Toast.LENGTH_SHORT).show()
                    return@click
                }

                if (mAccountName == Account.ANONYMOUS_ACCOUNT) {
                    Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show()
                    return@click
                }

                val comment = currentList.getOrNull(position)
                if (comment != null) {
                    val previousVoteType = comment.voteType
                    val newVoteType: String

                    upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                    upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)

                    if (previousVoteType != Comment.VOTE_TYPE_DOWNVOTE) {
                        // Not downvoted before
                        comment.voteType = Comment.VOTE_TYPE_DOWNVOTE
                        newVoteType = APIUtils.DIR_DOWNVOTE
                        downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                        downvoteButton.iconTint = ColorStateList.valueOf(mDownvotedColor)
                        scoreTextView.setTextColor(mDownvotedColor)
                        topScoreTextView.setTextColor(mDownvotedColor)
                    } else {
                        // Downvoted before
                        comment.voteType = Comment.VOTE_TYPE_NO_VOTE
                        newVoteType = APIUtils.DIR_UNVOTE
                        downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                        downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                        scoreTextView.setTextColor(mCommentIconAndInfoColor)
                        topScoreTextView.setTextColor(mSecondaryTextColor)
                    }

                    if (!comment.isScoreHidden && !mHideTheNumberOfVotes) {
                        scoreTextView.setText(
                            Utils.getNVotes(
                                mShowAbsoluteNumberOfVotes,
                                comment.score + comment.voteType,
                            ),
                        )
                        topScoreTextView.setText(
                            mActivity.getString(
                                R.string.top_score,
                                Utils.getNVotes(
                                    mShowAbsoluteNumberOfVotes,
                                    comment.score + comment.voteType,
                                ),
                            ),
                        )
                    }

                    VoteThing.voteThing(
                        mActivity,
                        mOauthRetrofit,
                        mAccessToken,
                        object : VoteThing.VoteThingListener {
                            override fun onVoteThingSuccess(position: Int) {
                                val currentPosition = bindingAdapterPosition
                                if (newVoteType == APIUtils.DIR_DOWNVOTE) {
                                    comment.voteType = Comment.VOTE_TYPE_DOWNVOTE
                                    if (currentPosition == position && currentList.getOrNull(position) === comment) {
                                        downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                                        downvoteButton.iconTint = ColorStateList.valueOf(mDownvotedColor)
                                        scoreTextView.setTextColor(mDownvotedColor)
                                        topScoreTextView.setTextColor(mDownvotedColor)
                                    }
                                } else {
                                    comment.voteType = Comment.VOTE_TYPE_NO_VOTE
                                    if (currentPosition == position && currentList.getOrNull(position) === comment) {
                                        downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                                        downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                                        scoreTextView.setTextColor(mCommentIconAndInfoColor)
                                        topScoreTextView.setTextColor(mSecondaryTextColor)
                                    }
                                }

                                if (currentPosition == position && currentList.getOrNull(position) === comment) {
                                    upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                                    upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                                    if (!comment.isScoreHidden && !mHideTheNumberOfVotes) {
                                        scoreTextView.setText(
                                            Utils.getNVotes(
                                                mShowAbsoluteNumberOfVotes,
                                                comment.score + comment.voteType,
                                            ),
                                        )
                                        topScoreTextView.setText(
                                            mActivity.getString(
                                                R.string.top_score,
                                                Utils.getNVotes(
                                                    mShowAbsoluteNumberOfVotes,
                                                    comment.score + comment.voteType,
                                                ),
                                            ),
                                        )
                                    }
                                }
                            }

                            override fun onVoteThingFail(position: Int) {
                            }
                        },
                        comment.fullName,
                        newVoteType,
                        position,
                    )
                }
            }

            saveButton.setOnClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                val comment = currentList.getOrNull(position)
                if (comment != null) {
                    if (mAccountName == Account.ANONYMOUS_ACCOUNT) {
                        // Logged out there is no account to save to, so the save is kept on the
                        // device and nothing is sent.
                        val saved = AnonymousSavedComments.toggle(mActivity, mAccountName, comment)
                        saveButton.setIconResource(if (saved) R.drawable.ic_bookmark_grey_24dp else R.drawable.ic_bookmark_border_grey_24dp)
                        Toast
                            .makeText(
                                mActivity,
                                if (saved) R.string.comment_saved_success else R.string.comment_unsaved_success,
                                Toast.LENGTH_SHORT,
                            ).show()
                        return@click
                    }
                    if (comment.isSaved) {
                        comment.isSaved = false
                        SaveThing.unsaveThing(
                            mOauthRetrofit,
                            mAccessToken,
                            comment.fullName,
                            object : SaveThing.SaveThingListener {
                                override fun success() {
                                    comment.isSaved = false
                                    LocalSaved.onUnsaved(mActivity, mAccountName, comment.fullName)
                                    SavedCommentCacheNotifier.onSavedCommentChanged()
                                    if (bindingAdapterPosition == position && currentList.getOrNull(position) === comment) {
                                        saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
                                    }
                                    Toast.makeText(mActivity, R.string.comment_unsaved_success, Toast.LENGTH_SHORT).show()
                                }

                                override fun failed() {
                                    comment.isSaved = true
                                    if (bindingAdapterPosition == position && currentList.getOrNull(position) === comment) {
                                        saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
                                    }
                                    Toast.makeText(mActivity, R.string.comment_unsaved_failed, Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    } else {
                        comment.isSaved = true
                        SaveThing.saveThing(
                            mOauthRetrofit,
                            mAccessToken,
                            comment.fullName,
                            object : SaveThing.SaveThingListener {
                                override fun success() {
                                    comment.isSaved = true
                                    LocalSaved.onSaved(
                                        mActivity,
                                        mOauthRetrofit,
                                        mAccessToken,
                                        mAccountName,
                                        comment.fullName,
                                        comment.linkId,
                                    )
                                    SavedCommentCacheNotifier.onSavedCommentChanged()
                                    if (bindingAdapterPosition == position && currentList.getOrNull(position) === comment) {
                                        saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
                                    }
                                    Toast.makeText(mActivity, R.string.comment_saved_success, Toast.LENGTH_SHORT).show()
                                }

                                override fun failed() {
                                    comment.isSaved = false
                                    if (bindingAdapterPosition == position && currentList.getOrNull(position) === comment) {
                                        saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
                                    }
                                    Toast.makeText(mActivity, R.string.comment_saved_failed, Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    }
                }
            }

            authorTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                val comment = currentList.getOrNull(bindingAdapterPosition)
                if (comment == null || comment.isAuthorDeleted) {
                    return@click
                }
                val intent = Intent(mActivity, ViewUserDetailActivity::class.java)
                intent.putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, comment.author)
                mActivity.startActivity(intent)
            }

            // Copies the bare name, for typing u/name into a reply (#496).
            authorTextView.setOnLongClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click false
                val comment = currentList.getOrNull(position)
                if (comment == null || comment.isAuthorDeleted) {
                    return@click false
                }
                val author = comment.author
                if (author == null) {
                    return@click false
                }
                mActivity.copyText(author)
                return@click true
            }

            authorIconImageView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                authorTextView.performClick()
            }

            authorIconImageView.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                authorTextView.performLongClick()
            }

            expandButton.setOnClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                if (!mCommentRecyclerViewAdapterCallback.toggleExpandComment(position) &&
                    mFullyCollapseComment
                ) {
                    mCommentRecyclerViewAdapterCallback.collapseComment(position)
                }
            }

            if (mSwapTapAndLong) {
                if (mCommentToolbarHideOnClick) {
                    val hideToolbarOnLongClickListener =
                        View.OnLongClickListener click@{ view ->
                            if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                            hideToolbar()
                        }
                    itemView.setOnLongClickListener(hideToolbarOnLongClickListener)
                    commentTimeTextView.setOnLongClickListener(hideToolbarOnLongClickListener)
                    mMarkwonAdapter.setOnLongClickListener click@{ v ->
                        if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                        if (v is TextView) {
                            if (v.selectionStart == -1 && v.selectionEnd == -1) {
                                hideToolbar()
                            }
                        }
                        return@click true
                    }
                }
                mMarkwonAdapter.setOnClickListener click@{ v ->
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                    if (v is SpoilerOnClickTextView) {
                        if (v.isSpoilerOnClick) {
                            v.isSpoilerOnClick = false
                            return@click
                        }
                    }
                    expandComments()
                }
                itemView.setOnClickListener click@{ _ ->
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                    expandComments()
                }
            } else {
                if (mCommentToolbarHideOnClick) {
                    mMarkwonAdapter.setOnClickListener click@{ view ->
                        if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                        if (view is SpoilerOnClickTextView) {
                            if (view.isSpoilerOnClick) {
                                view.isSpoilerOnClick = false
                                return@click
                            }
                        }
                        hideToolbar()
                    }
                    val hideToolbarOnClickListener =
                        View.OnClickListener click@{ view ->
                            if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                            hideToolbar()
                        }
                    itemView.setOnClickListener(hideToolbarOnClickListener)
                    commentTimeTextView.setOnClickListener(hideToolbarOnClickListener)
                }
                mMarkwonAdapter.setOnLongClickListener click@{ view ->
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                    if (view is TextView) {
                        if (view.selectionStart == -1 && view.selectionEnd == -1) {
                            expandComments()
                        }
                    }
                    return@click true
                }
                itemView.setOnLongClickListener click@{ _ ->
                    if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                    expandComments()
                    return@click true
                }
            }
        }

        private fun expandComments() {
            expandButton.performClick()
        }

        private fun hideToolbar(): Boolean {
            if (bottomConstraintLayout.layoutParams.height == 0) {
                bottomConstraintLayout.layoutParams.height = LinearLayout.LayoutParams.WRAP_CONTENT
                topScoreTextView.visibility = View.GONE
                moveChildCountBadge(topChildCountTextView, childCountTextView)
                mFragment.delayTransition()
            } else {
                mFragment.delayTransition()
                bottomConstraintLayout.layoutParams.height = 0
                moveChildCountBadge(childCountTextView, topChildCountTextView)
                if (!mHideTheNumberOfVotes) {
                    topScoreTextView.visibility = View.VISIBLE
                }
            }
            return true
        }

        // The score moves between the header and the toolbar when this row's toolbar is toggled,
        // so the child count badge has to travel with it: it belongs beside the score, and the
        // score's own position depends on it holding the slot. Only the bind knows which state the
        // slot is in - VISIBLE collapsed, INVISIBLE expanded, GONE with no children - so carry that
        // across rather than recomputing it from mCommentToolbarHidden, which is the global setting
        // and no longer describes a row the user has toggled by hand.
        private fun moveChildCountBadge(
            from: TextView,
            to: TextView,
        ) {
            to.visibility = from.visibility
            from.visibility = View.GONE
        }
    }

    inner class CommentViewHolder(
        binding: ItemCommentBinding,
    ) : CommentBaseViewHolder(binding)

    private fun applyCommentTopMargin(view: View) {
        val layoutParams = view.layoutParams as ViewGroup.MarginLayoutParams
        layoutParams.topMargin = if (mShowCommentTopPadding) mCommentTopPaddingPx else 0
        view.setLayoutParams(layoutParams)
    }

    // Spaces top-level comments apart when the divider is drawn per parent instead of per comment.
    // Written on every bind rather than only on the depth-0 branch, since the margin lives on a
    // recycled item view and a nested comment would otherwise inherit the previous row's gap.
    private val parentTopMargin = Utils.convertDpToPixel(16f, mActivity).toInt()

    private fun applyParentDividerTopMargin(
        itemView: View,
        comment: Comment,
    ) {
        val topMargin = if (mShowCommentDivider && mDividerType == DIVIDER_PARENT && comment.depth == 0) parentTopMargin else 0
        val params = itemView.layoutParams as RecyclerView.LayoutParams
        if (params.topMargin != topMargin) {
            params.setMargins(0, topMargin, 0, 0)
            itemView.setLayoutParams(params)
        }
    }

    // Styles a child-comment-count badge ("+N") as a rounded pill. Shared by the normal comment
    // row and the fully-collapsed row so the badge looks the same in every collapsed state: a
    // comment re-collapsed after being expanded switches to the fully-collapsed row, which would
    // otherwise lose the pill. Each badge needs its own drawable instance since a shared Drawable
    // would share bounds between views.
    // The badge carries no vertical padding, and both rows must keep it that way. Its height is
    // what the header measures to: 2dp of padding here made the badge 12px taller than the text
    // beside it, which grew the normal row's header and re-centred the username, score and
    // timestamp 6px lower than the fully-collapsed row put them, so all four slid on every
    // collapse. Padding it out again also makes it exceed the 24dp avatar in the fully-collapsed
    // row and grows that header instead. Style the two rows identically or they cannot line up.
    private fun styleChildCountBadge(childCountBadge: TextView) {
        val badgeHorizontalPadding = Utils.convertDpToPixel(4f, mActivity).toInt()
        val badgeInset = Utils.convertDpToPixel(1f, mActivity).toInt()
        val badgeBackground = GradientDrawable()
        badgeBackground.setShape(GradientDrawable.RECTANGLE)
        badgeBackground.setCornerRadius(Utils.convertDpToPixel(8f, mActivity))
        badgeBackground.setColor(mUsernameColor)
        childCountBadge.setBackground(InsetDrawable(badgeBackground, badgeInset))
        childCountBadge.setPadding(badgeHorizontalPadding, 0, badgeHorizontalPadding, 0)
        childCountBadge.setTextColor(mCommentBackgroundColor)
        if (mActivity.typeface != null) {
            childCountBadge.typeface = mActivity.typeface
        }
    }

    inner class CommentFullyCollapsedViewHolder(
        val binding: ItemCommentFullyCollapsedBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {

            applyCommentTopMargin(binding.headerLinearLayoutItemCommentFullyCollapsed)

            if (mActivity.typeface != null) {
                binding.userNameTextViewItemCommentFullyCollapsed.typeface = mActivity.typeface
                binding.scoreTextViewItemCommentFullyCollapsed.typeface = mActivity.typeface
                binding.timeTextViewItemCommentFullyCollapsed.typeface = mActivity.typeface
            }
            itemView.setBackgroundColor(mFullyCollapsedCommentBackgroundColor)
            binding.userNameTextViewItemCommentFullyCollapsed.setTextColor(mUsernameColor)
            styleChildCountBadge(binding.childCountTextViewItemCommentFullyCollapsed)
            binding.scoreTextViewItemCommentFullyCollapsed.setTextColor(mSecondaryTextColor)
            binding.timeTextViewItemCommentFullyCollapsed.setTextColor(mSecondaryTextColor)

            if (mShowCommentDivider) {
                if (mDividerType == DIVIDER_NORMAL) {
                    binding.dividerItemCommentFullyCollapsed.setBackgroundColor(mDividerColor)
                    binding.dividerItemCommentFullyCollapsed.visibility = View.VISIBLE
                }
            }

            if (mShowAuthorAvatar) {
                binding.authorIconImageViewItemCommentFullyCollapsed.visibility = View.VISIBLE
            } else {
                binding.userNameTextViewItemCommentFullyCollapsed.setPaddingRelative(
                    0,
                    binding.userNameTextViewItemCommentFullyCollapsed.paddingTop,
                    binding.userNameTextViewItemCommentFullyCollapsed.paddingEnd,
                    binding.userNameTextViewItemCommentFullyCollapsed.paddingBottom,
                )
            }

            itemView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                mCommentRecyclerViewAdapterCallback.toggleExpandComment(bindingAdapterPosition)
            }

            itemView.setOnLongClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click false
                itemView.performClick()
                return@click true
            }
        }
    }

    inner class LoadMoreChildCommentsViewHolder(
        val binding: ItemLoadMoreCommentsPlaceholderBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {

            if (mShowCommentDivider) {
                if (mDividerType == DIVIDER_NORMAL) {
                    binding.dividerItemLoadMoreCommentsPlaceholder.setBackgroundColor(mDividerColor)
                    binding.dividerItemLoadMoreCommentsPlaceholder.visibility = View.VISIBLE
                }
            }

            if (mActivity.typeface != null) {
                binding.placeholderTextViewItemLoadMoreComments.typeface = mActivity.typeface
            }
            itemView.setBackgroundColor(mCommentBackgroundColor)
            binding.placeholderTextViewItemLoadMoreComments.setTextColor(mPrimaryTextColor)
            binding.placeholderTextViewItemLoadMoreComments.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val comment = currentList.getOrNull(position) ?: return@setOnClickListener
                if (comment.placeholderType == Comment.PLACEHOLDER_LOAD_MORE_COMMENTS) {
                    mCommentRecyclerViewAdapterCallback.fetchMoreChildComments(position)
                    binding.placeholderTextViewItemLoadMoreComments.setText(R.string.loading)
                } else {
                    val intent = Intent(mActivity, ViewPostDetailActivity::class.java)
                    intent.putExtra(ViewPostDetailActivity.EXTRA_POST_DATA, mPost)
                    intent.putExtra(ViewPostDetailActivity.EXTRA_SINGLE_COMMENT_ID, comment.parentId)
                    intent.putExtra(ViewPostDetailActivity.EXTRA_CONTEXT_NUMBER, "0")
                    mActivity.startActivity(intent)
                }
            }
        }
    }
}
