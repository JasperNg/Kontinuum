package ml.docilealligator.infinityforreddit.markdown.superscript

import org.commonmark.internal.Delimiter
import org.commonmark.node.Node

class SuperscriptOpeningStorage {
    private var lastBracket: SuperscriptOpeningBracket? = null
    private var currentBlock: Node? = null

    fun clear() {
        lastBracket = null
        currentBlock = null
    }

    fun add(block: Node, node: Node, lastDelimiter: Delimiter?) {
        updateBlock(block)
        lastBracket = SuperscriptOpeningBracket(node, lastBracket, lastDelimiter)
    }

    fun pop(block: Node): SuperscriptOpeningBracket? {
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
