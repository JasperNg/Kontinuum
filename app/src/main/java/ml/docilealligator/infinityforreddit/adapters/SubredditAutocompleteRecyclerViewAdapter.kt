package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemSubredditListingBinding
import ml.docilealligator.infinityforreddit.subreddit.SubredditData

class SubredditAutocompleteRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val itemOnClickListener: ItemOnClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private var items = emptyList<SubredditData>()

    fun interface ItemOnClickListener {
        fun onClick(subredditData: SubredditData)
    }

    fun setSubreddits(subreddits: List<SubredditData>?) {
        items = subreddits.orEmpty()
        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is SubredditViewHolder) glide.clear(holder.iconImageView)
        super.onViewRecycled(holder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        SubredditViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_subreddit_listing, parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is SubredditViewHolder) return
        val subreddit = items.getOrNull(position) ?: return
        glide.load(subreddit.iconUrl)
            .transform(corners)
            .error(glide.load(R.drawable.subreddit_default_icon).transform(corners))
            .into(holder.iconImageView)
        holder.subredditNameTextView.text = subreddit.name
        holder.subscriberCountTextView.text = activity.getString(
            R.string.subscribers_number_detail,
            subreddit.nSubscribers,
        )
    }

    override fun getItemCount() = items.size

    inner class SubredditViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val binding = ItemSubredditListingBinding.bind(itemView)
        val iconImageView = binding.subredditIconGifImageViewItemSubredditListing
        val subredditNameTextView = binding.subredditNameTextViewItemSubredditListing
        val subscriberCountTextView = binding.subscriberCountTextViewItemSubredditListing
        val subscribeImageView = binding.subscribeImageViewItemSubredditListing
        val checkBox = binding.checkboxItemSubredditListing

        init {
            subscribeImageView.visibility = View.GONE
            checkBox.visibility = View.GONE
            subredditNameTextView.setTextColor(customThemeWrapper.primaryTextColor)
            subscriberCountTextView.setTextColor(customThemeWrapper.secondaryTextColor)
            activity.typeface?.let {
                subredditNameTextView.typeface = it
                subscriberCountTextView.typeface = it
            }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = items.getOrNull(position) ?: return@setOnClickListener
                itemOnClickListener.onClick(item)
            }
        }
    }
}
