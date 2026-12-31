package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemMultiRedditSelectionBinding
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit

class UserMultiRedditsRecyclerViewAdapter(
    private val activity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    private val multiReddits: List<MultiReddit>,
    initiallySelectedPaths: Set<String>,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val tint = ColorStateList.valueOf(customThemeWrapper.colorAccent)
    val selectedPaths: MutableSet<String> = HashSet(initiallySelectedPaths)

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is MultiRedditViewHolder) glide.clear(holder.binding.iconGifImageViewItemMultiRedditSelection)
        super.onViewRecycled(holder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        MultiRedditViewHolder(
            ItemMultiRedditSelectionBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is MultiRedditViewHolder) return
        val item = multiReddits.getOrNull(position) ?: return
        holder.binding.nameTextViewItemMultiRedditSelection.text = item.displayName
        val fallback = glide.load(R.drawable.subreddit_default_icon).transform(corners)
        val url = item.iconUrl
        val request = if (url.isNullOrEmpty()) fallback else glide.load(url).transform(corners).error(fallback)
        request.into(holder.binding.iconGifImageViewItemMultiRedditSelection)
        holder.binding.checkboxItemMultiRedditSelection.isChecked = item.path in selectedPaths
    }

    override fun getItemCount() = multiReddits.size

    inner class MultiRedditViewHolder(val binding: ItemMultiRedditSelectionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val name = binding.nameTextViewItemMultiRedditSelection
            val checkBox = binding.checkboxItemMultiRedditSelection
            name.setTextColor(primaryTextColor)
            checkBox.buttonTintList = tint
            activity.typeface?.let { name.typeface = it }
            val toggle = View.OnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@OnClickListener
                val path = multiReddits.getOrNull(position)?.path ?: return@OnClickListener
                checkBox.isChecked = if (selectedPaths.remove(path)) false else selectedPaths.add(path)
            }
            itemView.setOnClickListener(toggle)
            checkBox.setOnClickListener(toggle)
        }
    }
}
