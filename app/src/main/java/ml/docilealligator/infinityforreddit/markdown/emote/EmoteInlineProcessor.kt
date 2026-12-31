package ml.docilealligator.infinityforreddit.markdown.emote

import io.noties.markwon.inlineparser.InlineProcessor
import org.commonmark.internal.Bracket
import org.commonmark.node.Node

class EmoteInlineProcessor : InlineProcessor() {
    override fun specialCharacter() = '!'

    override fun parse(): Node? {
        index++
        if (peek() != '[') return null
        val start = index++
        val node = text("![")
        addBracket(Bracket.image(node, start, lastBracket(), lastDelimiter()))
        return node
    }
}
