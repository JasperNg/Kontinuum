@file:Suppress("DEPRECATION")

package ml.docilealligator.infinityforreddit.fragments

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.ViewPrivateMessagesActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.compose.LocalAppTheme
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.RepliedToPrivateMessageEvent
import ml.docilealligator.infinityforreddit.events.UserTagChangedEvent
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.message.FetchMessage
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.message.Message
import ml.docilealligator.infinityforreddit.message.MessageViewModel
import ml.docilealligator.infinityforreddit.message.ReadMessage
import ml.docilealligator.infinityforreddit.ui.components.FlairBadge
import ml.docilealligator.infinityforreddit.ui.components.MarkdownText
import ml.docilealligator.infinityforreddit.ui.theme.LocalKontinuumColors
import ml.docilealligator.infinityforreddit.user.UserMark
import ml.docilealligator.infinityforreddit.user.UserMarks
import ml.docilealligator.infinityforreddit.user.UserTags
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

class InboxFragment : Fragment(), FragmentCommunicator {
    companion object {
        const val EXTRA_MESSAGE_WHERE = "EMT"
    }

    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    lateinit var mMessageViewModel: MessageViewModel
    private val listing = ListingState()
    private var revision by mutableIntStateOf(0)
    private var allRead by mutableStateOf(false)
    private val where get() = arguments?.getString(EXTRA_MESSAGE_WHERE) ?: FetchMessage.WHERE_INBOX

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as BaseActivity
        (host.application as Infinity).appComponent.inject(this)
        val factory = MessageViewModel.Factory(
            mExecutor, host.mHandler, mOauthRetrofit, resources.configuration.locales[0], host.accessToken, where,
        )
        val vm = ViewModelProvider(this, factory)[MessageViewModel::class.java]
        mMessageViewModel = vm
        val users = mRedditDataRoomDatabase.subscribedUserDao().getSubscribedUsersLiveData(host.accountName)
        val faces = CommentFaces.create(host, SharedPreferencesUtils.getInt(
            mSharedPreferences, SharedPreferencesUtils.EMBEDDED_MEDIA_TYPE, "15",
        ))
        var faceRevision by mutableIntStateOf(0)
        faces.observe(viewLifecycleOwner) { faceRevision++ }
        EventBus.getDefault().register(this)
        return host.listingView(mCustomThemeWrapper, listing) {
            val subscriptions by users.observeAsState()
            val marks = remember(subscriptions) { UserMarks.from(subscriptions.orEmpty()) }
            host.PagedListing(
                listing, vm.messages, vm.initialLoadingState, vm.paginationNetworkState, vm.hasMessage(),
                R.string.no_messages, R.string.load_messages_failed, ::refresh, vm::retryLoadingMore, { it.fullname },
            ) { index, message ->
                val row = remember(message, marks, revision, allRead) {
                    val recipient = message.getRecipient(host.accountName)
                    val username = recipient.takeUnless { message.isRecipientASubreddit }
                    val last = message.displayedMessage
                    InboxRow(
                        recipient, message.isRecipientASubreddit, marks.of(username), UserTags.get(username),
                        message.title?.takeIf { message.wasComment() }, last.subject.replaceFirstChar { it.titlecase() },
                        last.body, !allRead && message.hasUnread(),
                    )
                }
                val click = { openMessage(host, message, index) }
                MessageCard(row, click, {
                    if (!message.isAuthorDeleted) host.openProfile(row.recipient, !row.subreddit)
                }) {
                    if (message.wasComment() && CommentFaces.mayContainFace(row.body)) {
                        key(faceRevision) {
                            FaceMarkdown(host, row.body, faces, message.subredditName, CommentFaceContext.COMMENT, click)
                        }
                    } else MarkdownText(row.body, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    private fun openMessage(host: BaseActivity, message: Message, index: Int) {
        if (where == FetchMessage.WHERE_MESSAGES) {
            host.startActivity(Intent(host, ViewPrivateMessagesActivity::class.java).apply {
                putExtra(ViewPrivateMessagesActivity.EXTRA_PRIVATE_MESSAGE_INDEX, index)
                putExtra(ViewPrivateMessagesActivity.EXTRA_MESSAGE_POSITION, index)
            })
        } else if (message.context.isNotBlank()) {
            host.startActivity(Intent(host, LinkResolverActivity::class.java).setData(Uri.parse(message.context)))
        }
        val displayed = message.displayedMessage
        if (allRead || !displayed.isNew) return
        displayed.isNew = false
        revision++
        val prefs = host.currentAccountSharedPreferences
        ReadMessage.readMessage(mOauthRetrofit, host.accessToken, displayed.fullname, object : ReadMessage.ReadMessageListener {
            override fun readSuccess() = InboxCount.decrement(prefs)
            override fun readFailed() {
                displayed.isNew = true
                revision++
            }
        })
    }

    fun markAllMessagesRead() {
        if (!::mMessageViewModel.isInitialized) return
        allRead = true
        mMessageViewModel.messages.value?.forEach { it?.markRead() }
        revision++
    }

    fun getMessageByIndex(index: Int): Message? {
        if (!::mMessageViewModel.isInitialized) return null
        return mMessageViewModel.messages.value?.getOrNull(index)?.also { if (allRead) it.markRead() }
    }

    @Subscribe
    fun onRepliedToPrivateMessageEvent(event: RepliedToPrivateMessageEvent) {
        if (where != FetchMessage.WHERE_MESSAGES) return
        // The detail screen already appended the reply to the shared thread.
        if (getMessageByIndex(event.messagePosition) != null) revision++
    }

    @Subscribe
    fun onUserTagChangedEvent(event: UserTagChangedEvent) { revision++ }

    override fun onDestroyView() {
        EventBus.getDefault().unregister(this)
        super.onDestroyView()
    }

    override fun refresh() {
        allRead = false
        if (::mMessageViewModel.isInitialized) mMessageViewModel.refresh()
    }

    fun goBackToTop() = listing.goBackToTop()
    override fun applyTheme() = listing.applyTheme()
}

private fun Message.hasUnread(): Boolean = isNew || replies?.any { it.hasUnread() } == true

private fun Message.markRead() {
    isNew = false
    replies?.forEach { it.markRead() }
}

@Immutable
private data class InboxRow(
    val recipient: String,
    val subreddit: Boolean,
    val mark: UserMark?,
    val tag: String?,
    val title: String?,
    val subject: String,
    val body: String,
    val unread: Boolean,
)

@Composable
private fun MessageCard(
    row: InboxRow,
    onClick: () -> Unit,
    onAuthor: () -> Unit,
    body: @Composable () -> Unit,
) {
    val colors = LocalKontinuumColors.current
    val background = if (row.unread) Color(LocalAppTheme.current.unreadMessageBackgroundColor) else colors.cardBackground
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), color = background) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.clickable(onClick = onAuthor), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(row.recipient, color = if (row.subreddit) colors.subreddit else colors.username,
                    style = MaterialTheme.typography.labelLarge)
                row.mark?.let {
                    val (icon, label) = when (it) {
                        UserMark.FAVORITED -> R.drawable.ic_favorite_24dp to R.string.favorites
                        UserMark.FOLLOWED -> R.drawable.ic_follow_24dp to R.string.followed
                        UserMark.SAVED -> R.drawable.ic_bookmark_day_night_24dp to R.string.save
                    }
                    Icon(painterResource(icon), stringResource(label), Modifier.size(16.dp), tint = colors.username)
                }
                row.tag?.let { FlairBadge(it) }
            }
            row.title?.let { Text(it, style = MaterialTheme.typography.titleMedium) }
            Text(row.subject, style = MaterialTheme.typography.titleSmall)
            body()
        }
    }
    HorizontalDivider()
}
