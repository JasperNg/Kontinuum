package ml.docilealligator.infinityforreddit.adapters

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.text.Spanned
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin
import io.noties.markwon.inlineparser.BangInlineProcessor
import io.noties.markwon.inlineparser.HtmlInlineProcessor
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin
import io.noties.markwon.movement.MovementMethodPlugin
import java.util.Locale
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.ViewPrivateMessagesActivity
import ml.docilealligator.infinityforreddit.activities.ViewUserDetailActivity
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.loadDrawerIcon
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemPrivateMessageReceivedBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPrivateMessageSentBinding
import ml.docilealligator.infinityforreddit.markdown.RedditLinkifyPlugin
import ml.docilealligator.infinityforreddit.markdown.RedditListPlugin
import ml.docilealligator.infinityforreddit.markdown.redditheading.RedditHeadingPlugin
import ml.docilealligator.infinityforreddit.markdown.spoiler.SpoilerAwareMovementMethod
import ml.docilealligator.infinityforreddit.markdown.spoiler.SpoilerParserPlugin
import ml.docilealligator.infinityforreddit.markdown.superscript.SuperscriptPlugin
import ml.docilealligator.infinityforreddit.message.Message
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils

class PrivateMessagesDetailRecyclerViewAdapter(
    private val activity: ViewPrivateMessagesActivity,
    sharedPreferences: SharedPreferences,
    private val locale: Locale,
    message: Message?,
    private val accountName: String,
    private val customThemeWrapper: CustomThemeWrapper,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var thread = message
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val showElapsedTime = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_ELAPSED_TIME_KEY, false)
    private val timePattern = sharedPreferences.getString(
        SharedPreferencesUtils.TIME_FORMAT_KEY, SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE
    ) ?: SharedPreferencesUtils.TIME_FORMAT_DEFAULT_VALUE
    private val spoilerColor = customThemeWrapper.commentColor
    private val markwon = Markwon.builder(activity)
        .usePlugin(MarkwonInlineParserPlugin.create { plugin ->
            plugin.excludeInlineProcessor(HtmlInlineProcessor::class.java)
            plugin.excludeInlineProcessor(BangInlineProcessor::class.java)
        })
        .usePlugin(object : AbstractMarkwonPlugin() {
            override fun beforeSetText(textView: TextView, markdown: Spanned) {
                activity.contentTypeface?.let { textView.typeface = it }
            }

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
        .usePlugin(StrikethroughPlugin.create())
        .usePlugin(SpoilerParserPlugin.create(spoilerColor, spoilerColor or 0xFF000000.toInt()))
        .usePlugin(RedditHeadingPlugin.create())
        .usePlugin(MovementMethodPlugin.create(SpoilerAwareMovementMethod()))
        .usePlugin(RedditLinkifyPlugin.create())
        .usePlugin(RedditListPlugin())
        .build()

    private fun messageAt(position: Int): Message? =
        if (position == 0) thread else thread?.replies?.getOrNull(position - 1)

    override fun getItemCount() = thread?.let { 1 + it.replies.orEmpty().size } ?: 0

    override fun getItemViewType(position: Int) =
        if (messageAt(position)?.author == accountName) VIEW_TYPE_MESSAGE_SENT else VIEW_TYPE_MESSAGE_RECEIVED

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_MESSAGE_SENT) {
            SentMessageViewHolder(ItemPrivateMessageSentBinding.inflate(inflater, parent, false))
        } else {
            ReceivedMessageViewHolder(ItemPrivateMessageReceivedBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is MessageViewHolder) return
        val message = messageAt(position) ?: return
        markwon.setMarkdown(holder.messageTextView, message.body)
        holder.timeTextView.text = if (showElapsedTime) {
            Utils.getElapsedTime(activity, message.timeUTC)
        } else {
            Utils.getFormattedTime(locale, message.timeUTC, timePattern)
        }
        if (holder is ReceivedMessageViewHolder) {
            val avatar = holder.binding.avatarImageViewItemPrivateMessageReceived
            glide.clear(avatar)
            activity.fetchUserAvatar(message.author) { url ->
                if (messageAt(holder.bindingAdapterPosition) === message) {
                    glide.loadDrawerIcon(url, avatar, corners)
                }
            }
        }
    }

    fun setMessage(message: Message?) {
        thread = message
        notifyDataSetChanged()
    }

    fun addReply(reply: Message) {
        val position = itemCount
        val root = thread
        if (root == null) thread = reply else root.addReply(reply)
        notifyItemInserted(position)
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is MessageViewHolder) {
            holder.timeTextView.visibility = View.GONE
            holder.copyImageView.visibility = View.GONE
        }
        if (holder is ReceivedMessageViewHolder) {
            glide.clear(holder.binding.avatarImageViewItemPrivateMessageReceived)
        }
        super.onViewRecycled(holder)
    }

    open inner class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        lateinit var messageTextView: TextView
        lateinit var timeTextView: TextView
        lateinit var copyImageView: ImageView

        fun setBaseView(messageTextView: TextView, timeTextView: TextView, copyImageView: ImageView) {
            this.messageTextView = messageTextView
            this.timeTextView = timeTextView
            this.copyImageView = copyImageView
            timeTextView.setTextColor(customThemeWrapper.secondaryTextColor)
            copyImageView.setColorFilter(customThemeWrapper.secondaryTextColor, android.graphics.PorterDuff.Mode.SRC_IN)
            itemView.setOnClickListener {
                if (messageAt(bindingAdapterPosition) == null) return@setOnClickListener
                val visibility = if (timeTextView.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                timeTextView.visibility = visibility
                copyImageView.visibility = visibility
                activity.delayTransition()
            }
            messageTextView.setOnClickListener {
                if (bindingAdapterPosition != RecyclerView.NO_POSITION &&
                    messageTextView.selectionStart == -1 && messageTextView.selectionEnd == -1
                ) itemView.performClick()
            }
            copyImageView.setOnClickListener {
                val message = messageAt(bindingAdapterPosition) ?: return@setOnClickListener
                val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                if (clipboard == null) {
                    Toast.makeText(activity, R.string.copy_failed, Toast.LENGTH_SHORT).show()
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("simple text", message.body))
                    if (android.os.Build.VERSION.SDK_INT < 33) {
                        Toast.makeText(activity, R.string.copy_success, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    inner class SentMessageViewHolder(binding: ItemPrivateMessageSentBinding) :
        MessageViewHolder(binding.root) {
        init {
            setBaseView(
                binding.messageTextViewItemPrivateMessageSent,
                binding.timeTextViewItemPrivateMessageSent,
                binding.copyImageViewItemPrivateMessageSent,
            )
            messageTextView.setTextColor(customThemeWrapper.sentMessageTextColor)
            messageTextView.background = Utils.getTintedDrawable(
                activity, R.drawable.private_message_ballon, customThemeWrapper.sentMessageBackgroundColor
            )
        }
    }

    inner class ReceivedMessageViewHolder(val binding: ItemPrivateMessageReceivedBinding) :
        MessageViewHolder(binding.root) {
        init {
            setBaseView(
                binding.messageTextViewItemPrivateMessageReceived,
                binding.timeTextViewItemPrivateMessageReceived,
                binding.copyImageViewItemPrivateMessageReceived,
            )
            messageTextView.setTextColor(customThemeWrapper.receivedMessageTextColor)
            messageTextView.background = Utils.getTintedDrawable(
                activity, R.drawable.private_message_ballon, customThemeWrapper.receivedMessageBackgroundColor
            )
            binding.avatarImageViewItemPrivateMessageReceived.setOnClickListener {
                val message = messageAt(bindingAdapterPosition) ?: return@setOnClickListener
                if (!message.isAuthorDeleted) {
                    activity.startActivity(Intent(activity, ViewUserDetailActivity::class.java)
                        .putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, message.author))
                }
            }
        }
    }

    private companion object {
        const val VIEW_TYPE_MESSAGE_SENT = 0
        const val VIEW_TYPE_MESSAGE_RECEIVED = 1
    }
}
