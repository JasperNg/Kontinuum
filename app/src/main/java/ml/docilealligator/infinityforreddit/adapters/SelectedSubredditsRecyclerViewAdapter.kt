package ml.docilealligator.infinityforreddit.adapters

import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.RequestManager
import com.bumptech.glide.request.RequestOptions
import java.util.Locale
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemSelectedSubredditBinding
import ml.docilealligator.infinityforreddit.multireddit.ExpandedSubredditInMultiReddit

class SelectedSubredditsRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val glide: RequestManager?,
    val subreddits: ArrayList<ExpandedSubredditInMultiReddit>,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val iconOptions = RequestOptions.bitmapTransform(RoundedCornersTransformation(72, 0))

    val subredditNames: ArrayList<String>
        get() = subreddits.mapTo(ArrayList(subreddits.size)) { it.name }

    fun addSubreddits(newSubreddits: List<ExpandedSubredditInMultiReddit>) {
        // A subreddit can be picked both through search and from the subscription list.
        val listed = subreddits.mapTo(HashSet()) { it.name.lowercase(Locale.ROOT) }
        val added = newSubreddits.filter { listed.add(it.name.lowercase(Locale.ROOT)) }
        if (added.isEmpty()) return
        val start = subreddits.size
        subreddits.addAll(added)
        notifyItemRangeInserted(start, added.size)
    }

    fun addUserInSubredditType(username: String) {
        val key = username.lowercase(Locale.ROOT)
        if (subreddits.any { it.name.lowercase(Locale.ROOT) == key }) return
        subreddits.add(ExpandedSubredditInMultiReddit(username, null))
        notifyItemInserted(subreddits.lastIndex)
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is SubredditViewHolder) glide?.clear(holder.binding.iconImageViewItemSelectedSubreddit)
        super.onViewRecycled(holder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        SubredditViewHolder(
            ItemSelectedSubredditBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is SubredditViewHolder) return
        val subreddit = subreddits.getOrNull(position) ?: return
        glide?.let {
            it.load(subreddit.iconUrl)
                .apply(iconOptions)
                .error(it.load(R.drawable.subreddit_default_icon).apply(iconOptions))
                .into(holder.binding.iconImageViewItemSelectedSubreddit)
        }
        holder.binding.subredditNameItemSelectedSubreddit.text = subreddit.name
    }

    override fun getItemCount() = subreddits.size

    inner class SubredditViewHolder(val binding: ItemSelectedSubredditBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val color = customThemeWrapper.primaryIconColor
            val name = binding.subredditNameItemSelectedSubreddit
            val delete = binding.deleteImageViewItemSelectedSubreddit
            name.setTextColor(color)
            delete.setColorFilter(color, PorterDuff.Mode.SRC_IN)
            activity.typeface?.let { name.typeface = it }
            delete.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION || position !in subreddits.indices) return@setOnClickListener
                subreddits.removeAt(position)
                notifyItemRemoved(position)
            }
        }
    }
}
