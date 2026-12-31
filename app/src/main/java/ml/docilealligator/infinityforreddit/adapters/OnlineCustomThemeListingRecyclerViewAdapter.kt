package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.paging.PagingDataAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.CustomThemeListingActivity
import ml.docilealligator.infinityforreddit.activities.CustomizeThemeActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CustomThemeOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.OnlineCustomThemeMetadata
import ml.docilealligator.infinityforreddit.databinding.ItemUserCustomThemeBinding

class OnlineCustomThemeListingRecyclerViewAdapter(private val activity: BaseActivity) :
    PagingDataAdapter<OnlineCustomThemeMetadata, RecyclerView.ViewHolder>(ThemeDiff) {
    override fun getItemViewType(position: Int) = VIEW_TYPE_USER_THEME

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_USER_THEME_DIVIDER -> OnlineCustomThemeDividerViewHolder(
                inflater.inflate(R.layout.item_theme_type_divider, parent, false),
            )
            else -> OnlineCustomThemeViewHolder(ItemUserCustomThemeBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is OnlineCustomThemeViewHolder || position !in 0 until itemCount) return
        val theme = getItem(position)
        val color = theme?.colorPrimary?.let { runCatching { Color.parseColor(it) }.getOrNull() }
        holder.binding.colorPrimaryItemUserCustomTheme.backgroundTintList = color?.let { ColorStateList.valueOf(it) }
        holder.binding.nameTextViewItemUserCustomTheme.text = theme?.name
    }

    fun updateMetadata(index: Int, themeName: String, primaryColor: String) {
        if (index !in 0 until itemCount) return
        val metadata = peek(index) ?: return
        metadata.name = themeName
        metadata.colorPrimary = primaryColor
        notifyItemChanged(index)
    }

    inner class OnlineCustomThemeViewHolder(val binding: ItemUserCustomThemeBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            activity.typeface?.let { binding.nameTextViewItemUserCustomTheme.typeface = it }
            binding.addImageViewItemUserCustomTheme.setOnClickListener {
                withTheme { theme, _ ->
                    val intent = Intent(activity, CustomizeThemeActivity::class.java)
                        .putExtra(CustomizeThemeActivity.EXTRA_THEME_NAME, theme.name)
                        .putExtra(CustomizeThemeActivity.EXTRA_ONLINE_CUSTOM_THEME_METADATA, theme)
                        .putExtra(CustomizeThemeActivity.EXTRA_CREATE_THEME, true)
                    activity.startActivity(intent)
                }
            }
            binding.shareImageViewItemUserCustomTheme.setOnClickListener {
                withTheme { theme, _ -> (activity as? CustomThemeListingActivity)?.shareTheme(theme) }
            }
            itemView.setOnClickListener { showOptions() }
            itemView.setOnLongClickListener { showOptions() }
        }

        private inline fun withTheme(action: (OnlineCustomThemeMetadata, Int) -> Unit): Boolean {
            val position = bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION || position !in 0 until itemCount) return false
            val theme = peek(position) ?: return false
            action(theme, position)
            return true
        }

        private fun showOptions() = withTheme { theme, position ->
            CustomThemeOptionsBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putString(CustomThemeOptionsBottomSheetFragment.EXTRA_THEME_NAME, theme.name)
                    putParcelable(CustomThemeOptionsBottomSheetFragment.EXTRA_ONLINE_CUSTOM_THEME_METADATA, theme)
                    putInt(CustomThemeOptionsBottomSheetFragment.EXTRA_INDEX_IN_THEME_LIST, position)
                }
                show(this@OnlineCustomThemeListingRecyclerViewAdapter.activity.supportFragmentManager, tag)
            }
        }
    }

    inner class OnlineCustomThemeDividerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        init {
            activity.typeface?.let { (itemView as? TextView)?.typeface = it }
        }
    }

    private object ThemeDiff : DiffUtil.ItemCallback<OnlineCustomThemeMetadata>() {
        override fun areItemsTheSame(oldItem: OnlineCustomThemeMetadata, newItem: OnlineCustomThemeMetadata) =
            oldItem.name == newItem.name && oldItem.username == newItem.username

        override fun areContentsTheSame(oldItem: OnlineCustomThemeMetadata, newItem: OnlineCustomThemeMetadata) =
            oldItem.colorPrimary == newItem.colorPrimary && oldItem.id == newItem.id
    }

    private companion object {
        const val VIEW_TYPE_USER_THEME = 1
        const val VIEW_TYPE_USER_THEME_DIVIDER = 2
    }
}
