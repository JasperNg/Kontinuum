package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.content.SharedPreferences
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuGroupTitleBinding
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuItemBinding
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class RedditSectionRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    navigationDrawerSharedPreferences: SharedPreferences,
    itemClickListener: NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val primaryIconColor = customThemeWrapper.primaryIconColor
    private var collapsed = navigationDrawerSharedPreferences.getBoolean(
        SharedPreferencesUtils.COLLAPSE_REDDIT_SECTION, false
    )

    fun setCollapseRedditSection(collapsed: Boolean) {
        if (this.collapsed == collapsed) return
        this.collapsed = collapsed
        notifyDataSetChanged()
    }

    // This section is reserved and has no active rows.
    override fun getItemCount() = 0

    override fun getItemViewType(position: Int) = if (position == 0) TITLE else ITEM

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TITLE) {
            MenuGroupTitleViewHolder(ItemNavDrawerMenuGroupTitleBinding.inflate(inflater, parent, false))
        } else {
            MenuItemViewHolder(ItemNavDrawerMenuItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is MenuGroupTitleViewHolder) {
            holder.binding.showCollapsed(collapsed)
        }
    }

    inner class MenuGroupTitleViewHolder(val binding: ItemNavDrawerMenuGroupTitleBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleTitle(baseActivity, secondaryTextColor, R.string.label_reddit)
        }
    }

    inner class MenuItemViewHolder(val binding: ItemNavDrawerMenuItemBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleItem(baseActivity, primaryTextColor, primaryIconColor)
        }
    }
}
