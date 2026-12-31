package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.ChangePostHistorySettingsEvent
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceInt
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

// ReadPostDao trims in batches of 100. Smaller limits would empty the history.
private const val MIN_READ_POSTS_LIMIT = 100
private const val DEFAULT_READ_POSTS_LIMIT = 500

class PostHistoryFragment : Fragment() {
    @field:Inject @field:Named("post_history") lateinit var postHistorySharedPreferences: SharedPreferences
    @field:Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @field:Inject lateinit var mExecutor: Executor

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): ComposeView {
        val host = requireActivity() as SettingsActivity
        (host.application as Infinity).appComponent.inject(this)
        return host.settingsContent {
            PostHistoryScreen(postHistorySharedPreferences, host.accountName)
        }
    }
}

@Composable
fun PostHistoryScreen(preferences: SharedPreferences, accountName: String?, modifier: Modifier = Modifier) {
    fun scoped(base: String) = AccountScope.key(accountName, base)
    val mark = scoped(Keys.MARK_POSTS_AS_READ_BASE)
    val vote = scoped(Keys.MARK_POSTS_AS_READ_AFTER_VOTING_BASE)
    val scroll = scoped(Keys.MARK_POSTS_AS_READ_ON_SCROLL_BASE)
    val limitEnabled = scoped(Keys.READ_POSTS_LIMIT_ENABLED)
    val limit = scoped(Keys.READ_POSTS_LIMIT)
    val hide = scoped(Keys.HIDE_READ_POSTS_AUTOMATICALLY_BASE)
    val marking by rememberSharedPreferenceBoolean(preferences, mark)
    val limiting by rememberSharedPreferenceBoolean(preferences, limitEnabled, true)
    val hiding by rememberSharedPreferenceBoolean(preferences, hide)

    fun notifyFeed() {
        EventBus.getDefault().post(ChangePostHistorySettingsEvent(
            preferences.getBoolean(mark, false),
            preferences.getBoolean(vote, false),
            preferences.getBoolean(scroll, false),
        ))
    }

    fun LazyListScope.toggle(key: String, title: Int, default: Boolean = false, changed: () -> Unit = {}) {
        item(key = key, contentType = "switch") {
            StoredSwitch(preferences, key, title, default) { changed() }
        }
    }

    PreferenceScreen(modifier, windowInsets = WindowInsets(0)) {
        toggle(mark, R.string.settings_save_read_posts_title, changed = ::notifyFeed)
        toggle(limitEnabled, R.string.settings_limit_history_size_title, default = true)
        if (limiting) {
            item(key = limit, contentType = "limit") { HistoryLimit(preferences, limit) }
        }
        if (marking) {
            toggle(vote, R.string.settings_mark_posts_as_read_after_voting_title, changed = ::notifyFeed)
            toggle(scroll, R.string.settings_mark_posts_as_read_on_scroll_title, changed = ::notifyFeed)
            toggle(hide, R.string.settings_hide_read_posts_automatically_title)
            if (hiding) {
                toggle(
                    scoped(Keys.HIDE_READ_POSTS_AUTOMATICALLY_IN_SUBREDDITS_BASE),
                    R.string.settings_hide_read_posts_automatically_in_subreddits_title,
                )
                toggle(
                    scoped(Keys.HIDE_READ_POSTS_AUTOMATICALLY_IN_USERS_BASE),
                    R.string.settings_hide_read_posts_automatically_in_users_title,
                )
                toggle(
                    scoped(Keys.HIDE_READ_POSTS_AUTOMATICALLY_IN_SEARCH_BASE),
                    R.string.settings_hide_read_posts_automatically_in_search_title,
                )
            }
        }
    }
}

@Composable
private fun HistoryLimit(preferences: SharedPreferences, key: String) {
    val stored by rememberSharedPreferenceInt(preferences, key, DEFAULT_READ_POSTS_LIMIT)
    var draft by rememberSaveable(key) { mutableStateOf<String?>(null) }
    val focus = LocalFocusManager.current

    fun parse(text: String) = text.toLongOrNull()?.coerceAtMost(Int.MAX_VALUE.toLong())?.toInt()
    fun save(limit: Int) = preferences.edit().putInt(key, limit).apply()
    fun commit() {
        val text = draft ?: return
        save((parse(text) ?: DEFAULT_READ_POSTS_LIMIT).coerceAtLeast(MIN_READ_POSTS_LIMIT))
        draft = null
    }

    DisposableEffect(preferences, key) { onDispose { commit() } }
    OutlinedTextField(
        value = draft ?: stored.toString(),
        onValueChange = { text ->
            // Do not clamp the first digit of a valid number while it is still being typed.
            if (text.length <= 10 && text.all(Char::isDigit)) {
                draft = text
                parse(text)?.takeIf { it >= MIN_READ_POSTS_LIMIT }?.let(::save)
            }
        },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            .onFocusChanged { if (!it.isFocused) commit() }
            .onPreviewKeyEvent {
                if (it.key == Key.Enter && it.type == KeyEventType.KeyDown) {
                    focus.clearFocus()
                    true
                } else false
            },
        singleLine = true,
        label = { Text(stringResource(R.string.settings_limit_history_size_hint)) },
        supportingText = { Text(stringResource(R.string.settings_limit_history_size_helper, MIN_READ_POSTS_LIMIT)) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
    )
}
