package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.databinding.ItemCrashReportBinding

class CrashReportsRecyclerViewAdapter(
    private val activity: SettingsActivity,
    crashReports: List<String>?,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val reports = crashReports.orEmpty()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        CrashReportViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_crash_report, parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is CrashReportViewHolder) return
        holder.crashReportTextView.text = reports.getOrNull(position)
    }

    override fun getItemCount() = reports.size

    private inner class CrashReportViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val crashReportTextView = ItemCrashReportBinding.bind(itemView).root

        init {
            crashReportTextView.setTextColor(activity.customThemeWrapper.primaryTextColor)
            activity.typeface?.let { crashReportTextView.typeface = it }
        }
    }
}
