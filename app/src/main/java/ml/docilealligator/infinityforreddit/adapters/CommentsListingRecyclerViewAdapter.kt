package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.text.Spanned
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.constraintlayout.widget.ConstraintSet
import androidx.media3.common.util.UnstableApi
import androidx.paging.PagedListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.SetReminderActivity
import ml.docilealligator.infinityforreddit.activities.ViewImageOrGifActivity
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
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
import ml.docilealligator.infinityforreddit.databinding.ItemFooterErrorBinding
import ml.docilealligator.infinityforreddit.databinding.ItemFooterLoadingBinding
import ml.docilealligator.infinityforreddit.fragments.CommentsListingFragment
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
import ml.docilealligator.infinityforreddit.state.NetworkState
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.thing.SaveThing
import ml.docilealligator.infinityforreddit.thing.VoteThing
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SavedCommentCacheNotifier
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.shareCommentAsScreenshot
import retrofit2.Retrofit
import java.util.Locale

@OptIn(UnstableApi::class)
class CommentsListingRecyclerViewAdapter(
    activity: BaseActivity,
    fragment: CommentsListingFragment,
    oauthRetrofit: Retrofit,
    customThemeWrapper: CustomThemeWrapper,
    locale: Locale,
    sharedPreferences: SharedPreferences,
    accessToken: String?,
    accountName: String,
    username: String?,
    retryLoadingMoreCallback: RetryLoadingMoreCallback,
) : PagedListAdapter<Comment, RecyclerView.ViewHolder>(DIFF_CALLBACK) {
    companion object {
        private const val VIEW_TYPE_DATA = 0
        private const val VIEW_TYPE_ERROR = 1
        private const val VIEW_TYPE_LOADING = 2
        private val DIFF_CALLBACK: DiffUtil.ItemCallback<Comment> =
            object : DiffUtil.ItemCallback<Comment>() {
                override fun areItemsTheSame(
                    comment: Comment,
                    t1: Comment,
                ): Boolean = (comment.id == t1.id)

                override fun areContentsTheSame(
                    comment: Comment,
                    t1: Comment,
                ): Boolean = (comment.commentMarkdown == t1.commentMarkdown)
            }
    }

    private val mActivity: BaseActivity
    private val mFragment: CommentsListingFragment
    private val mOauthRetrofit: Retrofit
    private val mLocale: Locale
    private val mEmoteCloseBracketInlineProcessor: EmoteCloseBracketInlineProcessor
    private val mEmotePlugin: EmotePlugin
    private val mCommentFaces: CommentFaces
    private val mImageAndGifPlugin: ImageAndGifPlugin
    private val mVideoPlugin: VideoPlugin
    private val mMarkwon: Markwon
    private val mImageAndGifEntry: ImageAndGifEntry
    private val mVideoEntry: VideoEntry
    private val recycledViewPool: RecyclerView.RecycledViewPool
    private val mAccessToken: String?
    private val mAccountName: String
    private val mColorPrimaryLightTheme: Int
    private val mSecondaryTextColor: Int
    private val mCommentBackgroundColor: Int
    private val mCommentColor: Int
    private val mDividerColor: Int
    private val mUsernameColor: Int
    private val mAuthorFlairColor: Int
    private val mSubredditColor: Int
    private val mUpvotedColor: Int
    private val mDownvotedColor: Int
    private val mButtonTextColor: Int
    private val mColorAccent: Int
    private val mCommentIconAndInfoColor: Int
    private val mVoteButtonsOnTheRight: Boolean
    private val mShowElapsedTime: Boolean
    private val mTimeFormatPattern: String
    private val mShowCommentDivider: Boolean
    private val mShowCommentTopPadding: Boolean
    private val mCommentTopPaddingPx: Int
    private val mShowAbsoluteNumberOfVotes: Boolean
    private var canStartActivity: Boolean = true
    private var networkState: NetworkState? = null
    private val mRetryLoadingMoreCallback: RetryLoadingMoreCallback

    init {
        mActivity = activity
        mFragment = fragment
        mOauthRetrofit = oauthRetrofit
        mCommentColor = customThemeWrapper.commentColor
        val commentSpoilerBackgroundColor = mCommentColor or 0xFF000000.toInt()
        mLocale = locale
        mAccessToken = accessToken
        mAccountName = accountName
        mShowElapsedTime = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ELAPSED_TIME_KEY, false)
        mShowCommentDivider = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_COMMENT_DIVIDER, false)
        mShowCommentTopPadding = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_COMMENT_TOP_PADDING, false)
        mCommentTopPaddingPx = Utils.convertDpToPixel(8f, activity).toInt()
        mShowAbsoluteNumberOfVotes = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ABSOLUTE_NUMBER_OF_VOTES, true)
        mVoteButtonsOnTheRight = sharedPreferences.getBoolean(SharedPreferencesUtils.VOTE_BUTTONS_ON_THE_RIGHT_KEY, false)
        mTimeFormatPattern =
            sharedPreferences.getString(SharedPreferencesUtils.TIME_FORMAT_KEY, SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE)
                ?: SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE
        mRetryLoadingMoreCallback = retryLoadingMoreCallback
        mColorPrimaryLightTheme = customThemeWrapper.colorPrimaryLightTheme
        mSecondaryTextColor = customThemeWrapper.secondaryTextColor
        mCommentBackgroundColor = customThemeWrapper.commentBackgroundColor
        mDividerColor = customThemeWrapper.dividerColor
        mSubredditColor = customThemeWrapper.subreddit
        mUsernameColor = customThemeWrapper.username
        mAuthorFlairColor = customThemeWrapper.authorFlairTextColor
        mUpvotedColor = customThemeWrapper.upvoted
        mDownvotedColor = customThemeWrapper.downvoted
        mButtonTextColor = customThemeWrapper.buttonTextColor
        mColorAccent = customThemeWrapper.colorAccent
        mCommentIconAndInfoColor = customThemeWrapper.commentIconAndInfoColor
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
                    textView.setTextColor(mCommentColor)
                    textView.setHighlightColor(Color.TRANSPARENT)
                }

                override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                    builder.linkResolver({ view, link ->
                        val intent = Intent(mActivity, LinkResolverActivity::class.java)
                        val uri = Uri.parse(link)
                        intent.setData(uri)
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
                    urlMenuBottomSheetFragment.show(activity.supportFragmentManager, urlMenuBottomSheetFragment.tag)
                }
                return@callback true
            }
        mEmoteCloseBracketInlineProcessor = EmoteCloseBracketInlineProcessor()
        mEmotePlugin =
            EmotePlugin.create(
                activity,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                { mediaMetadata ->
                    val intent = Intent(activity, ViewImageOrGifActivity::class.java)
                    if (mediaMetadata.isGIF) {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, mediaMetadata.original.url)
                    } else {
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, mediaMetadata.original.url)
                    }
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, username)
                    intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mediaMetadata.fileName)
                    if (canStartActivity) {
                        canStartActivity = false
                        activity.startActivity(intent)
                    }
                },
            )
        // Comments here come from any number of subreddits, each with its own stylesheet, so
        // nothing is prefetched: a stylesheet loads when a comment from it first needs one.
        mCommentFaces =
            CommentFaces.create(
                activity,
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
            )
        mCommentFaces.observe(activity, ::onCommentFacesLoaded)
        mImageAndGifPlugin = ImageAndGifPlugin()
        mVideoPlugin = VideoPlugin()
        mMarkwon =
            MarkdownUtils.createFullRedditMarkwon(
                mActivity,
                miscPlugin,
                mEmoteCloseBracketInlineProcessor,
                mEmotePlugin,
                mCommentFaces.plugin,
                mImageAndGifPlugin,
                mVideoPlugin,
                mCommentColor,
                commentSpoilerBackgroundColor,
                onLinkLongClickListener,
            )
        mImageAndGifEntry =
            ImageAndGifEntry(
                activity,
                Glide.with(activity),
                SharedPreferencesUtils.getInt(sharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15"),
                onItemClickListener = { mediaMetadata, commentId, postId, postTitle ->
                    if (canStartActivity) {
                        canStartActivity = false
                        val intent = Intent(activity, ViewImageOrGifActivity::class.java)
                        if (mediaMetadata.isGIF) {
                            intent.putExtra(ViewImageOrGifActivity.EXTRA_GIF_URL_KEY, mediaMetadata.original.url)
                        } else {
                            intent.putExtra(ViewImageOrGifActivity.EXTRA_IMAGE_URL_KEY, mediaMetadata.original.url)
                        }
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_SUBREDDIT_OR_USERNAME_KEY, username)
                        intent.putExtra(ViewImageOrGifActivity.EXTRA_FILE_NAME_KEY, mediaMetadata.fileName)
                        // This screen has no Post; the title comes from the comment's own
                        // link_title. Without it the name falls back to a bare "reddit_image".
                        if (!postTitle.isNullOrEmpty()) {
                            intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_TITLE_KEY, postTitle)
                        }
                        if (!commentId.isNullOrEmpty()) {
                            intent.putExtra(ViewImageOrGifActivity.EXTRA_COMMENT_ID_KEY, commentId)
                        }
                        if (!postId.isNullOrEmpty()) {
                            intent.putExtra(ViewImageOrGifActivity.EXTRA_POST_ID_KEY, postId)
                        }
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
                            // No Post on this screen, so the download is named from the comment's own
                            // link_title plus the two ids. The subreddit comes from the listing.
                            intent.putExtra(ViewVideoActivity.EXTRA_SUBREDDIT, username)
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
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int,
    ): RecyclerView.ViewHolder {
        if (viewType == VIEW_TYPE_DATA) {
            return CommentViewHolder(ItemCommentBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        } else if (viewType == VIEW_TYPE_ERROR) {
            return ErrorViewHolder(ItemFooterErrorBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        } else {
            return LoadingViewHolder(ItemFooterLoadingBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        }
    }

    // Keep paging access hints for data rows, and exclude the optional footer.
    private fun commentAt(position: Int): Comment? = if (position in 0 until super.getItemCount()) getItem(position) else null

    override fun onBindViewHolder(
        holder: RecyclerView.ViewHolder,
        position: Int,
    ) {
        if (holder is CommentBaseViewHolder) {
            val comment = commentAt(position)
            if (comment != null) {
                val name = "r/" + comment.subredditName
                holder.authorTextView.text = name
                holder.authorTextView.setTextColor(mSubredditColor)

                if (!comment.authorFlairHTML.isNullOrEmpty()) {
                    holder.authorFlairTextView.visibility = View.VISIBLE
                    Utils.setHTMLWithImageToTextView(holder.authorFlairTextView, comment.authorFlairHTML.orEmpty(), true)
                } else if (!comment.authorFlair.isNullOrEmpty()) {
                    holder.authorFlairTextView.visibility = View.VISIBLE
                    holder.authorFlairTextView.text = comment.authorFlair
                }

                if (mShowElapsedTime) {
                    holder.commentTimeTextView.setText(Utils.getElapsedTime(mActivity, comment.commentTimeMillis))
                } else {
                    holder.commentTimeTextView.text = Utils.getFormattedTime(mLocale, comment.commentTimeMillis, mTimeFormatPattern)
                }

                mEmoteCloseBracketInlineProcessor.setMediaMetadataMap(comment.mediaMetadataMap)
                mEmoteCloseBracketInlineProcessor.setCommentFaceLookup(
                    mCommentFaces.lookup(comment.subredditName, CommentFaceContext.COMMENT),
                )
                mImageAndGifPlugin.setMediaMetadataMap(comment.mediaMetadataMap)
                mImageAndGifEntry.setCurrentCommentId(comment.id)
                mImageAndGifEntry.setCurrentPostId(comment.linkId)
                mImageAndGifEntry.setCurrentPostTitle(comment.linkTitle)
                mVideoEntry.setCurrentCommentId(comment.id)
                mVideoEntry.setCurrentPostId(comment.linkId)
                mVideoEntry.setCurrentPostTitle(comment.linkTitle)
                mVideoPlugin.setMediaMetadataMap(comment.mediaMetadataMap)
                holder.markwonAdapter.setMarkdown(mMarkwon, comment.commentMarkdown.orEmpty())

                holder.markwonAdapter.notifyDataSetChanged()

                val commentScoreText =
                    if (comment.isScoreHidden) {
                        mActivity.getString(R.string.hidden)
                    } else {
                        Utils.getNVotes(mShowAbsoluteNumberOfVotes, comment.score + comment.voteType)
                    }
                holder.scoreTextView.text = commentScoreText

                when (comment.voteType) {
                    Comment.VOTE_TYPE_UPVOTE -> {
                        holder.upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                        holder.upvoteButton.iconTint = ColorStateList.valueOf(mUpvotedColor)
                        holder.scoreTextView.setTextColor(mUpvotedColor)
                    }

                    Comment.VOTE_TYPE_DOWNVOTE -> {
                        holder.downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                        holder.downvoteButton.iconTint = ColorStateList.valueOf(mDownvotedColor)
                        holder.scoreTextView.setTextColor(mDownvotedColor)
                    }
                }

                if (comment.isSaved) {
                    holder.saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
                } else {
                    holder.saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
                }

                // Save visibility belongs to CommentToolbar, which measures the row instead of
                // guessing from a dp threshold. Declaring the intent here rather than writing the
                // visibility directly is also what tells the toolbar its content has been rebound,
                // so it re-runs the fit search for this row instead of reusing the level it worked
                // out for whichever row this holder showed last. There is never an expand chevron
                // in a comments listing.
                holder.bottomConstraintLayout.setOptionalVisibility(true, false)
            }
        }
    }

    override fun getItemViewType(position: Int): Int {
        // Reached at the end
        if (hasExtraRow() && position == itemCount - 1) {
            if (networkState?.status == NetworkState.Status.LOADING) {
                return VIEW_TYPE_LOADING
            } else {
                return VIEW_TYPE_ERROR
            }
        } else {
            return VIEW_TYPE_DATA
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is CommentBaseViewHolder) {
            holder.authorFlairTextView.text = ""
            holder.authorFlairTextView.visibility = View.GONE
            holder.upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
            holder.upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            holder.scoreTextView.setTextColor(mCommentIconAndInfoColor)
            holder.downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
            holder.downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
        }
    }

    override fun getItemCount(): Int {
        if (hasExtraRow()) {
            return super.itemCount + 1
        }
        return super.itemCount
    }

    private fun hasExtraRow(): Boolean = networkState?.status?.let { it != NetworkState.Status.SUCCESS } ?: false

    fun setNetworkState(newNetworkState: NetworkState?) {
        val previousState = this.networkState
        val previousExtraRow = hasExtraRow()
        this.networkState = newNetworkState
        val newExtraRow = hasExtraRow()
        if (previousExtraRow != newExtraRow) {
            if (previousExtraRow) {
                notifyItemRemoved(super.itemCount)
            } else {
                notifyItemInserted(super.itemCount)
            }
        } else if (newExtraRow && !(previousState == newNetworkState)) {
            notifyItemChanged(itemCount - 1)
        }
    }

    /**
     * Runs the action a swipe landed on. Which of the direction's three levels was reached is the
     * fragment's decision; by the time it gets here it is one action on one comment.
     *
     * Reply is hidden on this feed -- there is nowhere to reply to a comment from a profile -- so
     * a swipe bound to it does nothing rather than firing a listener on an invisible button.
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
        val comment = commentAt(position)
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

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SHARE_AS_IMAGE,
            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SHARE_AS_IMAGE_WITH_THREAD,
            -> {
                shareCommentAsScreenshot(mActivity, comment)
            }

            SharedPreferencesUtils.COMMENT_SWIPE_ACITON_SET_REMINDER -> {
                val linkId = comment.linkId
                if (linkId != null) {
                    SetReminderActivity.startReminderActivity(mActivity, linkId, comment)
                }
            }
        }
    }

    fun toggleSaveComment(
        comment: Comment,
        position: Int,
    ) {
        val oldComment = commentAt(position)
        if (oldComment != null) {
            oldComment.isSaved = comment.isSaved
            notifyItemChanged(position)
        }
    }

    fun editComment(
        comment: Comment,
        position: Int,
    ) {
        val oldComment = commentAt(position)
        if (oldComment != null) {
            oldComment.commentMarkdown = comment.commentMarkdown
            oldComment.mediaMetadataMap = comment.mediaMetadataMap
            notifyItemChanged(position)
        }
    }

    fun editComment(
        commentContentMarkdown: String,
        position: Int,
    ) {
        val comment = commentAt(position)
        if (comment != null) {
            comment.commentMarkdown = commentContentMarkdown
            notifyItemChanged(position)
        }
    }

    fun toggleReplyNotifications(position: Int) {
        val comment = commentAt(position)
        if (comment != null) {
            comment.toggleSendReplies()
            notifyItemChanged(position)
        }
    }

    fun updateModdedStatus(position: Int) {
        val originalComment = commentAt(position)
        if (originalComment != null) {
            notifyItemChanged(position)
        }
    }

    fun setCanStartActivity(canStartActivity: Boolean) {
        this.canStartActivity = canStartActivity
    }

    fun setDataSavingMode(dataSavingMode: Boolean): Boolean {
        // Each plugin must see the new mode, even when an earlier one changed.
        val emotesChanged = mEmotePlugin.setDataSavingMode(dataSavingMode)
        val imagesChanged = mImageAndGifEntry.setDataSavingMode(dataSavingMode)
        val facesChanged = mCommentFaces.setDataSavingMode(dataSavingMode)
        return emotesChanged || imagesChanged || facesChanged
    }

    /** Rebinds the loaded comments from `subreddit` that may hold a face, now that its stylesheet is here. */
    private fun onCommentFacesLoaded(subreddit: String) {
        val comments = currentList
        if (comments == null) {
            return
        }
        for (i in comments.indices) {
            // get(), not getItem(): this is no reason to page in more comments.
            val comment = comments[i]
            if (comment != null && subreddit.equals(comment.subredditName, ignoreCase = true) &&
                CommentFaces.mayContainFace(comment.commentMarkdown)
            ) {
                notifyItemChanged(i, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE)
            }
        }
    }

    fun setAutoplayCommentGif(autoplayCommentGif: Boolean) {
        mImageAndGifEntry.setAutoplayCommentGif(autoplayCommentGif)
        mEmotePlugin.setAutoplayCommentGif(autoplayCommentGif)
    }

    fun interface RetryLoadingMoreCallback {
        fun retryLoadingMore()
    }

    open inner class CommentBaseViewHolder(
        val binding: ItemCommentBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        val linearLayout = binding.linearLayoutItemComment
        val authorTextView = binding.authorTextViewItemPostComment
        val authorFlairTextView = binding.authorFlairTextViewItemPostComment
        val commentTimeTextView = binding.commentTimeTextViewItemPostComment
        val commentMarkdownView = binding.commentMarkdownViewItemPostComment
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
        val markwonAdapter: CustomMarkwonAdapter

        init {
            val commentTopMargin = if (mShowCommentTopPadding) mCommentTopPaddingPx else 0
            val linearLayoutParams = linearLayout.layoutParams as ViewGroup.MarginLayoutParams
            linearLayoutParams.topMargin = commentTopMargin
            linearLayout.setLayoutParams(linearLayoutParams)
            val markdownLayoutParams = commentMarkdownView.layoutParams as ViewGroup.MarginLayoutParams
            markdownLayoutParams.topMargin = commentTopMargin
            commentMarkdownView.setLayoutParams(markdownLayoutParams)

            replyButton.visibility = View.GONE

            (authorTextView.layoutParams as ConstraintLayout.LayoutParams).setMarginStart(0)
            (authorFlairTextView.layoutParams as ConstraintLayout.LayoutParams).setMarginStart(0)

            if (mVoteButtonsOnTheRight) {
                val constraintSet = ConstraintSet()
                constraintSet.clone(bottomConstraintLayout)
                constraintSet.clear(upvoteButton.id, ConstraintSet.START)
                constraintSet.clear(upvoteButton.id, ConstraintSet.END)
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
                constraintSet.connect(upvoteButton.id, ConstraintSet.END, scoreTextView.id, ConstraintSet.START)
                constraintSet.connect(upvoteButton.id, ConstraintSet.START, placeholder.id, ConstraintSet.END)
                constraintSet.connect(scoreTextView.id, ConstraintSet.END, downvoteButton.id, ConstraintSet.START)
                constraintSet.connect(scoreTextView.id, ConstraintSet.START, upvoteButton.id, ConstraintSet.END)
                constraintSet.connect(downvoteButton.id, ConstraintSet.END, ConstraintSet.PARENT_ID, ConstraintSet.END)
                constraintSet.connect(downvoteButton.id, ConstraintSet.START, scoreTextView.id, ConstraintSet.END)
                constraintSet.connect(placeholder.id, ConstraintSet.END, upvoteButton.id, ConstraintSet.START)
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

            linearLayout.layoutTransition.setAnimateParentHierarchy(false)

            commentIndentationView.visibility = View.GONE

            if (mShowCommentDivider) {
                commentDivider.visibility = View.VISIBLE
            }

            if (mActivity.typeface != null) {
                authorTextView.typeface = mActivity.typeface
                authorFlairTextView.typeface = mActivity.typeface
                commentTimeTextView.typeface = mActivity.typeface
                upvoteButton.typeface = mActivity.typeface
            }
            itemView.setBackgroundColor(mCommentBackgroundColor)
            authorTextView.setTextColor(mUsernameColor)
            authorFlairTextView.setTextColor(mAuthorFlairColor)
            commentTimeTextView.setTextColor(mSecondaryTextColor)
            upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            scoreTextView.setTextColor(mCommentIconAndInfoColor)
            downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            moreButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            saveButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
            commentDivider.setBackgroundColor(mDividerColor)

            authorTextView.setOnClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                val comment = commentAt(position)
                if (comment != null) {
                    val intent = Intent(mActivity, ViewSubredditDetailActivity::class.java)
                    intent.putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, comment.subredditName)
                    mActivity.startActivity(intent)
                }
            }

            moreButton.setOnClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                val comment = commentAt(position)
                if (comment != null) {
                    val bundle = Bundle()
                    if (comment.author == mAccountName) {
                        bundle.putBoolean(CommentMoreBottomSheetFragment.EXTRA_EDIT_AND_DELETE_AVAILABLE, true)
                    }
                    bundle.putParcelable(CommentMoreBottomSheetFragment.EXTRA_COMMENT, comment)
                    bundle.putInt(CommentMoreBottomSheetFragment.EXTRA_POSITION, position)
                    val commentMoreBottomSheetFragment = CommentMoreBottomSheetFragment()
                    commentMoreBottomSheetFragment.arguments = bundle
                    commentMoreBottomSheetFragment.show(mFragment.childFragmentManager, commentMoreBottomSheetFragment.tag)
                }
            }

            itemView.setOnClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                val comment = commentAt(position)
                if (comment != null) {
                    val intent = Intent(mActivity, ViewPostDetailActivity::class.java)
                    intent.putExtra(ViewPostDetailActivity.EXTRA_POST_ID, comment.linkId)
                    intent.putExtra(ViewPostDetailActivity.EXTRA_SINGLE_COMMENT_ID, comment.id)
                    mActivity.startActivity(intent)
                }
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
            markwonAdapter = MarkdownUtils.createCustomTablesAndImagesAdapter(mActivity, mImageAndGifEntry, mVideoEntry)
            markwonAdapter.setOnClickListener click@{ view ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                if (view is SpoilerOnClickTextView) {
                    if (view.isSpoilerOnClick) {
                        view.isSpoilerOnClick = false
                        return@click
                    }
                }
                if (canStartActivity) {
                    canStartActivity = false
                    itemView.performClick()
                }
            }
            commentMarkdownView.setAdapter(markwonAdapter)

            upvoteButton.setOnClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                if (mAccountName == Account.ANONYMOUS_ACCOUNT) {
                    Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show()
                    return@click
                }

                val comment = commentAt(position)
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
                    } else {
                        // Upvoted before
                        comment.voteType = Comment.VOTE_TYPE_NO_VOTE
                        newVoteType = APIUtils.DIR_UNVOTE
                        upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                        upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                        scoreTextView.setTextColor(mCommentIconAndInfoColor)
                    }

                    if (!comment.isScoreHidden) {
                        scoreTextView.setText(
                            Utils.getNVotes(
                                mShowAbsoluteNumberOfVotes,
                                comment.score + comment.voteType,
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
                                    if (currentPosition == position && currentList?.getOrNull(position) === comment) {
                                        upvoteButton.setIconResource(R.drawable.ic_upvote_filled_24dp)
                                        upvoteButton.iconTint = ColorStateList.valueOf(mUpvotedColor)
                                        scoreTextView.setTextColor(mUpvotedColor)
                                    }
                                } else {
                                    comment.voteType = Comment.VOTE_TYPE_NO_VOTE
                                    if (currentPosition == position && currentList?.getOrNull(position) === comment) {
                                        upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                                        upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                                        scoreTextView.setTextColor(mCommentIconAndInfoColor)
                                    }
                                }

                                if (currentPosition == position && currentList?.getOrNull(position) === comment) {
                                    downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                                    downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                                    if (!comment.isScoreHidden) {
                                        scoreTextView.setText(
                                            Utils.getNVotes(
                                                mShowAbsoluteNumberOfVotes,
                                                comment.score + comment.voteType,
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

            scoreTextView.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                upvoteButton.performClick()
            }

            downvoteButton.setOnClickListener click@{ _ ->
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@click
                if (mAccountName == Account.ANONYMOUS_ACCOUNT) {
                    Toast.makeText(mActivity, R.string.login_first, Toast.LENGTH_SHORT).show()
                    return@click
                }

                val comment = commentAt(position)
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
                    } else {
                        // Downvoted before
                        comment.voteType = Comment.VOTE_TYPE_NO_VOTE
                        newVoteType = APIUtils.DIR_UNVOTE
                        downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                        downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                        scoreTextView.setTextColor(mCommentIconAndInfoColor)
                    }

                    if (!comment.isScoreHidden) {
                        scoreTextView.setText(
                            Utils.getNVotes(
                                mShowAbsoluteNumberOfVotes,
                                comment.score + comment.voteType,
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
                                    if (currentPosition == position && currentList?.getOrNull(position) === comment) {
                                        downvoteButton.setIconResource(R.drawable.ic_downvote_filled_24dp)
                                        downvoteButton.iconTint = ColorStateList.valueOf(mDownvotedColor)
                                        scoreTextView.setTextColor(mDownvotedColor)
                                    }
                                } else {
                                    comment.voteType = Comment.VOTE_TYPE_NO_VOTE
                                    if (currentPosition == position && currentList?.getOrNull(position) === comment) {
                                        downvoteButton.setIconResource(R.drawable.ic_downvote_24dp)
                                        downvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                                        scoreTextView.setTextColor(mCommentIconAndInfoColor)
                                    }
                                }

                                if (currentPosition == position && currentList?.getOrNull(position) === comment) {
                                    upvoteButton.setIconResource(R.drawable.ic_upvote_24dp)
                                    upvoteButton.iconTint = ColorStateList.valueOf(mCommentIconAndInfoColor)
                                    if (!comment.isScoreHidden) {
                                        scoreTextView.setText(
                                            Utils.getNVotes(
                                                mShowAbsoluteNumberOfVotes,
                                                comment.score + comment.voteType,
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
                val comment = commentAt(position)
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
                                    if (bindingAdapterPosition == position && currentList?.getOrNull(position) === comment) {
                                        saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
                                    }
                                    Toast.makeText(mActivity, R.string.comment_unsaved_success, Toast.LENGTH_SHORT).show()
                                }

                                override fun failed() {
                                    comment.isSaved = true
                                    if (bindingAdapterPosition == position && currentList?.getOrNull(position) === comment) {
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
                                    if (bindingAdapterPosition == position && currentList?.getOrNull(position) === comment) {
                                        saveButton.setIconResource(R.drawable.ic_bookmark_grey_24dp)
                                    }
                                    Toast.makeText(mActivity, R.string.comment_saved_success, Toast.LENGTH_SHORT).show()
                                }

                                override fun failed() {
                                    comment.isSaved = false
                                    if (bindingAdapterPosition == position && currentList?.getOrNull(position) === comment) {
                                        saveButton.setIconResource(R.drawable.ic_bookmark_border_grey_24dp)
                                    }
                                    Toast.makeText(mActivity, R.string.comment_saved_failed, Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    inner class CommentViewHolder(
        binding: ItemCommentBinding,
    ) : CommentBaseViewHolder(binding)

    inner class ErrorViewHolder(
        binding: ItemFooterErrorBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            if (mActivity.typeface != null) {
                binding.errorTextViewItemFooterError.typeface = mActivity.typeface
                binding.retryButtonItemFooterError.typeface = mActivity.typeface
            }
            binding.errorTextViewItemFooterError.setText(R.string.load_comments_failed)
            binding.retryButtonItemFooterError.setOnClickListener click@{ _ ->
                if (bindingAdapterPosition == RecyclerView.NO_POSITION) return@click
                mRetryLoadingMoreCallback.retryLoadingMore()
            }
            binding.errorTextViewItemFooterError.setTextColor(mSecondaryTextColor)
            binding.retryButtonItemFooterError.setBackgroundTintList(ColorStateList.valueOf(mColorPrimaryLightTheme))
            binding.retryButtonItemFooterError.setTextColor(mButtonTextColor)
        }
    }

    inner class LoadingViewHolder(
        binding: ItemFooterLoadingBinding,
    ) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.progressBarItemFooterLoading.setIndicatorColor(mColorAccent)
        }
    }
}
