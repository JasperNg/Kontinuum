package ml.docilealligator.infinityforreddit.markdown.superscript

import io.noties.markwon.inlineparser.InlineProcessor
import org.commonmark.node.Node

class SuperscriptOpeningInlineProcessor(private val openings: SuperscriptOpeningStorage) : InlineProcessor() {
    override fun specialCharacter() = '^'

    override fun parse(): Node? {
        index++
        val next = peek()
        if (next == '\u0000' || Character.isWhitespace(next)) return null
        if (next == '(') {
            index++
            return text("^(").also { openings.add(block, it, lastDelimiter()) }
        }

        val delimiter = lastDelimiter()
        if (delimiter != null && delimiter.canOpen && delimiter.node === block.lastChild &&
            delimiter.delimiterChar == next
        ) {
            index--
            return null
        }
        return Superscript()
    }
}
