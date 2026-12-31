package ml.docilealligator.infinityforreddit.adapters

import android.annotation.SuppressLint
import android.graphics.PorterDuff
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import java.util.Collections
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemMainPageTabBinding
import ml.docilealligator.infinityforreddit.settings.MainPageTabInput
import ml.docilealligator.infinityforreddit.settings.MainPageTabsUtils

class MainPageTabsRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val tabs: MutableList<MainPageTabInput>,
    private val startDragListener: OnStartDragListener,
    private val onChanged: Runnable,
    private val renameListener: OnRenameListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val secondaryColorSpan = ForegroundColorSpan(customThemeWrapper.secondaryTextColor)

    fun interface OnStartDragListener {
        fun onStartDrag(viewHolder: RecyclerView.ViewHolder)
    }

    fun interface OnRenameListener {
        fun onRename(tab: MainPageTabInput)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        TabViewHolder(
            ItemMainPageTabBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is TabViewHolder) return
        val tab = tabs.getOrNull(position) ?: return
        holder.binding.nameTextViewItemMainPageTab.text = labelFor(tab)
        holder.binding.deleteImageViewItemMainPageTab.isVisible = !tab.isGroup()
    }

    override fun getItemCount() = tabs.size

    private fun labelFor(tab: MainPageTabInput): CharSequence {
        val title = MainPageTabsUtils.getEffectiveTabLabel(activity, tab)
        if (tab.customTitle.isNullOrEmpty()) return title
        val defaultLabel = MainPageTabsUtils.getTabLabel(activity, tab)
        if (title == defaultLabel) return title

        // Word joiners keep the dimmed default label together when a long title wraps.
        return SpannableStringBuilder(title).append("  ").apply {
            val start = length
            defaultLabel.forEachIndexed { index, char ->
                if (index > 0) append('\u2060')
                append(char)
            }
            setSpan(secondaryColorSpan, start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    fun onItemMove(fromPosition: Int, toPosition: Int) {
        if (fromPosition !in tabs.indices || toPosition !in tabs.indices || fromPosition == toPosition) return
        Collections.swap(tabs, fromPosition, toPosition)
        notifyItemMoved(fromPosition, toPosition)
    }

    private fun move(position: Int, destination: Int) {
        if (position !in tabs.indices || destination !in tabs.indices || position == destination) return
        tabs.add(destination, tabs.removeAt(position))
        notifyItemMoved(position, destination)
        onChanged.run()
    }

    inner class TabViewHolder(val binding: ItemMainPageTabBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            val name = binding.nameTextViewItemMainPageTab
            val handle = binding.dragHandleImageViewItemMainPageTab
            val delete = binding.deleteImageViewItemMainPageTab
            name.setTextColor(customThemeWrapper.primaryTextColor)
            activity.typeface?.let { name.typeface = it }
            handle.setColorFilter(customThemeWrapper.primaryIconColor, PorterDuff.Mode.SRC_IN)
            delete.setColorFilter(customThemeWrapper.primaryIconColor, PorterDuff.Mode.SRC_IN)
            delete.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = tabs.getOrNull(position) ?: return@setOnClickListener
                if (item.isGroup()) return@setOnClickListener
                if (tabs.size <= 1) {
                    Toast.makeText(it.context, R.string.cannot_delete_last_tab, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                tabs.removeAt(position)
                notifyItemRemoved(position)
                onChanged.run()
            }
            installDragHandle(handle)
            itemView.setOnLongClickListener { showMoveMenu(it) }
        }

        @SuppressLint("ClickableViewAccessibility")
        private fun installDragHandle(handle: View) {
            handle.setOnTouchListener { _, event ->
                val position = bindingAdapterPosition
                if (event.actionMasked == MotionEvent.ACTION_DOWN &&
                    position != RecyclerView.NO_POSITION && position in tabs.indices
                ) {
                    startDragListener.onStartDrag(this)
                }
                false
            }
        }

        private fun showMoveMenu(anchor: View): Boolean {
            val position = bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION) return false
            val tab = tabs.getOrNull(position) ?: return false
            val popup = PopupMenu(anchor.context, anchor)
            with(popup.menu) {
                add(0, MENU_RENAME, 0, R.string.rename)
                if (!tab.customTitle.isNullOrEmpty()) add(0, MENU_RESET, 1, R.string.reset_name)
                add(0, MENU_MOVE_TOP, 2, R.string.move_to_top)
                add(0, MENU_MOVE_BOTTOM, 3, R.string.move_to_bottom)
            }
            popup.setOnMenuItemClickListener {
                val current = bindingAdapterPosition
                if (current == RecyclerView.NO_POSITION || tabs.getOrNull(current) !== tab) {
                    return@setOnMenuItemClickListener false
                }
                when (it.itemId) {
                    MENU_RENAME -> renameListener.onRename(tab)
                    MENU_RESET -> {
                        tab.customTitle = null
                        notifyItemChanged(current)
                        onChanged.run()
                    }
                    MENU_MOVE_TOP -> move(current, 0)
                    MENU_MOVE_BOTTOM -> move(current, tabs.lastIndex)
                    else -> return@setOnMenuItemClickListener false
                }
                true
            }
            popup.show()
            return true
        }
    }

    private companion object {
        const val MENU_RENAME = 1
        const val MENU_RESET = 2
        const val MENU_MOVE_TOP = 3
        const val MENU_MOVE_BOTTOM = 4
    }
}
