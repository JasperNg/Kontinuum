package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.MenuItem
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.IntentCompat
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.io.IOException
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.adapters.SearchActivityRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.adapters.SubredditAutocompleteRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivitySearchBinding
import ml.docilealligator.infinityforreddit.events.RandomSubredditOpenedEvent
import ml.docilealligator.infinityforreddit.events.SwitchAccountEvent
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQuery
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQueryViewModel
import ml.docilealligator.infinityforreddit.search.IncognitoKeyboardState
import ml.docilealligator.infinityforreddit.subreddit.ExcludedSubreddits
import ml.docilealligator.infinityforreddit.subreddit.ParseSubredditData
import ml.docilealligator.infinityforreddit.subreddit.SubredditData
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey.THING_TYPE
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.greenrobot.eventbus.EventBus
import org.greenrobot.eventbus.Subscribe
import retrofit2.Retrofit
import retrofit2.awaitResponse

class SearchActivity : BaseActivity() {
    companion object {
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME = "ESISOUN"
        const val EXTRA_SEARCH_IN_MULTIREDDIT = "ESIM"
        const val EXTRA_SEARCH_IN_THING_TYPE = "ESITY"
        const val EXTRA_SEARCH_ONLY_SUBREDDITS = "ESOS"
        const val EXTRA_SEARCH_ONLY_USERS = "ESOU"
        const val EXTRA_SEARCH_SUBREDDITS_AND_USERS = "ESSAU"
        const val RETURN_EXTRA_SELECTED_SUBREDDITS = "RESS"
        const val RETURN_EXTRA_SELECTED_USERNAMES = "RESU"
        const val EXTRA_IS_MULTI_SELECTION = "EIMS"
        const val EXTRA_ALREADY_ADDED_SUBREDDITS = "EAAS"
        const val SUICIDE_PREVENTION_ACTIVITY_REQUEST_CODE = 101
        private const val SEARCH_IN_SUBREDDIT_OR_NAME_STATE = "SNS"
        private const val SEARCH_IN_THING_TYPE_STATE = "SITTS"
        private const val SEARCH_IN_MULTIREDDIT_STATE = "SIMS"
        private const val SUBREDDIT_SEARCH_REQUEST_CODE = 1
        private const val USER_SEARCH_REQUEST_CODE = 2
    }

    @Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @field:Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @field:Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @field:Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject @field:Named("nsfw_and_spoiler") lateinit var mNsfwAndSpoilerSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var executor: Executor

    private lateinit var binding: ActivitySearchBinding
    private var initialQuery: String? = null
    private var name: String? = null
    private var multi: MultiReddit? = null
    private var thingType = THING_TYPE.SUBREDDIT
    private val onlySubreddits by lazy { intent.getBooleanExtra(EXTRA_SEARCH_ONLY_SUBREDDITS, false) }
    private val onlyUsers by lazy { intent.getBooleanExtra(EXTRA_SEARCH_ONLY_USERS, false) }
    private val both by lazy { intent.getBooleanExtra(EXTRA_SEARCH_SUBREDDITS_AND_USERS, false) }
    private val multiSelection by lazy { intent.getBooleanExtra(EXTRA_IS_MULTI_SELECTION, false) }
    private val alreadyAdded by lazy { intent.getStringArrayListExtra(EXTRA_ALREADY_ADDED_SUBREDDITS) }

    private val selectScope = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val data = result.data ?: return@registerForActivityResult
        if (data.extras == null) return@registerForActivityResult
        name = data.getStringExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_NAME)
        multi = IntentCompat.getParcelableExtra(data, SelectThingReturnKey.RETRUN_EXTRA_MULTIREDDIT, MultiReddit::class.java)
        thingType = data.getIntExtra(SelectThingReturnKey.RETURN_EXTRA_THING_TYPE, THING_TYPE.SUBREDDIT)
        displayScope()
    }

    private val pickResult = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        setResult(RESULT_OK, it.data)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivitySearchBinding.inflate(layoutInflater)
        setContentView(binding.root)
        EventBus.getDefault().register(this)
        applyCustomTheme()
        attachSliderPanelIfApplicable()
        if (isImmersiveInterfaceRespectForcedEdgeToEdge) {
            if (isChangeStatusBarIconColor) addOnOffsetChangedListener(binding.appbarLayoutSearchActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface)
                view.setPadding(0, 0, 0, bars.bottom)
                setMargins(binding.toolbar, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.nestedScrollViewSearchActivity.setPadding(bars.left, 0, bars.right, 0)
                WindowInsetsCompat.CONSUMED
            }
        }
        setSupportActionBar(binding.toolbar)
        if (savedInstanceState == null) {
            initialQuery = intent.getStringExtra(EXTRA_QUERY)
            name = intent.getStringExtra(EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME)
            multi = IntentCompat.getParcelableExtra(intent, EXTRA_SEARCH_IN_MULTIREDDIT, MultiReddit::class.java)
            thingType = intent.getIntExtra(EXTRA_SEARCH_IN_THING_TYPE, THING_TYPE.SUBREDDIT)
        } else {
            name = savedInstanceState.getString(SEARCH_IN_SUBREDDIT_OR_NAME_STATE)
            multi = BundleCompat.getParcelable(savedInstanceState, SEARCH_IN_MULTIREDDIT_STATE, MultiReddit::class.java)
            thingType = savedInstanceState.getInt(SEARCH_IN_THING_TYPE_STATE)
        }
        displayScope()
        configureInput()
        configureHistory()
    }

    private fun displayScope() {
        val label = if (thingType == THING_TYPE.MULTIREDDIT) multi?.displayName else name
        binding.subredditNameTextViewSearchActivity.text = label ?: getString(R.string.all_subreddits)
    }

    private fun configureInput() = with(binding) {
        val field = searchEditTextSearchActivity
        when {
            onlySubreddits -> field.setHint(R.string.search_only_subreddits_hint)
            onlyUsers -> field.setHint(R.string.search_only_users_hint)
            both -> field.setHint(R.string.search_subreddits_and_users_hint)
        }

        val picker = onlySubreddits || onlyUsers || both
        subredditNameRelativeLayoutSearchActivity.isVisible = !picker
        subredditNameRelativeLayoutSearchActivity.setOnClickListener {
            selectScope.launch(Intent(this@SearchActivity, SubscribedThingListingActivity::class.java).apply {
                putExtra(SubscribedThingListingActivity.EXTRA_THING_SELECTION_MODE, true)
                putExtra(SubscribedThingListingActivity.EXTRA_EXTRA_CLEAR_SELECTION, true)
            })
        }
        // Keep the toolbar width stable when a picker cannot navigate away to a random subreddit.
        randomSubredditImageViewSearchActivity.visibility = if (picker) View.INVISIBLE else View.VISIBLE
        randomSubredditImageViewSearchActivity.setOnClickListener {
            startActivity(Intent(this@SearchActivity, RandomSubredditOptionsActivity::class.java))
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            setIncognitoKeyboard(IncognitoKeyboardState.isEnabled)
            incognitoKeyboardImageViewSearchActivity.setOnClickListener {
                val enabled = !IncognitoKeyboardState.isEnabled
                setIncognitoKeyboard(enabled)
                val message = if (enabled) R.string.incognito_keyboard_on else R.string.incognito_keyboard_off
                Toast.makeText(this@SearchActivity, message, Toast.LENGTH_SHORT).show()
            }
        } else {
            incognitoKeyboardImageViewSearchActivity.visibility = View.INVISIBLE
        }
        val suggestions = SubredditAutocompleteRecyclerViewAdapter(
            this@SearchActivity, mCustomThemeWrapper, ::openSuggestion,
        )
        subredditAutocompleteRecyclerViewSearchActivity.adapter = suggestions
        val excluded = alreadyAdded?.let(::ExcludedSubreddits) ?: ExcludedSubreddits.NONE
        val autocomplete = SubredditSuggestions(
            this@SearchActivity, mRetrofit, mOauthRetrofit, mNsfwAndSpoilerSharedPreferences, executor,
        )
        clearSearchEditViewSearchActivity.isVisible = false
        field.doAfterTextChanged { editable ->
            val query = editable?.toString().orEmpty().trim()
            clearSearchEditViewSearchActivity.isVisible = query.isNotEmpty()
            if (!onlyUsers) {
                autocomplete.update(query) { items ->
                    recentSearchQueryRecyclerViewSearchActivity.isVisible = items == null
                    subredditAutocompleteRecyclerViewSearchActivity.isVisible = items != null
                    suggestions.setSubreddits(items?.let(excluded::filter))
                }
            }
        }
        field.setOnEditorActionListener { _, action, event ->
            val submit = action == EditorInfo.IME_ACTION_DONE || action == EditorInfo.IME_ACTION_SEARCH ||
                (event?.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)
            val query = field.text?.toString().orEmpty()
            if (submit && query.isNotEmpty()) {
                search(query)
                true
            } else false
        }
        clearSearchEditViewSearchActivity.setOnClickListener { field.text?.clear() }
        linkHandlerImageViewSearchActivity.setOnClickListener {
            val url = field.text?.toString()?.takeIf { it.isNotBlank() } ?: return@setOnClickListener
            startActivity(Intent(this@SearchActivity, LinkResolverActivity::class.java).setData(Uri.parse(url)))
            finish()
        }
    }

    private fun openSuggestion(subreddit: SubredditData) {
        if (onlySubreddits || both) {
            setResult(RESULT_OK, Intent().apply {
                if (multiSelection) {
                    putParcelableArrayListExtra(RETURN_EXTRA_SELECTED_SUBREDDITS, arrayListOf(subreddit))
                } else {
                    putExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_NAME, subreddit.name)
                    putExtra(SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_ICON, subreddit.iconUrl)
                }
            })
        } else {
            startActivity(Intent(this, ViewSubredditDetailActivity::class.java).apply {
                putExtra(ViewSubredditDetailActivity.EXTRA_SUBREDDIT_NAME_KEY, subreddit.name)
            })
        }
        finish()
    }

    private fun setIncognitoKeyboard(enabled: Boolean) {
        IncognitoKeyboardState.isEnabled = enabled
        val field = binding.searchEditTextSearchActivity
        val flag = EditorInfoCompat.IME_FLAG_NO_PERSONALIZED_LEARNING
        field.imeOptions = if (enabled) field.imeOptions or flag else field.imeOptions and flag.inv()
        getSystemService(InputMethodManager::class.java)?.restartInput(field)
        binding.incognitoKeyboardImageViewSearchActivity.apply {
            alpha = if (enabled) 1f else 0.5f
            contentDescription = getString(
                if (enabled) R.string.content_description_incognito_keyboard_on
                else R.string.content_description_incognito_keyboard_off,
            )
        }
    }

    private fun configureHistory() = with(binding) {
        val history = SearchActivityRecyclerViewAdapter(
            this@SearchActivity, mCustomThemeWrapper,
            object : SearchActivityRecyclerViewAdapter.ItemOnClickListener {
                override fun onClick(recentSearchQuery: RecentSearchQuery, searchImmediately: Boolean) {
                    val entry = recentSearchQuery
                    if (searchImmediately) {
                        name = entry.searchInSubredditOrUserName
                        multi = MultiReddit.getDummyMultiReddit(entry.multiRedditPath)?.also { scope ->
                            entry.multiRedditDisplayName?.let { scope.displayName = it }
                        }
                        thingType = entry.searchInThingType
                        search(entry.searchQuery)
                    } else {
                        searchEditTextSearchActivity.setText(entry.searchQuery)
                        searchEditTextSearchActivity.setSelection(searchEditTextSearchActivity.length())
                    }
                }

                override fun onDelete(recentSearchQuery: RecentSearchQuery) = deleteHistory(recentSearchQuery)
            },
        )
        recentSearchQueryRecyclerViewSearchActivity.apply {
            isNestedScrollingEnabled = false
            isVisible = true
            adapter = history
            addItemDecoration(object : RecyclerView.ItemDecoration() {
                private val spacing = Utils.convertDpToPixel(16f, this@SearchActivity).toInt()

                override fun getItemOffsets(outRect: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
                    val left = (view.layoutParams as? GridLayoutManager.LayoutParams)?.spanIndex == 0
                    outRect.set(if (left) spacing else spacing / 2, spacing, if (left) spacing / 2 else spacing, 0)
                }
            })
        }
        viewAllSearchHistoryButtonSearchActivity.setOnClickListener {
            startActivity(Intent(this@SearchActivity, SearchHistoryActivity::class.java))
        }
        deleteAllRecentSearchesButtonSearchActivity.setOnClickListener {
            MaterialAlertDialogBuilder(this@SearchActivity, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.confirm)
                .setMessage(R.string.confirm_delete_all_recent_searches)
                .setPositiveButton(R.string.yes) { _, _ -> deleteHistory(null) }
                .setNegativeButton(R.string.no, null)
                .show()
        }
        fun showControls(show: Boolean) {
            dividerSearchActivity.isVisible = show
            viewAllSearchHistoryButtonSearchActivity.isVisible = show
            deleteAllRecentSearchesButtonSearchActivity.isVisible = show
        }
        showControls(false)
        if (mSharedPreferences.getBoolean(SharedPreferencesUtils.ENABLE_SEARCH_HISTORY, true)) {
            val model = ViewModelProvider(
                this@SearchActivity, RecentSearchQueryViewModel.Factory(mRedditDataRoomDatabase, accountName),
            )[RecentSearchQueryViewModel::class.java]
            model.limitedRecentSearchQueries.observe(this@SearchActivity) {
                showControls(!it.isNullOrEmpty())
                history.setRecentSearchQueries(it)
            }
        }
    }

    private fun deleteHistory(entry: RecentSearchQuery?) {
        Utils.hideKeyboard(this)
        lifecycleScope.launch {
            val dao = mRedditDataRoomDatabase.recentSearchQueryDao()
            val deleted = withContext(Dispatchers.IO) {
                if (entry == null) {
                    dao.getAllRecentSearchQueries(accountName).also { dao.deleteAllRecentSearchQueries(accountName) }
                } else {
                    dao.deleteRecentSearchQueries(entry)
                    listOf(entry)
                }
            }
            val message = if (entry == null) R.string.all_recent_searches_deleted else R.string.recent_search_deleted
            Snackbar.make(binding.root, message, if (entry == null) Snackbar.LENGTH_LONG else Snackbar.LENGTH_SHORT)
                .setAction(R.string.undo) { lifecycleScope.launch(Dispatchers.IO) { dao.insertAll(deleted) } }
                .addCallback(object : Snackbar.Callback() {
                    override fun onDismissed(transientBottomBar: Snackbar?, event: Int) {
                        if (!isFinishing && !isDestroyed) {
                            Utils.showKeyboard(this@SearchActivity, mHandler, binding.searchEditTextSearchActivity)
                        }
                    }
                }).show()
        }
    }

    private fun search(query: String) {
        if (query.equals("suicide", ignoreCase = true) &&
            mSharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_SUICIDE_PREVENTION_ACTIVITY, true)
        ) {
            val target = Intent(this, SuicidePreventionActivity::class.java)
                .putExtra(SuicidePreventionActivity.EXTRA_QUERY, query)
            startActivityForResult(target, SUICIDE_PREVENTION_ACTIVITY_REQUEST_CODE)
        } else {
            openSearchResult(query)
        }
    }

    private fun openSearchResult(query: String) {
        when {
            onlySubreddits -> startActivityForResult(
                Intent(this, SearchSubredditsResultActivity::class.java).apply {
                    putExtra(SearchSubredditsResultActivity.EXTRA_QUERY, query)
                    putExtra(SearchSubredditsResultActivity.EXTRA_IS_MULTI_SELECTION, multiSelection)
                    putStringArrayListExtra(SearchSubredditsResultActivity.EXTRA_ALREADY_ADDED_SUBREDDITS, alreadyAdded)
                }, SUBREDDIT_SEARCH_REQUEST_CODE,
            )
            onlyUsers -> startActivityForResult(
                Intent(this, SearchUsersResultActivity::class.java).apply {
                    putExtra(SearchUsersResultActivity.EXTRA_QUERY, query)
                    putExtra(SearchUsersResultActivity.EXTRA_IS_MULTI_SELECTION, multiSelection)
                }, USER_SEARCH_REQUEST_CODE,
            )
            both -> pickResult.launch(Intent(this, SearchResultActivity::class.java).apply {
                putExtra(SearchResultActivity.EXTRA_QUERY, query)
                putExtra(SearchResultActivity.EXTRA_SHOULD_RETURN_SUBREDDIT_AND_USER_NAME, true)
            })
            else -> {
                startActivity(Intent(this, SearchResultActivity::class.java).apply {
                    putExtra(SearchResultActivity.EXTRA_QUERY, query)
                    putExtra(SearchResultActivity.EXTRA_SEARCH_IN_SUBREDDIT_OR_USER_NAME, name)
                    putExtra(SearchResultActivity.EXTRA_SEARCH_IN_MULTIREDDIT, multi)
                    putExtra(SearchResultActivity.EXTRA_SEARCH_IN_THING_TYPE, thingType)
                })
                finish()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        when (requestCode) {
            SUICIDE_PREVENTION_ACTIVITY_REQUEST_CODE ->
                data.getStringExtra(SuicidePreventionActivity.EXTRA_RETURN_QUERY)?.let(::openSearchResult)
            SUBREDDIT_SEARCH_REQUEST_CODE, USER_SEARCH_REQUEST_CODE -> {
                val subreddit = requestCode == SUBREDDIT_SEARCH_REQUEST_CODE
                setResult(RESULT_OK, Intent().apply {
                    when {
                        !multiSelection -> {
                            val nameKey = SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_NAME
                            val iconKey = SelectThingReturnKey.RETURN_EXTRA_SUBREDDIT_OR_USER_ICON
                            putExtra(nameKey, data.getStringExtra(nameKey))
                            putExtra(iconKey, data.getStringExtra(iconKey))
                            putExtra(
                                SelectThingReturnKey.RETURN_EXTRA_THING_TYPE,
                                if (subreddit) THING_TYPE.SUBREDDIT else THING_TYPE.USER,
                            )
                        }
                        subreddit -> putParcelableArrayListExtra(
                            RETURN_EXTRA_SELECTED_SUBREDDITS,
                            IntentCompat.getParcelableArrayListExtra(
                                data, SearchSubredditsResultActivity.RETURN_EXTRA_SELECTED_SUBREDDITS,
                                SubredditData::class.java,
                            ),
                        )
                        else -> putStringArrayListExtra(
                            RETURN_EXTRA_SELECTED_USERNAMES,
                            data.getStringArrayListExtra(SearchUsersResultActivity.RETURN_EXTRA_SELECTED_USERNAMES),
                        )
                    }
                })
                finish()
            }
        }
    }

    override fun applyCustomTheme() = with(binding) {
        val theme = mCustomThemeWrapper
        root.setBackgroundColor(theme.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appbarLayoutSearchActivity, null, toolbar)
        val color = theme.toolbarPrimaryTextAndIconColor
        searchEditTextSearchActivity.setTextColor(color)
        searchEditTextSearchActivity.setHintTextColor(color)
        clearSearchEditViewSearchActivity.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        linkHandlerImageViewSearchActivity.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        incognitoKeyboardImageViewSearchActivity.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        randomSubredditImageViewSearchActivity.setColorFilter(color, PorterDuff.Mode.SRC_IN)
        searchInTextViewSearchActivity.setTextColor(theme.colorAccent)
        subredditNameTextViewSearchActivity.setTextColor(theme.primaryTextColor)
        val tint = ColorStateList.valueOf(theme.primaryIconColor)
        viewAllSearchHistoryButtonSearchActivity.iconTint = tint
        deleteAllRecentSearchesButtonSearchActivity.iconTint = tint
        dividerSearchActivity.setBackgroundColor(theme.dividerColor)
        typeface?.let { Utils.setFontToAllTextViews(root, it) }
        Unit
    }

    override fun onStart() {
        super.onStart()
        val field = binding.searchEditTextSearchActivity
        field.requestFocus()
        initialQuery?.let {
            field.setText(it)
            field.setSelection(field.length())
            initialQuery = null
        }
        Utils.showKeyboard(this, mHandler, field)
    }

    override fun onPause() {
        super.onPause()
        Utils.hideKeyboard(this)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != android.R.id.home) return false
        finish()
        return true
    }

    public override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(SEARCH_IN_SUBREDDIT_OR_NAME_STATE, name)
        outState.putInt(SEARCH_IN_THING_TYPE_STATE, thingType)
        outState.putParcelable(SEARCH_IN_MULTIREDDIT_STATE, multi)
    }

    @Subscribe
    fun onRandomSubredditOpened(event: RandomSubredditOpenedEvent) = finish()

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    @Subscribe
    fun onAccountSwitchEvent(event: SwitchAccountEvent) = finish()

    override fun onDestroy() {
        EventBus.getDefault().unregister(this)
        super.onDestroy()
    }
}

/** One cancellable request per input. A late parse must never replace newer suggestions. */
internal class SubredditSuggestions(
    private val host: BaseActivity,
    anonymousRetrofit: Retrofit,
    oauthRetrofit: Retrofit,
    preferences: SharedPreferences,
    private val executor: Executor,
) {
    private val anonymous = host.accountName == Account.ANONYMOUS_ACCOUNT
    private val api = (if (anonymous) anonymousRetrofit else oauthRetrofit).create(RedditAPI::class.java)
    private val nsfw = preferences.getBoolean(AccountScope.key(host.accountName, SharedPreferencesUtils.NSFW_BASE), false)
    private var request: Job? = null

    fun cancel() {
        request?.cancel()
        request = null
    }

    fun update(query: String, display: (List<SubredditData>?) -> Unit) {
        cancel()
        if (query.isBlank()) return display(null)
        request = host.lifecycleScope.launch {
            delay(500)
            val headers = if (anonymous) emptyMap() else APIUtils.getOAuthHeader(host.accessToken)
            val response = try {
                api.subredditAutocomplete(headers, query, nsfw).awaitResponse()
            } catch (e: CancellationException) {
                throw e
            } catch (_: IOException) {
                return@launch
            }
            val body = response.body() ?: return@launch
            val results = suspendCancellableCoroutine<List<SubredditData>?> { continuation ->
                ParseSubredditData.parseSubredditListingData(
                    executor, host.mHandler, body, nsfw,
                    object : ParseSubredditData.ParseSubredditListingDataListener {
                        override fun onParseSubredditListingDataSuccess(subredditData: ArrayList<SubredditData>, after: String) {
                            continuation.resume(subredditData)
                        }

                        override fun onParseSubredditListingDataFail() = continuation.resume(null)
                    },
                )
            }
            if (results != null) display(results)
        }
    }
}
