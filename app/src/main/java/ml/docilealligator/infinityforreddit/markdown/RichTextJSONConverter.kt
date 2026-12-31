package ml.docilealligator.infinityforreddit.markdown

import android.content.Context
import io.noties.markwon.MarkwonReducer
import ml.docilealligator.infinityforreddit.markdown.giphygif.GiphyGifBlock
import ml.docilealligator.infinityforreddit.markdown.giphygif.GiphyGifPlugin
import ml.docilealligator.infinityforreddit.markdown.spoiler.SpoilerNode
import ml.docilealligator.infinityforreddit.markdown.superscript.Superscript
import ml.docilealligator.infinityforreddit.markdown.uploadedimage.UploadedImageBlock
import ml.docilealligator.infinityforreddit.markdown.uploadedimage.UploadedImagePlugin
import ml.docilealligator.infinityforreddit.thing.GiphyGif
import ml.docilealligator.infinityforreddit.thing.UploadedImage
import org.commonmark.ext.gfm.strikethrough.Strikethrough
import org.commonmark.ext.gfm.tables.TableBlock
import org.commonmark.ext.gfm.tables.TableBody
import org.commonmark.ext.gfm.tables.TableCell
import org.commonmark.ext.gfm.tables.TableHead
import org.commonmark.ext.gfm.tables.TableRow
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.CustomBlock
import org.commonmark.node.CustomNode
import org.commonmark.node.Document
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.HardLineBreak
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.IndentedCodeBlock
import org.commonmark.node.Link
import org.commonmark.node.LinkReferenceDefinition
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.SoftLineBreak
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak
import org.commonmark.node.Visitor
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Converts CommonMark nodes to Reddit's rich text JSON for posts and comments. */
class RichTextJSONConverter : Visitor {
    private var document = JSONArray()
    private var nesting = 0
    private var content = document
    private val text = StringBuilder()
    private val formats = mutableListOf<JSONArray>()

    @Throws(JSONException::class)
    fun constructRichTextJSON(context: Context, markdown: String, uploadedImages: List<UploadedImage>): String =
        convert(context, markdown, uploadedImages, null)

    @Throws(JSONException::class)
    fun constructRichTextJSON(
        context: Context,
        markdown: String,
        uploadedImages: List<UploadedImage>,
        giphyGif: GiphyGif?,
    ): String {
        // Editing a comment may supply a GIF through uploadedImages alone.
        return convert(context, markdown, uploadedImages, GiphyGifPlugin(giphyGif, uploadedImages))
    }

    private fun convert(
        context: Context,
        markdown: String,
        uploadedImages: List<UploadedImage>,
        gifPlugin: GiphyGifPlugin?,
    ): String {
        val images = UploadedImagePlugin().apply { setUploadedImages(uploadedImages) }
        val markwon = MarkdownUtils.createContentSubmissionRedditMarkwon(context, images, gifPlugin)
        val nodes = MarkwonReducer.directChildren().reduce(markwon.parse(markdown))
        return constructRichTextJSON(nodes).toString()
    }

    @Throws(JSONException::class)
    fun constructRichTextJSON(nodes: List<Node>): JSONObject {
        try {
            for (node in nodes) node.accept(this)
            return JSONObject().put(DOCUMENT, document)
        } finally {
            // A second conversion must not append to a previously returned document.
            document = JSONArray()
            content = document
            resetText()
        }
    }

    private fun element(type: String) = JSONObject().put(TYPE, type)

    private inline fun Node.forEachChild(action: (Node) -> Unit) {
        var child = firstChild
        while (child != null) {
            val next = child.next
            action(child)
            child = next
        }
    }

    private fun visitChildren(node: Node) = node.forEachChild { it.accept(this) }

    private inline fun nestedContent(visit: () -> Unit): JSONArray {
        if (nesting >= 128) throw JSONException("Too many nested markdown blocks")
        val parent = content
        content = JSONArray()
        nesting++
        try {
            visit()
            return content
        } finally {
            nesting--
            content = parent
        }
    }

    private fun children(node: Node) = nestedContent { visitChildren(node) }

    private fun resetText() {
        formats.clear()
        text.clear()
    }

    private fun JSONObject.addFormats() {
        if (formats.isNotEmpty()) put(FORMAT, JSONArray(formats))
    }

    private fun flushText(target: JSONArray, raw: Boolean = false) {
        if (text.isNotEmpty()) {
            val item = element(if (raw) RAW_E else TEXT_E).put(TEXT, text.toString())
            if (!raw) item.addFormats()
            target.put(item)
        }
        resetText()
    }

    private fun appendFormatted(literal: String, format: Int) {
        if (format > 0) formats.add(JSONArray().put(format).put(text.length).put(literal.length))
        text.append(literal)
    }

    private fun appendFormatted(node: Node) {
        var leaf = node
        var format = 0
        while (true) {
            val child = leaf.firstChild ?: break
            format += when (leaf) {
                is StrongEmphasis -> BOLD
                is Emphasis -> ITALICS
                is Strikethrough -> STRIKETHROUGH
                is Superscript -> SUPERSCRIPT
                is Code -> INLINE_CODE
                else -> 0
            }
            leaf = child
        }
        if (leaf is Text) appendFormatted(leaf.literal, format)
    }

    override fun visit(blockQuote: BlockQuote) {
        content.put(element(BLOCKQUOTE_E).put(CONTENT, children(blockQuote)))
    }

    override fun visit(bulletList: BulletList) = addList(bulletList, ordered = false)

    override fun visit(orderedList: OrderedList) = addList(orderedList, ordered = true)

    private fun addList(node: Node, ordered: Boolean) {
        content.put(element(LIST_E).put(CONTENT, children(node)).put(IS_ORDERED_LIST, ordered))
    }

    override fun visit(listItem: ListItem) {
        content.put(element(LIST_ITEM_E).put(CONTENT, children(listItem)))
    }

    override fun visit(code: Code) = appendFormatted(code.literal, INLINE_CODE)

    override fun visit(emphasis: Emphasis) = appendFormatted(emphasis)

    override fun visit(strongEmphasis: StrongEmphasis) = appendFormatted(strongEmphasis)

    override fun visit(fencedCodeBlock: FencedCodeBlock) = addCodeBlock(fencedCodeBlock.literal)

    override fun visit(indentedCodeBlock: IndentedCodeBlock) = addCodeBlock(indentedCodeBlock.literal)

    private fun addCodeBlock(literal: String) {
        val lines = JSONArray()
        // Match Java String.split: retain interior blank lines and discard trailing empty fields.
        val end = literal.indexOfLast { it != '\n' } + 1
        if (literal.isEmpty()) lines.put(element(RAW_E).put(TEXT, ""))
        var start = 0
        while (start < end) {
            val newline = literal.indexOf('\n', start)
            val stop = if (newline == -1) end else newline
            lines.put(element(RAW_E).put(TEXT, literal.substring(start, stop)))
            start = stop + 1
        }
        content.put(element(CODE_BLOCK_E).put(CONTENT, lines))
    }

    override fun visit(heading: Heading) {
        val parts = children(heading)
        flushText(parts, raw = true)
        for (i in 0 until parts.length()) {
            val item = parts.getJSONObject(i)
            if (item.optString(TYPE) == TEXT_E) item.put(TYPE, RAW_E)
        }
        content.put(element(HEADING_E).put(LEVEL, heading.level).put(CONTENT, parts))
    }

    override fun visit(link: Link) {
        if (text.isNotEmpty()) flushText(content)
        visitChildren(link)
        val item = element(LINK_E).put(TEXT, text.toString()).put(URL, link.destination)
        item.addFormats()
        content.put(item)
        resetText()
    }

    override fun visit(paragraph: Paragraph) {
        val parts = children(paragraph)
        flushText(parts)
        content.put(element(PARAGRAPH_E).put(CONTENT, parts))
    }

    override fun visit(text: Text) {
        this.text.append(text.literal)
    }

    override fun visit(customBlock: CustomBlock) {
        when (customBlock) {
            is TableBlock -> {
                val table = element(TABLE_E)
                customBlock.forEachChild { child ->
                    val key = when (child) {
                        is TableHead -> TABLE_HEADER_CONTENT
                        is TableBody -> CONTENT
                        else -> return@forEachChild
                    }
                    table.put(key, nestedContent { child.accept(this) })
                }
                content.put(table)
                resetText()
            }
            is UploadedImageBlock -> {
                val image = customBlock.uploadeImage
                document.put(element(IMAGE_E).put(IMAGE_ID, image.imageUrlOrKey).put(CONTENT, image.caption))
            }
            is GiphyGifBlock -> document.put(element(GIF_E).put(IMAGE_ID, customBlock.giphyGif.id))
        }
    }

    override fun visit(customNode: CustomNode) {
        when (customNode) {
            is Superscript -> {
                // Only bracketed superscripts have children. Process each as the first child so
                // nested emphasis contributes its formatting to the same range.
                customNode.forEachChild { child ->
                    appendFormatted(customNode)
                    child.unlink()
                }
            }
            is SpoilerNode -> {
                // Reddit accepts only plain text in a spoiler.
                customNode.forEachChild { child ->
                    var leaf = child
                    while (true) leaf = leaf.firstChild ?: break
                    when (leaf) {
                        is Text -> text.append(leaf.literal)
                        is Code -> text.append(leaf.literal)
                    }
                }
                val parts = JSONArray().put(element(TEXT_E).put(TEXT, text.toString()))
                text.clear()
                content.put(element(SPOILER_E).put(CONTENT, parts))
            }
            is TableHead, is TableRow -> visitChildren(customNode)
            is TableBody -> customNode.forEachChild { row ->
                if (row is TableRow) content.put(children(row))
            }
            is TableCell -> {
                val parts = children(customNode)
                flushText(parts)
                val alignment = when (customNode.alignment) {
                    TableCell.Alignment.CENTER -> TABLE_CELL_ALIGNMENT_CENTER
                    TableCell.Alignment.RIGHT -> TABLE_CELL_ALIGNMENT_RIGHT
                    else -> TABLE_CELL_ALIGNMENT_LEFT
                }
                content.put(JSONObject().put(CONTENT, parts).put(TABLE_CELL_ALIGNMENT, alignment))
            }
        }
    }

    override fun visit(document: Document) = Unit
    override fun visit(hardLineBreak: HardLineBreak) = Unit
    override fun visit(softLineBreak: SoftLineBreak) = Unit
    override fun visit(thematicBreak: ThematicBreak) = Unit
    override fun visit(htmlInline: HtmlInline) = Unit
    override fun visit(htmlBlock: HtmlBlock) = Unit
    override fun visit(image: Image) = Unit
    override fun visit(linkReferenceDefinition: LinkReferenceDefinition) = Unit

    private companion object {
        const val BOLD = 1
        const val ITALICS = 2
        const val STRIKETHROUGH = 8
        const val SUPERSCRIPT = 32
        const val INLINE_CODE = 64
        const val PARAGRAPH_E = "par"
        const val TEXT_E = "text"
        const val HEADING_E = "h"
        const val LINK_E = "link"
        const val LIST_E = "list"
        const val LIST_ITEM_E = "li"
        const val BLOCKQUOTE_E = "blockquote"
        const val CODE_BLOCK_E = "code"
        const val RAW_E = "raw"
        const val SPOILER_E = "spoilertext"
        const val TABLE_E = "table"
        const val IMAGE_E = "img"
        const val GIF_E = "gif"
        const val TYPE = "e"
        const val CONTENT = "c"
        const val TEXT = "t"
        const val FORMAT = "f"
        const val URL = "u"
        const val LEVEL = "l"
        const val IS_ORDERED_LIST = "o"
        const val TABLE_HEADER_CONTENT = "h"
        const val TABLE_CELL_ALIGNMENT = "a"
        const val TABLE_CELL_ALIGNMENT_LEFT = "l"
        const val TABLE_CELL_ALIGNMENT_CENTER = "c"
        const val TABLE_CELL_ALIGNMENT_RIGHT = "r"
        const val IMAGE_ID = "id"
        const val DOCUMENT = "document"
    }
}
