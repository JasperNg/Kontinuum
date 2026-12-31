package ml.docilealligator.infinityforreddit.markdown.superscript

import android.text.Spannable
import android.text.Spanned
import android.widget.TextView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonPlugin
import io.noties.markwon.MarkwonSpansFactory
import io.noties.markwon.MarkwonVisitor
import io.noties.markwon.core.spans.CodeSpan
import io.noties.markwon.core.spans.TextViewSpan
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin
import ml.docilealligator.infinityforreddit.markdown.spoiler.SpoilerNode
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.node.Link
import org.commonmark.node.Node
import org.commonmark.node.Paragraph

class SuperscriptPlugin : AbstractMarkwonPlugin() {
    private val brackets = SuperscriptOpeningStorage()
    private val openings = mutableListOf<SuperscriptOpening>()

    override fun configure(registry: MarkwonPlugin.Registry) {
        registry.require(MarkwonInlineParserPlugin::class.java) { plugin ->
            plugin.factoryBuilder().addInlineProcessor(SuperscriptOpeningInlineProcessor(brackets))
            plugin.factoryBuilder().addInlineProcessor(SuperscriptClosingInlineProcessor(brackets))
        }
    }

    override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
        builder.setFactory(Superscript::class.java) { _, _ -> SuperscriptSpan(true) }
    }

    override fun configureVisitor(builder: MarkwonVisitor.Builder) {
        var depth = 0
        builder.on(Superscript::class.java) { visitor, node ->
            if (!node.hasContent()) return@on
            var start = visitor.length()
            if (!node.isBracketed) {
                // Table cells render separately. Leave a marker to find this opening in beforeSetText.
                visitor.builder().setSpan(SuperscriptSpan(false), start, start + 1)
                openings.add(SuperscriptOpening(node, start))
                return@on
            }

            depth++
            visitor.visitChildren(node)
            depth--
            if (depth != 0) return@on

            val end = visitor.builder().length
            for (span in visitor.builder().getSpans(start, end)) {
                if (span.what is CodeSpan) {
                    if (span.end <= end) visitor.builder().setSpan(SuperscriptSpan(true), start, span.start)
                    start = span.end
                }
            }
            if (start < end) visitor.setSpansForNode(node, start)
        }
    }

    // A bare caret applies to subsequent siblings. Bracketed superscripts, links and spoilers
    // contain their own text. Consecutive carets need only one pass over their siblings.
    private fun Node.hasContent(): Boolean {
        var child = if (this is Superscript && !isBracketed) next else firstChild
        while (child != null) {
            when (child) {
                is Superscript -> if (child.isBracketed && child.hasContent()) return true
                is Link, is SpoilerNode -> if (child.hasContent()) return true
                else -> return true
            }
            child = child.next
        }
        return false
    }

    override fun afterRender(node: Node, visitor: MarkwonVisitor) = brackets.clear()

    override fun beforeSetText(textView: TextView, markdown: Spanned) {
        if (openings.isEmpty() || markdown !is Spannable) return
        val all = markdown.getSpans(0, markdown.length, Any::class.java)
        val spans = ArrayList<SpanInfo>(all.size)
        for (i in all.indices.reversed()) {
            val span = all[i]
            spans.add(SpanInfo(span, markdown.getSpanStart(span), markdown.getSpanEnd(span)))
        }

        var processed = 0
        for (i in openings.indices) {
            val opening = openings[i]
            val marker = spans.firstOrNull {
                it.what is SuperscriptSpan && !it.what.isBracketed && opening.start in it.start..it.end
            } ?: break
            markdown.removeSpan(marker.what)
            spans.remove(marker)
            processed++

            val next = openings.getOrNull(i + 1)?.takeIf { it.node.parent === opening.node.parent }
            if (opening.start >= markdown.length || next?.start == opening.start) continue
            if (Character.isWhitespace(markdown[opening.start]) && spans.codeAt(opening.start) == null) continue
            markdown.raiseWord(opening, next, spans)
        }
        openings.subList(0, processed).clear()
    }

    private fun Spannable.raiseWord(
        opening: SuperscriptOpening,
        next: SuperscriptOpening?,
        spans: List<SpanInfo>,
    ) {
        val parent = opening.node.parent
        val delimited = parent != null && parent !is Paragraph && parent !is TableCell
        var start = opening.start
        var index = start
        while (index <= length) {
            val code = spans.codeAt(index)
            val boundary = spans.firstOrNull {
                (it.end == index || it.start == index) && it.what.javaClass != CodeSpan::class.java &&
                    it.what !is SuperscriptSpan && it.what.javaClass != TextViewSpan::class.java
            }
            // Stop at the end of enclosing emphasis or another delimiter that contains the caret.
            val inside = boundary != null && start != index && index == boundary.end &&
                (start > boundary.start || delimited)
            if (code != null) {
                if (start < index) setSpan(SuperscriptSpan(), start, index, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                index = code.end
                if (endsWord(index) || index == next?.start || inside) return
                start = index
            } else if (endsWord(index) || inside) {
                setSpan(SuperscriptSpan(), start, index, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                return
            }
            index++
        }
    }

    private fun CharSequence.endsWord(index: Int): Boolean {
        val char = getOrNull(index) ?: return true
        return char == '\u0000' || Character.isWhitespace(char)
    }

    private fun List<SpanInfo>.codeAt(index: Int) = firstOrNull {
        it.what.javaClass == CodeSpan::class.java && index in it.start..it.end
    }

    private class SpanInfo(val what: Any, val start: Int, val end: Int)

    companion object {
        @JvmStatic
        fun create() = SuperscriptPlugin()
    }
}
