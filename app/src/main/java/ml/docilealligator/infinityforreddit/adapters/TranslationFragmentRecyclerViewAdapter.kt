package ml.docilealligator.infinityforreddit.adapters

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.databinding.ItemTranslationContributorBinding
import ml.docilealligator.infinityforreddit.settings.Translation

class TranslationFragmentRecyclerViewAdapter(
    private val activity: BaseActivity,
    customThemeWrapper: CustomThemeWrapper,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val primaryTextColor = customThemeWrapper.primaryTextColor
    private val secondaryTextColor = customThemeWrapper.secondaryTextColor
    private val contributors = Translation.getTranslationContributors()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        TranslationContributorViewHolder(
            ItemTranslationContributorBinding.inflate(LayoutInflater.from(parent.context), parent, false),
        )

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder !is TranslationContributorViewHolder) return
        val translation = contributors.getOrNull(position) ?: return
        with(holder.binding) {
            val flag = countryFlagImageViewItemTranslationContributor
            if (translation.flagDrawableId < 0) {
                flag.setImageDrawable(null)
            } else {
                flag.setImageResource(translation.flagDrawableId)
            }
            languageNameTextViewItemTranslationContributor.text = translation.language
            contributorNamesTextViewItemTranslationContributor.text = translation.contributors
        }
    }

    override fun getItemCount() = contributors.size

    inner class TranslationContributorViewHolder(val binding: ItemTranslationContributorBinding) :
        RecyclerView.ViewHolder(binding.root) {
        init {
            val language = binding.languageNameTextViewItemTranslationContributor
            val names = binding.contributorNamesTextViewItemTranslationContributor
            activity.typeface?.let {
                language.typeface = it
                names.typeface = it
            }
            language.setTextColor(primaryTextColor)
            names.setTextColor(secondaryTextColor)
            itemView.setOnClickListener {
                val position = bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION || position !in contributors.indices) return@setOnClickListener
                val intent = Intent(activity, LinkResolverActivity::class.java)
                intent.data = Uri.parse("https://poeditor.com/join/project?hash=b2IRyfaJv6")
                activity.startActivity(intent)
            }
        }
    }
}
