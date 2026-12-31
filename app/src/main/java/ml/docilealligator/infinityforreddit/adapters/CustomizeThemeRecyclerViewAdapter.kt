package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeSettingsItem
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.ColorPickerDialog
import ml.docilealligator.infinityforreddit.databinding.DialogEditNameBinding
import ml.docilealligator.infinityforreddit.databinding.ItemCustomThemeColorItemBinding
import ml.docilealligator.infinityforreddit.databinding.ItemCustomThemeSwitchItemBinding
import ml.docilealligator.infinityforreddit.databinding.ItemThemeNameBinding
import ml.docilealligator.infinityforreddit.utils.Utils

class CustomizeThemeRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    themeName: String,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val items = ArrayList<CustomThemeSettingsItem>()
    var themeName = themeName
        private set

    override fun getItemViewType(position: Int) = when {
        position == 0 -> VIEW_TYPE_THEME_NAME
        position in 4 until items.size - 2 -> VIEW_TYPE_COLOR
        else -> VIEW_TYPE_SWITCH
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_SWITCH -> ThemeSwitchItemViewHolder(
                ItemCustomThemeSwitchItemBinding.inflate(inflater, parent, false),
            )
            VIEW_TYPE_THEME_NAME -> ThemeNameItemViewHolder(ItemThemeNameBinding.inflate(inflater, parent, false))
            else -> ThemeColorItemViewHolder(ItemCustomThemeColorItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is ThemeNameItemViewHolder) {
            holder.binding.themeNameTextViewItemThemeName.text = themeName
            return
        }
        val item = items.getOrNull(position - 1) ?: return
        when (holder) {
            is ThemeColorItemViewHolder -> with(holder.binding) {
                themeItemNameTextViewItemCustomThemeColorItem.text = item.itemName
                themeItemInfoTextViewItemCustomThemeColorItem.text = item.itemDetails
                colorImageViewItemCustomThemeColorItem.backgroundTintList = ColorStateList.valueOf(item.colorValue)
            }
            is ThemeSwitchItemViewHolder -> with(holder.binding) {
                themeItemNameTextViewItemCustomThemeSwitchItem.text = item.itemName
                themeItemInfoTextViewItemCustomThemeSwitchItem.text = item.itemName
                themeItemSwitchItemCustomThemeSwitchItem.isChecked = item.isEnabled
            }
        }
    }

    override fun getItemCount() = items.size + 1

    fun setCustomThemeSettingsItem(customThemeSettingsItems: ArrayList<CustomThemeSettingsItem>) {
        items.clear()
        items.addAll(customThemeSettingsItems)
        notifyDataSetChanged()
    }

    private fun RecyclerView.ViewHolder.currentItem(): CustomThemeSettingsItem? {
        val position = bindingAdapterPosition
        return if (position == RecyclerView.NO_POSITION) null else items.getOrNull(position - 1)
    }

    private fun styleLabels(title: TextView, description: TextView) {
        title.setTextColor(customThemeWrapper.primaryTextColor)
        description.setTextColor(customThemeWrapper.secondaryTextColor)
        activity.typeface?.let {
            title.typeface = it
            description.typeface = it
        }
    }

    inner class ThemeColorItemViewHolder(val binding: ItemCustomThemeColorItemBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            styleLabels(
                binding.themeItemNameTextViewItemCustomThemeColorItem,
                binding.themeItemInfoTextViewItemCustomThemeColorItem,
            )
            itemView.setOnClickListener {
                val item = currentItem() ?: return@setOnClickListener
                ColorPickerDialog(activity, item.colorValue) { color ->
                    if (currentItem() === item) {
                        item.colorValue = color
                        binding.colorImageViewItemCustomThemeColorItem.backgroundTintList = ColorStateList.valueOf(color)
                    }
                }.show()
            }
        }
    }

    inner class ThemeSwitchItemViewHolder(val binding: ItemCustomThemeSwitchItemBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            styleLabels(
                binding.themeItemNameTextViewItemCustomThemeSwitchItem,
                binding.themeItemInfoTextViewItemCustomThemeSwitchItem,
            )
            val toggle = binding.themeItemSwitchItemCustomThemeSwitchItem
            toggle.setOnClickListener { currentItem()?.isEnabled = toggle.isChecked }
            itemView.setOnClickListener { if (currentItem() != null) toggle.performClick() }
        }
    }

    inner class ThemeNameItemViewHolder(val binding: ItemThemeNameBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            styleLabels(binding.themeNameTextViewItemThemeName, binding.descriptionTextViewItemThemeName)
            itemView.setOnClickListener {
                if (bindingAdapterPosition != 0) return@setOnClickListener
                val input = DialogEditNameBinding.inflate(activity.layoutInflater).root
                input.setText(themeName)
                input.requestFocus()
                Utils.showKeyboard(activity, Handler(Looper.getMainLooper()), input)
                MaterialAlertDialogBuilder(activity, R.style.MaterialAlertDialogTheme)
                    .setTitle(R.string.edit_theme_name)
                    .setView(input)
                    .setPositiveButton(R.string.ok) { _, _ ->
                        themeName = input.text.toString()
                        notifyItemChanged(0)
                    }
                    .setNegativeButton(R.string.cancel, null)
                    .setOnDismissListener { Utils.hideKeyboard(activity) }
                    .show()
            }
        }
    }

    private companion object {
        const val VIEW_TYPE_COLOR = 1
        const val VIEW_TYPE_SWITCH = 2
        const val VIEW_TYPE_THEME_NAME = 3
    }
}
