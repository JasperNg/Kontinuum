@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.os.BundleCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.user.FetchUserFlairs
import ml.docilealligator.infinityforreddit.user.UserFlair
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.viewmodels.SelectFlairResult
import ml.docilealligator.infinityforreddit.viewmodels.SelectUserFlairViewModel
import retrofit2.Retrofit

class SelectUserFlairActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
    }

    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private val flairs = MutableStateFlow<ArrayList<UserFlair>?>(null)
    private lateinit var viewModel: SelectUserFlairViewModel
    private val snackbar = SnackbarHostState()
    private val subreddit by lazy { intent.getStringExtra(EXTRA_SUBREDDIT_NAME).orEmpty() }
    private var listState: LazyListState? = null
    private var saving by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        if (subreddit.isBlank()) return finish()
        viewModel = ViewModelProvider.create(this, SelectUserFlairViewModel.provideFactory(mExecutor, mOauthRetrofit))[
            SelectUserFlairViewModel::class.java
        ]
        // SingleLiveEvent consumes a result only through its lifecycle-bound observe override.
        viewModel.selectResult.observe(this) { result ->
            saving = false
            when (result) {
                is SelectFlairResult.Success -> {
                    val message = if (result.cleared) R.string.clear_user_flair_success else R.string.select_user_flair_success
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    finish()
                }
                is SelectFlairResult.Failure -> lifecycleScope.launch {
                    snackbar.showSnackbar(result.message.orEmpty().ifEmpty { getString(R.string.update_flair_failed) })
                }
            }
        }
        flairs.value = savedInstanceState?.let { BundleCompat.getParcelableArrayList(it, "UFS", UserFlair::class.java) }
        if (flairs.value == null) lifecycleScope.launch {
            val result = awaitRedditCallback<ArrayList<UserFlair>?> { done ->
                FetchUserFlairs.fetchUserFlairsInSubreddit(mExecutor, mHandler, mOauthRetrofit, accessToken, subreddit,
                    object : FetchUserFlairs.FetchUserFlairsInSubredditListener {
                        override fun fetchSuccessful(userFlairs: ArrayList<UserFlair>?) = done(userFlairs ?: arrayListOf())
                        override fun fetchFailed() = done(null)
                    })
            }
            if (result == null) {
                Toast.makeText(this@SelectUserFlairActivity, R.string.cannot_fetch_user_flairs, Toast.LENGTH_SHORT).show()
                finish()
            } else flairs.value = result
        }
        setUtilityContent { Screen() }
        attachSliderPanelIfApplicable()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putParcelableArrayList("UFS", flairs.value)
        super.onSaveInstanceState(outState)
    }

    @Composable
    private fun Screen() {
        val choices by flairs.collectAsStateWithLifecycle()
        val state = rememberLazyListState()
        SideEffect { listState = state }
        var selected by rememberSaveable { mutableStateOf<UserFlair?>(null) }
        var clear by rememberSaveable { mutableStateOf(false) }
        var edit by rememberSaveable { mutableStateOf(false) }
        KontinuumScaffold(snackbarHostState = snackbar, topBar = {
            KontinuumTopAppBar(subreddit, Modifier.combinedClickable(onClick = {}, onLongClick = ::onLongPress),
                onBack = ::finish)
        }) { padding ->
            val data = choices
            if (data == null) KontinuumLoadingView(Modifier.padding(padding))
            else LazyColumn(Modifier.fillMaxSize(), state = state, contentPadding = padding) {
                item(key = "clear", contentType = "clear") {
                    ListItem(headlineContent = { Text(stringResource(R.string.clear_user_flair)) },
                        modifier = Modifier.clickable(enabled = !saving) { clear = true })
                }
                items(data, key = { "flair:${it.id}" }, contentType = { "flair" }) { flair ->
                    ListItem(
                        modifier = Modifier.clickable(enabled = !saving) { selected = flair },
                        headlineContent = {
                            if (flair.htmlText.isEmpty()) FlairBadge(flair.text)
                            else AndroidView(factory = { android.widget.TextView(it) }, update = { label ->
                                label.setTextColor(mCustomThemeWrapper.primaryTextColor)
                                if (label.tag != flair.htmlText) {
                                    label.tag = flair.htmlText
                                    Utils.setHTMLWithImageToTextView(label, flair.htmlText, true)
                                }
                            })
                        },
                        trailingContent = {
                            if (flair.isEditable) TextButton(enabled = !saving, onClick = {
                                selected = flair
                                edit = true
                            }) { Text(stringResource(R.string.edit_flair)) }
                        },
                    )
                }
            }
        }
        val flair = selected
        val dismiss = {
            selected = null
            clear = false
            edit = false
        }
        if (edit && flair != null) {
            KontinuumTextInputDialog(stringResource(R.string.edit_flair), flair.text, dismiss, onConfirm = {
                dismiss()
                select(UserFlair(flair.id, it, flair.htmlText, flair.isEditable, flair.maxEmojis))
            })
        } else if (clear || flair != null) {
            KontinuumConfirmDialog(
                stringResource(if (clear) R.string.clear_user_flair else R.string.select_this_user_flair),
                flair?.text.orEmpty(), dismiss, {
                    dismiss()
                    select(flair)
                },
                stringResource(R.string.yes), stringResource(R.string.no),
            )
        }
    }

    private fun select(flair: UserFlair?) {
        if (saving) return
        saving = true
        viewModel.selectUserFlair(accessToken, flair, subreddit, accountName)
    }

    override fun onLongPress() {
        lifecycleScope.launch { listState?.scrollToItem(0) }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
