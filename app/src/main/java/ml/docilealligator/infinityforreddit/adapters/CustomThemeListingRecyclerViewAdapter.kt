package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.CustomThemeListingActivity
import ml.docilealligator.infinityforreddit.activities.CustomizeThemeActivity
import ml.docilealligator.infinityforreddit.bottomsheetfragments.CustomThemeOptionsBottomSheetFragment
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.databinding.ItemPredefinedCustomThemeBinding
import ml.docilealligator.infinityforreddit.databinding.ItemUserCustomThemeBinding

class CustomThemeListingRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val predefinedCustomThemes: ArrayList<CustomTheme>,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private var userCustomThemes = emptyList<CustomTheme>()
    private val firstUserPosition get() = predefinedCustomThemes.size + 2

    override fun getItemViewType(position: Int) = when {
        position == 0 -> VIEW_TYPE_PREDEFINED_THEME_DIVIDER
        position <= predefinedCustomThemes.size -> VIEW_TYPE_PREDEFINED_THEME
        position == firstUserPosition - 1 -> VIEW_TYPE_USER_THEME_DIVIDER
        else -> VIEW_TYPE_USER_THME
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_PREDEFINED_THEME_DIVIDER -> PreDefinedThemeDividerViewHolder(
                inflater.inflate(R.layout.item_theme_type_divider, parent, false),
            )
            VIEW_TYPE_PREDEFINED_THEME -> PredefinedCustomThemeViewHolder(
                ItemPredefinedCustomThemeBinding.inflate(inflater, parent, false),
            )
            VIEW_TYPE_USER_THEME_DIVIDER -> UserThemeDividerViewHolder(
                inflater.inflate(R.layout.item_theme_type_divider, parent, false),
            )
            else -> UserCustomThemeViewHolder(ItemUserCustomThemeBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is PredefinedCustomThemeViewHolder -> {
                val theme = predefinedCustomThemes.getOrNull(position - 1) ?: return
                holder.binding.colorPrimaryItemPredefinedCustomTheme.backgroundTintList =
                    ColorStateList.valueOf(theme.colorPrimary)
                holder.binding.nameTextViewItemPredefinedCustomTheme.text = theme.name
            }
            is UserCustomThemeViewHolder -> {
                val theme = userCustomThemes.getOrNull(position - firstUserPosition) ?: return
                holder.binding.colorPrimaryItemUserCustomTheme.backgroundTintList =
                    ColorStateList.valueOf(theme.colorPrimary)
                holder.binding.nameTextViewItemUserCustomTheme.text = theme.name
            }
        }
    }

    override fun getItemCount() = firstUserPosition + userCustomThemes.size

    fun setUserThemes(userThemes: List<CustomTheme>) {
        // Applying a preset saves a copy. Only hide it while every field still matches.
        userCustomThemes = userThemes.filterNot { theme ->
            val preset = predefinedCustomThemes.firstOrNull { it.name == theme.name }
            preset != null && preset.getJSONModel() == theme.getJSONModel()
        }
        notifyDataSetChanged()
    }

    private fun createTheme(theme: CustomTheme, predefined: Boolean) {
        val intent = Intent(activity, CustomizeThemeActivity::class.java)
            .putExtra(CustomizeThemeActivity.EXTRA_THEME_NAME, theme.name)
            .putExtra(CustomizeThemeActivity.EXTRA_CREATE_THEME, true)
        if (predefined) intent.putExtra(CustomizeThemeActivity.EXTRA_IS_PREDEFIINED_THEME, true)
        activity.startActivity(intent)
    }

    inner class PredefinedCustomThemeViewHolder(val binding: ItemPredefinedCustomThemeBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val name = binding.nameTextViewItemPredefinedCustomTheme
            name.setTextColor(activity.customThemeWrapper.primaryTextColor)
            binding.addImageViewItemPredefinedCustomTheme.setColorFilter(activity.customThemeWrapper.primaryIconColor)
            activity.typeface?.let { name.typeface = it }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                predefinedCustomThemes.getOrNull(position - 1)?.let { createTheme(it, true) }
            }
        }
    }

    inner class UserCustomThemeViewHolder(val binding: ItemUserCustomThemeBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val name = binding.nameTextViewItemUserCustomTheme
            val add = binding.addImageViewItemUserCustomTheme
            val share = binding.shareImageViewItemUserCustomTheme
            name.setTextColor(activity.customThemeWrapper.primaryTextColor)
            add.setColorFilter(activity.customThemeWrapper.primaryIconColor)
            share.setColorFilter(activity.customThemeWrapper.primaryIconColor)
            activity.typeface?.let { name.typeface = it }
            add.setOnClickListener { currentTheme()?.let { createTheme(it, false) } }
            share.setOnClickListener {
                currentTheme()?.let { (activity as? CustomThemeListingActivity)?.shareTheme(it) }
            }
            itemView.setOnClickListener { showOptions() }
            itemView.setOnLongClickListener { showOptions() }
        }

        private fun currentTheme(): CustomTheme? {
            val position = bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION) return null
            return userCustomThemes.getOrNull(position - firstUserPosition)
        }

        private fun showOptions(): Boolean {
            val theme = currentTheme() ?: return false
            val sheet = CustomThemeOptionsBottomSheetFragment()
            sheet.arguments = Bundle().apply {
                putString(CustomThemeOptionsBottomSheetFragment.EXTRA_THEME_NAME, theme.name)
            }
            sheet.show(activity.supportFragmentManager, sheet.tag)
            return true
        }
    }

    private fun styleDivider(view: View, label: Int) {
        if (view !is TextView) return
        view.setText(label)
        view.setTextColor(activity.customThemeWrapper.secondaryTextColor)
        activity.typeface?.let { view.typeface = it }
    }

    inner class PreDefinedThemeDividerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        init {
            styleDivider(itemView, R.string.predefined_themes)
        }
    }

    inner class UserThemeDividerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        init {
            styleDivider(itemView, R.string.user_themes)
        }
    }

    private companion object {
        const val VIEW_TYPE_PREDEFINED_THEME = 0
        const val VIEW_TYPE_USER_THME = 1
        const val VIEW_TYPE_PREDEFINED_THEME_DIVIDER = 2
        const val VIEW_TYPE_USER_THEME_DIVIDER = 3
    }
}
