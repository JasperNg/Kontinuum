package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilter
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterWithUsage
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.databinding.ItemCommentFilterWithUsageBinding

class CommentFilterWithUsageRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val onItemClickListener: OnItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val recycledViewPool = RecyclerView.RecycledViewPool()
    private var filters = emptyList<CommentFilterWithUsage>()

    fun interface OnItemClickListener {
        fun onItemClick(commentFilter: CommentFilter)
    }

    fun setCommentFilterWithUsageList(commentFilterWithUsageList: List<CommentFilterWithUsage>?) {
        filters = commentFilterWithUsageList.orEmpty()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        CommentFilterViewHolder(
            ItemCommentFilterWithUsageBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is CommentFilterViewHolder) return
        val entry = filters.getOrNull(position) ?: return
        holder.binding.commentFilterNameTextViewItemCommentFilter.text = entry.commentFilter.name
        holder.adapter.setCommentFilterUsageList(entry.commentFilterUsageList)
    }

    override fun getItemCount() = filters.size

    private inner class CommentFilterViewHolder(val binding: ItemCommentFilterWithUsageBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val adapter = CommentFilterUsageEmbeddedRecyclerViewAdapter(activity)

        init {
            val name = binding.commentFilterNameTextViewItemCommentFilter
            name.setTextColor(activity.customThemeWrapper.primaryTextColor)
            activity.typeface?.let { name.typeface = it }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = filters.getOrNull(position) ?: return@setOnClickListener
                onItemClickListener.onItemClick(item.commentFilter)
            }
            binding.commentFilterUsageRecyclerViewItemCommentFilter.apply {
                setRecycledViewPool(this@CommentFilterWithUsageRecyclerViewAdapter.recycledViewPool)
                layoutManager = LinearLayoutManagerBugFixed(activity)
                adapter = this@CommentFilterViewHolder.adapter
            }
        }
    }
}
