@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.lifecycle.lifecycleScope
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterSeeds
import ml.docilealligator.infinityforreddit.commentfilter.SaveCommentFilter
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.settings.ListPreferenceItem

class CustomizeCommentFilterActivity : BaseActivity() {
    companion object {
        const val EXTRA_COMMENT_FILTER = "ECF"
        const val EXTRA_FROM_SETTINGS = "EFS"
        const val EXTRA_EXCLUDE_USER = "EEU"
        const val RETURN_EXTRA_COMMENT_FILTER = "RECF"
    }

    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private var saving by mutableStateOf(false)
    private var duplicate by mutableStateOf<CommentFilter?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        duplicate = savedInstanceState?.let { BundleCompat.getParcelable(it, "duplicate", CommentFilter::class.java) }
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        val fromSettings = intent.getBooleanExtra(EXTRA_FROM_SETTINGS, false)
        val initial = remember { IntentCompat.getParcelableExtra(intent, EXTRA_COMMENT_FILTER, CommentFilter::class.java) ?: CommentFilter() }
        var name by rememberSaveable { mutableStateOf(initial.name) }
        var mode by rememberSaveable { mutableIntStateOf(initial.displayMode) }
        var keywords by rememberSaveable { mutableStateOf(initial.excludeStrings.orEmpty()) }
        var users by rememberSaveable {
            mutableStateOf(appendUsers(initial.excludeUsers.orEmpty(), listOfNotNull(intent.getStringExtra(EXTRA_EXCLUDE_USER))))
        }
        var minimum by rememberSaveable { mutableStateOf(initial.minVote.toString()) }
        var maximum by rememberSaveable { mutableStateOf(initial.maxVote.toString()) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (it.resultCode == RESULT_OK) {
                users = appendUsers(users, it.data?.getStringArrayListExtra(SearchActivity.RETURN_EXTRA_SELECTED_USERNAMES).orEmpty())
            }
        }
        fun draft() = CommentFilter(accountName, name, mode, maximum.toIntOrNull() ?: -1,
            minimum.toIntOrNull() ?: -1, keywords, users)

        KontinuumScaffold(topBar = {
            KontinuumTopAppBar(stringResource(R.string.customize_comment_filter_activity_label), onBack = ::finish, actions = {
                if (!fromSettings) IconButton(enabled = !saving, onClick = { complete(draft()) }) {
                    Icon(painterResource(R.drawable.ic_check_circle_toolbar_24dp), stringResource(R.string.action_save))
                }
                IconButton(enabled = !saving, onClick = {
                    if (name.isBlank()) {
                        Toast.makeText(this@CustomizeCommentFilterActivity, R.string.comment_filter_requires_a_name,
                            Toast.LENGTH_LONG).show()
                    } else save(draft(), if (fromSettings) initial.name else "")
                }) {
                    Icon(painterResource(R.drawable.ic_save_to_database_day_night_24dp), stringResource(R.string.action_save_to_database))
                }
            })
        }) { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.comment_filter_name_hint)) },
                    supportingText = { Text(stringResource(R.string.comment_filter_name_explanation)) })
                ListPreferenceItem(stringResource(R.string.comment_filter_display_mode), listOf(
                    Choice(CommentFilter.DisplayMode.REMOVE_COMMENT.toString(), stringResource(R.string.comment_filter_display_mode_remove_comments)),
                    Choice(CommentFilter.DisplayMode.COLLAPSE_COMMENT.toString(), stringResource(R.string.comment_filter_display_mode_fully_collapse_comments)),
                ), mode.toString(), { mode = it.toInt() })
                OutlinedTextField(keywords, { keywords = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.excludes_strings_hint)) },
                    supportingText = { Text(stringResource(R.string.comment_filter_exclude_strings_explanation)) })
                OutlinedTextField(users, { users = it }, Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.exclude_users_hint)) },
                    supportingText = { Text(stringResource(R.string.comment_filter_exclude_users_explanation)) },
                    trailingIcon = {
                        IconButton(onClick = {
                            picker.launch(Intent(this@CustomizeCommentFilterActivity, SearchActivity::class.java)
                                .putExtra(SearchActivity.EXTRA_SEARCH_ONLY_USERS, true)
                                .putExtra(SearchActivity.EXTRA_IS_MULTI_SELECTION, true))
                        }) {
                            Icon(painterResource(R.drawable.ic_add_24dp), stringResource(R.string.content_description_comment_filter_add_user))
                        }
                    })
                VoteField(minimum, R.string.min_vote_hint, R.string.comment_filter_min_vote_explanation) { minimum = it }
                VoteField(maximum, R.string.max_vote_hint, R.string.comment_filter_max_vote_explanation) { maximum = it }
                if (saving) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
        duplicate?.let { filter ->
            KontinuumConfirmDialog(
                title = stringResource(R.string.duplicate_comment_filter_dialog_title, filter.name),
                message = stringResource(R.string.duplicate_comment_filter_dialog_message),
                confirmLabel = stringResource(R.string.override),
                onDismissRequest = { duplicate = null },
                onConfirm = {
                    duplicate = null
                    save(filter, filter.name)
                },
            )
        }
    }

    @Composable
    private fun VoteField(value: String, label: Int, hint: Int, onChange: (String) -> Unit) {
        OutlinedTextField(value, { if (it.isEmpty() || it == "-" || it.toIntOrNull() != null) onChange(it) },
            Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text(stringResource(label)) }, supportingText = { Text(stringResource(hint)) })
    }

    private fun appendUsers(current: String, names: List<String>): String {
        val filter = CommentFilter().apply { excludeUsers = current }
        names.forEach { CommentFilterSeeds.addExcludedUser(filter, it) }
        return filter.excludeUsers.orEmpty()
    }

    private fun save(filter: CommentFilter, originalName: String) {
        if (saving) return
        saving = true
        lifecycleScope.launch {
            val saved = saveFilter(mExecutor, mRedditDataRoomDatabase, filter, originalName)
            saving = false
            if (saved) complete(filter) else duplicate = filter
        }
    }

    private fun complete(filter: CommentFilter) {
        setResult(RESULT_OK, Intent().putExtra(RETURN_EXTRA_COMMENT_FILTER, filter))
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putParcelable("duplicate", duplicate)
        super.onSaveInstanceState(outState)
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}

internal suspend fun BaseActivity.saveFilter(
    executor: Executor,
    database: RedditDataRoomDatabase,
    filter: CommentFilter,
    originalName: String,
): Boolean = awaitRedditCallback { done ->
    SaveCommentFilter.saveCommentFilter(executor, mHandler, database, filter, originalName,
        object : SaveCommentFilter.SaveCommentFilterListener {
            override fun success() = done(true)
            override fun duplicate() = done(false)
        })
}
