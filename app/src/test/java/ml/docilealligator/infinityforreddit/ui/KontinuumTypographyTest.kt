package ml.docilealligator.infinityforreddit.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import ml.docilealligator.infinityforreddit.customviews.compose.ContentFontSize
import ml.docilealligator.infinityforreddit.customviews.compose.FontSize
import ml.docilealligator.infinityforreddit.customviews.compose.TitleFontSize
import ml.docilealligator.infinityforreddit.customviews.compose.Typography as LegacyTypography
import ml.docilealligator.infinityforreddit.ui.theme.materialTypography
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KontinuumTypographyTest {
    private fun fonts(
        general: Int = 14,
        title: Int = 14,
        content: Int = 14,
        generalFamily: FontFamily? = null,
        titleFamily: FontFamily? = null,
        contentFamily: FontFamily? = null
    ) = LegacyTypography(
        generalFamily, titleFamily, contentFamily,
        FontSize(general.sp, 10.sp, 12.sp, 16.sp, 18.sp, 20.sp),
        TitleFontSize(title.sp, 12.sp, 16.sp, 18.sp, 20.sp),
        ContentFontSize(content.sp, 12.sp, 16.sp, 18.sp, 20.sp)
    )

    private fun Typography.titles() = listOf(
        displayLarge, displayMedium, displaySmall,
        headlineLarge, headlineMedium, headlineSmall,
        titleLarge, titleMedium, titleSmall
    )

    private fun Typography.bodies() = listOf(bodyLarge, bodyMedium, bodySmall)
    private fun Typography.labels() = listOf(labelLarge, labelMedium, labelSmall)

    @Test
    fun defaultPreferencesPreserveMaterialStyles() {
        val expected = Typography()
        val actual = fonts().materialTypography()
        assertEquals(expected.titles(), actual.titles())
        assertEquals(expected.bodies(), actual.bodies())
        assertEquals(expected.labels(), actual.labels())
    }

    @Test
    fun titleContentAndGeneralPreferencesScaleTheirOwnRoles() {
        val base = Typography()
        val actual = fonts(
            general = 10, title = 20, content = 16,
            generalFamily = FontFamily.Monospace,
            titleFamily = FontFamily.Serif,
            contentFamily = FontFamily.SansSerif
        ).materialTypography()
        assertScaled(base.titles(), actual.titles(), FontFamily.Serif, 6)
        assertScaled(base.bodies(), actual.bodies(), FontFamily.SansSerif, 2)
        assertScaled(base.labels(), actual.labels(), FontFamily.Monospace, -4)
    }

    @Test
    fun changingOnlyContentSizePreservesTitlesLabelsAndBodyFonts() {
        val base = Typography()
        val actual = fonts(content = 12).materialTypography()
        assertEquals(base.titles(), actual.titles())
        assertEquals(base.labels(), actual.labels())
        for ((before, after) in base.bodies().zip(actual.bodies())) {
            assertEquals(before.fontFamily, after.fontFamily)
            assertEquals((before.fontSize.value - 2).sp, after.fontSize)
            assertEquals(before.lineHeight.value - 2.7f, after.lineHeight.value, 0.001f)
        }
    }

    private fun assertScaled(before: List<TextStyle>, after: List<TextStyle>, family: FontFamily, delta: Int) {
        for ((base, scaled) in before.zip(after)) {
            assertEquals(family, scaled.fontFamily)
            assertEquals((base.fontSize.value + delta).sp, scaled.fontSize)
            assertEquals(base.lineHeight.value + delta * 1.35f, scaled.lineHeight.value, 0.001f)
            assertEquals(base.fontWeight, scaled.fontWeight)
            assertEquals(base.letterSpacing, scaled.letterSpacing)
        }
    }
}
