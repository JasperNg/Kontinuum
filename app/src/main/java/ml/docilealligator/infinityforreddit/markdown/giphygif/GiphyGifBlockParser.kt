package ml.docilealligator.infinityforreddit.markdown.giphygif

import ml.docilealligator.infinityforreddit.thing.GiphyGif
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import org.commonmark.node.Block
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState

class GiphyGifBlockParser(item: GiphyGif) : AbstractBlockParser() {
    private val node = GiphyGifBlock(item)

    override fun getBlock(): Block = node
    override fun tryContinue(parserState: ParserState): BlockContinue? = null

    class Factory(private val giphyGif: GiphyGif?, uploadedImages: List<UploadedImage>?) : AbstractBlockParserFactory() {
        // Editing an existing comment can supply the GIF as an uploaded image.
        private val uploadedNames = uploadedImages?.mapTo(mutableSetOf()) { it.imageName }.orEmpty()

        override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
            if (giphyGif == null && uploadedNames.isEmpty()) return BlockStart.none()
            val line = state.line
            if (!pattern.containsMatchIn(line)) return BlockStart.none()
            val start = line.lastIndexOf('(')
            val end = line.indexOf(')', start)
            if (start <= 0 || end <= start) return BlockStart.none()
            val id = line.substring(start + 1, end)
            val gif = when {
                giphyGif != null && giphyGif.id == id -> giphyGif
                id in uploadedNames -> GiphyGif(id, false)
                else -> return BlockStart.none()
            }
            return BlockStart.of(GiphyGifBlockParser(gif))
        }

        private companion object {
            val pattern = Regex("""!\[gif]\(giphy\|\w+\|downsized\)""")
        }
    }
}
