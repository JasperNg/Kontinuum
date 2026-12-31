package ml.docilealligator.infinityforreddit.markdown.spoiler

import org.commonmark.internal.Delimiter
import org.commonmark.node.Node

class SpoilerOpeningBracketStorage {
    private var lastBracket: SpoilerOpeningBracket? = null
    private var currentBlock: Node? = null

    fun clear() {
        lastBracket = null
        currentBlock = null
    }

    fun add(block: Node, node: Node, lastDelimiter: Delimiter?) {
        updateBlock(block)
        lastBracket = SpoilerOpeningBracket(node, lastBracket, lastDelimiter)
    }

    fun pop(block: Node): SpoilerOpeningBracket? {
        updateBlock(block)
        val bracket = lastBracket
        lastBracket = bracket?.previous
        return bracket
    }

    private fun updateBlock(block: Node) {
        if (block !== currentBlock) {
            lastBracket = null
            currentBlock = block
        }
    }
}
