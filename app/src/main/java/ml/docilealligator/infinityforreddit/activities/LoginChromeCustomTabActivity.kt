package ml.docilealligator.infinityforreddit.activities

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Bundle
import android.view.View
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.browser.customtabs.CustomTabsService
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.snackbar.Snackbar
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityLoginChromeCustomTabBinding
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import retrofit2.Retrofit

class LoginChromeCustomTabActivity : BaseActivity() {
    @Inject @Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivityLoginChromeCustomTabBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        binding = ActivityLoginChromeCustomTabBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applyCustomTheme()

        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                val bars = Utils.getInsets(insets, false, isForcedImmersiveInterface())
                setMargins(binding.toolbarLoginChromeCustomTabActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                WindowInsetsCompat.CONSUMED
            }
        }
        setSupportActionBar(binding.toolbarLoginChromeCustomTabActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.openWebpageButtonLoginChromeCustomTabActivity.setOnClickListener { checkAndOpenLoginPage() }
        if (observeLoginExchange()) {
            binding.openWebpageButtonLoginChromeCustomTabActivity.visibility = View.GONE
            return
        }
        val uri = intent?.data
        if (uri != null) {
            handleRedirectUri(uri)
        } else if (savedInstanceState == null) {
            // Reopening after process death would invalidate the attempt still in the browser.
            checkAndOpenLoginPage()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val uri = intent.data
        if (uri == null) {
            binding.openWebpageButtonLoginChromeCustomTabActivity.visibility = View.VISIBLE
        } else {
            handleRedirectUri(uri)
        }
    }

    private fun handleRedirectUri(uri: Uri) {
        binding.openWebpageButtonLoginChromeCustomTabActivity.visibility = View.GONE
        handleLoginRedirect(uri, mRetrofit, mOauthRetrofit, mRedditDataRoomDatabase, mExecutor)
    }

    override fun applyCustomTheme() = with(binding) {
        root.setBackgroundColor(mCustomThemeWrapper.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(
            appbarLayoutLoginChromeCustomTabActivity, null, toolbarLoginChromeCustomTabActivity
        )
        openWebpageButtonLoginChromeCustomTabActivity.setTextColor(mCustomThemeWrapper.buttonTextColor)
        openWebpageButtonLoginChromeCustomTabActivity.setBackgroundColor(mCustomThemeWrapper.colorPrimaryLightTheme)
        if (typeface != null) openWebpageButtonLoginChromeCustomTabActivity.typeface = typeface
    }

    private fun checkAndOpenLoginPage() {
        val redirect = Intent(Intent.ACTION_VIEW, Uri.parse(APIUtils.REDIRECT_URI))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        if (packageManager.queryIntentActivities(redirect, 0).none { it.activityInfo?.packageName == packageName }) {
            showLoginError(getString(R.string.oauth_error_redirect_uri_unregistered, APIUtils.REDIRECT_URI))
            return
        }

        val loginUri = newLoginUri()
        val handler = Intent(Intent.ACTION_VIEW, Uri.fromParts("http", "", null))
            .addCategory(Intent.CATEGORY_BROWSABLE)
        val browser = packageManager.queryIntentActivities(handler, 0).asSequence()
            .mapNotNull { it.activityInfo?.packageName }
            .firstOrNull {
                val service = Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION).setPackage(it)
                packageManager.resolveService(service, 0) != null
            }
        try {
            // Firefox needs the full browser to dispatch custom scheme redirects.
            if (browser == null || browser.startsWith("org.mozilla.firefox") ||
                browser.startsWith("org.mozilla.fenix") || browser == "org.mozilla.focus" ||
                browser == "org.mozilla.klar"
            ) {
                startActivity(Intent(Intent.ACTION_VIEW, loginUri).setPackage(browser))
            } else {
                val colors = CustomTabColorSchemeParams.Builder()
                    .setToolbarColor(mCustomThemeWrapper.colorPrimary).build()
                val tab = CustomTabsIntent.Builder()
                    .setShareState(CustomTabsIntent.SHARE_STATE_ON)
                    .setDefaultColorSchemeParams(colors)
                    .build()
                tab.intent.setPackage(browser)
                tab.intent.putExtra("com.google.android.apps.chrome.EXTRA_OPEN_NEW_INCOGNITO_TAB", true)
                tab.launchUrl(this, loginUri)
            }
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(binding.root, R.string.custom_tab_not_available, Snackbar.LENGTH_LONG).show()
        }
    }
}
