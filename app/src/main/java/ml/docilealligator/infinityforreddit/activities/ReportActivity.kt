@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.lifecycle.lifecycleScope
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.thing.ReportReason
import ml.docilealligator.infinityforreddit.thing.ReportThing
import ml.docilealligator.infinityforreddit.ui.components.*
import retrofit2.Retrofit

class ReportActivity : BaseActivity() {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_THING_FULLNAME = "ETF"
    }

    @Inject @Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private val snackbar = SnackbarHostState()
    private var submitting by mutableStateOf(false)
    private val subreddit by lazy { intent.getStringExtra(EXTRA_SUBREDDIT_NAME).orEmpty() }
    private val fullname by lazy { intent.getStringExtra(EXTRA_THING_FULLNAME).orEmpty() }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        if (fullname.isBlank() || subreddit.isBlank()) {
            finish()
            return
        }
        setUtilityContent { Screen() }
        attachSliderPanelIfApplicable()
    }

    @Composable
    private fun Screen() {
        val general = remember { ReportReason.getGeneralReasons(this) }
        var rules by rememberSaveable { mutableStateOf<ArrayList<ReportReason>?>(null) }
        var selected by rememberSaveable { mutableIntStateOf(-1) }
        val reasons = remember(rules) { general + rules.orEmpty() }
        LaunchedEffect(Unit) {
            if (rules == null) {
                val client = if (accountName == Account.ANONYMOUS_ACCOUNT) mRetrofit else mOauthRetrofit
                val result = loadRules(mExecutor, client, subreddit)
                if (result != null) rules = ReportReason.convertRulesToReasons(result)
                else snackbar.showSnackbar(getString(R.string.error_loading_rules_without_retry))
            }
        }
        KontinuumScaffold(snackbarHostState = snackbar, topBar = {
            KontinuumTopAppBar(stringResource(R.string.report_activity_label), onBack = ::finish, actions = {
                IconButton(enabled = !submitting, onClick = { submit(reasons.getOrNull(selected)) }) {
                    Icon(painterResource(R.drawable.ic_send_rounded_24dp), stringResource(R.string.action_send))
                }
            })
        }) { padding ->
            LazyColumn(Modifier.fillMaxSize(), contentPadding = padding) {
                itemsIndexed(reasons, key = { index, item -> "${item.reasonType}:$index" },
                    contentType = { _, _ -> "reason" }) { index, item ->
                    ListItem(
                        headlineContent = { Text(item.reportReason) },
                        leadingContent = { Checkbox(selected == index, onCheckedChange = null) },
                        modifier = Modifier.toggleable(selected == index, enabled = !submitting, role = Role.Checkbox) {
                            selected = if (it) index else -1
                        },
                    )
                }
            }
        }
    }

    private fun submit(reason: ReportReason?) {
        if (submitting) return
        if (reason == null) {
            Toast.makeText(this, R.string.report_reason_not_selected, Toast.LENGTH_SHORT).show()
            return
        }
        submitting = true
        Toast.makeText(this, R.string.reporting, Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            val success = awaitRedditCallback<Boolean> { done ->
                ReportThing.reportThing(mOauthRetrofit, accessToken, fullname, subreddit, reason.reasonType,
                    reason.reportReason, object : ReportThing.ReportThingListener {
                        override fun success() = done(true)
                        override fun failed() = done(false)
                    })
            }
            submitting = false
            val text = if (success) R.string.report_successful else R.string.report_failed
            Toast.makeText(this@ReportActivity, text, Toast.LENGTH_SHORT).show()
            if (success) finish()
        }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
