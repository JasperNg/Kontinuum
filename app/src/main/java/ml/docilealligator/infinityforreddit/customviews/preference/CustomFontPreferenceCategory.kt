package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import android.widget.TextView
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceViewHolder
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapperReceiver

open class CustomFontPreferenceCategory : PreferenceCategory, CustomFontReceiver, CustomThemeWrapperReceiver {
    private val style = PreferenceStyle()

    // Let AndroidX resolve the theme's default style for the XML constructor.
    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet? = null) : super(context, attrs)

    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int = 0) :
        super(context, attrs, defStyleAttr, defStyleRes)

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        holder.isDividerAllowedAbove = false
        val title = holder.findViewById(android.R.id.title) as? TextView ?: return
        style.theme?.let { title.setTextColor(it.colorAccent) }
        style.typeface?.let { title.typeface = it }
    }

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        style.typeface = typeface
    }

    override fun setCustomThemeWrapper(customThemeWrapper: CustomThemeWrapper) {
        style.theme = customThemeWrapper
    }
}
