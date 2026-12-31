package ml.docilealligator.infinityforreddit.markdown.spoiler

import io.noties.markwon.inlineparser.InlineProcessor
import org.commonmark.node.Node

class SpoilerOpeningInlineProcessor(private val openings: SpoilerOpeningBracketStorage) : InlineProcessor() {
    override fun specialCharacter() = '>'

    override fun parse(): Node? {
        index++
        if (peek() != '!') return null
        index++
        return text(">!").also { openings.add(block, it, lastDelimiter()) }
    }
}
