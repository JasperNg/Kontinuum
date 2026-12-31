@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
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
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.post.Post
import ml.docilealligator.infinityforreddit.postfilter.DeletePostFilter
import ml.docilealligator.infinityforreddit.postfilter.FilterRule
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilterRuleKinds
import ml.docilealligator.infinityforreddit.postfilter.PostFilterRules
import ml.docilealligator.infinityforreddit.postfilter.PostFilterSeeds
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage
import ml.docilealligator.infinityforreddit.postfilter.PostFilterWithUsageViewModel
import ml.docilealligator.infinityforreddit.postfilter.RuleField
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem
import ml.docilealligator.infinityforreddit.viewmodels.CustomizePostFilterViewModel
import ml.docilealligator.infinityforreddit.viewmodels.SavePostFilterResult

class PostFilterPreferenceActivity : BaseActivity() {
    companion object {
        const val EXTRA_POST = "EP"
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_USER_NAME = "EUN"
    }

    @Inject @Named("default") lateinit var sharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var redditDataRoomDatabase: RedditDataRoomDatabase
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var executor: Executor

    lateinit var postFilterWithUsageViewModel: PostFilterWithUsageViewModel
    private lateinit var savePostFilterViewModel: CustomizePostFilterViewModel
    private val snackbar = SnackbarHostState()
    private var savingIntoFilterName = ""
    private var pendingPost by mutableStateOf<Post?>(null)
    private var pendingFilter by mutableStateOf<PostFilter?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        savingIntoFilterName = savedInstanceState?.getString("SIFNS").orEmpty()
        pendingPost = savedInstanceState?.let { BundleCompat.getParcelable(it, "post", Post::class.java) }
        pendingFilter = savedInstanceState?.let { BundleCompat.getParcelable(it, "target", PostFilter::class.java) }
        postFilterWithUsageViewModel = ViewModelProvider.create(this,
            PostFilterWithUsageViewModel.Factory(redditDataRoomDatabase, accountName))[PostFilterWithUsageViewModel::class.java]
        savePostFilterViewModel = ViewModelProvider.create(this,
            CustomizePostFilterViewModel.provideFactory(executor, redditDataRoomDatabase))[CustomizePostFilterViewModel::class.java]
        savePostFilterViewModel.saveResult.observe(this) { result ->
            if (result is SavePostFilterResult.Success) {
                Toast.makeText(this, getString(R.string.added_to_filter, savingIntoFilterName), Toast.LENGTH_SHORT).show()
                finish()
            } else {
                lifecycleScope.launch { snackbar.showSnackbar(getString(R.string.save_post_filter_failed)) }
            }
        }
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        val post = remember { IntentCompat.getParcelableExtra(intent, EXTRA_POST, Post::class.java) }
        val subreddit = intent.getStringExtra(EXTRA_SUBREDDIT_NAME)
        val username = intent.getStringExtra(EXTRA_USER_NAME)
        val entries by remember { postFilterWithUsageViewModel.postFilterWithUsageListLiveData.asFlow() }
            .collectAsStateWithLifecycle(initialValue = null)
        var selected by rememberSaveable { mutableStateOf<PostFilter?>(null) }

        fun choose(filter: PostFilter?) {
            when {
                post != null -> showPostFilterOptions(post, filter)
                subreddit != null -> excludeSubredditInFilter(subreddit, filter)
                username != null -> excludeUserInFilter(username, filter)
                filter == null -> openEditor()
                else -> selected = filter
            }
        }

        FilterList(stringResource(R.string.post_filter_preference_activity_label), R.string.content_description_create_post_filter,
            entries, ::finish, onAdd = { choose(null) }, itemKey = { it.postFilter.name }, snackbar = snackbar,
            header = { PreferenceItem(stringResource(R.string.restart_app_see_changes), icon = R.drawable.ic_info_preference_day_night_24dp) }
        ) { entry ->
            val usages = entry.postFilterUsages
            val summary = remember(entry) {
                if (usages.isEmpty()) getString(R.string.click_to_apply_post_filter)
                else usages.joinToString("\n", limit = 5, truncated = getString(R.string.post_filter_usage_embedded_more_count,
                    usages.size - 5), transform = ::usageLabel)
            }
            PreferenceItem(entry.postFilter.name, summary = summary) { choose(entry.postFilter) }
        }
        selected?.let { filter ->
            FilterActions({ selected = null }, { editPostFilter(filter) }, { deletePostFilter(filter) })
        }
        pendingPost?.let { source ->
            FilterChoices(R.array.add_to_post_filter_options, onDismiss = { pendingPost = null }) { choices ->
                pendingPost = null
                addRulesToFilter(PostFilterSeeds.rulesForPost(source, choices), pendingFilter)
            }
        }
    }

    private fun usageLabel(usage: PostFilterUsage): String {
        val name = usage.nameOfUsage
        val all = name == PostFilterUsage.NO_USAGE
        return when (usage.usage) {
            PostFilterUsage.HOME_TYPE -> getString(R.string.post_filter_usage_home)
            PostFilterUsage.SUBREDDIT_TYPE -> if (all) getString(R.string.post_filter_usage_embedded_subreddit_all) else "r/$name"
            PostFilterUsage.USER_TYPE -> if (all) getString(R.string.post_filter_usage_embedded_user_all) else "u/$name"
            PostFilterUsage.MULTIREDDIT_TYPE -> if (all) getString(R.string.post_filter_usage_embedded_multireddit_all) else name
            PostFilterUsage.SEARCH_TYPE -> getString(R.string.post_filter_usage_search)
            PostFilterUsage.HISTORY_TYPE -> getString(R.string.post_filter_usage_history)
            PostFilterUsage.UPVOTED_TYPE -> getString(R.string.post_filter_usage_upvoted)
            PostFilterUsage.DOWNVOTED_TYPE -> getString(R.string.post_filter_usage_downvoted)
            PostFilterUsage.HIDDEN_TYPE -> getString(R.string.post_filter_usage_hidden)
            PostFilterUsage.SAVED_TYPE -> getString(R.string.post_filter_usage_saved)
            else -> name
        }
    }

    fun showPostFilterOptions(post: Post, postFilter: PostFilter?) {
        pendingFilter = postFilter
        pendingPost = post
    }

    fun excludeSubredditInFilter(subredditName: String, postFilter: PostFilter?) {
        addRulesToFilter(PostFilterSeeds.excludeRule(RuleField.SUBREDDIT, subredditName), postFilter)
    }

    fun excludeUserInFilter(username: String, postFilter: PostFilter?) {
        addRulesToFilter(PostFilterSeeds.excludeRule(RuleField.USER, username), postFilter)
    }

    private fun addRulesToFilter(newRules: List<FilterRule>, filter: PostFilter?) {
        if (newRules.isEmpty()) return
        if (filter == null) {
            openEditor(seeds = newRules)
            finish()
            return
        }
        val rules = PostFilterRules.toRules(filter).toMutableList()
        for (rule in newRules) {
            if (!PostFilterRuleKinds.accepts(rules, rule)) {
                val message = if (PostFilterRuleKinds.isMixed(rules)) getString(R.string.post_filter_rule_refused_mixed_filter)
                    else getString(R.string.post_filter_rule_refused_wildcard_filter_named, filter.name)
                lifecycleScope.launch { snackbar.showSnackbar(message) }
                return
            }
            PostFilterRules.addRule(rules, rule)
        }
        PostFilterRules.applyRules(filter, rules)
        savingIntoFilterName = filter.name
        savePostFilterViewModel.savePostFilter(filter, filter.name)
    }

    private fun openEditor(filter: PostFilter? = null, seeds: List<FilterRule>? = null) {
        startActivity(Intent(this, CustomizePostFilterActivity::class.java).apply {
            putExtra(CustomizePostFilterActivity.EXTRA_FROM_SETTINGS, true)
            if (filter != null) putExtra(CustomizePostFilterActivity.EXTRA_POST_FILTER, filter)
            if (seeds != null) putParcelableArrayListExtra(CustomizePostFilterActivity.EXTRA_SEED_RULES, ArrayList(seeds))
        })
    }

    fun editPostFilter(postFilter: PostFilter) = openEditor(postFilter)

    fun deletePostFilter(postFilter: PostFilter) {
        DeletePostFilter.deletePostFilter(redditDataRoomDatabase, executor, postFilter)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("SIFNS", savingIntoFilterName)
        outState.putParcelable("post", pendingPost)
        outState.putParcelable("target", pendingFilter)
        super.onSaveInstanceState(outState)
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = sharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
