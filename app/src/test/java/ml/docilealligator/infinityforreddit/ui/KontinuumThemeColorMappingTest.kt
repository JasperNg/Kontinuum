package ml.docilealligator.infinityforreddit.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumColors
import ml.docilealligator.infinityforreddit.ui.theme.kontinuumColorScheme
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class KontinuumThemeColorMappingTest {
    private fun theme(dark: Boolean = false, amoled: Boolean = false) = CustomTheme().apply {
        isLightTheme = !dark && !amoled
        isDarkTheme = dark
        isAmoledTheme = amoled
        colorPrimary = 0xff132a50.toInt()
        colorAccent = 0xfffcce5d.toInt()
        linkColor = 0xff194797.toInt()
        primaryTextColor = if (isLightTheme) 0xff101010.toInt() else 0xffeeeeee.toInt()
        secondaryTextColor = 0xff808182.toInt()
        dividerColor = 0xff908172.toInt()
        backgroundColor = if (isLightTheme) 0xfffafafa.toInt() else 0xff111111.toInt()
        cardViewBackgroundColor = if (isLightTheme) 0xffefefef.toInt() else 0xff222222.toInt()
        filledCardViewBackgroundColor = 0xff626364.toInt()
        upvoted = 0xffff4400.toInt()
        downvoted = 0xff7733ff.toInt()
        moderator = 0xff208544.toInt()
        toolbarPrimaryTextAndIconColor = 0xfffffefe.toInt()
        nsfwBackgroundColor = 0xffa02030.toInt()
        nsfwTextColor = 0xffffeeee.toInt()
        spoilerBackgroundColor = 0xff101112.toInt()
        spoilerTextColor = 0xffababab.toInt()
        readPostTitleColor = 0xff808080.toInt()
        postTitleColor = 0xff445566.toInt()
    }

    @Test
    fun lightModeUsesToolbarPrimaryAndContrastingForegrounds() {
        val theme = theme()
        val scheme = theme.kontinuumColorScheme()
        assertEquals(Color(theme.colorPrimary), scheme.primary)
        assertEquals(Color.White, scheme.onPrimary)
        assertEquals(Color(theme.colorAccent), scheme.secondary)
        assertEquals(Color.Black, scheme.onSecondary)
        assertEquals(Color(theme.linkColor), scheme.tertiary)
        assertEquals(Color.White, scheme.onTertiary)
        assertEquals(Color(theme.backgroundColor), scheme.surfaceBright)
        assertEquals(Color(theme.cardViewBackgroundColor), scheme.surfaceDim)
        assertEquals(lerp(scheme.surface, scheme.primary, 0.15f), scheme.primaryContainer)
    }

    @Test
    fun darkModeUsesAccentPrimaryAndRetainsElevatedCardColors() {
        val theme = theme(dark = true)
        val scheme = theme.kontinuumColorScheme()
        assertEquals(Color(theme.colorAccent), scheme.primary)
        assertEquals(Color.Black, scheme.onPrimary)
        assertEquals(scheme.primary, scheme.surfaceTint)
        assertEquals(Color(theme.backgroundColor), scheme.surfaceDim)
        assertEquals(Color(theme.cardViewBackgroundColor), scheme.surfaceBright)
        assertEquals(scheme.surfaceBright, scheme.surfaceContainer)
        assertEquals(lerp(scheme.surface, scheme.primary, 0.26f), scheme.primaryContainer)
    }

    @Test
    fun amoledForcesBlackSurfacesEvenWhenTheStoredBackgroundIsDifferent() {
        val theme = theme(amoled = true)
        val scheme = theme.kontinuumColorScheme()
        assertEquals(Color(theme.colorAccent), scheme.primary)
        assertEquals(Color.Black, scheme.background)
        assertEquals(Color.Black, scheme.surface)
        assertEquals(Color.Black, scheme.surfaceTint)
        assertEquals(Color.Black, scheme.surfaceContainerLowest)
        assertEquals(Color.Black, scheme.surfaceContainerLow)
        assertEquals(Color.Black, scheme.surfaceContainer)
        assertEquals(Color(theme.cardViewBackgroundColor), scheme.surfaceContainerHigh)
        assertEquals(Color(theme.filledCardViewBackgroundColor), scheme.surfaceContainerHighest)
    }

    @Test
    fun explicitModeOverridesTheFlagsOnTheStoredTheme() {
        val theme = theme(amoled = true)
        val light = theme.kontinuumColorScheme(amoled = false, dark = false)
        assertEquals(Color(theme.colorPrimary), light.primary)
        assertEquals(Color(theme.backgroundColor), light.surface)
        val amoled = theme.kontinuumColorScheme(amoled = true, dark = false)
        assertEquals(Color(theme.colorAccent), amoled.primary)
        assertEquals(Color.Black, amoled.surface)
    }

    @Test
    fun textOutlinesAndRedditRolesFollowUserColorsAcrossAllModes() {
        for (theme in listOf(theme(), theme(dark = true), theme(amoled = true))) {
            val scheme = theme.kontinuumColorScheme()
            assertEquals(Color(theme.primaryTextColor), scheme.onSurface)
            assertEquals(scheme.onSurface, scheme.onBackground)
            assertEquals(Color(theme.secondaryTextColor), scheme.outline)
            assertEquals(Color(theme.dividerColor), scheme.outlineVariant)
            assertEquals(scheme.surface, scheme.inverseOnSurface)
            assertEquals(scheme.onSurface, scheme.inverseSurface)

            val colors = KontinuumColors(theme)
            assertEquals(Color(theme.upvoted), colors.upvote)
            assertEquals(Color(theme.downvoted), colors.downvote)
            assertEquals(Color(theme.moderator), colors.moderator)
            assertEquals(Color(theme.colorAccent), colors.award)
            assertEquals(Color(theme.colorPrimary), colors.toolbar)
            assertEquals(Color(theme.toolbarPrimaryTextAndIconColor), colors.onToolbar)
            assertEquals(Color(theme.nsfwBackgroundColor), colors.nsfw)
            assertEquals(Color(theme.nsfwTextColor), colors.onNsfw)
            assertEquals(Color(theme.spoilerBackgroundColor), colors.spoiler)
            assertEquals(Color(theme.spoilerTextColor), colors.onSpoiler)
            assertEquals(Color(theme.postTitleColor), colors.postTitle)
            assertEquals(Color(theme.readPostTitleColor), colors.readPostTitle)
        }
    }

    @Test
    fun commentRailsClampNegativeDepthAndRepeatTheSnapshotEverySevenLevels() {
        val theme = theme().apply {
            commentVerticalBarColor1 = 1
            commentVerticalBarColor2 = 2
            commentVerticalBarColor3 = 3
            commentVerticalBarColor4 = 4
            commentVerticalBarColor5 = 5
            commentVerticalBarColor6 = 6
            commentVerticalBarColor7 = 7
        }
        val colors = KontinuumColors(theme)
        theme.commentVerticalBarColor1 = 42
        theme.upvoted = 0
        assertEquals(Color(0xffff4400), colors.upvote)
        assertEquals(Color(1), colors.commentDepth(-1))
        for (depth in 0..14) {
            assertEquals(Color(depth % 7 + 1), colors.commentDepth(depth))
        }
    }
}
