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

class PostSectionRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    navigationDrawerSharedPreferences: SharedPreferences,
    private val itemClickListener: NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val primaryIconColor = customThemeWrapper.primaryIconColor
    private var collapsed = navigationDrawerSharedPreferences.getBoolean(
        SharedPreferencesUtils.COLLAPSE_POST_SECTION, false
    )
    private val rows = arrayOf(
        DrawerItem(R.string.upvoted, R.drawable.ic_arrow_upward_day_night_24dp),
        DrawerItem(R.string.downvoted, R.drawable.ic_arrow_downward_day_night_24dp),
        DrawerItem(R.string.hidden, R.drawable.ic_lock_day_night_24dp),
        DrawerItem(R.string.account_saved_thing_activity_label, R.drawable.ic_bookmarks_day_night_24dp),
        DrawerItem(R.string.reminders, R.drawable.ic_reminder_day_night_24dp),
    )

    fun setCollapsePostSection(collapsed: Boolean) {
        if (this.collapsed == collapsed) return
        this.collapsed = collapsed
        notifyDataSetChanged()
    }

    override fun getItemCount() = if (collapsed) 1 else rows.size + 1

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
        } else if (holder is MenuItemViewHolder) {
            val row = rows.getOrNull(position - 1) ?: return
            holder.binding.bindItem(row)
        }
    }

    inner class MenuGroupTitleViewHolder(val binding: ItemNavDrawerMenuGroupTitleBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleTitle(baseActivity, secondaryTextColor, R.string.label_post)
            itemView.setOnClickListener {
                if (bindingAdapterPosition != 0 || itemCount == 0) return@setOnClickListener
                collapsed = !collapsed
                if (collapsed) notifyItemRangeRemoved(1, rows.size) else notifyItemRangeInserted(1, rows.size)
                notifyItemChanged(0)
            }
        }
    }

    inner class MenuItemViewHolder(val binding: ItemNavDrawerMenuItemBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleItem(baseActivity, primaryTextColor, primaryIconColor)
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position !in 1 until itemCount) return@setOnClickListener
                val row = rows.getOrNull(position - 1) ?: return@setOnClickListener
                itemClickListener.onMenuClick(row.action)
            }
        }
    }
}
