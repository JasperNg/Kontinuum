package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.paging.LoadState
import androidx.paging.LoadStateAdapter
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemPaging3LoadStateBinding

class Paging3LoadingStateAdapter(
    private val activity: BaseActivity,
    private val customThemeWrapper: CustomThemeWrapper,
    private val errorStringId: Int,
    private val retryCallback: View.OnClickListener,
) : LoadStateAdapter<Paging3LoadingStateAdapter.LoadStateViewHolder>() {
    override fun onBindViewHolder(holder: LoadStateViewHolder, loadState: LoadState) =
        holder.bind(loadState)

    override fun onCreateViewHolder(parent: ViewGroup, loadState: LoadState) =
        LoadStateViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_paging_3_load_state, parent, false),
            retryCallback,
        )

    inner class LoadStateViewHolder(itemView: View, retryCallback: View.OnClickListener) :
        RecyclerView.ViewHolder(itemView) {
        private val binding = ItemPaging3LoadStateBinding.bind(itemView)

        init {
            val message = binding.errorTextViewItemPaging3LoadState
            val retry = binding.retryButtonItemPaging3LoadState
            message.setText(errorStringId)
            message.setTextColor(customThemeWrapper.primaryTextColor)
            retry.setBackgroundColor(customThemeWrapper.colorPrimaryLightTheme)
            retry.setTextColor(customThemeWrapper.buttonTextColor)
            val listener = View.OnClickListener { view ->
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION && position in 0 until itemCount) {
                    retryCallback.onClick(view)
                }
            }
            retry.setOnClickListener(listener)
            binding.errorViewRelativeLayoutItemPaging3LoadState.setOnClickListener(listener)
            activity.typeface?.let {
                message.typeface = it
                retry.typeface = it
            }
        }

        fun bind(loadState: LoadState) {
            binding.progressBarItemPaging3LoadState.isVisible = loadState is LoadState.Loading
            binding.errorViewRelativeLayoutItemPaging3LoadState.isVisible = loadState is LoadState.Error
        }
    }
}
