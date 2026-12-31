package ml.docilealligator.infinityforreddit.adapters.navigationdrawer

import android.content.SharedPreferences
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.RequestManager
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerMenuGroupTitleBinding
import ml.docilealligator.infinityforreddit.databinding.ItemNavDrawerSubscribedThingBinding
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils

class FavoriteSubscribedSubredditsSectionRecyclerViewAdapter(
    private val baseActivity: BaseActivity,
    private val glide: RequestManager,
    customThemeWrapper: CustomThemeWrapper,
    navigationDrawerSharedPreferences: SharedPreferences,
    private val itemClickListener: NavigationDrawerRecyclerViewMergedAdapter.ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private var collapsed = navigationDrawerSharedPreferences.getBoolean(
        SharedPreferencesUtils.COLLAPSE_FAVORITE_SUBREDDITS_SECTION, false
    )
    private var hidden = navigationDrawerSharedPreferences.getBoolean(
        SharedPreferencesUtils.HIDE_FAVORITE_SUBREDDITS_SECTION, false
    )
    private var rows = emptyList<SubscribedSubredditData>()
    private val corners = RoundedCornersTransformation(72, 0)

    fun setCollapseFavoriteSubredditsSection(collapsed: Boolean) {
        if (this.collapsed == collapsed) return
        this.collapsed = collapsed
        notifyDataSetChanged()
    }

    override fun getItemCount() = if (hidden || rows.isEmpty()) 0 else if (collapsed) 1 else rows.size + 1

    override fun getItemViewType(position: Int) = if (position == 0) TITLE else ITEM

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TITLE) {
            MenuGroupTitleViewHolder(ItemNavDrawerMenuGroupTitleBinding.inflate(inflater, parent, false))
        } else {
            FavoriteSubscribedThingViewHolder(ItemNavDrawerSubscribedThingBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is MenuGroupTitleViewHolder) {
            holder.binding.showCollapsed(collapsed)
        } else if (holder is FavoriteSubscribedThingViewHolder) {
            val row = rows.getOrNull(position - 1) ?: return
            holder.binding.thingNameTextViewItemNavDrawerSubscribedThing.text = row.name
            holder.itemView.isClickable = !row.name.isNullOrEmpty()
            glide.loadDrawerIcon(row.iconUrl, holder.binding.thingIconGifImageViewItemNavDrawerSubscribedThing, corners)
        }
    }

    fun setHideFavoriteSubredditsSection(hidden: Boolean) {
        if (this.hidden == hidden) return
        this.hidden = hidden
        notifyDataSetChanged()
    }

    fun setFavoriteSubscribedSubreddits(subreddits: List<SubscribedSubredditData>?) {
        rows = subreddits.orEmpty()
        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is FavoriteSubscribedThingViewHolder) {
            glide.clear(holder.binding.thingIconGifImageViewItemNavDrawerSubscribedThing)
        }
        super.onViewRecycled(holder)
    }

    inner class MenuGroupTitleViewHolder(val binding: ItemNavDrawerMenuGroupTitleBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            binding.styleTitle(baseActivity, secondaryTextColor, R.string.favorites)
            itemView.setOnClickListener {
                if (bindingAdapterPosition != 0 || itemCount == 0) return@setOnClickListener
                collapsed = !collapsed
                if (collapsed) notifyItemRangeRemoved(1, rows.size) else notifyItemRangeInserted(1, rows.size)
                notifyItemChanged(0)
            }
        }
    }

    inner class FavoriteSubscribedThingViewHolder(val binding: ItemNavDrawerSubscribedThingBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            baseActivity.typeface?.let { binding.thingNameTextViewItemNavDrawerSubscribedThing.typeface = it }
            binding.thingNameTextViewItemNavDrawerSubscribedThing.setTextColor(primaryTextColor)
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position !in 1 until itemCount) return@setOnClickListener
                val row = rows.getOrNull(position - 1) ?: return@setOnClickListener
                val name = row.name
                if (!name.isNullOrEmpty()) itemClickListener.onSubscribedSubredditClick(name)
            }
        }
    }
}
