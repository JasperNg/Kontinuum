package ml.docilealligator.infinityforreddit.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.text.Spanned
import android.util.TypedValue
import android.widget.TextView
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonConfiguration
import io.noties.markwon.core.MarkwonTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.markdown.MarkdownUtils
import ml.docilealligator.infinityforreddit.ui.theme.LocalKontinuumColors

private sealed interface RenderResult {
    data object Loading : RenderResult
    data object Failed : RenderResult
    class Rendered(val renderer: Markwon, val text: Spanned) : RenderResult
}

/**
 * SpoilerParserPlugin has mutable parser state, and a revealed spoiler mutates its span.
 * Build and render in the same background job, with no Activity or TextView captured.
 */
private fun renderMarkdown(
    app: Context,
    markdown: String,
    text: Int,
    link: Int,
    quote: Int,
    spoiler: Int,
): RenderResult {
    val plugin = object : AbstractMarkwonPlugin() {
        override fun configureTheme(builder: MarkwonTheme.Builder) {
            builder.linkColor(link).blockQuoteColor(quote).codeTextColor(text).codeBlockTextColor(text)
        }

        override fun configureConfiguration(builder: MarkwonConfiguration.Builder) {
            builder.linkResolver { view, target ->
                if (target.isNotBlank()) {
                    val intent = Intent(view.context, LinkResolverActivity::class.java).setData(Uri.parse(target))
                    view.context.startActivity(intent)
                }
            }
        }
    }
    return try {
        val renderer = MarkdownUtils.createContentPreviewRedditMarkwon(app, plugin, text, spoiler)
        RenderResult.Rendered(renderer, renderer.toMarkdown(markdown))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: RuntimeException) {
        RenderResult.Failed // Never show the unmasked source.
    } catch (_: StackOverflowError) {
        RenderResult.Failed // Deeply nested Markdown can exhaust a recursive visitor.
    }
}

private fun TextView.clearMarkdown() {
    cancelPendingInputEvents()
    isPressed = false
    clearFocus()
    movementMethod = null
    text = null
    tag = null
    scrollTo(0, 0)
}

/**
 * Renders Reddit inline Markdown, links, quotes and spoilers. Full media and table entries
 * belong to the block renderer. Give lazy items stable keys to keep reveal state item-local.
 */
@Composable
fun MarkdownText(
    markdown: String?,
    modifier: Modifier = Modifier,
    color: Color = LocalKontinuumColors.current.postContent,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
) {
    if (markdown == null || remember(markdown) { markdown.isBlank() }) return
    val app = LocalContext.current.applicationContext
    val colors = LocalKontinuumColors.current
    val link = colors.link.toArgb()
    val quote = colors.commentDepth(0).toArgb()
    val spoiler = colors.spoiler.toArgb()
    val text = color.toArgb()
    val resolver = LocalFontFamilyResolver.current
    val typeface by remember(resolver, style.fontFamily, style.fontWeight, style.fontStyle) {
        resolver.resolve(
            fontFamily = style.fontFamily,
            fontWeight = style.fontWeight ?: FontWeight.Normal,
            fontStyle = style.fontStyle ?: FontStyle.Normal,
        )
    }
    val size = with(LocalDensity.current) {
        (if (style.fontSize.isSp) style.fontSize else 14.sp).toPx()
    }
    // Reset the result synchronously on rebind, before starting the next background job.
    val result = key(app, markdown, text, link, quote, spoiler) {
        produceState<RenderResult>(RenderResult.Loading) {
            value = withContext(Dispatchers.Default) {
                renderMarkdown(app, markdown, text, link, quote, spoiler)
            }
        }.value
    }
    AndroidView(
        modifier = modifier,
        factory = { TextView(it).apply { includeFontPadding = false } },
        onReset = { it.clearMarkdown() },
        onRelease = { it.clearMarkdown() },
        update = { view ->
            if (view.currentTextColor != text) view.setTextColor(text)
            if (view.linkTextColors?.defaultColor != link) view.setLinkTextColor(link)
            if (view.textSize != size) view.setTextSize(TypedValue.COMPLEX_UNIT_PX, size)
            val resolved = typeface as? Typeface
            if (view.typeface !== resolved) view.typeface = resolved
            if (view.tag !== result) {
                when (result) {
                    RenderResult.Loading -> view.clearMarkdown()
                    RenderResult.Failed -> {
                        view.clearMarkdown()
                        view.setText(R.string.hidden)
                    }
                    is RenderResult.Rendered -> result.renderer.setParsedMarkdown(view, result.text)
                }
                view.tag = result
            }
        },
    )
}
