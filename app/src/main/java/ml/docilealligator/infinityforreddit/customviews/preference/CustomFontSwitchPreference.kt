package ml.docilealligator.infinityforreddit.customviews.preference

import android.content.Context
import android.graphics.Typeface
import android.util.AttributeSet
import androidx.preference.PreferenceViewHolder
import androidx.preference.SwitchPreference
import com.google.android.material.materialswitch.MaterialSwitch
import ml.docilealligator.infinityforreddit.CustomFontReceiver
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapperReceiver

open class CustomFontSwitchPreference : SwitchPreference, CustomFontReceiver, CustomThemeWrapperReceiver {
    private val style = PreferenceStyle()
    private var materialSwitch: MaterialSwitch? = null

    init {
        widgetLayoutResource = R.layout.preference_switch
    }

    // Let AndroidX resolve the theme's default style for the XML constructor.
    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet? = null) : super(context, attrs)

    @JvmOverloads
    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int = 0) :
        super(context, attrs, defStyleAttr, defStyleRes)

    override fun setChecked(checked: Boolean) {
        super.setChecked(checked)
        materialSwitch?.isChecked = checked
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        materialSwitch = holder.findViewById(R.id.material_switch_switch_preference) as? MaterialSwitch
        materialSwitch?.let { widget ->
            widget.isChecked = isChecked
            widget.isEnabled = isEnabled
            // The themed thumb and track use a solid tint even while disabled.
            widget.alpha = if (isEnabled) 1f else 0.5f
            widget.setOnClickListener { onClick() }
        }
        style.bind(holder, isEnabled, dimTitle = true)
    }

    override fun setCustomFont(typeface: Typeface?, titleTypeface: Typeface?, contentTypeface: Typeface?) {
        style.typeface = typeface
    }

    override fun setCustomThemeWrapper(customThemeWrapper: CustomThemeWrapper) {
        style.theme = customThemeWrapper
    }
}
