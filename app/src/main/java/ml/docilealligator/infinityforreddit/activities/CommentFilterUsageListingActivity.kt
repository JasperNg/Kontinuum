@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.core.content.IntentCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsage
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsageViewModel
import ml.docilealligator.infinityforreddit.commentfilter.DeleteCommentFilterUsage
import ml.docilealligator.infinityforreddit.commentfilter.SaveCommentFilterUsage
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem

class CommentFilterUsageListingActivity : BaseActivity() {
    companion object {
        const val EXTRA_COMMENT_FILTER = "ECF"
    }

    @Inject @Named("default") lateinit var sharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var redditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var executor: Executor

    lateinit var commentFilterUsageViewModel: CommentFilterUsageViewModel
    private lateinit var filter: CommentFilter
    private var editing by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        filter = IntentCompat.getParcelableExtra(intent, EXTRA_COMMENT_FILTER, CommentFilter::class.java) ?: return finish()
        commentFilterUsageViewModel = ViewModelProvider.create(this,
            CommentFilterUsageViewModel.Factory(redditDataRoomDatabase, filter.name, filter.username))[CommentFilterUsageViewModel::class.java]
        editing = savedInstanceState?.getString("editing")
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        val usages by remember { commentFilterUsageViewModel.commentFilterUsageListLiveData.asFlow() }
            .collectAsStateWithLifecycle(initialValue = null)
        var selected by rememberSaveable { mutableStateOf<CommentFilterUsage?>(null) }
        var adding by rememberSaveable { mutableStateOf(false) }
        FilterList(filter.name, R.string.content_description_add_comment_filter_usage, usages, ::finish,
            onAdd = { adding = true }, itemKey = { "${it.usage}:${it.nameOfUsage}" },
            emptyText = stringResource(R.string.comment_filter_applied_to_all_subreddits)) { usage ->
            PreferenceItem(stringResource(R.string.post_filter_usage_subreddit, usage.nameOfUsage)) {
                selected = usage
            }
        }
        if (adding) KontinuumModalBottomSheet(onDismissRequest = { adding = false }) {
            KontinuumSheetActionItem(stringResource(R.string.subreddit), R.drawable.ic_subreddit_day_night_24dp) {
                adding = false
                newCommentFilterUsage(CommentFilterUsage.SUBREDDIT_TYPE)
            }
        }
        selected?.let { usage ->
            FilterActions(onDismiss = { selected = null }, onEdit = { editCommentFilterUsage(usage) },
                onDelete = { deleteCommentFilterUsage(usage) })
        }
        editing?.let { initial ->
            KontinuumTextInputDialog(stringResource(R.string.subreddit), initial,
                label = stringResource(R.string.settings_tab_subreddit_name),
                onDismissRequest = { editing = null },
                onConfirm = { input ->
                    editing = null
                    if (input.isNotEmpty()) {
                        val usage = CommentFilterUsage(filter.name, filter.username, CommentFilterUsage.SUBREDDIT_TYPE, input)
                        SaveCommentFilterUsage.saveCommentFilterUsage(redditDataRoomDatabase, executor, usage)
                    }
                })
        }
    }

    fun newCommentFilterUsage(type: Int) {
        if (type == CommentFilterUsage.SUBREDDIT_TYPE) editing = ""
    }

    fun editCommentFilterUsage(commentFilterUsage: CommentFilterUsage) {
        editing = commentFilterUsage.nameOfUsage
    }

    fun deleteCommentFilterUsage(commentFilterUsage: CommentFilterUsage) {
        DeleteCommentFilterUsage.deleteCommentFilterUsage(redditDataRoomDatabase, executor, commentFilterUsage)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("editing", editing)
        super.onSaveInstanceState(outState)
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = sharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
