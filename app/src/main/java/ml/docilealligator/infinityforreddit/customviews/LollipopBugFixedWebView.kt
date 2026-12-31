package ml.docilealligator.infinityforreddit.customviews

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.util.AttributeSet
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.webkit.WebView

class LollipopBugFixedWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.webViewStyle,
) : WebView(fixedContext(context), attrs, defStyleAttr) {
    private var anonymous = false

    fun setAnonymous(isAnonymous: Boolean) {
        anonymous = isAnonymous
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val connection = super.onCreateInputConnection(outAttrs)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && anonymous) {
            outAttrs.imeOptions = outAttrs.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        }
        return connection
    }
}

// WebView needs an independent configuration on Android 5.0 and 5.1.
private fun fixedContext(context: Context): Context = when (Build.VERSION.SDK_INT) {
    Build.VERSION_CODES.LOLLIPOP, Build.VERSION_CODES.LOLLIPOP_MR1 ->
        context.createConfigurationContext(Configuration())
    else -> context
}
