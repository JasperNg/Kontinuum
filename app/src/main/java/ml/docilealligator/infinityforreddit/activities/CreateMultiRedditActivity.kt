@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.lifecycle.lifecycleScope
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.multireddit.CreateMultiReddit
import ml.docilealligator.infinityforreddit.multireddit.ExpandedSubredditInMultiReddit
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.multireddit.MultiRedditJSONModel
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceNavigationItem
import ml.docilealligator.infinityforreddit.ui.settings.SwitchPreferenceItem
import retrofit2.Retrofit

class CreateMultiRedditActivity : BaseActivity() {
    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        MultiRedditForm(existing = null) { name, description, isPrivate, members ->
            val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
            val token = accessToken
            val json = if (anonymous) null else withContext(Dispatchers.Default) {
                MultiRedditJSONModel(name, description, isPrivate, members).createJSONModel()
            }
            awaitRedditCallback<Int?> { done ->
                val listener = object : CreateMultiReddit.CreateMultiRedditListener {
                    override fun success() = done(null)
                    override fun failed(errorType: Int) = done(
                        if (anonymous || errorType == 409) R.string.duplicate_multi_reddit else R.string.create_multi_reddit_failed
                    )
                }
                when {
                    anonymous -> CreateMultiReddit.anonymousCreateMultiReddit(mExecutor, mHandler, mRedditDataRoomDatabase,
                        "/user/-/m/$name", name, description, members, listener)
                    token == null || json == null -> done(R.string.create_multi_reddit_failed)
                    else -> CreateMultiReddit.createMultiReddit(mExecutor, mHandler, mOauthRetrofit, mRedditDataRoomDatabase,
                        token, "/user/$accountName/m/$name", json, listener)
                }
            }
        }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun BaseActivity.MultiRedditForm(
    existing: MultiReddit?,
    save: suspend (String, String, Boolean, ArrayList<ExpandedSubredditInMultiReddit>) -> Int?,
) {
    val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
    var name by rememberSaveable { mutableStateOf(existing?.displayName.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(existing?.description.orEmpty()) }
    var isPrivate by rememberSaveable { mutableStateOf(existing?.visibility != "public") }
    var members by rememberSaveable { mutableStateOf(ArrayList(existing?.subreddits.orEmpty())) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data
        if (result.resultCode == android.app.Activity.RESULT_OK && data != null) {
            IntentCompat.getParcelableArrayListExtra(data, SelectedSubredditsAndUsersActivity.EXTRA_RETURN_SELECTED_SUBREDDITS,
                ExpandedSubredditInMultiReddit::class.java)?.let { members = it }
        }
    }
    val snackbar = remember { SnackbarHostState() }
    var saving by remember { mutableStateOf(false) }
    val title = if (existing == null) R.string.create_multi_reddit_activity_label else R.string.edit_multi_reddit_activity_label
    KontinuumScaffold(snackbarHostState = snackbar, topBar = {
        KontinuumTopAppBar(stringResource(title), onBack = ::finish, actions = {
            IconButton(enabled = !saving, onClick = {
                if (!saving) lifecycleScope.launch {
                    snackbar.currentSnackbarData?.dismiss()
                    if (name.isBlank()) {
                        snackbar.showSnackbar(getString(R.string.no_multi_reddit_name))
                        return@launch
                    }
                    saving = true
                    val failure = save(name, description, isPrivate, members)
                    saving = false
                    if (failure == null) finish() else snackbar.showSnackbar(getString(failure))
                }
            }) {
                Icon(painterResource(R.drawable.ic_check_circle_toolbar_24dp), stringResource(R.string.action_save))
            }
        })
    }) { padding ->
        InterceptPlatformTextInput(interceptor = { request, next ->
            next.startInputMethod { info ->
                request.createInputConnection(info).also {
                    if (anonymous) info.imeOptions = info.imeOptions or EditorInfoCompat.IME_FLAG_NO_PERSONALIZED_LEARNING
                }
            }
        }) {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(name, { name = it.take(50) }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    singleLine = true, enabled = !saving, label = { Text(stringResource(R.string.multi_reddit_name_hint)) },
                    supportingText = { Text(stringResource(R.string.multi_reddit_name_explanation)) })
                OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    minLines = 3, enabled = !saving, label = { Text(stringResource(R.string.multi_reddit_description_hint)) })
                if (!anonymous) SwitchPreferenceItem(stringResource(R.string.private_multi_reddit), isPrivate,
                    { isPrivate = it }, enabled = !saving)
                PreferenceNavigationItem(stringResource(R.string.select_subreddits_and_users),
                    summary = members.size.toString(), enabled = !saving) {
                    picker.launch(Intent(this@MultiRedditForm, SelectedSubredditsAndUsersActivity::class.java)
                        .putParcelableArrayListExtra(SelectedSubredditsAndUsersActivity.EXTRA_SELECTED_SUBREDDITS, members))
                }
                if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
}
