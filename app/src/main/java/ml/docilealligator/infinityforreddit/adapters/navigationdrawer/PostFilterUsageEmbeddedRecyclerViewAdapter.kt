package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.databinding.ItemPostFilterUsageEmbeddedBinding
import ml.docilealligator.infinityforreddit.postfilter.PostFilterUsage

class PostFilterUsageEmbeddedRecyclerViewAdapter(private val baseActivity: BaseActivity) :
    RecyclerView.Adapter<PostFilterUsageEmbeddedRecyclerViewAdapter.EntryViewHolder>() {
    private var usages = emptyList<PostFilterUsage>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = EntryViewHolder(
        ItemPostFilterUsageEmbeddedBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: EntryViewHolder, position: Int) {
        val text = holder.textView
        if (usages.isEmpty()) {
            text.setText(R.string.click_to_apply_post_filter)
        } else if (position == LIMIT) {
            text.text = baseActivity.getString(R.string.post_filter_usage_embedded_more_count, usages.size - LIMIT)
        } else {
            val usage = usages.getOrNull(position) ?: return
            val name = usage.nameOfUsage
            val all = name == PostFilterUsage.NO_USAGE
            when (usage.usage) {
                PostFilterUsage.HOME_TYPE -> text.setText(R.string.post_filter_usage_home)
                PostFilterUsage.SUBREDDIT_TYPE -> if (all) {
                    text.setText(R.string.post_filter_usage_embedded_subreddit_all)
                } else {
                    text.text = "r/$name"
                }
                PostFilterUsage.USER_TYPE -> if (all) {
                    text.setText(R.string.post_filter_usage_embedded_user_all)
                } else {
                    text.text = "u/$name"
                }
                PostFilterUsage.SEARCH_TYPE -> text.setText(R.string.post_filter_usage_search)
                PostFilterUsage.MULTIREDDIT_TYPE -> if (all) {
                    text.setText(R.string.post_filter_usage_embedded_multireddit_all)
                } else {
                    text.text = name
                }
                PostFilterUsage.HISTORY_TYPE -> text.setText(R.string.post_filter_usage_history)
                PostFilterUsage.UPVOTED_TYPE -> text.setText(R.string.post_filter_usage_upvoted)
                PostFilterUsage.DOWNVOTED_TYPE -> text.setText(R.string.post_filter_usage_downvoted)
                PostFilterUsage.HIDDEN_TYPE -> text.setText(R.string.post_filter_usage_hidden)
                PostFilterUsage.SAVED_TYPE -> text.setText(R.string.post_filter_usage_saved)
                else -> text.text = null
            }
        }
    }

    override fun getItemCount() = usages.size.coerceIn(1, LIMIT + 1)

    fun setPostFilterUsageList(postFilterUsageList: List<PostFilterUsage>?) {
        usages = postFilterUsageList.orEmpty()
        notifyDataSetChanged()
    }

    inner class EntryViewHolder(binding: ItemPostFilterUsageEmbeddedBinding) : RecyclerView.ViewHolder(binding.root) {
        val textView: TextView = binding.root

        init {
            textView.setTextColor(baseActivity.customThemeWrapper.secondaryTextColor)
            baseActivity.typeface?.let { textView.typeface = it }
            textView.setOnClickListener {
                if (bindingAdapterPosition in 0 until itemCount) {
                    Toast.makeText(baseActivity, textView.text, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private companion object {
        const val LIMIT = 5
    }
}
