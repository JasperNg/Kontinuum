@file:Suppress("DEPRECATION") // Callers still submit PagedList instances.

package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.content.res.ColorStateList
import android.net.Uri
import android.text.method.LinkMovementMethod
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.paging.PagedListAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.inlineparser.BangInlineProcessor
import io.noties.markwon.inlineparser.CloseBracketInlineProcessor
import io.noties.markwon.inlineparser.HtmlInlineProcessor
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin
import io.noties.markwon.movement.MovementMethodPlugin
import java.util.Locale
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.ViewPrivateMessagesActivity
import ml.docilealligator.infinityforreddit.activities.ViewSubredditDetailActivity
import ml.docilealligator.infinityforreddit.activities.ViewUserDetailActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.RebindInPlaceItemAnimator
import ml.docilealligator.infinityforreddit.databinding.ItemFooterErrorBinding
import ml.docilealligator.infinityforreddit.databinding.ItemFooterLoadingBinding
import ml.docilealligator.infinityforreddit.databinding.ItemMessageBinding
import ml.docilealligator.infinityforreddit.markdown.RedditLinkifyPlugin
import ml.docilealligator.infinityforreddit.markdown.RedditListPlugin
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.markdown.emote.EmoteCloseBracketInlineProcessor
import ml.docilealligator.infinityforreddit.markdown.redditheading.RedditHeadingPlugin
import ml.docilealligator.infinityforreddit.markdown.spoiler.SpoilerAwareMovementMethod
import ml.docilealligator.infinityforreddit.markdown.spoiler.SpoilerParserPlugin
import ml.docilealligator.infinityforreddit.markdown.superscript.SuperscriptPlugin
import ml.docilealligator.infinityforreddit.message.FetchMessage
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.message.Message
import ml.docilealligator.infinityforreddit.message.ReadMessage
import ml.docilealligator.infinityforreddit.state.NetworkState
import ml.docilealligator.infinityforreddit.user.UserMarks
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.UserMarkIcon
import ml.docilealligator.infinityforreddit.utils.UserTagChip
import retrofit2.Retrofit

class MessageRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val oauthRetrofit: Retrofit,
    customThemeWrapper: CustomThemeWrapper,
    private val accessToken: String?,
    private val accountName: String,
    where: String?,
    private val callback: RetryLoadingMoreCallback,
) : PagedListAdapter<Message, RecyclerView.ViewHolder>(DIFF_CALLBACK) {
    private val privateMessages = where == FetchMessage.WHERE_MESSAGES
    private var markAllAsRead = false
    private var userMarks = UserMarks.EMPTY
    private val colorAccent = customThemeWrapper.colorAccent
    private val cardViewBackgroundColor = customThemeWrapper.cardViewBackgroundColor
    private val username = customThemeWrapper.username
    private val subreddit = customThemeWrapper.subreddit
    private val flairBackgroundColor = customThemeWrapper.flairBackgroundColor
    private val flairTextColor = customThemeWrapper.flairTextColor
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val unreadMessageBackgroundColor = customThemeWrapper.unreadMessageBackgroundColor
    private val colorPrimaryLightTheme = customThemeWrapper.colorPrimaryLightTheme
    private val buttonTextColor = customThemeWrapper.buttonTextColor
    private val spoilerColor = secondaryTextColor
    private val processor = EmoteCloseBracketInlineProcessor()
    private val commentFaces = CommentFaces.create(
        activity, SharedPreferencesUtils.getInt(activity.defaultSharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15")
    )
    private val markwon = Markwon.builder(activity)
        .usePlugin(MarkwonInlineParserPlugin.create { plugin ->
            plugin.excludeInlineProcessor(HtmlInlineProcessor::class.java)
            plugin.excludeInlineProcessor(BangInlineProcessor::class.java)
            plugin.excludeInlineProcessor(CloseBracketInlineProcessor::class.java)
            plugin.addInlineProcessor(processor)
        })
        .usePlugin(object : AbstractMarkwonPlugin() {
            override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
                builder.linkResolver { _, link ->
                    activity.startActivity(Intent(activity, LinkResolverActivity::class.java).setData(Uri.parse(link)))
                }
            }

            override fun configureTheme(builder: MarkwonTheme.Builder) {
                builder.linkColor(customThemeWrapper.linkColor)
            }
        })
        .usePlugin(SuperscriptPlugin.create())
        .usePlugin(SpoilerParserPlugin.create(spoilerColor, spoilerColor or 0xFF000000.toInt()))
        .usePlugin(RedditHeadingPlugin.create())
        .usePlugin(StrikethroughPlugin.create())
        .usePlugin(MovementMethodPlugin.create(SpoilerAwareMovementMethod()))
        .usePlugin(RedditLinkifyPlugin.create())
        .usePlugin(commentFaces.plugin)
        .usePlugin(RedditListPlugin())
        .build()

    init {
        commentFaces.observe(activity, ::onCommentFacesLoaded)
    }

    private var networkState: NetworkState? = null
    private val hasExtraRow get() = networkState?.status?.let { it != NetworkState.Status.SUCCESS } == true

    override fun getItemViewType(position: Int): Int {
        if (!hasExtraRow || position != super.getItemCount()) return VIEW_TYPE_DATA
        return if (networkState?.status == NetworkState.Status.LOADING) VIEW_TYPE_LOADING else VIEW_TYPE_ERROR
    }

    override fun getItemCount() = super.getItemCount() + if (hasExtraRow) 1 else 0

    fun setNetworkState(newNetworkState: NetworkState?) {
        val previous = networkState
        val hadExtraRow = hasExtraRow
        networkState = newNetworkState
        val footer = super.getItemCount()
        when {
            hadExtraRow && !hasExtraRow -> notifyItemRemoved(footer)
            !hadExtraRow && hasExtraRow -> notifyItemInserted(footer)
            hasExtraRow && previous != newNetworkState -> notifyItemChanged(footer)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_DATA -> DataViewHolder(ItemMessageBinding.inflate(inflater, parent, false))
            VIEW_TYPE_ERROR -> ErrorViewHolder(ItemFooterErrorBinding.inflate(inflater, parent, false))
            else -> LoadingViewHolder(ItemFooterLoadingBinding.inflate(inflater, parent, false))
        }
    }

    private fun itemAt(position: Int) = if (position in 0 until super.getItemCount()) getItem(position) else null

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is DataViewHolder) return
        val message = itemAt(position)
        holder.itemView.visibility = if (message == null) View.INVISIBLE else View.VISIBLE
        if (message == null) return
        val displayed = message.displayedMessage
        val recipient = message.getRecipient(accountName)
        val tagged = if (message.isRecipientASubreddit) null else recipient
        if (markAllAsRead) markThreadAsRead(message)
        holder.itemView.setBackgroundColor(
            if (!markAllAsRead && hasUnreadMessage(message)) unreadMessageBackgroundColor else cardViewBackgroundColor
        )
        with(holder.binding) {
            authorTextViewItemMessage.setTextColor(if (message.isRecipientASubreddit) subreddit else username)
            titleTextViewItemMessage.visibility = if (message.wasComment()) View.VISIBLE else View.GONE
            titleTextViewItemMessage.text = message.title
            authorTextViewItemMessage.text = UserTagChip.appendTo(
                activity, UserMarkIcon.appendTo(activity, recipient, userMarks.of(tagged), username),
                tagged, flairBackgroundColor, flairTextColor
            )
            subjectTextViewItemMessage.text = displayed.subject.replaceFirstChar { it.uppercase(Locale.getDefault()) }
            processor.setCommentFaceLookup(
                if (message.wasComment()) commentFaces.lookup(message.subredditName, CommentFaceContext.COMMENT) else null
            )
            markwon.setMarkdown(contentCustomMarkwonViewItemMessage, displayed.body)
        }
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is DataViewHolder) {
            holder.itemView.setBackgroundColor(cardViewBackgroundColor)
            holder.binding.titleTextViewItemMessage.visibility = View.VISIBLE
        }
        super.onViewRecycled(holder)
    }

    private fun hasUnreadMessage(message: Message): Boolean =
        message.isNew || message.replies?.any { hasUnreadMessage(it) } == true

    private fun markThreadAsRead(message: Message) {
        message.isNew = false
        message.replies?.forEach { markThreadAsRead(it) }
    }

    fun updateMessageReply(newReply: Message?, position: Int) {
        // The conversation already contains the new reply.
        if (itemAt(position) != null) notifyItemChanged(position)
    }

    fun setMarkAllMessagesAsRead(markAllMessagesAsRead: Boolean) {
        markAllAsRead = markAllMessagesAsRead
    }

    fun setUserMarks(userMarks: UserMarks) {
        val changed = !userMarks.changedFrom(this.userMarks).isEmpty
        this.userMarks = userMarks
        if (changed) notifyDataSetChanged()
    }

    private fun onCommentFacesLoaded(subreddit: String) {
        // Read the current snapshot without triggering another page load.
        val messages = currentList ?: return
        for (i in messages.indices) {
            val message = messages[i] ?: continue
            if (message.wasComment() && subreddit.equals(message.subredditName, ignoreCase = true) &&
                CommentFaces.mayContainFace(message.displayedMessage.body)
            ) {
                notifyItemChanged(i, RebindInPlaceItemAnimator.PAYLOAD_REBIND_IN_PLACE)
            }
        }
    }

    fun interface RetryLoadingMoreCallback {
        fun retryLoadingMore()
    }

    inner class DataViewHolder(val binding: ItemMessageBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            activity.typeface?.let {
                binding.authorTextViewItemMessage.typeface = it
                binding.subjectTextViewItemMessage.typeface = it
                binding.titleTextViewItemMessage.typeface = activity.titleTypeface
                binding.contentCustomMarkwonViewItemMessage.typeface = activity.contentTypeface
            }
            itemView.setBackgroundColor(cardViewBackgroundColor)
            binding.subjectTextViewItemMessage.setTextColor(primaryTextColor)
            binding.titleTextViewItemMessage.setTextColor(primaryTextColor)
            binding.contentCustomMarkwonViewItemMessage.setTextColor(secondaryTextColor)
            binding.contentCustomMarkwonViewItemMessage.movementMethod = LinkMovementMethod.getInstance()
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                val message = itemAt(position) ?: return@setOnClickListener
                if (privateMessages) {
                    activity.startActivity(Intent(activity, ViewPrivateMessagesActivity::class.java)
                        .putExtra(ViewPrivateMessagesActivity.EXTRA_PRIVATE_MESSAGE_INDEX, position)
                        .putExtra(ViewPrivateMessagesActivity.EXTRA_MESSAGE_POSITION, position))
                } else if (message.context.isNotEmpty()) {
                    activity.startActivity(Intent(activity, LinkResolverActivity::class.java).setData(Uri.parse(message.context)))
                }
                markRead(message)
            }
            binding.authorTextViewItemMessage.setOnClickListener {
                val message = itemAt(bindingAdapterPosition) ?: return@setOnClickListener
                if (message.isAuthorDeleted) return@setOnClickListener
                val recipient = message.getRecipient(accountName)
                val intent = if (message.isRecipientASubreddit) {
                    Intent(activity, ViewSubredditDetailActivity::class.java)
                        .putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, recipient)
                } else {
                    Intent(activity, ViewUserDetailActivity::class.java)
                        .putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, recipient)
                }
                activity.startActivity(intent)
            }
            with(binding.contentCustomMarkwonViewItemMessage) {
                setOnClickListener {
                    if (bindingAdapterPosition != RecyclerView.NO_POSITION && selectionStart == -1 && selectionEnd == -1) {
                        itemView.performClick()
                    }
                }
            }
        }

        private fun markRead(message: Message) {
            val displayed = message.displayedMessage
            if (!displayed.isNew) return
            itemView.setBackgroundColor(cardViewBackgroundColor)
            displayed.isNew = false
            ReadMessage.readMessage(oauthRetrofit, accessToken, displayed.fullname, object : ReadMessage.ReadMessageListener {
                override fun readSuccess() {
                    InboxCount.decrement(activity.currentAccountSharedPreferences)
                }

                override fun readFailed() {
                    displayed.isNew = true
                    if (itemAt(bindingAdapterPosition) === message) {
                        itemView.setBackgroundColor(unreadMessageBackgroundColor)
                    }
                }
            })
        }
    }

    inner class ErrorViewHolder(val binding: ItemFooterErrorBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.retryButtonItemFooterError.setOnClickListener {
                if (bindingAdapterPosition == itemCount - 1 && networkState?.status == NetworkState.Status.FAILED) {
                    callback.retryLoadingMore()
                }
            }
            binding.errorTextViewItemFooterError.setText(R.string.load_comments_failed)
            binding.errorTextViewItemFooterError.setTextColor(secondaryTextColor)
            binding.retryButtonItemFooterError.backgroundTintList = ColorStateList.valueOf(colorPrimaryLightTheme)
            binding.retryButtonItemFooterError.setTextColor(buttonTextColor)
            activity.typeface?.let {
                binding.retryButtonItemFooterError.typeface = it
                binding.errorTextViewItemFooterError.typeface = it
            }
        }
    }

    inner class LoadingViewHolder(val binding: ItemFooterLoadingBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.progressBarItemFooterLoading.setIndicatorColor(colorAccent)
        }
    }

    private companion object {
        const val VIEW_TYPE_DATA = 0
        const val VIEW_TYPE_ERROR = 1
        const val VIEW_TYPE_LOADING = 2
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Message>() {
            override fun areItemsTheSame(oldItem: Message, newItem: Message) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Message, newItem: Message) = oldItem.body == newItem.body
        }
    }
}
