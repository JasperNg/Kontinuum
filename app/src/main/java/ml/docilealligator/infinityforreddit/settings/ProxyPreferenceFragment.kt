package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.preference.EditTextPreference
import com.google.common.net.InetAddresses
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.ui.settings.EditTextPreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceString
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import ml.docilealligator.infinityforreddit.utils.Utils

class ProxyPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        preferenceManager.sharedPreferencesName = Keys.PROXY_SHARED_PREFERENCES_FILE
        setPreferencesFromResource(R.xml.proxy_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)
        validate(Keys.PROXY_HOSTNAME, ::hostnameError)
        validate(Keys.PROXY_PORT, ::portError)
    }

    private fun validate(key: String, errorFor: (String) -> Int?) {
        findPreference<EditTextPreference>(key)?.setOnPreferenceChangeListener { _, value ->
            val error = errorFor(value as? String ?: "")
            if (error != null) Toast.makeText(mActivity, error, Toast.LENGTH_SHORT).show()
            error == null
        }
    }
}

private val hostnamePattern by lazy { Regex(Utils.HOSTNAME_REGEX) }

private fun hostnameError(value: String): Int? =
    if (hostnamePattern.matches(value) || InetAddresses.isInetAddress(value)) null else R.string.not_a_valid_ip_or_hostname

private fun portError(value: String): Int? = when (value.toIntOrNull()) {
    null -> R.string.not_a_valid_number
    in 0..65535 -> null
    else -> R.string.not_a_valid_port
}

/** Uses the dedicated proxy preferences file. */
@Composable
fun ProxyPreferenceScreen(preferences: SharedPreferences, modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    PreferenceScreen(modifier) {
        settingSwitch(preferences, Keys.PROXY_ENABLED, R.string.settings_proxy_enabled)
        settingList(
            preferences, Keys.PROXY_TYPE, R.string.settings_proxy_type, "HTTP", R.array.settings_proxy_type,
            R.array.settings_proxy_type_values,
        )
        item(key = Keys.PROXY_HOSTNAME, contentType = "text") {
            val host by rememberSharedPreferenceString(preferences, Keys.PROXY_HOSTNAME, "127.0.0.1")
            EditTextPreferenceItem(
                stringResource(R.string.settings_proxy_hostname), host,
                onValueChange = { preferences.edit().putString(Keys.PROXY_HOSTNAME, it).apply() },
                validate = { hostnameError(it)?.let(resources::getString) },
            )
        }
        item(key = Keys.PROXY_PORT, contentType = "text") {
            val port by rememberSharedPreferenceString(preferences, Keys.PROXY_PORT, "1080")
            EditTextPreferenceItem(
                stringResource(R.string.settings_proxy_port), port,
                onValueChange = { preferences.edit().putString(Keys.PROXY_PORT, it).apply() },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                validate = { portError(it)?.let(resources::getString) },
            )
        }
    }
}
