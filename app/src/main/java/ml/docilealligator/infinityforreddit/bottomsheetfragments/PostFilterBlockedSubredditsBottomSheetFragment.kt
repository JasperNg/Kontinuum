package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.postfilter.FilterRule
import ml.docilealligator.infinityforreddit.postfilter.PostFilterBlockedSubreddit

class PostFilterBlockedSubredditsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    interface Host {
        fun observeBlockedSubreddits(
            owner: LifecycleOwner,
            rule: FilterRule,
            observer: (List<PostFilterBlockedSubreddit>) -> Unit,
        )

        fun setBlockedSubredditExcepted(rule: FilterRule, subredditName: String, excepted: Boolean)
        fun onEditRuleRequested(rule: FilterRule)
    }

    companion object {
        const val EXTRA_RULE = "ER"

        @JvmStatic
        fun newInstance(rule: FilterRule) = PostFilterBlockedSubredditsBottomSheetFragment().apply {
            arguments = Bundle().apply { putParcelable(EXTRA_RULE, rule) }
        }
    }

    private val blocked = MutableStateFlow<List<PostFilterBlockedSubreddit>>(emptyList())

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? Host ?: return invalidSheet()
        val rule = arguments.parcel<FilterRule>(EXTRA_RULE) ?: return invalidSheet()
        return sheetView {
            val rows = blocked.collectAsStateWithLifecycle().value
            PostFilterBlockedSubredditsSheetContent(host, rule, rows)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val host = activity as? Host ?: return
        val rule = arguments.parcel<FilterRule>(EXTRA_RULE) ?: return
        host.observeBlockedSubreddits(viewLifecycleOwner, rule) { blocked.value = it.toList() }
    }

    @Composable
    private fun PostFilterBlockedSubredditsSheetContent(host: Host, rule: FilterRule, rows: List<PostFilterBlockedSubreddit>) {
        SheetList {
            heading(getString(R.string.post_filter_blocked_subreddits_title, rule.value))
            item(key = "summary", contentType = "info") {
                Text(stringResource(R.string.post_filter_blocked_subreddits_summary), Modifier.padding(horizontal = 20.dp))
            }
            action(R.string.post_filter_edit_rule, R.drawable.ic_edit_day_night_24dp) {
                dismissAllowingStateLoss()
                host.onEditRuleRequested(rule)
            }
            if (rows.isEmpty()) {
                item(key = "empty", contentType = "info") {
                    Text(stringResource(R.string.post_filter_blocked_subreddits_empty), Modifier.padding(20.dp))
                }
            }
            items(rows, key = { "sub-${it.subredditName}" }, contentType = { "subreddit" }) { row ->
                ListItem(
                    headlineContent = { Text(stringResource(R.string.subreddit_name_prefixed, row.subredditName)) },
                    supportingContent = {
                        Text(
                            if (row.excepted) stringResource(R.string.post_filter_blocked_excepted)
                            else pluralStringResource(R.plurals.post_filter_blocked_post_count, row.blockCount, row.blockCount)
                        )
                    },
                    trailingContent = { Checkbox(row.excepted, onCheckedChange = null) },
                    modifier = Modifier.toggleable(row.excepted, role = Role.Checkbox) {
                        host.setBlockedSubredditExcepted(rule, row.subredditName, it)
                    },
                )
            }
        }
    }
}
