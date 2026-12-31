@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.multireddit.FetchUserMultiReddits
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.ui.components.*
import retrofit2.Retrofit

class UserMultiRedditsActivity : BaseActivity() {
    companion object {
        const val EXTRA_USERNAME = "EU"
    }

    @Inject @Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private val username by lazy { intent.getStringExtra(EXTRA_USERNAME).orEmpty() }
    private val snackbar = SnackbarHostState()
    private var saving by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        if (username.isBlank()) {
            Toast.makeText(this, R.string.error_getting_multi_reddit_data, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setUtilityContent { Screen() }
        attachSliderPanelIfApplicable()
    }

    @Composable
    private fun Screen() {
        var attempt by remember { mutableIntStateOf(0) }
        var loading by remember { mutableStateOf(true) }
        var entries by remember { mutableStateOf<List<MultiReddit>?>(null) }
        var original by remember { mutableStateOf<Set<String>>(emptySet()) }
        var selected by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
        LaunchedEffect(attempt) {
            loading = true
            val fetched = fetch()
            if (fetched != null) {
                try {
                    val paths = withContext(Dispatchers.IO) {
                        mRedditDataRoomDatabase.multiRedditDao().getFollowedMultiRedditPaths(accountName).toSet()
                    }
                    entries = fetched.distinctBy { it.path }
                    original = paths.intersect(fetched.map { it.path }.toSet())
                    if (selected == null) selected = ArrayList(original)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: RuntimeException) {
                    entries = null
                }
            }
            loading = false
        }
        val rows = entries
        val checked = remember(selected) { selected.orEmpty().toSet() }
        KontinuumScaffold(snackbarHostState = snackbar, topBar = {
            KontinuumTopAppBar(stringResource(R.string.user_multireddits_activity_label, username), onBack = ::finish, actions = {
                IconButton(enabled = !loading && !saving && rows != null, onClick = {
                    save(rows.orEmpty(), original, checked)
                }) {
                    Icon(painterResource(R.drawable.ic_check_circle_toolbar_24dp), stringResource(R.string.action_save))
                }
            })
        }) { padding ->
            val modifier = Modifier.fillMaxSize().padding(padding)
            when {
                loading -> KontinuumLoadingView(modifier)
                rows == null -> KontinuumErrorView(stringResource(R.string.fetch_user_multireddit_failed), { attempt++ }, modifier)
                rows.isEmpty() -> KontinuumEmptyView(stringResource(R.string.user_has_no_public_multireddit), modifier)
                else -> LazyColumn(modifier) {
                    items(rows, key = { it.path }, contentType = { "multireddit" }) { entry ->
                        val selectedNow = entry.path in checked
                        ListItem(
                            headlineContent = { Text(entry.displayName) },
                            leadingContent = { SubredditAvatar(entry.iconUrl) },
                            trailingContent = { Checkbox(selectedNow, onCheckedChange = null) },
                            modifier = Modifier.toggleable(selectedNow, enabled = !saving, role = Role.Checkbox) {
                                selected = ArrayList(if (it) checked + entry.path else checked - entry.path)
                            },
                        )
                    }
                }
            }
        }
    }

    private suspend fun fetch(): List<MultiReddit>? = awaitRedditCallback { done ->
        val client = if (accountName == Account.ANONYMOUS_ACCOUNT) mRetrofit else mOauthRetrofit
        FetchUserMultiReddits.fetchUserMultiReddits(mExecutor, mHandler, client, accessToken, accountName, username,
            object : FetchUserMultiReddits.FetchUserMultiRedditsListener {
                override fun success(multiReddits: ArrayList<MultiReddit>) = done(multiReddits)
                override fun failed() = done(null)
            })
    }

    private fun save(rows: List<MultiReddit>, original: Set<String>, selected: Set<String>) {
        if (saving) return
        saving = true
        lifecycleScope.launch {
            try {
                val count = withContext(Dispatchers.IO) {
                    val additions = rows.filter {
                        val owner = if (it.path.startsWith("/user/")) it.path.removePrefix("/user/").substringBefore('/') else username
                        !owner.equals(accountName, ignoreCase = true) && it.path in selected && it.path !in original
                    }
                    val dao = mRedditDataRoomDatabase.multiRedditDao()
                    mRedditDataRoomDatabase.runInTransaction(Runnable {
                        additions.forEach { source ->
                            with(source) {
                                dao.insert(MultiReddit(path, displayName, name, description, copiedFrom, iconUrl,
                                    visibility, accountName, nSubscribers, createdUTC, isOver18, false, false)
                                    .apply { isFollowed = true })
                            }
                        }
                        (original - selected).forEach { dao.deleteFollowedMultiReddit(it, accountName) }
                    })
                    additions.size
                }
                Toast.makeText(this@UserMultiRedditsActivity, getString(R.string.save_user_multireddit_success, count),
                    Toast.LENGTH_SHORT).show()
                finish()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: RuntimeException) {
                saving = false
                snackbar.showSnackbar(getString(R.string.error_getting_multi_reddit_data))
            }
        }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
