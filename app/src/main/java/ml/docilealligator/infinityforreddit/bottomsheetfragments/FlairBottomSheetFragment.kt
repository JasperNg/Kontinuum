package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.style.ImageSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.unit.em
import androidx.core.text.HtmlCompat
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import java.util.concurrent.Executor
import javax.inject.Inject
import javax.inject.Named
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.events.FlairSelectedEvent
import ml.docilealligator.infinityforreddit.subreddit.FetchFlairs
import ml.docilealligator.infinityforreddit.subreddit.Flair
import ml.docilealligator.infinityforreddit.ui.components.KontinuumTextInputDialog
import org.greenrobot.eventbus.EventBus
import retrofit2.Retrofit

class FlairBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_SUBREDDIT_NAME = "ESN"
        const val EXTRA_CALLING_FRAGMENT_ID = "ECFI"
        const val EXTRA_SHOW_REMOVE_FLAIR_OPTION = "ESRFO"
    }

    fun interface FlairSelectionCallback {
        fun flairSelected(flair: Flair)
    }

    @field:Inject @field:Named("oauth") lateinit var mOauthRetrofit: Retrofit
    @field:Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper
    @field:Inject lateinit var mExecutor: Executor

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? BaseActivity ?: return invalidSheet()
        val args = arguments ?: return invalidSheet()
        val subreddit = args.getString(EXTRA_SUBREDDIT_NAME)?.takeIf { it.isNotBlank() } ?: return invalidSheet()
        (host.application as Infinity).appComponent.inject(this)
        val caller = args.getLong(EXTRA_CALLING_FRAGMENT_ID, -1)
        return sheetView {
            FlairSheetContent(subreddit, host.accessToken, args.getBoolean(EXTRA_SHOW_REMOVE_FLAIR_OPTION)) { flair ->
                finishAction {
                    if (caller > 0 || flair == null) {
                        EventBus.getDefault().post(FlairSelectedEvent(caller, flair ?: Flair("", "", "", false)))
                    } else {
                        (host as? FlairSelectionCallback)?.flairSelected(flair)
                    }
                }
            }
        }
    }

    private suspend fun loadFlairs(subreddit: String, token: String?): List<Flair>? =
        suspendCancellableCoroutine { continuation ->
            FetchFlairs.fetchFlairsInSubreddit(
                mExecutor, Handler(Looper.getMainLooper()), mOauthRetrofit, token, subreddit,
                object : FetchFlairs.FetchFlairsInSubredditListener {
                    override fun fetchSuccessful(flairs: List<Flair>?) = continuation.resume(flairs.orEmpty())
                    override fun fetchFailed() = continuation.resume(null)
                },
            )
        }

    @Composable
    private fun FlairSheetContent(subreddit: String, token: String?, allowRemove: Boolean, select: (Flair?) -> Unit) {
        var attempt by remember { mutableIntStateOf(0) }
        var loading by remember { mutableStateOf(true) }
        var flairs by remember { mutableStateOf<List<Flair>?>(null) }
        var editing by rememberSaveable { mutableStateOf<Flair?>(null) }
        LaunchedEffect(attempt) {
            loading = true
            flairs = loadFlairs(subreddit, token)
            loading = false
        }
        SheetList {
            if (allowRemove) {
                action(R.string.remove_flair, R.drawable.ic_remove_24dp, destructive = true) { select(null) }
            }
            when {
                loading -> item("loading", contentType = "progress") { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                flairs == null -> action(R.string.error_loading_flairs, R.drawable.ic_refresh_day_night_24dp) { attempt++ }
                flairs.isNullOrEmpty() -> heading(getString(R.string.no_flair))
                else -> itemsIndexed(flairs.orEmpty(), key = { i, f -> "$i-${f.id}" }, contentType = { _, _ -> "flair" }) { _, flair ->
                    ListItem(
                        headlineContent = { FlairLabel(flair) },
                        trailingContent = {
                            if (flair.isEditable) {
                                IconButton(onClick = { editing = flair }) {
                                    Icon(painterResource(R.drawable.ic_edit_day_night_24dp), stringResource(R.string.edit_flair))
                                }
                            }
                        },
                        modifier = Modifier.clickable {
                            if (flair.isEditable && flair.text.isEmpty()) editing = flair else select(flair)
                        },
                    )
                }
            }
        }
        editing?.let { flair ->
            KontinuumTextInputDialog(
                title = stringResource(R.string.edit_flair),
                initialValue = flair.text,
                onDismissRequest = { editing = null },
                onConfirm = { select(Flair(flair.id, it, "", flair.isEditable)) },
            )
        }
    }

    @OptIn(ExperimentalGlideComposeApi::class)
    @Composable
    private fun FlairLabel(flair: Flair) {
        if (flair.htmlText.isEmpty()) {
            Text(flair.text.ifEmpty { stringResource(R.string.edit_flair) })
            return
        }
        val (label, images) = remember(flair.htmlText) {
            val rich = HtmlCompat.fromHtml(flair.htmlText, HtmlCompat.FROM_HTML_MODE_LEGACY)
            val inline = mutableMapOf<String, InlineTextContent>()
            val text = buildAnnotatedString {
                var cursor = 0
                for (span in rich.getSpans(0, rich.length, ImageSpan::class.java).sortedBy { rich.getSpanStart(it) }) {
                    val url = span.source ?: continue
                    append(rich.subSequence(cursor, rich.getSpanStart(span)).toString())
                    inline[url] = InlineTextContent(Placeholder(1.5.em, 1.5.em, PlaceholderVerticalAlign.Center)) {
                        GlideImage(url, null, Modifier.fillMaxSize())
                    }
                    appendInlineContent(url)
                    cursor = rich.getSpanEnd(span)
                }
                append(rich.subSequence(cursor, rich.length).toString())
            }
            text to inline
        }
        Text(label, modifier = Modifier.semantics { contentDescription = flair.text }, inlineContent = images)
    }
}
