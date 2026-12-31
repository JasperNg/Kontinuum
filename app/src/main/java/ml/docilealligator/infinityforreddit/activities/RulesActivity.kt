@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.compose.LocalAppTheme
import ml.docilealligator.infinityforreddit.events.ChangeNetworkStatusEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceContext
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaces
import ml.docilealligator.infinityforreddit.post.FetchRules
import ml.docilealligator.infinityforreddit.subreddit.Rule
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumEdgeToEdge
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit

class RulesActivity : BaseActivity() {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
    }

    @Inject @Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private val subreddit by lazy { intent.getStringExtra(EXTRA_SUBREDDIT_NAME).orEmpty() }
    private val blocks by lazy { MarkdownBlocks(this, subreddit, CommentFaceContext.GENERIC) }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        if (subreddit.isBlank()) return finish()
        EventBus.getDefault().register(this)
        setUtilityContent { Screen() }
        attachSliderPanelIfApplicable()
    }

    @Immutable
    private data class RuleRow(val title: String, val description: String) {
        val needsBlocks = description.contains('|') || description.contains("![") || CommentFaces.mayContainFace(description)
    }

    @Composable
    private fun Screen() {
        var attempt by remember { mutableIntStateOf(0) }
        var loading by remember { mutableStateOf(true) }
        var rules by remember { mutableStateOf<List<RuleRow>?>(null) }
        LaunchedEffect(attempt) {
            loading = true
            val client = if (accountName == Account.ANONYMOUS_ACCOUNT) mRetrofit else mOauthRetrofit
            rules = loadRules(mExecutor, client, subreddit)?.map { RuleRow(it.shortName, it.descriptionHtml.orEmpty()) }
            loading = false
        }
        KontinuumScaffold(topBar = {
            KontinuumTopAppBar(stringResource(R.string.rules_activity_label), onBack = ::finish)
        }) { padding ->
            val modifier = Modifier.fillMaxSize().padding(padding)
            val rows = rules
            when {
                loading -> KontinuumLoadingView(modifier)
                rows == null -> KontinuumErrorView(stringResource(R.string.error_loading_rules), { attempt++ }, modifier)
                rows.isEmpty() -> KontinuumEmptyView(stringResource(R.string.no_rule), modifier)
                else -> LazyColumn(modifier, contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(rows, key = { index, rule -> "$index:${rule.title}" },
                        contentType = { _, _ -> "rule" }) { index, rule ->
                        var expanded by rememberSaveable { mutableStateOf(false) }
                        ElevatedCard(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${index + 1}. ${rule.title}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                if (rule.description.isNotBlank()) {
                                    Icon(painterResource(if (expanded) R.drawable.ic_expand_less_grey_24dp
                                        else R.drawable.ic_expand_more_grey_24dp), null)
                                }
                            }
                            if (expanded && rule.description.isNotBlank()) {
                                val body = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp)
                                if (rule.needsBlocks) {
                                    blocks.Content(rule.description, body)
                                } else MarkdownText(rule.description, body)
                            }
                        }
                    }
                }
            }
        }
    }

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) = finish()

    @Subscribe
    fun onChangeNetworkStatusEvent(changeNetworkStatusEvent: ChangeNetworkStatusEvent) {
        if (mSharedPreferences.getString(SharedPreferencesUtils.DATA_SAVING_MODE, null) ==
            SharedPreferencesUtils.DATA_SAVING_MODE_ONLY_ON_CELLULAR_DATA) {
            blocks.setDataSavingMode(changeNetworkStatusEvent.connectedNetwork == Utils.NETWORK_TYPE_CELLULAR)
        }
    }

    override fun onDestroy() {
        if (EventBus.getDefault().isRegistered(this)) EventBus.getDefault().unregister(this)
        super.onDestroy()
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}

/** BaseActivity already pads the decor on three sides when Android forces edge-to-edge. */
internal fun BaseActivity.setUtilityContent(content: @Composable () -> Unit) {
    setContent {
        KontinuumTheme(getCustomThemeWrapper(), getDefaultSharedPreferences()) {
            val theme = LocalAppTheme.current
            if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
                LaunchedEffect(theme.isLightStatusBar, theme.isLightNavBar) {
                    KontinuumEdgeToEdge(theme)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM && !isImmersiveInterfaceEnabled) {
                val applied = WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                Box(Modifier.consumeWindowInsets(applied)) { content() }
            } else {
                content()
            }
        }
    }
}

internal suspend fun BaseActivity.loadRules(executor: Executor, client: Retrofit, subreddit: String): ArrayList<Rule>? =
    awaitRedditCallback { done ->
        FetchRules.fetchRules(executor, mHandler, client, accessToken, accountName, subreddit,
            object : FetchRules.FetchRulesListener {
                override fun success(rules: ArrayList<Rule>) = done(rules)
                override fun failed() = done(null)
            })
    }

/** Adapt the app's single-result executor APIs without delivering late callbacks to a destroyed screen. */
internal suspend fun <T> awaitRedditCallback(start: ((T) -> Unit) -> Unit): T =
    suspendCancellableCoroutine { continuation ->
        start { result -> if (continuation.isActive) continuation.resume(result) }
    }
