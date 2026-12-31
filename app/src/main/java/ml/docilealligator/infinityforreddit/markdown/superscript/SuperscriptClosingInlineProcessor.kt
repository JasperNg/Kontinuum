package ml.docilealligator.infinityforreddit.markdown.superscript

import io.noties.markwon.inlineparser.InlineParserUtils.mergeChildTextNodes
import io.noties.markwon.inlineparser.InlineProcessor
import org.commonmark.node.Node

class SuperscriptClosingInlineProcessor(private val openings: SuperscriptOpeningStorage) : InlineProcessor() {
    override fun specialCharacter() = ')'

    override fun parse(): Node? {
        val opening = openings.pop(block) ?: return null
        index++

        val result = Superscript().apply { isBracketed = true }
        var child = opening.node.next
        while (child != null) {
            val next = child.next
            result.appendChild(child)
            child = next
        }
        processDelimiters(opening.previousDelimiter)
        mergeChildTextNodes(result)
        opening.node.unlink()
        return result
    }
}
