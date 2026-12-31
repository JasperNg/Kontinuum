package ml.docilealligator.infinityforreddit.markdown.spoiler

import io.noties.markwon.inlineparser.InlineParserUtils.mergeChildTextNodes
import io.noties.markwon.inlineparser.InlineProcessor
import org.commonmark.node.Node

class SpoilerClosingInlineProcessor(private val openings: SpoilerOpeningBracketStorage) : InlineProcessor() {
    override fun specialCharacter() = '!'

    override fun parse(): Node? {
        index++
        if (peek() != '<') return null
        index++
        val opening = openings.pop(block) ?: return null

        val result = SpoilerNode()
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
