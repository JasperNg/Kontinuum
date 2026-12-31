package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.PorterDuff
import android.os.Bundle
import android.view.MenuItem
import androidx.core.view.ViewCompat
import androidx.lifecycle.lifecycleScope
import androidx.transition.AutoTransition
import androidx.transition.TransitionManager
import com.google.android.material.snackbar.Snackbar
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.adapters.PrivateMessagesDetailRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.asynctasks.LoadUserData
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityViewPrivateMessagesBinding
import ml.docilealligator.infinityforreddit.events.PassPrivateMessageEvent
import ml.docilealligator.infinityforreddit.events.PassPrivateMessageIndexEvent
import ml.docilealligator.infinityforreddit.events.RepliedToPrivateMessageEvent
import ml.docilealligator.infinityforreddit.message.InboxCount
import ml.docilealligator.infinityforreddit.message.Message
import ml.docilealligator.infinityforreddit.message.ReadMessage
import ml.docilealligator.infinityforreddit.message.ReplyMessage
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

class ViewPrivateMessagesActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        const val EXTRA_PRIVATE_MESSAGE_INDEX = "EPM"
        const val EXTRA_MESSAGE_POSITION = "EMP"
        private const val MESSAGE_STATE = "privateMessage"
        private const val REPLY_STATE = "replyTo"
        private const val USER_AVATAR_STATE = "UAS"
    }

    @Inject @Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivityViewPrivateMessagesBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    private var privateMessage: Message? = null
    private var replyTo: Message? = null
    private var avatar: String? = null
    private val avatarCallbacks = mutableListOf<ProvideUserAvatarCallback>()
    private var sending = false
    private val list get() = binding.recyclerViewViewPrivateMessagesActivity
    private val editor get() = binding.editTextViewPrivateMessagesActivity

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityViewPrivateMessagesBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()

        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutViewPrivateMessagesActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                setMargins(binding.toolbarViewPrivateMessagesActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.root.setPadding(0, 0, 0, bars.bottom)
                binding.linearLayoutViewPrivateMessagesActivity.setPadding(bars.left, 0, bars.right, 0)
                insets
            }
        }
        setSupportActionBar(binding.toolbarViewPrivateMessagesActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setToolbarGoToTop(binding.toolbarViewPrivateMessagesActivity)
        avatar = savedInstanceState?.getString(USER_AVATAR_STATE)
        val restored = savedInstanceState?.getParcelable<Message>(MESSAGE_STATE)
        if (restored != null) {
            bind(restored, savedInstanceState.getString(REPLY_STATE))
        } else {
            val index = intent.getIntExtra(EXTRA_PRIVATE_MESSAGE_INDEX, -1)
            if (index < 0) return finish()
            EventBus.getDefault().post(PassPrivateMessageIndexEvent(index))
        }
    }

    @Subscribe
    fun onPassPrivateMessageEvent(event: PassPrivateMessageEvent) = bind(event.message)

    private fun bind(message: Message, restoredTarget: String? = null) {
        privateMessage = message
        val replies = message.replies.orEmpty()
        replyTo = when {
            restoredTarget == message.fullname -> message
            restoredTarget != null -> replies.find { it.fullname == restoredTarget } ?: message
            message.author == accountName -> replies.lastOrNull { it.author != accountName } ?: message
            else -> message
        }
        title = message.getRecipient(accountName)
        binding.toolbarViewPrivateMessagesActivity.setOnClickListener {
            val sent = message.author == accountName
            val deleted = if (sent) message.isDestinationDeleted else message.isAuthorDeleted
            if (deleted) return@setOnClickListener
            val target = if ((sent && message.destination.startsWith("#")) || message.author == "null") {
                Intent(this, ViewSubredditDetailActivity::class.java)
                    .putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, message.subredditName)
            } else {
                Intent(this, ViewUserDetailActivity::class.java)
                    .putExtra(ViewUserDetailActivity.EXTRA_USER_NAME_KEY, if (sent) message.destination else message.author)
            }
            startActivity(target)
        }
        list.layoutManager = LinearLayoutManagerBugFixed(this).apply { stackFromEnd = true }
        val adapter = PrivateMessagesDetailRecyclerViewAdapter(
            this, mSharedPreferences, resources.configuration.locale, message, accountName, mCustomThemeWrapper
        )
        list.adapter = adapter
        scrollTo(adapter.itemCount - 1)
        binding.sendImageViewViewPrivateMessagesActivity.setOnClickListener { send(message, adapter) }
    }

    private fun send(root: Message, adapter: PrivateMessagesDetailRecyclerViewAdapter) {
        val text = editor.text?.toString().orEmpty()
        if (sending || text.isEmpty()) return
        val token = accessToken ?: return showFailure(null)
        setSending(true)
        ReplyMessage.replyMessage(
            mExecutor, mHandler, text, (replyTo ?: root).fullname, resources.configuration.locale,
            mOauthRetrofit, token, object : ReplyMessage.ReplyMessageListener {
                override fun replyMessageSuccess(message: Message?) {
                    if (!isDestroyed && list.adapter === adapter) {
                        if (message != null) adapter.addReply(message)
                        scrollTo(adapter.itemCount - 1)
                        editor.setText("")
                        setSending(false)
                    }
                    if (message != null) {
                        val position = intent.getIntExtra(EXTRA_MESSAGE_POSITION, -1)
                        EventBus.getDefault().post(RepliedToPrivateMessageEvent(message, position))
                    }
                }

                override fun replyMessageFailed(errorMessage: String?) {
                    if (!isDestroyed) showFailure(errorMessage)
                }
            }
        )
        val unread = buildList {
            if (root.isNew) add(root)
            root.replies?.filterTo(this) { it.isNew }
        }
        if (unread.isEmpty()) return
        // Reserve the unread count before another reply can submit the same messages.
        unread.forEach { it.isNew = false }
        ReadMessage.readMessage(mOauthRetrofit, token, unread.joinToString(",") { it.fullname },
            object : ReadMessage.ReadMessageListener {
                override fun readSuccess() {
                    InboxCount.decrement(mCurrentAccountSharedPreferences, unread.size)
                }

                override fun readFailed() {
                    unread.forEach { it.isNew = true }
                }
            })
    }

    private fun setSending(value: Boolean) {
        sending = value
        val color = if (value) mCustomThemeWrapper.secondaryTextColor else mCustomThemeWrapper.sendMessageIconColor
        binding.sendImageViewViewPrivateMessagesActivity.setColorFilter(color, PorterDuff.Mode.SRC_IN)
    }

    private fun showFailure(error: String?) {
        setSending(false)
        val message = error?.takeIf { it.isNotEmpty() } ?: getString(R.string.reply_message_failed)
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    fun interface ProvideUserAvatarCallback {
        fun fetchAvatarSuccess(userAvatarUrl: String?)
    }

    fun fetchUserAvatar(username: String, callback: ProvideUserAvatarCallback) {
        avatar?.let { return callback.fetchAvatarSuccess(it) }
        avatarCallbacks.add(callback)
        if (avatarCallbacks.size > 1) return
        lifecycleScope.launch {
            val url = try {
                LoadUserData.loadUserData(mRedditDataRoomDatabase, accessToken, username, mOauthRetrofit, mRetrofit)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            avatar = url.orEmpty()
            avatarCallbacks.forEach { it.fetchAvatarSuccess(url) }
            avatarCallbacks.clear()
        }
    }

    fun delayTransition() {
        TransitionManager.beginDelayedTransition(list, AutoTransition())
    }

    private fun scrollTo(position: Int) {
        (list.layoutManager as? LinearLayoutManagerBugFixed)?.scrollToPositionWithOffset(position, 0)
    }

    override fun onLongPress() = scrollTo(0)

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != android.R.id.home) return false
        finish()
        return true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(USER_AVATAR_STATE, avatar)
        outState.putParcelable(MESSAGE_STATE, privateMessage)
        outState.putString(REPLY_STATE, replyTo?.fullname)
    }

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        avatarCallbacks.clear()
        super.onDestroy()
    }

    override fun applyCustomTheme() {
        binding.root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            binding.appbarLayoutViewPrivateMessagesActivity, null, binding.toolbarViewPrivateMessagesActivity
        )
        binding.cardViewViewPrivateMessagesActivity.setCardBackgroundColor(mCustomThemeWrapper.filledCardViewBackgroundColor)
        editor.setTextColor(mCustomThemeWrapper.primaryTextColor)
        editor.setHintTextColor(mCustomThemeWrapper.secondaryTextColor)
        setSending(sending)
        typeface?.let { editor.typeface = it }
    }
}
