package ml.docilealligator.infinityforreddit.markdown.giphygif

import io.noties.markwon.AbstractMarkwonPlugin
import ml.docilealligator.infinityforreddit.thing.GiphyGif
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import org.commonmark.parser.Parser

class GiphyGifPlugin(giphyGif: GiphyGif?, uploadedImages: List<UploadedImage>?) : AbstractMarkwonPlugin() {
    private val factory = GiphyGifBlockParser.Factory(giphyGif, uploadedImages)

    override fun configureParser(builder: Parser.Builder) {
        builder.customBlockParserFactory(factory)
    }
}
