package ml.docilealligator.infinityforreddit.markdown.uploadedimage

import ml.docilealligator.infinityforreddit.thing.UploadedImage
import org.commonmark.node.Block
import org.commonmark.parser.block.AbstractBlockParser
import org.commonmark.parser.block.AbstractBlockParserFactory
import org.commonmark.parser.block.BlockContinue
import org.commonmark.parser.block.BlockStart
import org.commonmark.parser.block.MatchedBlockParser
import org.commonmark.parser.block.ParserState

class UploadedImageBlockParser(item: UploadedImage) : AbstractBlockParser() {
    private val node = UploadedImageBlock(item)

    override fun getBlock(): Block = node
    override fun tryContinue(parserState: ParserState): BlockContinue? = null

    class Factory : AbstractBlockParserFactory() {
        private var images = emptyMap<String, UploadedImage>()

        override fun tryStart(state: ParserState, matchedBlockParser: MatchedBlockParser): BlockStart? {
            if (images.isEmpty()) return BlockStart.none()
            val match = pattern.find(state.line) ?: return BlockStart.none()
            val image = images[match.groupValues[2]] ?: return BlockStart.none()
            image.setCaption(match.groupValues[1])
            return BlockStart.of(UploadedImageBlockParser(image))
        }

        fun setUploadedImages(uploadedImages: List<UploadedImage>?) {
            if (uploadedImages != null) images = uploadedImages.associateBy { it.imageUrlOrKey }
        }

        private companion object {
            val pattern = Regex("""!\[(.*)]\((\w+)\)""")
        }
    }
}
