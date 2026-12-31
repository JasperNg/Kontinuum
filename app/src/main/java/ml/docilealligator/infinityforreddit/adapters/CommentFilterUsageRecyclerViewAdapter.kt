package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsage
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemCommentFilterUsageBinding

class CommentFilterUsageRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val onItemClickListener: OnItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var usages = emptyList<CommentFilterUsage>()

    fun interface OnItemClickListener {
        fun onClick(commentFilterUsage: CommentFilterUsage)
    }

    fun setCommentFilterUsages(commentFilterUsages: List<CommentFilterUsage>?) {
        usages = commentFilterUsages.orEmpty()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        CommentFilterUsageViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_comment_filter_usage, parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is CommentFilterUsageViewHolder) return
        val usage = usages.getOrNull(position) ?: return
        holder.usageTextView.text = if (usage.usage == CommentFilterUsage.SUBREDDIT_TYPE) {
            activity.getString(R.string.post_filter_usage_subreddit, usage.nameOfUsage)
        } else {
            null
        }
    }

    override fun getItemCount() = usages.size

    private inner class CommentFilterUsageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val usageTextView = ItemCommentFilterUsageBinding.bind(itemView).root

        init {
            usageTextView.setTextColor(customThemeWrapper.primaryTextColor)
            activity.typeface?.let { usageTextView.typeface = it }
            usageTextView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = usages.getOrNull(position) ?: return@setOnClickListener
                onItemClickListener.onClick(item)
            }
        }
    }
}
