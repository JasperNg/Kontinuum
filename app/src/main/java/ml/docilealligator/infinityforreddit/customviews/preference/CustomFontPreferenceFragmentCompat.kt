package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.account.AccountScopedPreferenceDataStore
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapperReceiver
import ml.docilealligator.infinityforreddit.settings.SettingsScreenArgs
import ml.docilealligator.infinityforreddit.utils.Utils

abstract class CustomFontPreferenceFragmentCompat : PreferenceFragmentCompat(),
    PreferenceFragmentCompat.OnPreferenceDisplayDialogCallback {
    protected lateinit var mActivity: SettingsActivity

    override fun onAttach(context: Context) {
        super.onAttach(context)
        mActivity = context as SettingsActivity
    }

    // Screens without per-account storage keep AndroidX's by-name preference lookup.
    override fun setPreferencesFromResource(preferencesResId: Int, key: String?) {
        mActivity.accountScopedPreferencesFor(preferenceManager.sharedPreferencesName)?.let {
            preferenceManager.preferenceDataStore = AccountScopedPreferenceDataStore(it)
        }
        super.setPreferencesFromResource(preferencesResId, key)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        applyStyle()
        SettingsScreenArgs.takeScrollTarget(arguments)?.let { scrollToPreference(it) }
    }

    protected open fun applyStyle() {
        val screen = preferenceScreen ?: return
        val root = view ?: return
        for (i in 0 until screen.preferenceCount) {
            val pref = screen.getPreference(i)
            (pref as? CustomThemeWrapperReceiver)?.setCustomThemeWrapper(mActivity.customThemeWrapper)
            (pref as? CustomFontReceiver)?.setCustomFont(mActivity.typeface, null, null)
        }
        root.setBackgroundColor(mActivity.customThemeWrapper.backgroundColor)
        if (mActivity.isImmersiveInterfaceRespectForcedEdgeToEdge) {
            val recyclerView = listView ?: return
            ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
                val all = Utils.getInsets(insets, false, mActivity.isForcedImmersiveInterface)
                recyclerView.setPadding(all.left, 0, all.right, all.bottom)
                WindowInsetsCompat.CONSUMED
            }
        }
    }

    @Suppress("DEPRECATION")
    override fun onPreferenceDisplayDialog(caller: PreferenceFragmentCompat, pref: Preference): Boolean {
        val dialog = when (pref) {
            is ListPreference -> CustomStyleListPreferenceDialogFragmentCompat.newInstance(pref.key)
            is EditTextPreference -> CustomStyleEditTextPreferenceDialogFragmentCompat.newInstance(pref.key)
            else -> return false
        }
        dialog.setTargetFragment(this, 0)
        dialog.show(parentFragmentManager, DIALOG_FRAGMENT_TAG)
        return true
    }

    private companion object {
        const val DIALOG_FRAGMENT_TAG = "androidx.preference.PreferenceFragment.DIALOG"
    }
}
