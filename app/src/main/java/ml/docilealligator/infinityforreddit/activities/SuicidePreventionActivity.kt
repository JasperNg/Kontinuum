@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class SuicidePreventionActivity : BaseActivity() {
    companion object {
        const val EXTRA_QUERY = "EQ"
        const val EXTRA_RETURN_QUERY = "ERQ"
    }

    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        super.onCreate(savedInstanceState)
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        var hide by rememberSaveable { mutableStateOf(false) }
        KontinuumScaffold { padding ->
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(R.string.suicide_prevention_quote), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(24.dp))
                Row(
                    Modifier.fillMaxWidth().toggleable(hide, role = Role.Checkbox) { hide = it }.padding(vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(hide, onCheckedChange = null)
                    Text(stringResource(R.string.do_not_show_this_again), Modifier.padding(start = 12.dp))
                }
                Button(onClick = {
                    if (hide) {
                        mSharedPreferences.edit().putBoolean(SharedPreferencesUtils.SHOW_SUICIDE_PREVENTION_ACTIVITY, false).apply()
                    }
                    setResult(RESULT_OK, Intent().putExtra(EXTRA_RETURN_QUERY, intent.getStringExtra(EXTRA_QUERY)))
                    finish()
                }, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.continue_suicide_prevention_activity))
                }
            }
        }
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
