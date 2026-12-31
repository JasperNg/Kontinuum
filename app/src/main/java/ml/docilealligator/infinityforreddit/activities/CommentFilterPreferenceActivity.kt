@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.comment.Comment
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterSeeds
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterWithUsageViewModel
import ml.docilealligator.infinityforreddit.commentfilter.DeleteCommentFilter
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem

class CommentFilterPreferenceActivity : BaseActivity() {
    companion object {
        const val EXTRA_COMMENT = "EC"
    }

    @Inject @Named("default") lateinit var sharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var redditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var executor: Executor

    lateinit var commentFilterWithUsageViewModel: CommentFilterWithUsageViewModel
    private var pendingAuthor by mutableStateOf<String?>(null)
    private var pendingFilter by mutableStateOf<CommentFilter?>(null)
    private var saving by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        commentFilterWithUsageViewModel = ViewModelProvider.create(this,
            CommentFilterWithUsageViewModel.Factory(redditDataRoomDatabase, accountName))[CommentFilterWithUsageViewModel::class.java]
        pendingAuthor = savedInstanceState?.getString("author")
        pendingFilter = savedInstanceState?.let { BundleCompat.getParcelable(it, "target", CommentFilter::class.java) }
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        val comment = remember { IntentCompat.getParcelableExtra(intent, EXTRA_COMMENT, Comment::class.java) }
        val entries by remember { commentFilterWithUsageViewModel.commentFilterWithUsageListLiveData.asFlow() }
            .collectAsStateWithLifecycle(initialValue = null)
        var selected by rememberSaveable { mutableStateOf<CommentFilter?>(null) }
        FilterList(stringResource(R.string.comment_filter_preference_activity_label), R.string.content_description_create_comment_filter,
            entries, ::finish, onAdd = {
                if (comment == null) openEditor(null) else showCommentFilterOptions(comment, null)
            }, itemKey = { it.commentFilter.name },
            emptyText = stringResource(R.string.settings_comment_filter_summary)) { entry ->
            val usages = entry.commentFilterUsageList
            val summary = remember(entry) {
                if (usages.isEmpty()) getString(R.string.comment_filter_applied_to_all_subreddits)
                else usages.joinToString("\n", limit = 5,
                    truncated = getString(R.string.comment_filter_usage_embedded_more_count, usages.size - 5)) { "r/${it.nameOfUsage}" }
            }
            PreferenceItem(entry.commentFilter.name, summary = summary, enabled = !saving) {
                if (comment == null) selected = entry.commentFilter else showCommentFilterOptions(comment, entry.commentFilter)
            }
        }
        selected?.let { filter ->
            FilterActions({ selected = null }, { editCommentFilter(filter) }, { deleteCommentFilter(filter) },
                { applyCommentFilterTo(filter) })
        }
        pendingAuthor?.let { author ->
            FilterChoices(R.array.add_to_comment_filter_options, onDismiss = { pendingAuthor = null }) {
                pendingAuthor = null
                if (it.firstOrNull() == true) excludeUser(author, pendingFilter)
            }
        }
    }

    private fun openEditor(filter: CommentFilter?, author: String? = null) {
        startActivity(Intent(this, CustomizeCommentFilterActivity::class.java)
            .putExtra(CustomizeCommentFilterActivity.EXTRA_FROM_SETTINGS, true)
            .putExtra(CustomizeCommentFilterActivity.EXTRA_COMMENT_FILTER, filter)
            .putExtra(CustomizeCommentFilterActivity.EXTRA_EXCLUDE_USER, author))
    }

    fun editCommentFilter(commentFilter: CommentFilter) = openEditor(commentFilter)

    fun applyCommentFilterTo(commentFilter: CommentFilter) {
        startActivity(Intent(this, CommentFilterUsageListingActivity::class.java)
            .putExtra(CommentFilterUsageListingActivity.EXTRA_COMMENT_FILTER, commentFilter))
    }

    fun deleteCommentFilter(commentFilter: CommentFilter) {
        DeleteCommentFilter.deleteCommentFilter(redditDataRoomDatabase, executor, commentFilter)
    }

    fun showCommentFilterOptions(comment: Comment, commentFilter: CommentFilter?) {
        pendingFilter = commentFilter
        pendingAuthor = comment.author.orEmpty()
    }

    private fun excludeUser(author: String, filter: CommentFilter?) {
        if (author.isBlank() || saving) return
        if (filter == null) {
            openEditor(null, author)
            finish()
            return
        }
        saving = true
        lifecycleScope.launch {
            val changed = CommentFilterSeeds.addExcludedUser(filter, author)
            val success = !changed || saveFilter(executor, redditDataRoomDatabase, filter, filter.name)
            saving = false
            val message = if (success) getString(R.string.added_to_filter, filter.name) else getString(R.string.something_went_wrong)
            Toast.makeText(this@CommentFilterPreferenceActivity, message, Toast.LENGTH_SHORT).show()
            if (success) finish()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("author", pendingAuthor)
        outState.putParcelable("target", pendingFilter)
        super.onSaveInstanceState(outState)
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = sharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}

@Composable
internal fun <T> FilterList(
    title: String,
    addLabel: Int,
    rows: List<T>?,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    itemKey: (T) -> String,
    snackbar: SnackbarHostState = remember { SnackbarHostState() },
    emptyText: String? = null,
    header: (@Composable () -> Unit)? = null,
    row: @Composable (T) -> Unit,
) {
    KontinuumScaffold(
        snackbarHostState = snackbar,
        topBar = { KontinuumTopAppBar(title, onBack = onBack) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(painterResource(R.drawable.ic_add_24dp), stringResource(addLabel))
            }
        },
    ) { padding ->
        val modifier = Modifier.fillMaxSize().padding(padding)
        when {
            rows == null -> KontinuumLoadingView(modifier)
            rows.isEmpty() && emptyText != null -> KontinuumEmptyView(emptyText, modifier)
            else -> LazyColumn(modifier, contentPadding = PaddingValues(bottom = 88.dp)) {
                if (header != null) item(key = "header", contentType = "header") { header() }
                items(rows, key = { "filter:${itemKey(it)}" }, contentType = { "filter" }) {
                    row(it)
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
internal fun FilterActions(onDismiss: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit, onApply: (() -> Unit)? = null) {
    KontinuumModalBottomSheet(onDismissRequest = onDismiss) {
        KontinuumSheetActionItem(stringResource(R.string.edit), R.drawable.ic_edit_day_night_24dp) {
            onDismiss()
            onEdit()
        }
        if (onApply != null) KontinuumSheetActionItem(stringResource(R.string.apply_to), R.drawable.ic_apply_to_day_night_24dp) {
            onDismiss()
            onApply()
        }
        KontinuumSheetActionItem(stringResource(R.string.delete), R.drawable.ic_delete_day_night_24dp, destructive = true) {
            onDismiss()
            onDelete()
        }
    }
}

@Composable
internal fun FilterChoices(options: Int, onDismiss: () -> Unit, onConfirm: (BooleanArray) -> Unit) {
    val labels = stringArrayResource(options)
    val choices = remember(options) { labels.mapIndexed { index, label -> Choice(index.toString(), label) } }
    KontinuumMultiChoiceDialog(stringResource(R.string.select), choices, emptySet(), onDismiss) { selected ->
        onConfirm(BooleanArray(choices.size) { it.toString() in selected })
    }
}
