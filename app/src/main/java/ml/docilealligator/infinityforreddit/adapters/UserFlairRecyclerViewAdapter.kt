package ml.docilealligator.infinityforreddit.adapters

import android.graphics.PorterDuff
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemUserFlairBinding
import ml.docilealligator.infinityforreddit.user.UserFlair
import ml.docilealligator.infinityforreddit.utils.Utils

class UserFlairRecyclerViewAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val userFlairs: ArrayList<UserFlair>,
    private val itemClickListener: ItemClickListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    fun interface ItemClickListener {
        fun onClick(userFlair: UserFlair?, editUserFlair: Boolean)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        UserFlairViewHolder(
            ItemUserFlairBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is UserFlairViewHolder) return
        val label = holder.binding.userFlairHtmlTextViewItemUserFlair
        val edit = holder.binding.editUserFlairImageViewItemUserFlair
        if (position == 0) {
            label.setText(R.string.clear_user_flair)
            edit.isVisible = false
            return
        }
        val flair = userFlairs.getOrNull(position - 1) ?: return
        if (flair.htmlText.isEmpty()) {
            label.text = flair.text
        } else {
            Utils.setHTMLWithImageToTextView(label, flair.htmlText, true)
        }
        edit.isVisible = flair.isEditable
    }

    override fun getItemCount() = userFlairs.size + 1

    inner class UserFlairViewHolder(val binding: ItemUserFlairBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            val label = binding.userFlairHtmlTextViewItemUserFlair
            val edit = binding.editUserFlairImageViewItemUserFlair
            label.setTextColor(customThemeWrapper.primaryTextColor)
            edit.setColorFilter(customThemeWrapper.primaryTextColor, PorterDuff.Mode.SRC_IN)
            activity.typeface?.let { label.typeface = it }
            itemView.setOnClickListener { select(false) }
            edit.setOnClickListener { select(true) }
        }

        private fun select(edit: Boolean) {
            val position = bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION) return
            if (position == 0) {
                if (!edit) itemClickListener.onClick(null, false)
                return
            }
            val flair = userFlairs.getOrNull(position - 1) ?: return
            if (!edit || flair.isEditable) itemClickListener.onClick(flair, edit)
        }
    }
}
