package ml.docilealligator.infinityforreddit.settings

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.ClickableSpan
import android.text.style.URLSpan
import android.view.View
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsService
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.preference.EditTextPreference
import androidx.preference.ListPreference
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import java.util.Locale
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.events.ChangeSavePostFeedScrolledPositionEvent
import ml.docilealligator.infinityforreddit.events.RecreateActivityEvent
import ml.docilealligator.infinityforreddit.resume.ResumeState
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import org.greenrobot.eventbus.EventBus

class MiscellaneousPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("post_feed_scrolled_position_cache") lateinit var cache: SharedPreferences
    @Inject lateinit var executor: Executor

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.miscellaneous_preferences, rootKey)
        (mActivity.application as Infinity).appComponent.inject(this)

        setupDomain()
        for (key in listOf(Keys.MAIN_PAGE_BACK_BUTTON_ACTION, Keys.LANGUAGE)) {
            findPreference<ListPreference>(key)?.setOnPreferenceChangeListener { _, _ ->
                EventBus.getDefault().post(RecreateActivityEvent())
                true
            }
        }
        onToggle(Keys.SAVE_FRONT_PAGE_SCROLLED_POSITION) { enabled ->
            if (!enabled) cache.edit().clear().apply()
            EventBus.getDefault().post(ChangeSavePostFeedScrolledPositionEvent(enabled))
        }
        onToggle(Keys.RESUME_WHERE_I_LEFT_OFF) { enabled ->
            if (!enabled) {
                // Finish forgetting the snapshot even if the user immediately leaves this screen.
                val app = mActivity.applicationContext
                viewLifecycleOwner.lifecycleScope.launch {
                    withContext(NonCancellable + Dispatchers.IO) { ResumeState.clear(app) }
                }
            }
        }
        findPreference<ListPreference>(Keys.LINK_HANDLER)?.apply {
            isPersistent = false
            isEnabled = false
        }
        for (key in listOf(Keys.EPHEMERAL_CUSTOM_TAB_PACKAGE, Keys.SPECIFIC_BROWSER_PACKAGE)) {
            findPreference<ListPreference>(key)?.apply {
                isPersistent = false
                isVisible = false
            }
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val app = mActivity.applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            val (privateTabs, installed) = withContext(Dispatchers.IO) {
                findBrowsers(app, ephemeral = true) to findBrowsers(app, ephemeral = false)
            }
            bindBrowsers(privateTabs, installed)
        }
    }

    private fun setupDomain() {
        val custom = findPreference<EditTextPreference>(Keys.SHARED_LINK_CUSTOM_DOMAIN)
        findPreference<ListPreference>(Keys.SHARED_LINK_DOMAIN)?.apply {
            value = RedditLinkUtils.sharedLinkDomainChoice(mSharedPreferences)
            val description = withAppLinks(getText(R.string.settings_shared_link_domain_summary))
            summaryProvider = Preference.SummaryProvider<ListPreference> { row ->
                row.entry?.let { TextUtils.concat(it, "\n\n", description) } ?: description
            }
            custom?.isEnabled = value == RedditLinkUtils.CUSTOM_SHARED_LINK_DOMAIN
            setOnPreferenceChangeListener { _, next ->
                custom?.isEnabled = next == RedditLinkUtils.CUSTOM_SHARED_LINK_DOMAIN
                true
            }
        }
        custom?.apply {
            setOnBindEditTextListener { editor ->
                editor.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                editor.setSingleLine(true)
                if (editor.text.isBlank()) {
                    editor.setText(RedditLinkUtils.WWW_REDDIT_HOST)
                    editor.setSelection(editor.length())
                }
            }
            summaryProvider = Preference.SummaryProvider<EditTextPreference> {
                RedditLinkUtils.normalizeDomain(it.text) ?: RedditLinkUtils.WWW_REDDIT_HOST
            }
            setOnPreferenceChangeListener { _, typed ->
                val domain = RedditLinkUtils.normalizeDomain(typed as? String)
                if (domain == null) {
                    Toast.makeText(mActivity, R.string.settings_shared_link_custom_domain_invalid, Toast.LENGTH_SHORT).show()
                } else if (domain != typed) {
                    text = domain
                }
                domain != null && domain == typed
            }
        }
    }

    private fun withAppLinks(text: CharSequence): CharSequence = SpannableStringBuilder(text).apply {
        for (span in getSpans(0, length, URLSpan::class.java)) {
            val start = getSpanStart(span)
            val end = getSpanEnd(span)
            removeSpan(span)
            setSpan(object : ClickableSpan() {
                override fun onClick(widget: View) = openSettingsLink(span.url)

                override fun updateDrawState(ds: TextPaint) {
                    super.updateDrawState(ds)
                    ds.color = mActivity.customThemeWrapper.linkColor
                }
            }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    @Immutable
    private data class Browser(val label: String, val packageName: String)

    private fun findBrowsers(context: Context, ephemeral: Boolean): List<Browser> {
        val pm = context.packageManager
        val apps = if (ephemeral) {
            val intent = Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION)
            pm.queryIntentServices(intent, 0).mapNotNull { info ->
                val service = info.serviceInfo ?: return@mapNotNull null
                service.applicationInfo.takeIf {
                    CustomTabsClient.isEphemeralBrowsingSupported(context, service.packageName)
                }
            }
        } else {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("http://www.example.com"))
            pm.queryIntentActivities(intent, PackageManager.MATCH_ALL).mapNotNull { info ->
                info.activityInfo?.takeIf { it.enabled }?.applicationInfo
            }
        }
        return apps.distinctBy { it.packageName }
            .map { Browser(pm.getApplicationLabel(it).toString(), it.packageName) }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun bindBrowsers(privateTabs: List<Browser>, installed: List<Browser>) {
        val account = mActivity.accountName
        val handlerKey = AccountScope.key(account, Keys.LINK_HANDLER_BASE)
        val ephemeral = findPreference<ListPreference>(Keys.EPHEMERAL_CUSTOM_TAB_PACKAGE)
        val specific = findPreference<ListPreference>(Keys.SPECIFIC_BROWSER_PACKAGE)
        ephemeral?.bindPackages(privateTabs, AccountScope.key(account, Keys.EPHEMERAL_CUSTOM_TAB_PACKAGE_BASE))
        specific?.bindPackages(installed, AccountScope.key(account, Keys.SPECIFIC_BROWSER_PACKAGE_BASE), saveFirst = true)

        fun updateVisibility(mode: String?) {
            ephemeral?.isVisible = mode == "3" && privateTabs.isNotEmpty()
            specific?.isVisible = mode == "4" && installed.isNotEmpty()
        }

        findPreference<ListPreference>(Keys.LINK_HANDLER)?.apply {
            val names = resources.getTextArray(R.array.link_handler)
            val values = resources.getTextArray(R.array.link_handler_values)
            val available = values.indices.filter { privateTabs.isNotEmpty() || values[it].toString() != "3" }
            entries = available.map { names[it] }.toTypedArray()
            entryValues = available.map { values[it] }.toTypedArray()
            value = mSharedPreferences.getString(handlerKey, "0")
            updateVisibility(value)
            setOnPreferenceChangeListener { _, mode ->
                if (mode !is String) return@setOnPreferenceChangeListener false
                mSharedPreferences.edit().putString(handlerKey, mode).apply()
                updateVisibility(mode)
                true
            }
            isEnabled = true
        }
    }

    private fun ListPreference.bindPackages(browsers: List<Browser>, storageKey: String, saveFirst: Boolean = false) {
        if (browsers.isEmpty()) return
        entries = browsers.map { it.label }.toTypedArray()
        entryValues = browsers.map { it.packageName }.toTypedArray()
        val saved = mSharedPreferences.getString(storageKey, null)
        value = saved?.takeIf { it.isNotEmpty() } ?: browsers.first().packageName
        if (saved.isNullOrEmpty() && saveFirst) mSharedPreferences.edit().putString(storageKey, value).apply()
        setOnPreferenceChangeListener { _, chosen ->
            if (chosen !is String) return@setOnPreferenceChangeListener false
            mSharedPreferences.edit().putString(storageKey, chosen).apply()
            true
        }
    }
}

@Composable
fun MiscellaneousSettingsScreen(screen: PreferenceScreen, modifier: Modifier = Modifier) {
    SettingsPreferences(screen, modifier)
}
