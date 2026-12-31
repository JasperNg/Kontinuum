@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.asFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserViewModel
import retrofit2.Retrofit

class UserMultiselectionActivity : BaseActivity(), ActivityToolbarInterface {
    companion object {
        const val EXTRA_RETURN_SELECTED_USERNAMES = "ERSU"
        const val EXTRA_GET_SELECTED_USERS = "EGSU"
    }

    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    lateinit var mSubscribedUSerViewModel: SubscribedUserViewModel
    private var listState: LazyListState? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        mSubscribedUSerViewModel = ViewModelProvider.create(this,
            SubscribedUserViewModel.Factory(mRedditDataRoomDatabase, accountName))[SubscribedUserViewModel::class.java]
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        val state = rememberLazyListState()
        SideEffect { listState = state }
        val subscriptions by remember { mSubscribedUSerViewModel.allSubscribedUsers.asFlow() }
            .collectAsStateWithLifecycle(initialValue = null)
        val rows = remember(subscriptions) { subscriptions?.map { SubscriptionRow(it.name, it.iconUrl) } }
        SubscriptionPicker(
            state, rows, intent.getStringExtra(EXTRA_GET_SELECTED_USERS), users = true,
            onBack = ::finish, onLongPress = ::onLongPress,
            search = {
                Intent(this, SearchActivity::class.java)
                    .putExtra(SearchActivity.EXTRA_SEARCH_ONLY_USERS, true)
                    .putExtra(SearchActivity.EXTRA_IS_MULTI_SELECTION, true)
            },
        ) { chosen, result ->
            val names = chosen.map { it.name } + result?.getStringArrayListExtra(SearchActivity.RETURN_EXTRA_SELECTED_USERNAMES).orEmpty()
            setResult(RESULT_OK, Intent().putStringArrayListExtra(EXTRA_RETURN_SELECTED_USERNAMES,
                ArrayList(names.distinctBy { it.lowercase() })))
            finish()
        }
    }

    override fun onLongPress() {
        lifecycleScope.launch { listState?.scrollToItem(0) }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
