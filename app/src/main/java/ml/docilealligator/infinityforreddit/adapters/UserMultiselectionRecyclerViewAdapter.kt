package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import jp.wasabeef.glide.transformations.RoundedCornersTransformation
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemSubscribedUserMultiSelectionBinding
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData
import ml.docilealligator.infinityforreddit.user.UserWithSelection

class UserMultiselectionRecyclerViewAdapter(
    private val activity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val glide = Glide.with(activity)
    private val corners = RoundedCornersTransformation(72, 0)
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val tint = ColorStateList.valueOf(customThemeWrapper.colorAccent)
    private var items = emptyList<UserWithSelection>()

    val allSelectedUsers: ArrayList<String>
        get() = items.mapNotNullTo(ArrayList()) { if (it.isSelected) it.name else null }

    fun setSubscribedUsers(subscribedUsers: List<SubscribedUserData>, selectedUsers: String?) {
        val selected = selectedUsers.orEmpty().splitToSequence(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toHashSet()
        items = UserWithSelection.convertSubscribedUsers(subscribedUsers)
        items.forEach { it.isSelected = it.name in selected }
        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
        if (holder is SubscribedUserViewHolder) {
            glide.clear(holder.binding.iconGifImageViewItemSubscribedUserMultiselection)
        }
        super.onViewRecycled(holder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        SubscribedUserViewHolder(
            ItemSubscribedUserMultiSelectionBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is SubscribedUserViewHolder) return
        val item = items.getOrNull(position) ?: return
        holder.binding.nameTextViewItemSubscribedUserMultiselection.text = item.name
        glide.load(item.iconUrl)
            .transform(corners)
            .error(glide.load(R.drawable.subreddit_default_icon).transform(corners))
            .into(holder.binding.iconGifImageViewItemSubscribedUserMultiselection)
        holder.binding.checkboxItemSubscribedUserMultiselection.isChecked = item.isSelected
    }

    override fun getItemCount() = items.size

    inner class SubscribedUserViewHolder(val binding: ItemSubscribedUserMultiSelectionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val name = binding.nameTextViewItemSubscribedUserMultiselection
            val checkBox = binding.checkboxItemSubscribedUserMultiselection
            name.setTextColor(primaryTextColor)
            checkBox.buttonTintList = tint
            activity.typeface?.let { name.typeface = it }
            checkBox.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = items.getOrNull(position) ?: return@setOnClickListener
                item.isSelected = !item.isSelected
                checkBox.isChecked = item.isSelected
            }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION && position in items.indices) checkBox.performClick()
            }
        }
    }
}
