package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.databinding.ItemAcknowledgementBinding
import ml.docilealligator.infinityforreddit.settings.Acknowledgement

class AcknowledgementRecyclerViewAdapter(
    private val activity: SettingsActivity,
    acknowledgements: ArrayList<Acknowledgement>?,
) : RecyclerView.Adapter<AcknowledgementRecyclerViewAdapter.AcknowledgementViewHolder>() {
    private val items = acknowledgements.orEmpty()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AcknowledgementViewHolder =
        AcknowledgementViewHolder(
            ItemAcknowledgementBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: AcknowledgementViewHolder, position: Int) {
        val acknowledgement = items.getOrNull(position) ?: return
        with(holder.binding) {
            nameTextViewItemAcknowledgement.text = acknowledgement.name
            introductionTextViewItemAcknowledgement.text = acknowledgement.introduction
        }
    }

    override fun getItemCount() = items.size

    inner class AcknowledgementViewHolder(val binding: ItemAcknowledgementBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val name = binding.nameTextViewItemAcknowledgement
            val introduction = binding.introductionTextViewItemAcknowledgement
            name.setTextColor(activity.customThemeWrapper.primaryTextColor)
            introduction.setTextColor(activity.customThemeWrapper.secondaryTextColor)
            activity.typeface?.let {
                name.typeface = it
                introduction.typeface = it
            }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val item = items.getOrNull(position) ?: return@setOnClickListener
                activity.startActivity(Intent(activity, LinkResolverActivity::class.java).setData(item.link))
            }
        }
    }
}
