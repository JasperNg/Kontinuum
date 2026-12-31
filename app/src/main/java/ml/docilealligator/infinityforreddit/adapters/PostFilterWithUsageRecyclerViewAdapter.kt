package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.adapters.navigationdrawer.PostFilterUsageEmbeddedRecyclerViewAdapter
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.LinearLayoutManagerBugFixed
import ml.docilealligator.infinityforreddit.databinding.ItemFilterFragmentHeaderBinding
import ml.docilealligator.infinityforreddit.databinding.ItemPostFilterWithUsageBinding
import ml.docilealligator.infinityforreddit.postfilter.PostFilter
import ml.docilealligator.infinityforreddit.postfilter.PostFilterWithUsage
import ml.docilealligator.infinityforreddit.utils.Utils

class PostFilterWithUsageRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val onItemClickListener: OnItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val recycledViewPool = RecyclerView.RecycledViewPool()
    private var filters = emptyList<PostFilterWithUsage>()

    fun interface OnItemClickListener {
        fun onItemClick(postFilter: PostFilter)
    }

    fun setPostFilterWithUsageList(postFilterWithUsageList: List<PostFilterWithUsage>?) {
        filters = postFilterWithUsageList.orEmpty()
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int) =
        if (position == 0) VIEW_TYPE_HEADER else VIEW_TYPE_POST_FILTER

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_HEADER -> HeaderViewHolder(inflater.inflate(R.layout.item_filter_fragment_header, parent, false))
            else -> PostFilterViewHolder(ItemPostFilterWithUsageBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is PostFilterViewHolder) return
        val entry = filters.getOrNull(position - 1) ?: return
        holder.binding.postFilterNameTextViewItemPostFilter.text = entry.postFilter.name
        holder.adapter.setPostFilterUsageList(entry.postFilterUsages)
    }

    override fun getItemCount() = filters.size + 1

    private inner class PostFilterViewHolder(val binding: ItemPostFilterWithUsageBinding) :
        RecyclerView.ViewHolder(binding.root) {
        val adapter = PostFilterUsageEmbeddedRecyclerViewAdapter(activity)

        init {
            val name = binding.postFilterNameTextViewItemPostFilter
            name.setTextColor(customThemeWrapper.primaryTextColor)
            activity.typeface?.let { name.typeface = it }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = filters.getOrNull(position - 1) ?: return@setOnClickListener
                onItemClickListener.onItemClick(item.postFilter)
            }
            binding.postFilterUsageRecyclerViewItemPostFilter.apply {
                setRecycledViewPool(this@PostFilterWithUsageRecyclerViewAdapter.recycledViewPool)
                layoutManager = LinearLayoutManagerBugFixed(activity)
                adapter = this@PostFilterViewHolder.adapter
            }
        }
    }

    private inner class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        init {
            val info = ItemFilterFragmentHeaderBinding.bind(itemView).infoTextViewItemFilterFragmentHeader
            info.setTextColor(customThemeWrapper.secondaryTextColor)
            val icon = Utils.getTintedDrawable(
                activity,
                R.drawable.ic_info_preference_day_night_24dp,
                activity.customThemeWrapper.primaryIconColor,
            )
            info.setCompoundDrawablesWithIntrinsicBounds(icon, null, null, null)
        }
    }

    private companion object {
        const val VIEW_TYPE_HEADER = 1
        const val VIEW_TYPE_POST_FILTER = 2
    }
}
