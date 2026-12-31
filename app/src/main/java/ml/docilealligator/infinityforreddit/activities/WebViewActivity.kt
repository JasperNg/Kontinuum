@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package ml.docilealligator.infinityforreddit.activities

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebView
import android.webkit.WebResourceRequest
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LollipopBugFixedWebView
import ml.docilealligator.infinityforreddit.customviews.WebViewRenderProcessGone
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.ui.components.*
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils

class WebViewActivity : BaseActivity() {
    @Inject @Named("default") lateinit var mSharedPreferences: SharedPreferences
    @Inject @Named("current_account") lateinit var mCurrentAccountSharedPreferences: SharedPreferences
    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private var browser: LollipopBugFixedWebView? = null
    private var url = ""
    private var pageTitle by mutableStateOf("")

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        (application as Infinity).appComponent.inject(this)
        setImmersiveModeNotApplicableBelowAndroid16()
        super.onCreate(savedInstanceState)
        url = intent.dataString.orEmpty()
        pageTitle = url
        val view = try {
            LollipopBugFixedWebView(this)
        } catch (error: RuntimeException) {
            Log.e("WebViewActivity", "Cannot create WebView", error)
            Toast.makeText(this, R.string.no_system_webview_error, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        browser = view
        view.setAnonymous(accessToken == null)
        view.settings.javaScriptEnabled = true
        view.settings.domStorageEnabled = true
        view.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest) =
                NetworkModule.testRouting?.webResponse(request) ?: super.shouldInterceptRequest(view, request)

            override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                this@WebViewActivity.url = url
                pageTitle = url
            }

            override fun onPageFinished(view: WebView, url: String) {
                pageTitle = view.title ?: url
            }

            @RequiresApi(Build.VERSION_CODES.O)
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                browser = null
                WebViewRenderProcessGone.closeScreen(this@WebViewActivity, view)
                return true
            }
        }
        if (savedInstanceState == null || view.restoreState(savedInstanceState) == null) {
            view.loadUrl(url)
        } else {
            url = view.url ?: url
            pageTitle = view.title ?: url
        }
        setUtilityContent { Screen() }
    }

    @Composable
    private fun Screen() {
        val view = browser ?: return
        BackHandler { if (view.canGoBack()) view.goBack() else finish() }
        KontinuumScaffold(topBar = {
            KontinuumTopAppBar(pageTitle, navigationIcon = {
                IconButton(onClick = ::finish) {
                    Icon(painterResource(R.drawable.ic_close_24dp), stringResource(R.string.action_back_content_description))
                }
            }, actions = {
                var expanded by remember { mutableStateOf(false) }
                IconButton(onClick = { expanded = true }) {
                    Icon(painterResource(R.drawable.ic_more_vert_grey_24dp), stringResource(R.string.action_more_options))
                }
                DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                    for (action in listOf(R.string.action_refresh, R.string.action_share_link,
                        R.string.action_copy_link, R.string.action_open_external_browser)) {
                        DropdownMenuItem(text = { Text(stringResource(action)) }, onClick = {
                            expanded = false
                            when (action) {
                                R.string.action_refresh -> view.reload()
                                R.string.action_share_link -> shareLink(url)
                                R.string.action_copy_link -> copyLink(url)
                                else -> openExternal()
                            }
                        })
                    }
                }
            })
        }) { padding ->
            AndroidView(factory = { view }, modifier = Modifier.padding(padding).fillMaxSize(),
                onRelease = { releaseBrowser() })
        }
    }

    private fun openExternal() {
        try {
            val target = RedditLinkUtils.applyBrowserDomain(mSharedPreferences, url)
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_activity_found_for_external_browser, Toast.LENGTH_SHORT).show()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        browser?.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    private fun releaseBrowser() {
        val view = browser ?: return
        browser = null
        (view.parent as? ViewGroup)?.removeView(view)
        view.stopLoading()
        view.destroy()
    }

    override fun onDestroy() {
        releaseBrowser()
        super.onDestroy()
    }

    override fun getDefaultSharedPreferences(): SharedPreferences = mSharedPreferences
    override fun getCurrentAccountSharedPreferences(): SharedPreferences = mCurrentAccountSharedPreferences
    override fun getCustomThemeWrapper(): CustomThemeWrapper = mCustomThemeWrapper
    override fun applyCustomTheme() = Unit
}
