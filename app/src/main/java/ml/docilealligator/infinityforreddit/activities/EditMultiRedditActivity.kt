@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.multireddit.EditMultiReddit
import ml.docilealligator.infinityforreddit.multireddit.FetchMultiRedditInfo
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit
import ml.docilealligator.infinityforreddit.multireddit.MultiRedditJSONModel
import ml.docilealligator.infinityforreddit.ui.components.*
import retrofit2.Retrofit

class EditMultiRedditActivity : BaseActivity() {
    companion object {
        const val EXTRA_MULTI_PATH = "EMP"
    }

    @Inject @Named("oauth") lateinit var mRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        if (intent.getStringExtra(EXTRA_MULTI_PATH).isNullOrBlank()) return finish()
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        val anonymous = accountName == Account.ANONYMOUS_ACCOUNT
        var existing by rememberSaveable { mutableStateOf<MultiReddit?>(null) }
        val current = existing
        if (current == null) {
            KontinuumLoadingView()
            LaunchedEffect(Unit) {
                existing = fetch(intent.getStringExtra(EXTRA_MULTI_PATH).orEmpty(), anonymous)
                if (existing == null) {
                    Toast.makeText(this@EditMultiRedditActivity, R.string.cannot_fetch_multireddit, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            return
        }
        MultiRedditForm(current) { name, description, isPrivate, members ->
            val token = accessToken
            val json = if (anonymous) null else withContext(Dispatchers.Default) {
                MultiRedditJSONModel(name, description, isPrivate, members).createJSONModel()
            }
            awaitRedditCallback<Int?> { done ->
                val listener = object : EditMultiReddit.EditMultiRedditListener {
                    override fun success() = done(null)
                    override fun failed() = done(R.string.edit_multi_reddit_failed)
                }
                when {
                    anonymous -> {
                        current.displayName = name
                        current.name = name
                        current.description = description
                        current.subreddits = members
                        EditMultiReddit.anonymousEditMultiReddit(mExecutor, mHandler, mRedditDataRoomDatabase, current, listener)
                    }
                    token == null || json == null -> listener.failed()
                    else -> EditMultiReddit.editMultiReddit(mRetrofit, token, current.path, json, listener)
                }
            }
        }
    }

    private suspend fun fetch(path: String, anonymous: Boolean): MultiReddit? = awaitRedditCallback { done ->
        val listener = object : FetchMultiRedditInfo.FetchMultiRedditInfoListener {
            override fun success(multiReddit: MultiReddit) = done(multiReddit)
            override fun failed() = done(null)
        }
        val token = accessToken
        when {
            anonymous -> FetchMultiRedditInfo.anonymousFetchMultiRedditInfo(mExecutor, mHandler, mRedditDataRoomDatabase, path, listener)
            token == null -> listener.failed()
            else -> FetchMultiRedditInfo.fetchMultiRedditInfo(mExecutor, mHandler, mRetrofit, token, path, listener)
        }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
