package ml.docilealligator.infinityforreddit.adapters

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.TextInputEditText
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.markdown.MarkdownListFormatter

class MarkdownBottomBarRecyclerViewAdapter(
    private val customThemeWrapper: CustomThemeWrapper,
    private val canUploadImage: Boolean,
    private val canSendGiphyGif: Boolean,
    private val itemClickListener: ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    constructor(theme: CustomThemeWrapper, listener: ItemClickListener) : this(theme, false, false, listener)

    constructor(theme: CustomThemeWrapper, canUploadImage: Boolean, listener: ItemClickListener) :
        this(theme, canUploadImage, false, listener)

    interface ItemClickListener {
        fun onClick(item: Int)
        fun onUploadImage()
        fun onSelectGiphyGif() {}
    }

    override fun getItemCount() = when {
        !canUploadImage -> REGULAR_ITEM_COUNT
        canSendGiphyGif -> REGULAR_ITEM_COUNT + 2
        else -> REGULAR_ITEM_COUNT + 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        MarkdownBottomBarItemViewHolder(LayoutInflater.from(parent.context).inflate(R.layout.item_markdown_bottom_bar, parent, false))

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is MarkdownBottomBarItemViewHolder) return
        val icon = when (position) {
            BOLD -> R.drawable.ic_bold_black_24dp
            ITALIC -> R.drawable.ic_italic_black_24dp
            LINK -> R.drawable.ic_link_round_black_24dp
            STRIKE_THROUGH -> R.drawable.ic_strikethrough_black_24dp
            SUPERSCRIPT -> R.drawable.ic_superscript_24dp
            HEADER -> R.drawable.ic_title_24dp
            ORDERED_LIST -> R.drawable.ic_ordered_list_black_24dp
            UNORDERED_LIST -> R.drawable.ic_unordered_list_24dp
            SPOILER -> R.drawable.ic_spoiler_black_24dp
            QUOTE -> R.drawable.ic_quote_24dp
            CODE_BLOCK -> R.drawable.ic_code_24dp
            UPLOAD_IMAGE -> R.drawable.ic_image_day_night_24dp
            GIPHY_GIF -> R.drawable.ic_gif_24dp
            else -> return
        }
        holder.imageView.setImageResource(icon)
    }

    inner class MarkdownBottomBarItemViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView = itemView as ImageView

        init {
            imageView.setColorFilter(customThemeWrapper.primaryIconColor, android.graphics.PorterDuff.Mode.SRC_IN)
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position !in 0 until itemCount) return@setOnClickListener
                when (position) {
                    UPLOAD_IMAGE -> itemClickListener.onUploadImage()
                    GIPHY_GIF -> itemClickListener.onSelectGiphyGif()
                    else -> itemClickListener.onClick(position)
                }
            }
        }
    }

    companion object {
        const val BOLD = 10
        const val ITALIC = 9
        const val LINK = 8
        const val STRIKE_THROUGH = 7
        const val SUPERSCRIPT = 6
        const val HEADER = 5
        const val ORDERED_LIST = 4
        const val UNORDERED_LIST = 3
        const val SPOILER = 2
        const val QUOTE = 1
        const val CODE_BLOCK = 0
        const val UPLOAD_IMAGE = 11
        const val GIPHY_GIF = 12
        private const val REGULAR_ITEM_COUNT = 11

        @JvmStatic
        fun bindEditTextWithItemClickListener(activity: Activity, commentEditText: EditText, item: Int) {
            val editor = commentEditText
            val text = editor.text
            val start = minOf(editor.selectionStart, editor.selectionEnd).coerceIn(0, text.length)
            val end = maxOf(editor.selectionStart, editor.selectionEnd).coerceIn(0, text.length)
            if (editor.selectionStart > editor.selectionEnd) editor.setSelection(start, end)

            fun wrap(open: String, close: String = open) {
                text.replace(start, end, open + text.subSequence(start, end) + close)
                if (start == end) editor.setSelection((start + open.length).coerceAtMost(text.length))
            }

            when (item) {
                BOLD -> wrap("**")
                ITALIC -> wrap("*")
                STRIKE_THROUGH -> wrap("~~")
                SUPERSCRIPT -> wrap("^(", ")")
                SPOILER -> wrap(">!", "!<")
                QUOTE -> wrap("> ", "\n\n")
                CODE_BLOCK -> wrap("```\n", "\n```\n")
                LINK -> {
                    val view = activity.layoutInflater.inflate(R.layout.dialog_insert_link, null)
                    val label = view.findViewById<TextInputEditText>(R.id.edit_text_insert_link_dialog) ?: return
                    val url = view.findViewById<TextInputEditText>(R.id.edit_link_insert_link_dialog) ?: return
                    if (start != end) label.setText(text.subSequence(start, end).toString())
                    MaterialAlertDialogBuilder(activity, R.style.MaterialAlertDialogTheme)
                        .setTitle(R.string.insert_link)
                        .setView(view)
                        .setPositiveButton(R.string.ok) { _, _ ->
                            val link = url.text?.toString().orEmpty()
                            val title = label.text?.toString().orEmpty().ifEmpty { link }
                            if (end <= editor.length()) editor.text.replace(start, end, "[$title]($link)")
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                }
                HEADER -> {
                    val view = activity.layoutInflater.inflate(R.layout.dialog_select_header, null)
                    val slider = view.findViewById<Slider>(R.id.seek_bar_dialog_select_header) ?: return
                    MaterialAlertDialogBuilder(activity, R.style.MaterialAlertDialogTheme)
                        .setTitle(R.string.select_header_size)
                        .setView(view)
                        .setPositiveButton(R.string.ok) { _, _ ->
                            val level = slider.value.toInt().takeIf { it in 1..5 } ?: 6
                            val offset = minOf(editor.selectionStart, editor.selectionEnd).coerceIn(0, editor.length())
                            editor.text.insert(offset, "#".repeat(level) + " ")
                        }
                        .setNegativeButton(R.string.cancel, null)
                        .show()
                }
                ORDERED_LIST, UNORDERED_LIST -> {
                    val numbered = item == ORDERED_LIST
                    if (start == end) {
                        text.insert(start, if (numbered) "1. " else "* ")
                        return
                    }
                    val edit = if (numbered) MarkdownListFormatter.numberLines(text, start, end)
                        else MarkdownListFormatter.bulletLines(text, start, end)
                    if (edit != null) {
                        text.replace(edit.start, edit.end, edit.replacement)
                        editor.setSelection((edit.start + edit.replacement.length).coerceAtMost(text.length))
                    }
                }
            }
        }
    }
}
