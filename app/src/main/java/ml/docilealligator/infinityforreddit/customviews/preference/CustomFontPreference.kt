package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.widget.ImageView
import android.widget.TextView
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapperReceiver

open class CustomFontPreference : Preference, CustomFontReceiver, CustomThemeWrapperReceiver {
    private val style = PreferenceStyle()

    // Let AndroidX resolve the theme's default style for the XML constructor.
    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet? = null) : super(context, attrs)

    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int = 0) :
        super(context, attrs, defStyleAttr, defStyleRes)

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        style.bind(holder, isEnabled)
    }

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        style.typeface = typeface
    }

    override fun setCustomThemeWrapper(customThemeWrapper: CustomThemeWrapper) {
        style.theme = customThemeWrapper
    }
}

internal class PreferenceStyle {
    var theme: CustomThemeWrapper? = null
    var typeface: Typeface? = null
    var summaryTypeface: Typeface? = null

    fun bind(holder: PreferenceViewHolder, enabled: Boolean, dimDisabled: Boolean = false, dimTitle: Boolean = false) {
        val icon = holder.findViewById(android.R.id.icon)
        val title = holder.findViewById(android.R.id.title) as? TextView
        val summary = holder.findViewById(android.R.id.summary) as? TextView
        theme?.let {
            val iconColor = if (enabled) it.primaryIconColor else it.secondaryTextColor
            (icon as? ImageView)?.setColorFilter(iconColor, android.graphics.PorterDuff.Mode.SRC_IN)
            title?.setTextColor(if (dimTitle && !enabled) it.secondaryTextColor else it.primaryTextColor)
            summary?.setTextColor(it.secondaryTextColor)
        }
        if (dimDisabled) {
            val alpha = if (enabled) 1f else 0.5f
            icon?.alpha = alpha
            title?.alpha = alpha
            summary?.alpha = alpha
        }
        typeface?.let { title?.typeface = it }
        (summaryTypeface ?: typeface)?.let { summary?.typeface = it }
    }
}
