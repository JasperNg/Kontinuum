package ml.docilealligator.infinityforreddit.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.VisibleForTesting
import androidx.recyclerview.widget.RecyclerView
import java.util.Locale
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.databinding.ItemSettingsSearchBinding
import ml.docilealligator.infinityforreddit.settings.SettingsSearchItem
import ml.docilealligator.infinityforreddit.settings.SettingsSearchRegistry

class SettingsSearchAdapter(private val listener: OnItemClickListener) :
    RecyclerView.Adapter<SettingsSearchAdapter.ViewHolder>() {
    fun interface OnItemClickListener {
        fun onItemClick(item: SettingsSearchItem)
    }

    @get:VisibleForTesting
    var filteredItems: List<SettingsSearchItem> = emptyList()
        private set

    val isEmpty: Boolean
        get() = filteredItems.isEmpty()

    fun filter(query: String?) {
        // Match the locale-independent folding in SettingsSearchItem.
        val term = query.orEmpty().trim().lowercase(Locale.ROOT)
        val all = SettingsSearchRegistry.getInstance().items
        filteredItems = buildList {
            if (term.isEmpty()) {
                addAll(all)
                return@buildList
            }
            // Keep title matches ahead of the broader breadcrumb matches.
            val others = ArrayList<SettingsSearchItem>()
            for (item in all) {
                if (term !in item.searchHaystack) continue
                if (term in item.titleLower) add(item) else others.add(item)
            }
            addAll(others)
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_settings_search, parent, false)
        val holder = ViewHolder(view)
        view.setOnClickListener {
            val position = holder.bindingAdapterPosition
            if (position == RecyclerView.NO_POSITION) return@setOnClickListener
            filteredItems.getOrNull(position)?.let(listener::onItemClick)
        }
        return holder
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = filteredItems.getOrNull(position) ?: return
        holder.titleView.text = item.title
        holder.breadcrumbView.text = item.breadcrumb
    }

    override fun getItemCount() = filteredItems.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val binding = ItemSettingsSearchBinding.bind(itemView)
        val titleView = binding.titleItemSettingsSearch
        val breadcrumbView = binding.breadcrumbItemSettingsSearch
    }
}
