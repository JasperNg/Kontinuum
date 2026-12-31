package ml.docilealligator.infinityforreddit.markdown.superscript

import org.commonmark.internal.Delimiter
import org.commonmark.node.Node

class SuperscriptOpeningBracket(
    @JvmField val node: Node,
    @JvmField val previous: SuperscriptOpeningBracket?,
    @JvmField val previousDelimiter: Delimiter?,
) {
    @JvmField val start: Int? = null
}
