package ml.docilealligator.infinityforreddit.markdown.imageandgif

import io.noties.markwon.AbstractMarkwonPlugin
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import org.commonmark.parser.Parser

class ImageAndGifPlugin : AbstractMarkwonPlugin() {
    private val factory = ImageAndGifBlockParser.Factory()

    override fun configureParser(builder: Parser.Builder) {
        builder.customBlockParserFactory(factory)
    }

    fun setMediaMetadataMap(mediaMetadataMap: Map<String, MediaMetadata>?) {
        factory.setMediaMetadataMap(mediaMetadataMap)
    }
}
