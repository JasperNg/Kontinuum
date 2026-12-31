package ml.docilealligator.infinityforreddit.settings

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.LocalActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.fragment.app.Fragment
import androidx.preference.DialogPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroup
import androidx.preference.PreferenceScreen
import androidx.preference.TwoStatePreference
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CommentFilterPreferenceActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.PostFilterPreferenceActivity
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.ui.components.Choice
import ml.docilealligator.infinityforreddit.ui.settings.ListPreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceCategoryHeader
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceNavigationItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen as ComposePreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.SwitchPreferenceItem
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

class MainPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.main_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)

        val auth = BiometricManager.from(mActivity).canAuthenticate(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
        if (auth != BiometricManager.BIOMETRIC_SUCCESS) {
            findPreference<Preference>(Keys.SECURITY)?.isVisible = false
        }
        onSettingClick(Keys.POST_FILTER) { startActivity(Intent(mActivity, PostFilterPreferenceActivity::class.java)) }
        onSettingClick(Keys.COMMENT_FILTER) {
            startActivity(Intent(mActivity, CommentFilterPreferenceActivity::class.java))
        }
        onSettingClick(Keys.PRIVACY_POLICY_KEY) { openSettingsLink(PROJECT_URL) }
    }
}

internal const val PROJECT_URL = "https://github.com/JasperNg/Kontinuum"

internal fun Fragment.openSettingsLink(url: String) {
    startActivity(Intent(requireContext(), LinkResolverActivity::class.java).setData(Uri.parse(url)))
}

internal fun CustomFontPreferenceFragmentCompat.onSettingClick(key: String, action: () -> Unit) {
    findPreference<Preference>(key)?.setOnPreferenceClickListener {
        action()
        true
    }
}

internal fun CustomFontPreferenceFragmentCompat.onToggle(key: String, action: (Boolean) -> Unit) {
    findPreference<TwoStatePreference>(key)?.setOnPreferenceChangeListener { _, value ->
        if (value !is Boolean) return@setOnPreferenceChangeListener false
        action(value)
        true
    }
}

internal fun Fragment.settingsView(content: @Composable () -> Unit): ComposeView {
    val host = requireActivity() as SettingsActivity
    return ComposeView(host).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            KontinuumTheme(host.customThemeWrapper, host.defaultSharedPreferences) {
                // SettingsActivity has already inset its toolbar above this fragment.
                Surface(
                    Modifier.nestedScroll(rememberNestedScrollInteropConnection())
                        .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
                ) { content() }
            }
        }
    }
}

private fun PreferenceGroup.visibleRows(): List<Preference> = buildList {
    for (index in 0 until preferenceCount) {
        val row = getPreference(index)
        if (!row.isVisible) continue
        add(row)
        if (row is PreferenceCategory) addAll(row.visibleRows())
    }
}

// Match AndroidX's widget, listener, navigation and intent order using its public APIs.
internal fun Preference.clickFromCompose() {
    if (!isEnabled || !isSelectable) return
    when (this) {
        is TwoStatePreference -> {
            val next = !isChecked
            if (callChangeListener(next)) isChecked = next
        }
        is DialogPreference -> preferenceManager?.showDialog(this)
    }
    if (onPreferenceClickListener?.onPreferenceClick(this) == true) return
    if (preferenceManager?.onPreferenceTreeClickListener?.onPreferenceTreeClick(this) == true) return
    intent?.let { context.startActivity(it) }
}

/**
 * Render the configured AndroidX hierarchy in Compose. Keep its account data store, validators,
 * dependencies, custom edit dialogs and navigation callbacks as the single source of truth.
 */
@Composable
internal fun SettingsPreferences(
    screen: PreferenceScreen,
    modifier: Modifier,
    onLongClick: ((Preference) -> Unit)? = null,
) {
    val prefs = screen.sharedPreferences ?: (LocalActivity.current as? SettingsActivity)?.defaultSharedPreferences
    var revision by remember(screen) { mutableIntStateOf(0) }
    DisposableEffect(prefs, screen) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> revision++ }
        prefs?.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs?.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val rows = remember(screen, revision) { screen.visibleRows() }
    ComposePreferenceScreen(modifier) {
        items(
            rows,
            key = { it.key ?: it.fragment ?: it.title.toString() },
            contentType = { it.javaClass },
        ) { pref ->
            val title = pref.title?.toString().orEmpty()
            // AndroidX mutates a preference in place, including changes made by its siblings.
            val summary = remember(pref, revision) { pref.summary?.toString() }
            val enabled = pref.isEnabled
            val click: () -> Unit = {
                pref.clickFromCompose()
                revision++
            }
            when {
                pref is PreferenceCategory -> PreferenceCategoryHeader(title)
                pref is TwoStatePreference -> SwitchPreferenceItem(
                    title, pref.isChecked, { click() }, summary = summary, enabled = enabled,
                )
                pref is ListPreference -> {
                    val choices = pref.entryValues.orEmpty().zip(pref.entries.orEmpty()) { value, label ->
                        Choice(value.toString(), label.toString())
                    }
                    ListPreferenceItem(title, choices, pref.value, { value ->
                        if (pref.callChangeListener(value)) pref.value = value
                        revision++
                    }, summary = summary, enabled = enabled)
                }
                pref.fragment != null -> PreferenceNavigationItem(
                    title, summary = summary, enabled = enabled, onClick = click,
                )
                onLongClick != null -> PreferenceItem(
                    title, Modifier.combinedClickable(
                        enabled = enabled, onClick = click,
                        onLongClick = {
                            onLongClick(pref)
                            revision++
                        },
                    ), summary, enabled = enabled,
                )
                else -> PreferenceItem(
                    title, summary = summary, enabled = enabled, onClick = click.takeIf { pref.isSelectable },
                )
            }
        }
    }
}

@Composable
fun MainSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
