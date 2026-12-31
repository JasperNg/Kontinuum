package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.Locale
import java.util.TreeMap
import java.util.concurrent.Executor
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import me.zhanghai.android.fastscroll.PopupTextProvider
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.databinding.ItemFavoriteThingDividerBinding
import ml.docilealligator.infinityforreddit.databinding.ItemMultiRedditBinding
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit

/** Groups followed feeds by owner and stores favorites locally. */
class FollowedMultiRedditListingRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val executor: Executor,
    private val redditDataRoomDatabase: RedditDataRoomDatabase,
    customThemeWrapper: CustomThemeWrapper,
    private val onItemClickListener: MultiRedditListingRecyclerViewAdapter.OnItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), PopupTextProvider {
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private var rows = emptyList<Row>()

    private sealed interface Row {
        val label: String
        class Header(override val label: String) : Row
        class Feed(val multiReddit: MultiReddit) : Row {
            override val label get() = multiReddit.displayName
        }
    }

    override fun getItemViewType(position: Int) =
        if (rows.getOrNull(position) is Row.Header) VIEW_TYPE_HEADER else VIEW_TYPE_MULTI_REDDIT

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_HEADER -> HeaderViewHolder(ItemFavoriteThingDividerBinding.inflate(inflater, parent, false))
            else -> MultiRedditViewHolder(ItemMultiRedditBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val row = rows.getOrNull(position) ?: return
        when (holder) {
            is HeaderViewHolder -> holder.binding.dividerTextViewItemFavoriteThingDivider.text = row.label
            is MultiRedditViewHolder -> if (row is Row.Feed) holder.bind(row.multiReddit)
        }
    }

    override fun getItemCount() = rows.size

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is MultiRedditViewHolder) glide.clear(holder.binding.multiRedditIconGifImageViewItemMultiReddit)
        super.onViewRecycled(holder)
    }

    fun setMultiReddits(multiReddits: List<MultiReddit>?) {
        val byOwner = multiReddits.orEmpty().groupByTo(TreeMap(String.CASE_INSENSITIVE_ORDER)) { multi ->
            // Followed feeds store the current account in owner. The path contains the creator.
            val path = multi.path
            if (path.startsWith("/user/")) {
                path.removePrefix("/user/").substringBefore('/').ifEmpty { multi.owner }
            } else {
                multi.owner
            }
        }
        val newRows = buildList {
            for ((owner, feeds) in byOwner) {
                add(Row.Header(owner))
                feeds.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayName })
                feeds.forEach { add(Row.Feed(it)) }
            }
        }
        val diff = DiffUtil.calculateDiff(RowsDiffCallback(rows, newRows))
        rows = newRows
        diff.dispatchUpdatesTo(this)
    }

    override fun getPopupText(view: View, position: Int): String =
        rows.getOrNull(position)?.label.orEmpty().take(1).uppercase(Locale.getDefault())

    private class RowsDiffCallback(private val old: List<Row>, private val new: List<Row>) : DiffUtil.Callback() {
        override fun getOldListSize() = old.size
        override fun getNewListSize() = new.size

        override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val before = old.getOrNull(oldItemPosition) ?: return false
            val after = new.getOrNull(newItemPosition) ?: return false
            return when (before) {
                is Row.Header -> after is Row.Header && before.label == after.label
                is Row.Feed -> after is Row.Feed && before.multiReddit.path == after.multiReddit.path
            }
        }

        override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
            val before = old.getOrNull(oldItemPosition) ?: return false
            val after = new.getOrNull(newItemPosition) ?: return false
            if (before !is Row.Feed || after !is Row.Feed) return before.label == after.label
            return before.label == after.label &&
                before.multiReddit.isFavorite == after.multiReddit.isFavorite &&
                before.multiReddit.iconUrl == after.multiReddit.iconUrl
        }
    }

    inner class HeaderViewHolder(val binding: ItemFavoriteThingDividerBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            val label = binding.dividerTextViewItemFavoriteThingDivider
            activity.typeface?.let { label.typeface = it }
            label.setTextColor(secondaryTextColor)
        }
    }

    inner class MultiRedditViewHolder(val binding: ItemMultiRedditBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            val name = binding.multiRedditNameTextViewItemMultiReddit
            activity.typeface?.let { name.typeface = it }
            name.setTextColor(primaryTextColor)
            binding.favoriteImageViewItemMultiReddit.setOnClickListener {
                val multi = currentFeed() ?: return@setOnClickListener
                multi.isFavorite = !multi.isFavorite
                bindHeart(multi.isFavorite)
                executor.execute { redditDataRoomDatabase.multiRedditDao().insert(multi) }
            }
            itemView.setOnClickListener { currentFeed()?.let(onItemClickListener::onClick) }
            itemView.setOnLongClickListener {
                val multi = currentFeed() ?: return@setOnLongClickListener false
                onItemClickListener.onLongClick(multi)
                true
            }
        }

        private fun currentFeed(): MultiReddit? {
            val position = bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION) return null
            return (rows.getOrNull(position) as? Row.Feed)?.multiReddit
        }

        fun bind(multi: MultiReddit) {
            binding.multiRedditNameTextViewItemMultiReddit.text = multi.displayName
            val fallback = glide.load(R.drawable.subreddit_default_icon).transform(corners)
            val url = multi.iconUrl
            val request = if (url.isNullOrEmpty()) fallback else glide.load(url).transform(corners).error(fallback)
            request.into(binding.multiRedditIconGifImageViewItemMultiReddit)
            bindHeart(multi.isFavorite)
        }

        private fun bindHeart(favorite: Boolean) {
            binding.favoriteImageViewItemMultiReddit.setImageResource(
                if (favorite) R.drawable.ic_favorite_24dp else R.drawable.ic_favorite_border_24dp,
            )
        }
    }

    private companion object {
        const val VIEW_TYPE_HEADER = 0
        const val VIEW_TYPE_MULTI_REDDIT = 1
    }
}
