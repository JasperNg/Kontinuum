package ml.docilealligator.infinityforreddit.markdown.spoiler

import org.commonmark.internal.Delimiter
import org.commonmark.node.Node

class SpoilerOpeningBracket(
    @JvmField val node: Node,
    @JvmField val previous: SpoilerOpeningBracket?,
    @JvmField val previousDelimiter: Delimiter?,
)
