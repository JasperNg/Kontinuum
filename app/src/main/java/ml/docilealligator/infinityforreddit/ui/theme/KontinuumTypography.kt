package ml.docilealligator.infinityforreddit.ui.theme

import android.content.SharedPreferences
import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.compose.ContentFontSize
import ml.docilealligator.infinityforreddit.customviews.compose.FontSize
import ml.docilealligator.infinityforreddit.customviews.compose.TitleFontSize
import ml.docilealligator.infinityforreddit.customviews.compose.Typography as LegacyTypography
import ml.docilealligator.infinityforreddit.ui.settings.rememberPreferenceSnapshot
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

private fun family(fontFamily: String, custom: Typeface?): FontFamily? {
    return when (fontFamily) {
        "Default" -> null
        "BalsamiqSans" -> FontFamily(Font(R.font.balsamiq_sans))
        "BalsamiqSansBold" -> FontFamily(Font(R.font.balsamiq_sans_bold_version))
        "NotoSans" -> FontFamily(Font(R.font.noto_sans))
        "NotoSansBold" -> FontFamily(Font(R.font.noto_sans_bold_version))
        "RobotoCondensed" -> FontFamily(Font(R.font.roboto_condensed))
        "RobotoCondensedBold" -> FontFamily(Font(R.font.roboto_condensed_bold_version))
        "HarmoniaSans" -> FontFamily(Font(R.font.harmonia_sans))
        "HarmoniaSansBold" -> FontFamily(Font(R.font.harmonia_sans_bold))
        "Inter" -> FontFamily(Font(R.font.inter))
        "InterBold" -> FontFamily(Font(R.font.inter_bold))
        "Manrope" -> FontFamily(Font(R.font.manrope))
        "ManropeBold" -> FontFamily(Font(R.font.manrope_bold))
        "Sriracha" -> FontFamily(Font(R.font.sriracha_regular))
        "AtkinsonHyperlegible" -> FontFamily(Font(R.font.atkinson_hyperlegible))
        "AtkinsonHyperlegibleBold" -> FontFamily(Font(R.font.atkinson_hyperlegible_bold_version))
        "Custom" -> custom?.let { FontFamily(it) }
        else -> null
    }
}

private fun offset(style: String) = when (style) {
    "XSmall" -> -4
    "Small" -> -2
    "Large" -> 2
    "XLarge" -> 4
    "XXLarge" -> 6
    else -> 0
}

// Small uses the normal compact sizes, while XSmall reduces them by two sp.
private fun compactOffset(delta: Int) = if (delta < 0) delta + 2 else delta

private val fontKeys = setOf(
    Keys.FONT_FAMILY_KEY, Keys.TITLE_FONT_FAMILY_KEY, Keys.CONTENT_FONT_FAMILY_KEY,
    Keys.FONT_SIZE_KEY, Keys.TITLE_FONT_SIZE_KEY, Keys.CONTENT_FONT_SIZE_KEY,
)

@Immutable
private data class FontSettings(
    val general: String = "",
    val title: String = "",
    val content: String = "",
    val size: String = "",
    val titleSize: String = "",
    val contentSize: String = "",
)

private val defaultFonts = FontSettings()

private fun SharedPreferences.fontSetting(key: String): String = try {
    getString(key, null).orEmpty()
} catch (_: ClassCastException) {
    ""
}

/** Match the legacy size tables, including their lower bounds for compact labels. */
@Composable
internal fun rememberTypography(prefs: SharedPreferences): LegacyTypography {
    val app = LocalContext.current.applicationContext as? Infinity
    // A single preference listener publishes all six settings together on start or bulk edits.
    val settings by rememberPreferenceSnapshot(prefs, fontKeys, defaultFonts) {
        FontSettings(
            fontSetting(Keys.FONT_FAMILY_KEY), fontSetting(Keys.TITLE_FONT_FAMILY_KEY),
            fontSetting(Keys.CONTENT_FONT_FAMILY_KEY), fontSetting(Keys.FONT_SIZE_KEY),
            fontSetting(Keys.TITLE_FONT_SIZE_KEY), fontSetting(Keys.CONTENT_FONT_SIZE_KEY),
        )
    }
    return remember(app, settings) {
        val (general, title, content, size, titleSize, contentSize) = settings
        val g = offset(size)
        val t = offset(titleSize)
        val c = offset(contentSize)
        LegacyTypography(
            family(general, app?.typeface),
            family(title, app?.titleTypeface),
            family(content, app?.contentTypeface),
            FontSize(
                (14 + g).sp, (10 + compactOffset(g)).sp, (12 + compactOffset(g)).sp,
                (16 + g).sp, (18 + g).sp, (20 + g).sp,
            ),
            TitleFontSize(
                (14 + t).sp, (12 + compactOffset(t)).sp,
                (16 + t).sp, (18 + t).sp, (20 + t).sp,
            ),
            ContentFontSize(
                (14 + c).sp, (12 + compactOffset(c)).sp,
                (16 + c).sp, (18 + c).sp, (20 + c).sp,
            ),
        )
    }
}

internal fun LegacyTypography.materialTypography(): Typography {
    fun TextStyle.scaled(family: FontFamily?, delta: Float) = copy(
        fontFamily = family ?: this.fontFamily,
        fontSize = (fontSize.value + delta).sp,
        lineHeight = (lineHeight.value + delta * 1.35f).sp,
    )
    fun TextStyle.title() = scaled(titleFontFamily, titleFontSize.default.value - 14)
    fun TextStyle.body() = scaled(contentFontFamily, contentFontSize.default.value - 14)
    fun TextStyle.label() = scaled(this@materialTypography.fontFamily, this@materialTypography.fontSize.default.value - 14)
    return with(Typography()) {
        copy(
            displayLarge = displayLarge.title(),
            displayMedium = displayMedium.title(),
            displaySmall = displaySmall.title(),
            headlineLarge = headlineLarge.title(),
            headlineMedium = headlineMedium.title(),
            headlineSmall = headlineSmall.title(),
            titleLarge = titleLarge.title(),
            titleMedium = titleMedium.title(),
            titleSmall = titleSmall.title(),
            bodyLarge = bodyLarge.body(),
            bodyMedium = bodyMedium.body(),
            bodySmall = bodySmall.body(),
            labelLarge = labelLarge.label(),
            labelMedium = labelMedium.label(),
            labelSmall = labelSmall.label(),
        )
    }
}
