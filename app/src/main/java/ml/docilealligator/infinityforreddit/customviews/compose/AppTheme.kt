package ml.docilealligator.infinityforreddit.customviews.compose

import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.TextUnit
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumColors
import ml.docilealligator.infinityforreddit.ui.theme.LocalKontinuumColors
import ml.docilealligator.infinityforreddit.ui.theme.rememberCurrentTheme
import ml.docilealligator.infinityforreddit.ui.theme.rememberTypography

val LocalAppTheme = staticCompositionLocalOf<CustomTheme> {
    error("No default theme values")
}

val LocalTypography = staticCompositionLocalOf<Typography> {
    error("No default typography values")
}

@Immutable
class Typography(
    val fontFamily: FontFamily?,
    val titleFontFamily: FontFamily?,
    val contentFontFamily: FontFamily?,
    val fontSize: FontSize,
    val titleFontSize: TitleFontSize,
    val contentFontSize: ContentFontSize
)

@Immutable
class FontSize(
    val default: TextUnit,
    val size10: TextUnit,
    val size12: TextUnit,
    val size16: TextUnit,
    val size18: TextUnit,
    val size20: TextUnit
)

@Immutable
class TitleFontSize(
    val default: TextUnit,
    val size12: TextUnit,
    val size16: TextUnit,
    val size18: TextUnit,
    val size20: TextUnit
)

@Immutable
class ContentFontSize(
    val default: TextUnit,
    val size12: TextUnit,
    val size16: TextUnit,
    val size18: TextUnit,
    val size20: TextUnit
)

@Composable
fun AppTheme(themeType: Int, sharedPreferences: SharedPreferences, content: @Composable () -> Unit) {
    val theme = rememberCurrentTheme(themeType, waitForSelection = true)
    val typography = rememberTypography(sharedPreferences)
    if (theme == null) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.05f)))
        return
    }
    val colors = remember(theme) { KontinuumColors(theme) }
    CompositionLocalProvider(
        LocalAppTheme provides theme,
        LocalTypography provides typography,
        LocalKontinuumColors provides colors,
    ) {
        MaterialTheme(content = content)
    }
}
