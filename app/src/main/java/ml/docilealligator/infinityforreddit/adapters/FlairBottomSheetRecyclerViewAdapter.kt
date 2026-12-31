package ml.docilealligator.infinityforreddit.adapters

import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.DialogEditFlairBinding
import ml.docilealligator.infinityforreddit.databinding.ItemFlairBinding
import ml.docilealligator.infinityforreddit.subreddit.Flair
import ml.docilealligator.infinityforreddit.utils.FlairUtils
import ml.docilealligator.infinityforreddit.utils.Utils

class FlairBottomSheetRecyclerViewAdapter(
    private val activity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    private val itemClickListener: ItemClickListener,
) : RecyclerView.Adapter<FlairBottomSheetRecyclerViewAdapter.FlairViewHolder>() {
    private val flairTextColor = customThemeWrapper.primaryTextColor
    private var flairs = emptyList<Flair>()

    fun interface ItemClickListener {
        fun onClick(flair: Flair)
    }

    fun changeDataset(flairs: List<Flair>?) {
        this.flairs = flairs.orEmpty()
        notifyDataSetChanged()
    }

    override fun onViewRecycled(holder: FlairViewHolder) {
        holder.binding.editFlairImageViewItemFlair.isVisible = false
        super.onViewRecycled(holder)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FlairViewHolder =
        FlairViewHolder(
            ItemFlairBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: FlairViewHolder, position: Int) {
        val flair = flairs.getOrNull(position) ?: return
        holder.binding.editFlairImageViewItemFlair.isVisible = flair.isEditable
        FlairUtils.setFlairText(holder.binding.flairTextViewItemFlair, flair, true)
    }

    override fun getItemCount() = flairs.size

    inner class FlairViewHolder(val binding: ItemFlairBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            binding.flairTextViewItemFlair.setTextColor(flairTextColor)
            activity.typeface?.let { binding.flairTextViewItemFlair.typeface = it }
            binding.editFlairImageViewItemFlair.setOnClickListener {
                currentFlair()?.takeIf { it.isEditable }?.let(::edit)
            }
            itemView.setOnClickListener {
                val flair = currentFlair() ?: return@setOnClickListener
                if (flair.isEditable && flair.text.isEmpty()) edit(flair) else itemClickListener.onClick(flair)
            }
        }

        private fun currentFlair(): Flair? {
            val position = bindingAdapterPosition
            return if (position == RecyclerView.NO_POSITION) null else flairs.getOrNull(position)
        }

        private fun edit(flair: Flair) {
            val dialog = DialogEditFlairBinding.inflate(activity.layoutInflater)
            val input = dialog.flairEditTextEditFlairDialog
            input.requestFocus()
            Utils.showKeyboard(activity, Handler(Looper.getMainLooper()), input)
            MaterialAlertDialogBuilder(activity, R.style.MaterialAlertDialogTheme)
                .setTitle(R.string.edit_flair)
                .setView(dialog.root)
                .setPositiveButton(R.string.ok) { _, _ ->
                    if (currentFlair() === flair) {
                        flair.text = input.text.toString()
                        itemClickListener.onClick(flair)
                    }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }
    }
}
