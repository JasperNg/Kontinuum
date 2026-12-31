package ml.docilealligator.infinityforreddit.markdown.spoiler

import android.text.SpannableStringBuilder
import android.text.Spanned
import android.widget.TextView
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.MarkwonPlugin
import io.noties.markwon.MarkwonSpansFactory
import io.noties.markwon.MarkwonVisitor
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin
import ml.docilealligator.infinityforreddit.markdown.BlockQuoteWithExceptionParser
import ml.docilealligator.infinityforreddit.markdown.CoreBlockTypes
import org.commonmark.node.BlockQuote
import org.commonmark.node.HtmlBlock
import org.commonmark.node.Node
import org.commonmark.parser.Parser

class SpoilerParserPlugin(private val textColor: Int, private val backgroundColor: Int) : AbstractMarkwonPlugin() {
    private val openings = SpoilerOpeningBracketStorage()

    override fun configureSpansFactory(builder: MarkwonSpansFactory.Builder) {
        builder.setFactory(SpoilerNode::class.java) { _, _ -> SpoilerSpan(textColor, backgroundColor) }
    }

    override fun configureVisitor(builder: MarkwonVisitor.Builder) {
        var depth = 0
        builder.on(SpoilerNode::class.java) { visitor, node ->
            val start = visitor.length()
            depth++
            visitor.visitChildren(node)
            depth--
            if (depth == 0) visitor.setSpansForNode(node, start)
        }
    }

    override fun afterRender(node: Node, visitor: MarkwonVisitor) = openings.clear()

    override fun configure(registry: MarkwonPlugin.Registry) {
        registry.require(MarkwonInlineParserPlugin::class.java) { plugin ->
            plugin.factoryBuilder().addInlineProcessor(SpoilerOpeningInlineProcessor(openings))
            plugin.factoryBuilder().addInlineProcessor(SpoilerClosingInlineProcessor(openings))
        }
    }

    override fun configureParser(builder: Parser.Builder) {
        builder.customBlockParserFactory(BlockQuoteWithExceptionParser.Factory())
        CoreBlockTypes.disable(builder, HtmlBlock::class.java)
        CoreBlockTypes.disable(builder, BlockQuote::class.java)
    }

    override fun afterSetText(textView: TextView) {
        val text = textView.text as? Spanned ?: return
        val spans = text.getSpans(0, text.length, SpoilerSpan::class.java)
        if (spans.isEmpty()) return

        // Markwon applies spans in reverse order. Reapply spoilers last so links and code stay hidden.
        val reordered = SpannableStringBuilder(text)
        for (span in spans) {
            reordered.removeSpan(span)
            reordered.setSpan(span, text.getSpanStart(span), text.getSpanEnd(span), text.getSpanFlags(span))
        }
        textView.text = reordered
        SpoilerMaskDrawable.attachTo(textView)
    }

    companion object {
        @JvmStatic
        fun create(textColor: Int, backgroundColor: Int) = SpoilerParserPlugin(textColor, backgroundColor)
    }
}
