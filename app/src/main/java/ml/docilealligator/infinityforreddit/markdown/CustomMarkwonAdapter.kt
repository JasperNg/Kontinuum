package ml.docilealligator.infinityforreddit.markdown

import android.util.SparseArray
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.TableLayout
import android.widget.TableRow
import android.widget.TextView
import androidx.annotation.IdRes
import androidx.annotation.LayoutRes
import io.noties.markwon.Markwon
import io.noties.markwon.MarkwonReducer
import io.noties.markwon.recycler.MarkwonAdapter
import io.noties.markwon.recycler.SimpleEntry
import java.util.Collections
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customviews.SpoilerOnClickTextView
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifBlock
import ml.docilealligator.infinityforreddit.markdown.imageandgif.ImageAndGifEntry
import org.commonmark.node.Node

class CustomMarkwonAdapter private constructor(
    private val entries: SparseArray<Entry<Node, Holder>>,
    private val defaultEntry: Entry<Node, Holder>,
    private val reducer: MarkwonReducer,
) : MarkwonAdapter() {
    private var layoutInflater: LayoutInflater? = null
    private var markwon: Markwon? = null
    private var nodes: List<Node> = emptyList()
    private var onClickListener: View.OnClickListener? = null
    private var onLongClickListener: View.OnLongClickListener? = null

    init {
        setHasStableIds(true)
    }

    fun setOnClickListener(listener: View.OnClickListener?) {
        onClickListener = listener
    }

    fun setOnLongClickListener(listener: View.OnLongClickListener?) {
        onLongClickListener = listener
    }

    override fun setMarkdown(markwon: Markwon, markdown: String) {
        setParsedMarkdown(markwon, markwon.parse(markdown))
    }

    override fun setParsedMarkdown(markwon: Markwon, document: Node) {
        setParsedMarkdown(markwon, reducer.reduce(document))
    }

    override fun setParsedMarkdown(markwon: Markwon, nodes: List<Node>) {
        defaultEntry.clear()
        for (i in 0 until entries.size()) entries.valueAt(i).clear()
        this.markwon = markwon
        this.nodes = nodes
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inflater = layoutInflater ?: LayoutInflater.from(parent.context).also { layoutInflater = it }
        return entry(viewType).createHolder(inflater, parent)
    }

    private val textClick = View.OnClickListener { view ->
        if (view is TextView && view.hasNoSelection()) onClickListener?.onClick(view)
    }
    private val textLongClick = View.OnLongClickListener { view ->
        view is TextView && view.hasNoSelection() && onLongClickListener?.onLongClick(view) == true
    }
    private val cellLongClick = View.OnLongClickListener { view ->
        val listener = onLongClickListener ?: return@OnLongClickListener false
        if (view !is TextView || !view.hasNoSelection()) return@OnLongClickListener false
        listener.onLongClick(view)
        true
    }

    private fun TextView.hasNoSelection() = selectionStart == -1 && selectionEnd == -1

    private fun TextView.bindClicks(tableCell: Boolean = false) {
        setOnClickListener(textClick)
        setOnLongClickListener(if (tableCell) cellLongClick else textLongClick)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val node = nodes[position]
        entry(getItemViewType(position)).bindHolder(checkNotNull(markwon), holder, node)
        when (val view = holder.itemView) {
            is SpoilerOnClickTextView -> view.bindClicks()
            is HorizontalScrollView -> view.findViewById<TableLayout>(R.id.table_layout)?.let { table ->
                for (i in 0 until table.childCount) {
                    val row = table.getChildAt(i) as? TableRow ?: continue
                    for (j in 0 until row.childCount) {
                        (row.getChildAt(j) as? TextView)?.bindClicks(tableCell = true)
                    }
                }
            }
        }
        if (node is ImageAndGifBlock) {
            onClickListener?.let { holder.itemView.setOnClickListener(it) }
            onLongClickListener?.let { holder.itemView.setOnLongClickListener(it) }
            if (holder is ImageAndGifEntry.Holder) {
                holder.binding.captionTextViewMarkdownImageAndGifBlock.bindClicks()
            }
        }
    }

    override fun getItemCount() = nodes.size

    override fun onViewRecycled(holder: Holder) {
        super.onViewRecycled(holder)
        entry(holder.itemViewType).onViewRecycled(holder)
    }

    fun getItems(): List<Node> = Collections.unmodifiableList(nodes)

    override fun getItemViewType(position: Int) = getNodeViewType(nodes[position].javaClass)

    override fun getItemId(position: Int) = entry(getItemViewType(position)).id(nodes[position])

    override fun getNodeViewType(node: Class<out Node>): Int {
        val hash = node.hashCode()
        return if (entries.indexOfKey(hash) >= 0) hash else 0
    }

    private fun entry(viewType: Int): Entry<Node, Holder> =
        if (viewType == 0) defaultEntry else checkNotNull(entries[viewType])

    class CustomBuilderImpl internal constructor(private val defaultEntry: Entry<Node, Holder>) : Builder {
        private val entries = SparseArray<Entry<Node, Holder>>(3)
        private var reducer: MarkwonReducer? = null

        @Suppress("UNCHECKED_CAST")
        override fun <N : Node> include(node: Class<N>, entry: Entry<in N, out Holder>) = apply {
            // Each view type always binds a node and holder from its registered entry.
            entries.append(node.hashCode(), entry as Entry<Node, Holder>)
        }

        override fun reducer(reducer: MarkwonReducer) = apply { this.reducer = reducer }

        override fun build() = CustomMarkwonAdapter(entries, defaultEntry, reducer ?: MarkwonReducer.directChildren())
    }

    companion object {
        @JvmStatic
        fun builder(activity: BaseActivity, @LayoutRes layout: Int, @IdRes textView: Int) =
            builder(activity, SimpleEntry.create(layout, textView))

        @JvmStatic
        @Suppress("UNCHECKED_CAST", "UNUSED_PARAMETER")
        fun builder(activity: BaseActivity, defaultEntry: Entry<out Node, out Holder>) =
            CustomBuilderImpl(defaultEntry as Entry<Node, Holder>)
    }
}
