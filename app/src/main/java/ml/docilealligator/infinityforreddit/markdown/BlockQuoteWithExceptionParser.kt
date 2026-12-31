package ml.docilealligator.infinityforreddit.markdown

import org.commonmark.internal.util.Parsing
import org.commonmark.node.Block
import org.commonmark.node.BlockQuote
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState

/** A spoiler opener must not start a new quote, but can continue an existing one. */
class BlockQuoteWithExceptionParser : AbstractBlockParser() {
    private val quote = BlockQuote()

    override fun isContainer() = true
    override fun canContain(block: Block) = true
    override fun getBlock() = quote

    override fun tryContinue(state: ParserState): BlockContinue? =
        if (state.hasMarker()) BlockContinue.atColumn(state.contentColumn()) else BlockContinue.none()

    class Factory : AbstractBlockParserFactory() {
        override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
            if (!state.hasMarker() || state.line.getOrNull(state.nextNonSpaceIndex + 1) == '!') {
                return BlockStart.none()
            }
            return BlockStart.of(BlockQuoteWithExceptionParser()).atColumn(state.contentColumn())
        }
    }

    private companion object {
        fun ParserState.hasMarker() =
            indent < Parsing.CODE_BLOCK_INDENT && line.getOrNull(nextNonSpaceIndex) == '>'

        fun ParserState.contentColumn() =
            column + indent + 1 + if (Parsing.isSpaceOrTab(line, nextNonSpaceIndex + 1)) 1 else 0
    }
}
