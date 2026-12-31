package ml.docilealligator.infinityforreddit.activities

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.InflateException
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.annotation.RequiresApi
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.FetchMyInfo
import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.asynctasks.ParseAndInsertNewAccount
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.RedditLoginPage
import ml.docilealligator.infinityforreddit.customviews.WebViewRenderProcessGone
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ActivityLoginBinding
import ml.docilealligator.infinityforreddit.events.NewUserLoggedInEvent
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.OAuthLoginHelper
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import ml.docilealligator.infinityforreddit.utils.getChromeCustomTabPackageName
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit
import retrofit2.awaitResponse

class LoginActivity : BaseActivity() {
    @Inject @Named("no_oauth") lateinit var mRetrofit: Retrofit
    @Inject @Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @Inject lateinit var mRedditDataRoomDatabase: RedditDataRoomDatabase
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @Inject lateinit var mExecutor: Executor

    private lateinit var binding: ActivityLoginBinding

    override fun getDefaultSharedPreferences() = mSharedPreferences
    override fun getCurrentAccountSharedPreferences() = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper() = mCustomThemeWrapper

    private var rendererGone = false

    @android.annotation.SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityLoginBinding.inflate(layoutInflater)
            setContentView(binding.root)
        } catch (error: InflateException) {
            Log.e("LoginActivity", "Failed to inflate login", error)
            Toast.makeText(this, R.string.no_system_webview_error, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        applyCustomTheme()

        if (isImmersiveInterfaceRespectForcedEdgeToEdge()) {
            if (isChangeStatusBarIconColor()) addOnOffsetChangedListener(binding.appbarLayoutLoginActivity)
            ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
                val bars = Utils.getInsets(insets, true, isForcedImmersiveInterface())
                setMargins(binding.toolbarLoginActivity, bars.left, bars.top, bars.right, IGNORE_MARGIN)
                binding.linearLayoutLoginActivity.setPadding(bars.left, 0, bars.right, bars.bottom)
                val margin = Utils.convertDpToPixel(16f, this).toInt()
                setMargins(binding.fabLoginActivity, IGNORE_MARGIN, IGNORE_MARGIN,
                    margin + bars.right, margin + bars.bottom)
                WindowInsetsCompat.CONSUMED
            }
        }
        setSupportActionBar(binding.toolbarLoginActivity)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.internetDisconnectedErrorRetryButtonLoginActivity.setOnClickListener { recreate() }
        binding.fabLoginActivity.setOnClickListener {
            if (getChromeCustomTabPackageName(this) == null) {
                Toast.makeText(this, R.string.login_chrome_required, Toast.LENGTH_SHORT).show()
            } else {
                startActivity(Intent(this, LoginChromeCustomTabActivity::class.java))
                finish()
            }
        }
        if (observeLoginExchange()) return
        CookieManager.getInstance().removeAllCookies(null)
        with(binding.webviewLoginActivity) {
            settings.javaScriptEnabled = true
            settings.userAgentString = RedditLoginPage.chromeUserAgent(settings)
            addJavascriptInterface(JsRequestLogger(), "AndroidLogger")
            RedditLoginPage.hideConsentBanner(this)
            webViewClient = LoginClient()
            loadUrl(newLoginUri().toString())
        }
    }

    private inner class LoginClient : WebViewClient() {
        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
            NetworkModule.testRouting?.webResponse(request) ?: super.shouldInterceptRequest(view, request)

        @Deprecated("Required for pre-N WebViews")
        override fun shouldOverrideUrlLoading(view: WebView, url: String?): Boolean {
            if (url == null || !url.startsWith(APIUtils.REDIRECT_URI)) return false
            handleLoginRedirect(Uri.parse(url), mRetrofit, mOauthRetrofit, mRedditDataRoomDatabase, mExecutor)
            return true
        }

        @RequiresApi(Build.VERSION_CODES.O)
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            rendererGone = true
            WebViewRenderProcessGone.closeScreen(this@LoginActivity, view)
            return true
        }

        override fun onPageFinished(view: WebView, url: String?) {
            super.onPageFinished(view, url)
            // Reddit expects the English authorization value even on localized forms.
            view.evaluateJavascript(
                """
                (function() {
                    document.addEventListener('submit', function(e) {
                        if (e.submitter && e.submitter.name === 'authorize') {
                            e.submitter.value = 'Allow';
                        }
                    }, true);
                    if (location.host.indexOf('reddit.com') === -1) return;
                    var t = (document.body ? document.body.innerText : '').trim();
                    if (t.charAt(0) === '{') AndroidLogger.onPossibleErrorPage(t);
                })();
                """.trimIndent(), null
            )
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame && !Utils.isConnectedToInternet(this@LoginActivity)) {
                binding.internetDisconnectedErrorLinearLayoutLoginActivity.visibility = View.VISIBLE
            } else {
                super.onReceivedError(view, request, error)
            }
        }
    }

    private inner class JsRequestLogger {
        @JavascriptInterface
        fun onPossibleErrorPage(body: String?) {
            if (OAuthLoginHelper.looksLikeJsonErrorPage(body)) {
                runOnUiThread { showLoginError(getString(R.string.oauth_error_login_page)) }
            }
        }
    }

    override fun onDestroy() {
        if (::binding.isInitialized && !rendererGone) {
            with(binding.webviewLoginActivity) {
                stopLoading()
                removeJavascriptInterface("AndroidLogger")
                webViewClient = WebViewClient()
                (parent as? ViewGroup)?.removeView(this)
                destroy()
            }
        }
        super.onDestroy()
    }

    override fun applyCustomTheme() = with(binding) {
        val theme = mCustomThemeWrapper
        root.setBackgroundColor(theme.backgroundColor)
        applyAppBarLayoutAndCollapsingToolbarLayoutAndToolbarTheme(appbarLayoutLoginActivity, null, toolbarLoginActivity)
        twoFaInfOTextViewLoginActivity.setTextColor(theme.primaryTextColor)
        val info = Utils.getTintedDrawable(this@LoginActivity, R.drawable.ic_info_preference_day_night_24dp, theme.primaryIconColor)
        twoFaInfOTextViewLoginActivity.setCompoundDrawablesWithIntrinsicBounds(info, null, null, null)
        internetDisconnectedErrorLinearLayoutLoginActivity.setBackgroundColor(theme.backgroundColor)
        internetDisconnectedErrorTextViewLoginActivity.setTextColor(theme.primaryTextColor)
        internetDisconnectedErrorRetryButtonLoginActivity.setTextColor(theme.buttonTextColor)
        internetDisconnectedErrorRetryButtonLoginActivity.setBackgroundColor(theme.colorPrimaryLightTheme)
        applyFABTheme(fabLoginActivity)
        if (typeface != null) {
            twoFaInfOTextViewLoginActivity.typeface = typeface
            internetDisconnectedErrorTextViewLoginActivity.typeface = typeface
            internetDisconnectedErrorRetryButtonLoginActivity.typeface = typeface
        }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId != android.R.id.home) return false
        finish()
        return true
    }
}

internal fun BaseActivity.newLoginUri(): Uri = Uri.parse(APIUtils.OAUTH_URL).buildUpon()
    .appendQueryParameter(APIUtils.CLIENT_ID_KEY, APIUtils.getClientId(applicationContext))
    .appendQueryParameter(APIUtils.RESPONSE_TYPE_KEY, APIUtils.RESPONSE_TYPE)
    .appendQueryParameter(APIUtils.STATE_KEY, OAuthLoginHelper.newPendingState(this))
    .appendQueryParameter(APIUtils.REDIRECT_URI_KEY, APIUtils.REDIRECT_URI)
    .appendQueryParameter(APIUtils.DURATION_KEY, APIUtils.DURATION)
    .appendQueryParameter(APIUtils.SCOPE_KEY, APIUtils.SCOPE)
    .build()

internal fun BaseActivity.showLoginError(message: String) {
    if (isFinishing || isDestroyed) return
    MaterialAlertDialogBuilder(this, R.style.MaterialAlertDialogTheme)
        .setTitle(R.string.oauth_login_failed_title)
        .setMessage(OAuthLoginHelper.warningText(customThemeWrapper.colorAccent, message))
        .setCancelable(false)
        .setPositiveButton(R.string.ok, null)
        .setOnDismissListener { finish() }
        .show()
}

// Both entry points must consume the same single-use state before exchanging any code.
internal fun BaseActivity.handleLoginRedirect(
    uri: Uri,
    retrofit: Retrofit,
    oauth: Retrofit,
    database: RedditDataRoomDatabase,
    executor: Executor,
) {
    fun fail(message: String, duration: Int = Toast.LENGTH_SHORT) {
        Toast.makeText(this, message, duration).show()
        finish()
    }

    if (!uri.isHierarchical) return fail(getString(R.string.something_went_wrong))
    val redirect = OAuthLoginHelper.classifyRedirect(
        uri.getQueryParameter("code"),
        OAuthLoginHelper.consumePendingState(this, uri.getQueryParameter("state")),
        uri.getQueryParameter("error"),
    )
    val code = when (redirect.action) {
        OAuthLoginHelper.RedirectAction.EXCHANGE_CODE -> redirect.authCode
        OAuthLoginHelper.RedirectAction.ACCESS_DENIED -> return fail(getString(R.string.access_denied))
        OAuthLoginHelper.RedirectAction.OAUTH_ERROR ->
            return fail(getString(R.string.oauth_error_reddit_error, redirect.errorValue), Toast.LENGTH_LONG)
        else -> null
    } ?: return fail(getString(R.string.something_went_wrong))

    ViewModelProvider(this)[LoginExchangeViewModel::class.java].exchange(
        applicationContext, code, retrofit, oauth, database, executor, currentAccountSharedPreferences
    )
}

// A rotation in the browser activity must not consume the redirect twice or lose the
// response after its single-use state has been cleared.
internal fun BaseActivity.observeLoginExchange(): Boolean {
    val exchange = ViewModelProvider(this)[LoginExchangeViewModel::class.java]
    exchange.completion.observe(this) { error ->
        if (error != null) Toast.makeText(this, error, Toast.LENGTH_LONG).show()
        finish()
    }
    return exchange.started
}

internal class LoginExchangeViewModel : ViewModel() {
    val completion = MutableLiveData<String?>()
    var started = false
        private set

    fun exchange(
        app: Context,
        code: String,
        retrofit: Retrofit,
        oauth: Retrofit,
        database: RedditDataRoomDatabase,
        executor: Executor,
        preferences: SharedPreferences,
    ) {
        if (started) return
        started = true
        viewModelScope.launch {
            val params = mapOf(
                APIUtils.GRANT_TYPE_KEY to "authorization_code",
                "code" to code,
                APIUtils.REDIRECT_URI_KEY to APIUtils.REDIRECT_URI,
            )
            val result = try {
                val response = retrofit.create(RedditAPI::class.java)
                    .getAccessToken(APIUtils.getHttpBasicAuthHeader(app), params)
                    .awaitResponse()
                OAuthLoginHelper.classifyTokenResponse(response)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                OAuthLoginHelper.classifyThrowable(error)
            }
            val token = result.accessToken
            val refresh = result.refreshToken
            if (!result.isSuccess() || token == null || refresh == null) {
                completion.value = OAuthLoginHelper.describeFailure(app, result)
                return@launch
            }
            val handler = Handler(Looper.getMainLooper())
            FetchMyInfo.fetchAccountInfo(executor, handler, oauth, database, token,
                object : FetchMyInfo.FetchMyInfoListener {
                    override fun onFetchMyInfoSuccess(
                        name: String, profileImageUrl: String, bannerImageUrl: String?, karma: Int, isMod: Boolean,
                    ) {
                        viewModelScope.launch save@ {
                            try {
                                ParseAndInsertNewAccount.parseAndInsertNewAccount(
                                    name, token, refresh, profileImageUrl, bannerImageUrl, karma, isMod,
                                    code, database.accountDao()
                                )
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                completion.value = app.getString(R.string.something_went_wrong)
                                return@save
                            }
                            preferences.edit()
                                .putString(SharedPreferencesUtils.ACCESS_TOKEN, token)
                                .putString(SharedPreferencesUtils.ACCOUNT_NAME, name)
                                .putString(SharedPreferencesUtils.ACCOUNT_IMAGE_URL, profileImageUrl)
                                .remove(SharedPreferencesUtils.SUBSCRIBED_THINGS_SYNC_TIME)
                                .apply()
                            EventBus.getDefault().post(NewUserLoggedInEvent())
                            completion.value = null
                        }
                    }

                    override fun onFetchMyInfoFailed(parseFailed: Boolean) {
                        completion.value = app.getString(
                            if (parseFailed) R.string.parse_user_info_error else R.string.cannot_fetch_user_info
                        )
                    }
                })
        }
    }
}
