package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException
import ml.docilealligator.infinityforreddit.Constants
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.postfilter.*

class AddPostFilterRuleBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    interface Host {
        fun onRuleSubmitted(original: FilterRule?, rule: FilterRule)
        fun onRuleValuePickerRequested(field: RuleField, exclude: Boolean)
    }

    companion object {
        const val EXTRA_RULE = "ER"
        const val EXTRA_EXISTING_RULES = "EER"
        const val EXTRA_INITIAL_FIELD = "EIF"
        const val EXTRA_INITIAL_EXCLUDE = "EIE"
    }

    @Immutable
    private data class RuleOptions(
        val field: RuleField,
        val exclude: Boolean,
        val mode: SubredditMatchMode,
        val plainAllowed: Boolean,
        val wildcardAllowed: Boolean,
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? Host ?: return invalidSheet()
        val args = arguments ?: return invalidSheet()
        val original = args.parcel<FilterRule>(EXTRA_RULE)
        val rules = args.parcels<FilterRule>(EXTRA_EXISTING_RULES).orEmpty()
        val others = if (original == null) rules else rules.filterNot { it.isSameTermAs(original) }
        val wildcard = original?.let(PostFilterRuleKinds::isWildcard)
        val plainAllowed = wildcard == false || !PostFilterRuleKinds.hasWildcard(others)
        val wildcardAllowed = wildcard == true || others.all(PostFilterRuleKinds::isWildcard)
        val field = original?.field ?: RuleField.entries.getOrNull(args.getInt(EXTRA_INITIAL_FIELD, -1))
        val mode = original?.matchMode ?: SubredditMatchMode.EXACT
        val options = RuleOptions(
            field = if (plainAllowed && field != null) field else RuleField.SUBREDDIT,
            exclude = original?.exclude ?: args.getBoolean(EXTRA_INITIAL_EXCLUDE, true),
            mode = if (!plainAllowed && !mode.isWildcard) SubredditMatchMode.CONTAINS else mode,
            plainAllowed = plainAllowed,
            wildcardAllowed = wildcardAllowed,
        )
        return sheetView { AddPostFilterRuleSheetContent(host, original, rules, options) }
    }

    @Composable
    private fun AddPostFilterRuleSheetContent(
        host: Host,
        original: FilterRule?,
        rules: List<FilterRule>,
        options: RuleOptions,
    ) {
        var field by rememberSaveable { mutableStateOf(options.field) }
        var exclude by rememberSaveable { mutableStateOf(options.exclude) }
        var mode by rememberSaveable { mutableStateOf(options.mode) }
        var input by rememberSaveable { mutableStateOf(original?.bareValue.orEmpty()) }
        val value = input.trim()
        val candidate = remember(field, exclude, mode, value) {
            val stored = if (field == RuleField.SUBREDDIT) SubredditMatcher.format(mode, value) else value
            FilterRule(field, exclude, stored)
        }
        val error = remember(candidate, value, mode, rules, original) {
            validate(field, mode, value, candidate, rules, original)
        }
        val valid = value.isNotEmpty() && error == null && PostFilterRuleKinds.accepts(rules, candidate, original)
        SheetList {
            heading(getString(if (original == null) R.string.post_filter_add_rule else R.string.post_filter_edit_rule))
            item(key = "options", contentType = "options") {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.post_filter_rule_polarity_label), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(exclude, { exclude = true }, { Text(stringResource(R.string.post_filter_rule_exclude)) })
                        FilterChip(!exclude, { exclude = false }, { Text(stringResource(R.string.post_filter_rule_include)) })
                    }
                    Text(
                        stringResource(if (exclude) R.string.post_filter_rule_exclude_summary else R.string.post_filter_rule_include_summary),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Text(stringResource(R.string.post_filter_rule_field_label), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RuleField.entries.forEach { choice ->
                            FilterChip(
                                selected = field == choice,
                                onClick = {
                                    field = choice
                                    if (choice != RuleField.SUBREDDIT) mode = SubredditMatchMode.EXACT
                                },
                                label = { Text(stringResource(fieldLabelRes(choice))) },
                                enabled = options.plainAllowed || choice == RuleField.SUBREDDIT,
                            )
                        }
                    }
                    if (field == RuleField.SUBREDDIT) {
                        MatchOptions(options, mode) { mode = it }
                    }
                }
            }
            item(key = "value", contentType = "input") {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(hintRes(field))) },
                        isError = error != null,
                        supportingText = error?.let { { Text(it) } },
                        trailingIcon = {
                            if (options.plainAllowed && (field == RuleField.SUBREDDIT || field == RuleField.USER)) {
                                IconButton(onClick = {
                                    dismissAllowingStateLoss()
                                    host.onRuleValuePickerRequested(field, exclude)
                                }) {
                                    Icon(painterResource(R.drawable.ic_add_24dp), stringResource(R.string.content_description_post_filter_add_subreddit_user))
                                }
                            }
                        },
                    )
                    Row(Modifier.align(Alignment.End), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { dismissAllowingStateLoss() }) { Text(stringResource(R.string.cancel)) }
                        Button(
                            enabled = valid,
                            onClick = {
                                dismissAllowingStateLoss()
                                host.onRuleSubmitted(original, candidate)
                            },
                        ) { Text(stringResource(R.string.ok)) }
                    }
                }
            }
        }
    }

    @Composable
    private fun MatchOptions(options: RuleOptions, mode: SubredditMatchMode, onSelect: (SubredditMatchMode) -> Unit) {
        Text(stringResource(R.string.post_filter_rule_match_label), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SubredditMatchMode.entries.forEach { choice ->
                FilterChip(
                    selected = mode == choice,
                    onClick = { onSelect(choice) },
                    label = { Text(stringResource(matchLabelRes(choice))) },
                    enabled = if (choice.isWildcard) options.wildcardAllowed else options.plainAllowed,
                )
            }
        }
        val summary = when {
            !options.plainAllowed -> R.string.post_filter_match_required
            !options.wildcardAllowed -> R.string.post_filter_match_unavailable
            mode.isWildcard -> R.string.post_filter_match_explanation
            else -> null
        }
        if (summary != null) {
            Text(stringResource(summary, Constants.KONTINUUM_ALL_SUBREDDIT), style = MaterialTheme.typography.bodySmall)
        }
    }

    private fun validate(
        field: RuleField,
        mode: SubredditMatchMode,
        value: String,
        candidate: FilterRule,
        rules: List<FilterRule>,
        original: FilterRule?,
    ): String? = when {
        value.isEmpty() -> null
        PostFilterRules.isCommaSeparated(field) && ',' in value -> getString(R.string.post_filter_rule_error_comma)
        field == RuleField.SUBREDDIT && '*' in value -> getString(R.string.post_filter_rule_error_asterisk)
        !SubredditMatcher.isLongEnough(mode, value) ->
            getString(R.string.post_filter_rule_error_wildcard_too_short, SubredditMatcher.MIN_WILDCARD_LENGTH)
        field == RuleField.TITLE_REGEX && !isValidRegex(value) -> getString(R.string.invalid_regex)
        rules.any { it.isSameTermAs(candidate) && (original == null || !it.isSameTermAs(original)) } ->
            getString(R.string.post_filter_rule_error_duplicate)
        else -> null
    }

    private fun isValidRegex(value: String): Boolean = try {
        Pattern.compile(value)
        true
    } catch (e: PatternSyntaxException) {
        false
    }

    private fun fieldLabelRes(field: RuleField): Int = when (field) {
        RuleField.SUBREDDIT -> R.string.post_filter_field_subreddit
        RuleField.USER -> R.string.post_filter_field_user
        RuleField.FLAIR -> R.string.post_filter_field_flair
        RuleField.DOMAIN -> R.string.post_filter_field_domain
        RuleField.TITLE_KEYWORD -> R.string.post_filter_field_title_keyword
        RuleField.TITLE_REGEX -> R.string.post_filter_field_title_regex
    }

    private fun matchLabelRes(mode: SubredditMatchMode): Int = when (mode) {
        SubredditMatchMode.EXACT -> R.string.post_filter_match_exact
        SubredditMatchMode.PREFIX -> R.string.post_filter_match_prefix
        SubredditMatchMode.SUFFIX -> R.string.post_filter_match_suffix
        SubredditMatchMode.CONTAINS -> R.string.post_filter_match_contains
    }

    private fun hintRes(field: RuleField): Int = when (field) {
        RuleField.SUBREDDIT -> R.string.post_filter_rule_hint_subreddit
        RuleField.USER -> R.string.post_filter_rule_hint_user
        RuleField.FLAIR -> R.string.post_filter_rule_hint_flair
        RuleField.DOMAIN -> R.string.post_filter_rule_hint_domain
        RuleField.TITLE_KEYWORD -> R.string.post_filter_rule_hint_title_keyword
        RuleField.TITLE_REGEX -> R.string.post_filter_rule_hint_title_regex
    }
}
