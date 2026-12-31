package ml.docilealligator.infinityforreddit.markdown.uploadedimage

import io.noties.markwon.AbstractMarkwonPlugin
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import org.commonmark.parser.Parser

class UploadedImagePlugin : AbstractMarkwonPlugin() {
    private val factory = UploadedImageBlockParser.Factory()

    override fun configureParser(builder: Parser.Builder) {
        builder.customBlockParserFactory(factory)
    }

    fun setUploadedImages(uploadedImages: List<UploadedImage>) {
        factory.setUploadedImages(uploadedImages)
    }
}
