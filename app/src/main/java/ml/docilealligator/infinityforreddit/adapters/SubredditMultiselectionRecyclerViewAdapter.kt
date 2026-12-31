package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import java.util.Locale
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemSubscribedSubredditMultiSelectionBinding
import ml.docilealligator.infinityforreddit.subreddit.ExcludedSubreddits
import ml.docilealligator.infinityforreddit.subreddit.SubredditWithSelection
import ml.docilealligator.infinityforreddit.subscribedsubreddit.SubscribedSubredditData

class SubredditMultiselectionRecyclerViewAdapter(
    private val activity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    selectedNames: Collection<String>,
    private val excludedSubreddits: ExcludedSubreddits,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val tint = ColorStateList.valueOf(customThemeWrapper.colorAccent)
    private var items = emptyList<SubredditWithSelection>()

    // Keep ticks across Room emissions, including temporarily absent subscriptions.
    private val checkedNames = selectedNames.mapTo(HashSet()) { it.lowercase(Locale.ROOT) }

    val selectedNames: ArrayList<String>
        get() = ArrayList(checkedNames)

    val allSelectedSubreddits: ArrayList<SubredditWithSelection>
        get() = items.filterTo(ArrayList()) { it.isSelected }

    fun setSubscribedSubreddits(subscribedSubreddits: List<SubscribedSubredditData>) {
        items = subscribedSubreddits.mapNotNull { entry ->
            val name = entry.name ?: return@mapNotNull null
            if (excludedSubreddits.contains(name)) return@mapNotNull null
            SubredditWithSelection(name, entry.iconUrl.orEmpty()).apply {
                isSelected = name.lowercase(Locale.ROOT) in checkedNames
            }
        }
        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is SubscribedSubredditViewHolder) {
            glide.clear(holder.binding.iconGifImageViewItemSubscribedSubredditMultiselection)
        }
        super.onViewRecycled(holder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        SubscribedSubredditViewHolder(
            ItemSubscribedSubredditMultiSelectionBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is SubscribedSubredditViewHolder) return
        val item = items.getOrNull(position) ?: return
        holder.binding.nameTextViewItemSubscribedSubredditMultiselection.text = item.name
        glide.load(item.iconUrl)
            .transform(corners)
            .error(glide.load(R.drawable.subreddit_default_icon).transform(corners))
            .into(holder.binding.iconGifImageViewItemSubscribedSubredditMultiselection)
        holder.binding.checkboxItemSubscribedSubredditMultiselection.isChecked = item.isSelected
    }

    override fun getItemCount() = items.size

    inner class SubscribedSubredditViewHolder(val binding: ItemSubscribedSubredditMultiSelectionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val name = binding.nameTextViewItemSubscribedSubredditMultiselection
            val checkBox = binding.checkboxItemSubscribedSubredditMultiselection
            name.setTextColor(primaryTextColor)
            checkBox.buttonTintList = tint
            activity.typeface?.let { name.typeface = it }
            checkBox.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = items.getOrNull(position) ?: return@setOnClickListener
                item.isSelected = !item.isSelected
                val key = item.name.lowercase(Locale.ROOT)
                if (item.isSelected) checkedNames.add(key) else checkedNames.remove(key)
                checkBox.isChecked = item.isSelected
            }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION && position in items.indices) checkBox.performClick()
            }
        }
    }
}
