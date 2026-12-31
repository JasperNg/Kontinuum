package ml.docilealligator.infinityforreddit.markdown.redditheading

import org.commonmark.internal.util.Parsing
import org.commonmark.node.Block
import org.commonmark.node.Heading
import org.commonmark.parser.InlineParser
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState

/** Adapted from CommonMark's HeadingParser. Reddit accepts ATX headings without a space after #. */
class RedditHeadingParser(level: Int, private val content: String) : AbstractBlockParser() {
    private val heading = Heading().also { it.level = level }

    override fun getBlock(): Block = heading
    override fun tryContinue(parserState: ParserState): BlockContinue? = BlockContinue.none()

    override fun parseInlines(inlineParser: InlineParser) {
        inlineParser.parse(content, heading)
    }

    class Factory : AbstractBlockParserFactory() {
        override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
            if (state.indent >= Parsing.CODE_BLOCK_INDENT) return BlockStart.none()

            val line = state.line
            val index = state.nextNonSpaceIndex
            atxHeading(line, index)?.let { return BlockStart.of(it).atIndex(line.length) }

            val marker = line.getOrNull(index)
            val level = when (marker) {
                '=' -> 1
                '-' -> 2
                else -> return BlockStart.none()
            }
            val end = Parsing.skip(marker, line, index + 1, line.length)
            if (Parsing.skipSpaceTab(line, end, line.length) < line.length) return BlockStart.none()
            val paragraph = matchedBlockParser.paragraphContent ?: return BlockStart.none()
            return BlockStart.of(RedditHeadingParser(level, paragraph.toString()))
                .atIndex(line.length)
                .replaceActiveBlockParser()
        }

        private fun atxHeading(line: CharSequence, index: Int): RedditHeadingParser? {
            val start = Parsing.skip('#', line, index, line.length)
            val level = start - index
            if (level !in 1..6) return null
            if (start >= line.length) return RedditHeadingParser(level, "")

            // Only strip trailing hashes preceded by whitespace.
            val beforeSpace = Parsing.skipSpaceTabBackwards(line, line.lastIndex, start)
            val beforeHash = Parsing.skipBackwards('#', line, beforeSpace, start)
            val beforeTrailer = Parsing.skipSpaceTabBackwards(line, beforeHash, start)
            val end = if (beforeTrailer != beforeHash) beforeTrailer else beforeSpace
            return RedditHeadingParser(level, line.substring(start, end + 1))
        }
    }
}
