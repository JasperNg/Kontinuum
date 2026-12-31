package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.content.Intent
import android.content.SharedPreferences
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.InboxActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuGroupTitleBinding
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuItemBinding
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class AccountSectionRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    navigationDrawerSharedPreferences: SharedPreferences,
    isLoggedIn: Boolean,
    showRecentlyVisited: Boolean,
    private val itemClickListener: NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val primaryIconColor = customThemeWrapper.primaryIconColor
    private var collapsed = navigationDrawerSharedPreferences.getBoolean(
        SharedPreferencesUtils.COLLAPSE_ACCOUNT_SECTION, false
    )
    private var inboxCount = 0
    private var recentlyVisited = showRecentlyVisited
    private val rows = buildList {
        if (isLoggedIn) add(DrawerItem(R.string.profile, R.drawable.ic_account_circle_day_night_24dp))
        add(DrawerItem(R.string.subscriptions, R.drawable.ic_subscriptions_bottom_app_bar_day_night_24dp))
        add(DrawerItem(R.string.multi_reddit, R.drawable.ic_multi_reddit_day_night_24dp, R.string.multi_reddits))
        if (isLoggedIn) add(DrawerItem(R.string.inbox, R.drawable.ic_inbox_day_night_24dp))
        add(DrawerItem(R.string.history, R.drawable.ic_history_day_night_24dp))
        add(DrawerItem(R.string.recently_visited, R.drawable.ic_access_time_day_night_24dp))
    }
    private val rowCount get() = if (recentlyVisited) rows.size else rows.size - 1

    fun setCollapseAccountSection(collapsed: Boolean) {
        if (this.collapsed == collapsed) return
        this.collapsed = collapsed
        notifyDataSetChanged()
    }

    override fun getItemCount() = if (collapsed) 1 else rowCount + 1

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
            if (row.action == R.string.inbox && inboxCount > 0) {
                holder.binding.textViewItemNavDrawerMenuItem.text = baseActivity.getString(R.string.inbox_with_count, inboxCount)
            }
        }
    }

    fun setInboxCount(count: Int) {
        inboxCount = if (count < 0) (inboxCount + count).coerceAtLeast(0) else count
        val index = rows.indexOfFirst { it.action == R.string.inbox }
        if (!collapsed && index >= 0) notifyItemChanged(index + 1)
    }

    fun setShowRecentlyVisited(show: Boolean) {
        if (recentlyVisited == show) return
        recentlyVisited = show
        notifyDataSetChanged()
    }

    inner class MenuGroupTitleViewHolder(val binding: ItemNavDrawerMenuGroupTitleBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleTitle(baseActivity, secondaryTextColor, R.string.label_account)
            itemView.setOnClickListener {
                if (bindingAdapterPosition != 0 || itemCount == 0) return@setOnClickListener
                collapsed = !collapsed
                if (collapsed) notifyItemRangeRemoved(1, rowCount) else notifyItemRangeInserted(1, rowCount)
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
                if (row.action == R.string.inbox) {
                    baseActivity.startActivity(Intent(baseActivity, InboxActivity::class.java))
                } else {
                    itemClickListener.onMenuClick(row.action)
                }
            }
        }
    }
}
