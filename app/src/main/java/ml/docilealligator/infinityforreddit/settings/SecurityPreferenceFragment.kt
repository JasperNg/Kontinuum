package ml.docilealligator.infinityforreddit.settings

import android.content.SharedPreferences
import android.os.Bundle
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.preference.ListPreference
import androidx.preference.SwitchPreference
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeAppLockEvent
import ml.docilealligator.infinityforreddit.events.ChangeRequireAuthToAccountSectionEvent
import ml.docilealligator.infinityforreddit.events.ToggleSecureModeEvent
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class SecurityPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @field:Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    private var rootKey: String? = null

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        // Only inflate the preferences after successful authentication.
        this.rootKey = rootKey
    }

    override fun onResume() {
        super.onResume()
        val prompt = BiometricPrompt(
            this, ContextCompat.getMainExecutor(mActivity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    if (isAdded && view != null) createPreferences()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (isAdded) mActivity.triggerBackPress()
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.unlock))
                .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
                .build(),
        )
    }

    private fun createPreferences() {
        preferenceManager.sharedPreferencesName = Keys.SECURITY_SHARED_PREFERENCES_FILE
        setPreferencesFromResource(R.xml.security_preferences, rootKey)
        val app = mActivity.application as Infinity
        app.appComponent.inject(this)
        bindSwitch(
            Keys.REQUIRE_AUTHENTICATION_TO_GO_TO_ACCOUNT_SECTION_IN_NAVIGATION_DRAWER,
            ::ChangeRequireAuthToAccountSectionEvent,
        )
        findPreference<SwitchPreference>(Keys.SECURE_MODE)?.setOnPreferenceChangeListener { _, value ->
            if (value !is Boolean) return@setOnPreferenceChangeListener false
            EventBus.getDefault().post(ToggleSecureModeEvent(value))
            app.applySecureMode(mActivity)
            true
        }

        val lock = findPreference<SwitchPreference>(Keys.APP_LOCK)
        val timeout = findPreference<ListPreference>(Keys.APP_LOCK_TIMEOUT)
        if (lock != null && timeout != null) {
            lock.setOnPreferenceChangeListener { _, value ->
                if (value !is Boolean) return@setOnPreferenceChangeListener false
                EventBus.getDefault().post(ChangeAppLockEvent(value, timeout.value?.toLongOrNull() ?: 600_000L))
                true
            }
            timeout.setOnPreferenceChangeListener { _, value ->
                val millis = (value as? String)?.toLongOrNull() ?: return@setOnPreferenceChangeListener false
                EventBus.getDefault().post(ChangeAppLockEvent(lock.isChecked, millis))
                true
            }
        }
        applyStyle()
    }
}

/** Pass the security file and gate this destination on the host's biometric prompt. */
@Composable
fun SecurityPreferenceScreen(
    preferences: SharedPreferences,
    authenticated: Boolean,
    modifier: Modifier = Modifier,
    applySecureMode: () -> Unit,
) {
    if (!authenticated) return
    PreferenceScreen(modifier) {
        settingSwitch(
            preferences, Keys.REQUIRE_AUTHENTICATION_TO_GO_TO_ACCOUNT_SECTION_IN_NAVIGATION_DRAWER,
            R.string.settings_require_authentication_to_show_accounts,
        ) { EventBus.getDefault().post(ChangeRequireAuthToAccountSectionEvent(it)) }
        settingSwitch(
            preferences, Keys.SECURE_MODE, R.string.settings_secure_mode_title,
            summary = R.string.settings_secure_mode_summary,
        ) {
            EventBus.getDefault().post(ToggleSecureModeEvent(it))
            applySecureMode()
        }
        settingSwitch(
            preferences, Keys.APP_LOCK, R.string.settings_app_lock_title,
            summary = R.string.settings_app_lock_summary, icon = R.drawable.ic_lock_day_night_24dp,
        ) {
            val timeout = Keys.getLong(preferences, Keys.APP_LOCK_TIMEOUT, "600000")
            EventBus.getDefault().post(ChangeAppLockEvent(it, timeout))
        }
        settingList(
            preferences, Keys.APP_LOCK_TIMEOUT, R.string.settings_app_lock_timeout_title, "600000",
            R.array.settings_app_lock_timeout, R.array.settings_app_lock_timeout_values,
            icon = R.drawable.ic_access_time_day_night_24dp,
        ) {
            EventBus.getDefault().post(ChangeAppLockEvent(preferences.getBoolean(Keys.APP_LOCK, false), it.toLong()))
        }
    }
}
