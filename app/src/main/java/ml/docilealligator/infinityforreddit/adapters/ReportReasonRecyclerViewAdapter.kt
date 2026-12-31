package ml.docilealligator.infinityforreddit.adapters

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemReportReasonBinding
import ml.docilealligator.infinityforreddit.thing.ReportReason

class ReportReasonRecyclerViewAdapter(
    private val activity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
    val generalReasons: ArrayList<ReportReason>,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val tint = ColorStateList.valueOf(customThemeWrapper.colorAccent)

    var rules: ArrayList<ReportReason>? = null
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    val selectedReason: ReportReason?
        get() = rules?.firstOrNull { it.isSelected } ?: generalReasons.firstOrNull { it.isSelected }

    private fun reasonAt(position: Int): ReportReason? =
        generalReasons.getOrNull(position) ?: rules?.getOrNull(position - generalReasons.size)

    private fun clearSelection(reasons: List<ReportReason>, offset: Int) {
        reasons.forEachIndexed { index, reason ->
            if (reason.isSelected) {
                reason.isSelected = false
                notifyItemChanged(offset + index)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        ReasonViewHolder(
            ItemReportReasonBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is ReasonViewHolder) return
        val reason = reasonAt(position) ?: return
        holder.binding.reasonTextViewItemReportReason.text = reason.reportReason
        holder.binding.checkBoxItemReportReason.isChecked = reason.isSelected
    }

    override fun getItemCount() = generalReasons.size + rules.orEmpty().size

    inner class ReasonViewHolder(val binding: ItemReportReasonBinding) : RecyclerView.ViewHolder(binding.root) {
        init {
            val label = binding.reasonTextViewItemReportReason
            val checkBox = binding.checkBoxItemReportReason
            label.setTextColor(primaryTextColor)
            checkBox.buttonTintList = tint
            activity.typeface?.let { label.typeface = it }
            checkBox.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return@setOnClickListener
                val reason = reasonAt(position) ?: return@setOnClickListener
                clearSelection(generalReasons, 0)
                clearSelection(rules.orEmpty(), generalReasons.size)
                reason.isSelected = checkBox.isChecked
            }
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION && position in 0 until itemCount) checkBox.performClick()
            }
        }
    }
}
