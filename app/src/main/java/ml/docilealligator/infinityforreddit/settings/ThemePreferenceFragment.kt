package ml.docilealligator.infinityforreddit.settings

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.SwitchPreference
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CustomThemeListingActivity
import ml.docilealligator.infinityforreddit.activities.CustomizeThemeActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.LocalCustomThemeRepository
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceNavigationItem
import ml.docilealligator.infinityforreddit.ui.settings.PreferenceScreen
import ml.docilealligator.infinityforreddit.ui.settings.rememberSharedPreferenceBoolean
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils as ThemeType
import ml.docilealligator.infinityforreddit.utils.MaterialYouUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class ThemePreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @field:Inject @field:Named("default") lateinit var sharedPreferences: SharedPreferences
    @field:Inject @field:Named("light_theme") lateinit var lightThemeSharedPreferences: SharedPreferences
    @field:Inject @field:Named("dark_theme") lateinit var darkThemeSharedPreferences: SharedPreferences
    @field:Inject @field:Named("amoled_theme") lateinit var amoledThemeSharedPreferences: SharedPreferences
    @field:Inject @field:Named("internal") lateinit var mInternalSharedPreferences: SharedPreferences
    @field:Inject lateinit var redditDataRoomDatabase: RedditDataRoomDatabase
    @field:Inject lateinit var customThemeWrapper: CustomThemeWrapper
    @field:Inject lateinit var executor: Executor

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.theme_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)

        val amoled = findPreference<SwitchPreference>(Keys.AMOLED_DARK_KEY)
        findPreference<ListPreference>(Keys.THEME_KEY)?.apply {
            setEntries(themeEntries())
            setOnPreferenceChangeListener { _, raw ->
                selectMode(mActivity, customThemeWrapper, raw as? String, amoled?.isChecked == true)
            }
        }
        amoled?.setOnPreferenceChangeListener { _, _ ->
            if (isNight(mActivity)) {
                EventBus.getDefault().post(RecreateActivityEvent())
                ActivityCompat.recreate(mActivity)
            }
            true
        }
        findPreference<Preference>(Keys.MANAGE_THEMES)?.setOnPreferenceClickListener {
            startActivity(Intent(mActivity, CustomThemeListingActivity::class.java))
            true
        }

        val apply = findPreference<Preference>(Keys.APPLY_MATERIAL_YOU)
        apply?.isVisible = sharedPreferences.getBoolean(Keys.ENABLE_MATERIAL_YOU, false)
        findPreference<SwitchPreference>(Keys.ENABLE_MATERIAL_YOU)?.setOnPreferenceChangeListener { _, value ->
            apply?.isVisible = value == true
            if (value == true) applyMaterialYou()
            true
        }
        apply?.setOnPreferenceClickListener {
            applyMaterialYou()
            true
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val themes = LocalCustomThemeRepository(redditDataRoomDatabase)
        bindTheme(Keys.CUSTOMIZE_LIGHT_THEME, ThemeType.LIGHT, themes.currentLightCustomThemeFlow)
        bindTheme(Keys.CUSTOMIZE_DARK_THEME, ThemeType.DARK, themes.currentDarkCustomThemeFlow)
        bindTheme(Keys.CUSTOMIZE_AMOLED_THEME, ThemeType.AMOLED, themes.currentAmoledCustomThemeFlow)
    }

    private fun bindTheme(key: String, type: Int, themes: Flow<CustomTheme?>) {
        val row = findPreference<Preference>(key) ?: return
        row.setOnPreferenceClickListener {
            startActivity(Intent(mActivity, CustomizeThemeActivity::class.java).apply {
                putExtra(CustomizeThemeActivity.EXTRA_THEME_TYPE, type)
            })
            true
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                themes.collect { theme ->
                    row.isVisible = theme != null
                    row.summary = theme?.name
                }
            }
        }
    }

    private fun applyMaterialYou() {
        val app = mActivity.applicationContext
        // Applying a saved theme must finish even when the user immediately leaves Settings.
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            runInterruptible(Dispatchers.IO) {
                MaterialYouUtils.changeThemeSync(
                    app, redditDataRoomDatabase, customThemeWrapper, lightThemeSharedPreferences,
                    darkThemeSharedPreferences, amoledThemeSharedPreferences, mInternalSharedPreferences,
                )
            }
        }
    }
}

private fun themeEntries() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
    R.array.settings_theme_q
} else {
    R.array.settings_theme
}

private fun isNight(context: Context): Boolean =
    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_NO

private fun selectMode(context: Context, wrapper: CustomThemeWrapper, option: String?, amoled: Boolean): Boolean {
    val mode = when (option) {
        "0" -> AppCompatDelegate.MODE_NIGHT_NO
        "1" -> AppCompatDelegate.MODE_NIGHT_YES
        "2" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
        } else {
            AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY
        }
        else -> return false
    }
    AppCompatDelegate.setDefaultNightMode(mode)
    wrapper.themeType = when {
        option == "0" || (option == "2" && !isNight(context)) -> ThemeType.LIGHT
        amoled -> ThemeType.AMOLED
        else -> ThemeType.DARK
    }
    return true
}

@Composable
fun ThemePreferenceScreen(
    preferences: SharedPreferences,
    wrapper: CustomThemeWrapper,
    themes: LocalCustomThemeRepository,
    onCustomize: (Int) -> Unit,
    onManageThemes: () -> Unit,
    onApplyMaterialYou: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val light by themes.currentLightCustomThemeFlow.collectAsStateWithLifecycle(null)
    val dark by themes.currentDarkCustomThemeFlow.collectAsStateWithLifecycle(null)
    val amoled by themes.currentAmoledCustomThemeFlow.collectAsStateWithLifecycle(null)
    val dynamic by rememberSharedPreferenceBoolean(preferences, Keys.ENABLE_MATERIAL_YOU)

    PreferenceScreen(modifier) {
        settingList(
            preferences, Keys.THEME_KEY, R.string.settings_theme_title, "2",
            themeEntries(), R.array.settings_theme_values, icon = R.drawable.ic_color_lens_day_night_24dp,
        ) { selectMode(context, wrapper, it, preferences.getBoolean(Keys.AMOLED_DARK_KEY, false)) }
        settingSwitch(
            preferences, Keys.AMOLED_DARK_KEY, R.string.settings_amoled_dark_title,
            icon = R.drawable.ic_amoled_theme_preference_day_night_24dp,
        ) {
            if (isNight(context)) EventBus.getDefault().post(RecreateActivityEvent())
        }
        settingCategory(R.string.settings_category_customization_title)
        light?.let { theme ->
            item(key = Keys.CUSTOMIZE_LIGHT_THEME, contentType = "navigation") {
                PreferenceNavigationItem(
                    stringResource(R.string.settings_customize_light_theme_title), summary = theme.name,
                    icon = R.drawable.ic_light_theme_preference_day_night_24dp,
                ) { onCustomize(ThemeType.LIGHT) }
            }
        }
        dark?.let { theme ->
            item(key = Keys.CUSTOMIZE_DARK_THEME, contentType = "navigation") {
                PreferenceNavigationItem(
                    stringResource(R.string.settings_customize_dark_theme_title), summary = theme.name,
                    icon = R.drawable.ic_dark_theme_preference_day_night_24dp,
                ) { onCustomize(ThemeType.DARK) }
            }
        }
        amoled?.let { theme ->
            item(key = Keys.CUSTOMIZE_AMOLED_THEME, contentType = "navigation") {
                PreferenceNavigationItem(
                    stringResource(R.string.settings_customize_amoled_theme_title), summary = theme.name,
                    icon = R.drawable.ic_amoled_theme_preference_day_night_24dp,
                ) { onCustomize(ThemeType.AMOLED) }
            }
        }
        item(key = Keys.MANAGE_THEMES, contentType = "navigation") {
            PreferenceNavigationItem(
                stringResource(R.string.settings_manage_themes_title),
                icon = R.drawable.ic_edit_day_night_24dp,
                onClick = onManageThemes,
            )
        }
        settingCategory(R.string.settings_category_material_you_title)
        item(key = "warning", contentType = "info") {
            PreferenceItem(
                stringResource(R.string.settings_enable_material_you_warning_summary),
                icon = R.drawable.ic_info_preference_day_night_24dp,
            )
        }
        settingSwitch(
            preferences, Keys.ENABLE_MATERIAL_YOU, R.string.settings_enable_material_you_title,
            summary = R.string.settings_enable_material_you_summary,
        ) { if (it) onApplyMaterialYou() }
        if (dynamic) {
            item(key = Keys.APPLY_MATERIAL_YOU, contentType = "action") {
                PreferenceItem(
                    stringResource(R.string.settings_apply_material_you_title),
                    summary = stringResource(R.string.settings_apply_material_you_summary),
                    onClick = onApplyMaterialYou,
                )
            }
        }
    }
}
