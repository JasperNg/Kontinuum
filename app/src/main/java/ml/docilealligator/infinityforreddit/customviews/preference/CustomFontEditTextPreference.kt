package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceViewHolder
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapperReceiver

open class CustomFontEditTextPreference : EditTextPreference, CustomFontReceiver, CustomThemeWrapperReceiver {
    private val style = PreferenceStyle()

    // Let AndroidX resolve the theme's default style for the XML constructor.
    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet? = null) : super(context, attrs)

    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int = 0) :
        super(context, attrs, defStyleAttr, defStyleRes)

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        style.bind(holder, isEnabled, dimDisabled = true)
    }

    fun setSummaryTypeface(summaryTypeface: Typeface) {
        style.summaryTypeface = summaryTypeface
        notifyChanged()
    }

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        style.typeface = typeface
    }

    override fun setCustomThemeWrapper(customThemeWrapper: CustomThemeWrapper) {
        style.theme = customThemeWrapper
    }
}
