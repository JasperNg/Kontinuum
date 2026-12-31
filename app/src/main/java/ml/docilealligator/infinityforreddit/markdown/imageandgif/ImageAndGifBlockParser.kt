package ml.docilealligator.infinityforreddit.markdown.imageandgif

import java.util.regex.Pattern
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import org.commonmark.node.Block
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState

class ImageAndGifBlockParser(item: MediaMetadata) : AbstractBlockParser() {
    private val node = ImageAndGifBlock(item)

    override fun getBlock(): Block = node
    override fun tryContinue(parserState: ParserState): BlockContinue? = null

    class Factory : AbstractBlockParserFactory() {
        private var media: Map<String, MediaMetadata>? = null

        fun setMediaMetadataMap(mediaMetadataMap: Map<String, MediaMetadata>?) {
            media = mediaMetadataMap
        }

        override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
            val metadata = media ?: return BlockStart.none()
            val line = state.line
            for (pattern in patterns) {
                val matcher = pattern.matcher(line)
                if (!matcher.find()) continue
                // Reddit appends two spaces for a hard break. Keep these images in the block
                // renderer so they respect the media size and comment GIF autoplay settings.
                if ((matcher.end() until line.length).any { !Character.isWhitespace(line[it]) }) continue
                val id = matcher.group(1) ?: continue
                val item = metadata[id] ?: return BlockStart.none()
                return BlockStart.of(ImageAndGifBlockParser(item))
            }
            return BlockStart.none()
        }

        private companion object {
            val patterns = arrayOf(
                Pattern.compile("""!\[.*]\(https://preview.redd.it/(\w+).(jpg|png|jpeg)((\?+[-a-zA-Z0-9()@:%_+.~#?&/=]*)|)\)"""),
                Pattern.compile("""!\[.*]\(https://i.redd.it/(\w+).(jpg|png|jpeg|gif)\)"""),
                Pattern.compile("""!\[gif]\((giphy\|\w+(\|downsized)?)\)"""),
            )
        }
    }
}
