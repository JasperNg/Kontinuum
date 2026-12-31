package ml.docilealligator.infinityforreddit.markdown.emote

import io.noties.markwon.inlineparser.InlineParserUtils.mergeChildTextNodes
import io.noties.markwon.inlineparser.InlineProcessor
import java.util.regex.Pattern
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceLookup
import ml.docilealligator.infinityforreddit.markdown.commentface.CommentFaceNode
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import org.commonmark.internal.Bracket
import org.commonmark.internal.util.Escaping
import org.commonmark.node.Link
import org.commonmark.node.LinkReferenceDefinition
import org.commonmark.node.Node

class EmoteCloseBracketInlineProcessor : InlineProcessor() {
    private var media: Map<String, MediaMetadata>? = null
    private var faces: CommentFaceLookup? = null

    fun setMediaMetadataMap(mediaMetadataMap: Map<String, MediaMetadata>?) {
        media = mediaMetadataMap
    }

    // Faces are specific to the subreddit and rebound for each body. Null disables them.
    fun setCommentFaceLookup(commentFaceLookup: CommentFaceLookup?) {
        faces = commentFaceLookup
    }

    override fun specialCharacter() = ']'

    override fun parse(): Node {
        index++
        val start = index
        val opener = lastBracket() ?: return text("]")
        if (!opener.allowed) return literal(start)

        var destination: String? = null
        var title: String? = null
        if (peek() == '(') {
            index++
            spnl()
            val url = parseLinkDestination()
            if (url != null) {
                spnl()
                // An inline title must be preceded by whitespace.
                if (whitespace.matcher(input).region(index - 1, index).matches()) {
                    title = parseLinkTitle()
                    spnl()
                }
                if (peek() == ')') {
                    index++
                    destination = url
                } else {
                    index = start
                }
            }
        }

        if (destination == null) {
            val definition = reference(opener, start) ?: return literal(start)
            destination = definition.destination ?: return literal(start)
            title = definition.title
        }

        val result: Node = if (opener.image) {
            val metadata = media?.get(destination) ?: return literal(start)
            Emote(metadata, title)
        } else {
            // Check for caption text before moving the link's children under the face.
            val face = faces?.find(destination, title, opener.node.next != null)
            if (face != null) CommentFaceNode(face, destination, title) else Link(destination, title)
        }

        var child = opener.node.next
        while (child != null) {
            val next = child.next
            result.appendChild(child)
            child = next
        }
        processDelimiters(opener.previousDelimiter)
        mergeChildTextNodes(result)
        opener.node.unlink()
        removeLastBracket()

        // A link cannot contain another link.
        if (!opener.image) {
            var bracket = lastBracket()
            while (bracket != null) {
                if (!bracket.image) bracket.allowed = false
                bracket = bracket.previous
            }
        }
        return result
    }

    private fun reference(opener: Bracket, start: Int): LinkReferenceDefinition? {
        val before = index
        parseLinkLabel()
        val label = when {
            index - before > 2 -> input.substring(before, index)
            !opener.bracketAfter -> input.substring(opener.index, start)
            else -> return null
        }
        return context.getLinkReferenceDefinition(Escaping.normalizeReference(label))
    }

    private fun literal(start: Int): Node {
        index = start
        removeLastBracket()
        return text("]")
    }

    private companion object {
        val whitespace = Pattern.compile("\\s+")
    }
}
