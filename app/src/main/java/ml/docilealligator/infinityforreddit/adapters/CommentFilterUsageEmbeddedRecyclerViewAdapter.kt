package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.commentfilter.CommentFilterUsage
import ml.docilealligator.infinityforreddit.databinding.ItemCommentFilterUsageEmbeddedBinding

class CommentFilterUsageEmbeddedRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
) : RecyclerView.Adapter<CommentFilterUsageEmbeddedRecyclerViewAdapter.EntryViewHolder>() {
    private var usages = emptyList<CommentFilterUsage>()

    fun setCommentFilterUsageList(commentFilterUsageList: List<CommentFilterUsage>?) {
        usages = commentFilterUsageList.orEmpty()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EntryViewHolder =
        EntryViewHolder(
            ItemCommentFilterUsageEmbeddedBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: EntryViewHolder, position: Int) {
        if (position !in 0 until itemCount) return
        holder.textView.text = when {
            usages.isEmpty() -> baseActivity.getString(R.string.comment_filter_applied_to_all_subreddits)
            position == MAX_VISIBLE -> baseActivity.getString(
                R.string.comment_filter_usage_embedded_more_count,
                usages.size - MAX_VISIBLE,
            )
            else -> usages.getOrNull(position)?.takeIf { it.usage == CommentFilterUsage.SUBREDDIT_TYPE }
                ?.let { "r/${it.nameOfUsage}" }
        }
    }

    override fun getItemCount() = usages.size.coerceIn(1, MAX_VISIBLE + 1)

    inner class EntryViewHolder(binding: ItemCommentFilterUsageEmbeddedBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val textView = binding.root

        init {
            textView.setTextColor(baseActivity.customThemeWrapper.secondaryTextColor)
            baseActivity.typeface?.let { textView.typeface = it }
            textView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION || position !in 0 until itemCount) return@setOnClickListener
                Toast.makeText(baseActivity, textView.text, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private companion object {
        const val MAX_VISIBLE = 5
    }
}
