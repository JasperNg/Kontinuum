package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.content.SharedPreferences
import android.content.res.Configuration
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.AccountScope
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuGroupTitleBinding
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuItemBinding
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class PreferenceSectionRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    accountName: String,
    sharedPreferences: SharedPreferences,
    nsfwAndSpoilerSharedPreferences: SharedPreferences,
    navigationDrawerSharedPreferences: SharedPreferences,
    private val itemClickListener: NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val primaryIconColor = customThemeWrapper.primaryIconColor
    private var collapsed = navigationDrawerSharedPreferences.getBoolean(
        SharedPreferencesUtils.COLLAPSE_PREFERENCES_SECTION, false
    )
    private var nsfwEnabled = nsfwAndSpoilerSharedPreferences.getBoolean(AccountScope.key(accountName, SharedPreferencesUtils.NSFW_BASE), false)
    private var thumbnailLeft = sharedPreferences.getBoolean(SharedPreferencesUtils.SHOW_THUMBNAIL_ON_THE_LEFT_IN_COMPACT_LAYOUT, false)
    private var resume = sharedPreferences.getBoolean(SharedPreferencesUtils.RESUME_WHERE_I_LEFT_OFF, false)
    private var rows = visibleRows(navigationDrawerSharedPreferences)

    private enum class Row { THEME, NSFW, THUMBNAIL, RESUME, SETTINGS }

    private fun visibleRows(prefs: SharedPreferences) = buildList {
        if (prefs.getBoolean(SharedPreferencesUtils.SHOW_THEME_TOGGLE_IN_NAVIGATION_DRAWER, true)) add(Row.THEME)
        if (prefs.getBoolean(SharedPreferencesUtils.SHOW_NSFW_TOGGLE_IN_NAVIGATION_DRAWER, true)) add(Row.NSFW)
        if (prefs.getBoolean(SharedPreferencesUtils.SHOW_THUMBNAIL_ON_THE_LEFT_TOGGLE_IN_NAVIGATION_DRAWER, false)) add(Row.THUMBNAIL)
        if (prefs.getBoolean(SharedPreferencesUtils.SHOW_RESUME_TOGGLE_IN_NAVIGATION_DRAWER, false)) add(Row.RESUME)
        add(Row.SETTINGS)
    }

    private fun item(row: Row): DrawerItem = when (row) {
        Row.THEME -> {
            val mode = baseActivity.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            if (mode == Configuration.UI_MODE_NIGHT_YES) LIGHT else DARK
        }
        Row.NSFW -> if (nsfwEnabled) DISABLE_NSFW else ENABLE_NSFW
        Row.THUMBNAIL -> if (thumbnailLeft) RIGHT else LEFT
        Row.RESUME -> if (resume) DISABLE_RESUME else ENABLE_RESUME
        Row.SETTINGS -> SETTINGS
    }

    fun setCollapsePreferencesSection(collapsed: Boolean) {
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
            holder.binding.bindItem(item(row))
        }
    }

    fun setNSFWEnabled(enabled: Boolean) {
        nsfwEnabled = enabled
        refresh(Row.NSFW)
    }

    fun setShowThumbnailOnTheLeft(show: Boolean) {
        thumbnailLeft = show
        refresh(Row.THUMBNAIL)
    }

    fun setResumeWhereILeftOff(enabled: Boolean) {
        if (resume == enabled) return
        resume = enabled
        refresh(Row.RESUME)
    }

    private fun refresh(row: Row) {
        val index = rows.indexOf(row)
        if (!collapsed && index >= 0) notifyItemChanged(index + 1)
    }

    fun refreshVisibleRows(navigationDrawerSharedPreferences: SharedPreferences) {
        val previous = rows
        rows = visibleRows(navigationDrawerSharedPreferences)
        if (collapsed) return

        // Both lists follow enum order. Position zero is reserved for the section title.
        var position = 1
        for (row in Row.entries) {
            if (row in rows) {
                if (row !in previous) notifyItemInserted(position)
                position++
            } else if (row in previous) {
                notifyItemRemoved(position)
            }
        }
    }

    private companion object {
        val DARK = DrawerItem(R.string.dark_theme, R.drawable.ic_dark_theme_24dp)
        val LIGHT = DrawerItem(R.string.light_theme, R.drawable.ic_light_theme_24dp)
        val ENABLE_NSFW = DrawerItem(R.string.enable_nsfw, R.drawable.ic_nsfw_on_day_night_24dp)
        val DISABLE_NSFW = DrawerItem(R.string.disable_nsfw, R.drawable.ic_nsfw_off_day_night_24dp)
        val LEFT = DrawerItem(R.string.settings_show_thumbnail_on_the_left_in_compact_layout, R.drawable.ic_thumbnail_left_day_night_24dp)
        val RIGHT = DrawerItem(LEFT.action, LEFT.icon, R.string.settings_show_thumbnail_on_the_right_in_compact_layout)
        val ENABLE_RESUME = DrawerItem(R.string.enable_resume_where_i_left_off, R.drawable.ic_resume_day_night_24dp)
        val DISABLE_RESUME = DrawerItem(ENABLE_RESUME.action, ENABLE_RESUME.icon, R.string.disable_resume_where_i_left_off)
        val SETTINGS = DrawerItem(R.string.settings, R.drawable.ic_settings_day_night_24dp)
    }

    inner class MenuGroupTitleViewHolder(val binding: ItemNavDrawerMenuGroupTitleBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleTitle(baseActivity, secondaryTextColor, R.string.label_preferences)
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
                itemClickListener.onMenuClick(item(row).action)
            }
        }
    }
}
