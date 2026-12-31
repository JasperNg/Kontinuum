package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemRecentSearchQueryBinding
import ml.docilealligator.infinityforreddit.recentsearchquery.RecentSearchQuery
import ml.docilealligator.infinityforreddit.thing.SelectThingReturnKey

class SearchActivityRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val itemOnClickListener: ItemOnClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var queries = emptyList<RecentSearchQuery>()

    interface ItemOnClickListener {
        fun onClick(recentSearchQuery: RecentSearchQuery, searchImmediately: Boolean)
        fun onDelete(recentSearchQuery: RecentSearchQuery)
    }

    fun setRecentSearchQueries(recentSearchQueries: List<RecentSearchQuery>?) {
        queries = recentSearchQueries.orEmpty()
        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is RecentSearchQueryViewHolder) holder.resetMarquee()
        super.onViewRecycled(holder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        RecentSearchQueryViewHolder(
            ItemRecentSearchQueryBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is RecentSearchQueryViewHolder) return
        val query = queries.getOrNull(position) ?: return
        holder.bind(query)
    }

    override fun getItemCount() = queries.size

    inner class RecentSearchQueryViewHolder(val binding: ItemRecentSearchQueryBinding) :
        RecyclerView.ViewHolder(binding.root) {
        private val label = binding.recentSearchQueryTextViewItemRecentSearchQuery
        private val scope = binding.recentSearchQueryWhereTextViewItemRecentSearchQuery
        private val startMarquee = Runnable {
            if (currentQuery() != null) {
                label.isSelected = true
                scope.isSelected = true
            }
        }

        init {
            itemView.backgroundTintList = ColorStateList.valueOf(customThemeWrapper.filledCardViewBackgroundColor)
            label.setTextColor(customThemeWrapper.primaryTextColor)
            activity.typeface?.let { label.typeface = it }
            val select = binding.selectQueryImageViewItemRecentSearchQuery
            select.setColorFilter(customThemeWrapper.primaryIconColor, PorterDuff.Mode.SRC_IN)

            itemView.setOnClickListener { currentQuery()?.let { itemOnClickListener.onClick(it, true) } }
            itemView.setOnLongClickListener {
                val query = currentQuery() ?: return@setOnLongClickListener false
                itemOnClickListener.onDelete(query)
                true
            }
            select.setOnClickListener { currentQuery()?.let { itemOnClickListener.onClick(it, false) } }
        }

        private fun currentQuery(): RecentSearchQuery? {
            val position = bindingAdapterPosition
            return if (position == RecyclerView.NO_POSITION) null else queries.getOrNull(position)
        }

        fun bind(query: RecentSearchQuery) {
            resetMarquee()
            label.text = query.searchQuery
            val name = query.searchInSubredditOrUserName
            when (query.searchInThingType) {
                SelectThingReturnKey.THING_TYPE.USER -> {
                    scope.setTextColor(customThemeWrapper.username)
                    scope.text = "u/${name.orEmpty()}"
                }
                SelectThingReturnKey.THING_TYPE.MULTIREDDIT -> {
                    scope.setTextColor(customThemeWrapper.secondaryTextColor)
                    scope.text = query.multiRedditDisplayName
                }
                else -> if (name.isNullOrEmpty()) {
                    scope.setTextColor(customThemeWrapper.secondaryTextColor)
                    scope.setText(R.string.all_subreddits)
                } else {
                    scope.setTextColor(customThemeWrapper.subreddit)
                    scope.text = "r/$name"
                }
            }
            itemView.postDelayed(startMarquee, 1_000L)
        }

        fun resetMarquee() {
            itemView.removeCallbacks(startMarquee)
            label.isSelected = false
            scope.isSelected = false
        }
    }
}
