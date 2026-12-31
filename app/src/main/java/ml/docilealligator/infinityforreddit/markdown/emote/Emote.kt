package ml.docilealligator.infinityforreddit.markdown.emote

import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import org.commonmark.node.CustomNode

class Emote(val mediaMetadata: MediaMetadata, val title: String?) : CustomNode() {
    override fun toStringAttributes() = "destination=${mediaMetadata.original.url}, title=$title"
}
