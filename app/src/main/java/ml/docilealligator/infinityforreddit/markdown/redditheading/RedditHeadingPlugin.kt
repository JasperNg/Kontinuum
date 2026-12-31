package ml.docilealligator.infinityforreddit.markdown.redditheading

import io.noties.markwon.AbstractMarkwonPlugin
import org.commonmark.parser.Parser

class RedditHeadingPlugin : AbstractMarkwonPlugin() {
    override fun configureParser(builder: Parser.Builder) {
        builder.customBlockParserFactory(RedditHeadingParser.Factory())
    }

    companion object {
        @JvmStatic
        fun create() = RedditHeadingPlugin()
    }
}
