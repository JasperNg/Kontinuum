package ml.docilealligator.infinityforreddit.ui.theme

import android.content.SharedPreferences
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalWithComputedDefaultOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.map
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.customtheme.CustomTheme
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.customviews.compose.LocalAppTheme
import ml.docilealligator.infinityforreddit.customviews.compose.LocalTypography
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils.AMOLED
import ml.docilealligator.infinityforreddit.utils.CustomThemeSharedPreferencesUtils.DARK

/** Snapshot the mutable database entity. Replace the entity when editing a live theme. */
@Immutable
class KontinuumColors(theme: CustomTheme) {
    val upvote = Color(theme.upvoted)
    val downvote = Color(theme.downvoted)
    val stickied = Color(theme.stickiedPostIconTint)
    val archived = Color(theme.archivedTint)
    val locked = Color(theme.lockedIconTint)
    val crosspost = Color(theme.crosspostIconTint)
    val moderator = Color(theme.moderator)
    val submitter = Color(theme.submitter)
    val currentUser = Color(theme.currentUser)
    val username = Color(theme.username)
    val subreddit = Color(theme.subreddit)
    // There is no separate award tint in CustomTheme.
    val award = Color(theme.colorAccent)
    val nsfw = Color(theme.nsfwBackgroundColor)
    val onNsfw = Color(theme.nsfwTextColor)
    val spoiler = Color(theme.spoilerBackgroundColor)
    val onSpoiler = Color(theme.spoilerTextColor)
    val flair = Color(theme.flairBackgroundColor)
    val onFlair = Color(theme.flairTextColor)
    val authorFlair = Color(theme.authorFlairTextColor)
    val cardBackground = Color(theme.cardViewBackgroundColor)
    val readCardBackground = Color(theme.readPostCardViewBackgroundColor)
    val divider = Color(theme.dividerColor)
    val postTitle = Color(theme.postTitleColor)
    val postContent = Color(theme.postContentColor)
    val readPostTitle = Color(theme.readPostTitleColor)
    val readPostContent = Color(theme.readPostContentColor)
    val postInfo = Color(theme.postIconAndInfoColor)
    val secondaryText = Color(theme.secondaryTextColor)
    val link = Color(theme.linkColor)
    val comment = Color(theme.commentColor)
    val commentInfo = Color(theme.commentIconAndInfoColor)
    val commentBackground = Color(theme.commentBackgroundColor)
    val collapsedComment = Color(theme.fullyCollapsedCommentBackgroundColor)
    val toolbar = Color(theme.colorPrimary)
    val onToolbar = Color(theme.toolbarPrimaryTextAndIconColor)
    private val depthColors = intArrayOf(
        theme.commentVerticalBarColor1, theme.commentVerticalBarColor2, theme.commentVerticalBarColor3,
        theme.commentVerticalBarColor4, theme.commentVerticalBarColor5, theme.commentVerticalBarColor6,
        theme.commentVerticalBarColor7,
    )

    /** Zero-based rail index. Deep threads repeat the seven user-selected colors. */
    fun commentDepth(index: Int) = Color(depthColors[index.coerceAtLeast(0) % depthColors.size])
}

// Also works inside an existing AppTheme while a screen is being migrated.
val LocalKontinuumColors = compositionLocalWithComputedDefaultOf {
    KontinuumColors(LocalAppTheme.currentValue)
}

private val kontinuumShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

internal fun Color.contrastingText() = if (luminance() > 0.179f) Color.Black else Color.White

/** The legacy primary doubles as the toolbar background (often black in dark themes). */
fun CustomTheme.kontinuumColorScheme(
    amoled: Boolean = isAmoledTheme,
    dark: Boolean = isDarkTheme || amoled,
): ColorScheme {
    val base = if (dark || amoled) darkColorScheme() else lightColorScheme()
    val surface = if (amoled) Color.Black else Color(backgroundColor)
    val card = Color(cardViewBackgroundColor)
    val text = Color(primaryTextColor)
    val primary = Color(if (dark || amoled) colorAccent else colorPrimary)
    val secondary = Color(colorAccent)
    val tertiary = Color(linkColor)
    fun container(color: Color) = lerp(surface, color, if (dark || amoled) 0.26f else 0.15f)
    return base.copy(
        primary = primary, onPrimary = primary.contrastingText(),
        primaryContainer = container(primary), onPrimaryContainer = text,
        secondary = secondary, onSecondary = secondary.contrastingText(),
        secondaryContainer = container(secondary), onSecondaryContainer = text,
        tertiary = tertiary, onTertiary = tertiary.contrastingText(),
        tertiaryContainer = container(tertiary), onTertiaryContainer = text,
        background = surface, onBackground = text,
        surface = surface, onSurface = text, surfaceTint = if (amoled) Color.Black else primary,
        surfaceVariant = Color(filledCardViewBackgroundColor), onSurfaceVariant = Color(secondaryTextColor),
        surfaceContainerLowest = surface, surfaceContainerLow = if (amoled) surface else card,
        surfaceContainer = if (amoled) surface else card,
        surfaceContainerHigh = card, surfaceContainerHighest = Color(filledCardViewBackgroundColor),
        surfaceBright = if (dark || amoled) card else surface,
        surfaceDim = if (dark || amoled) surface else card,
        outline = Color(secondaryTextColor), outlineVariant = Color(dividerColor),
        inverseSurface = text, inverseOnSurface = surface, inversePrimary = Color(colorAccent),
    )
}

/** Drop-in entry point for activities that already resolve the theme mode with a wrapper. */
@Composable
fun KontinuumTheme(
    wrapper: CustomThemeWrapper,
    sharedPreferences: SharedPreferences,
    content: @Composable () -> Unit,
) = KontinuumTheme(wrapper.themeType, sharedPreferences, content)

@Composable
fun KontinuumTheme(
    themeType: Int,
    sharedPreferences: SharedPreferences,
    content: @Composable () -> Unit,
) {
    val theme = rememberCurrentTheme(themeType, waitForSelection = false) ?: return
    KontinuumTheme(theme, sharedPreferences, themeType == AMOLED, themeType == DARK, content)
}

@Composable
internal fun rememberCurrentTheme(themeType: Int, waitForSelection: Boolean): CustomTheme? {
    val context = LocalContext.current
    val fallback = remember(context, themeType) {
        when (themeType) {
            DARK -> CustomThemeWrapper.getIndigoDark(context)
            AMOLED -> CustomThemeWrapper.getIndigoAmoled(context)
            else -> CustomThemeWrapper.getIndigo(context)
        }
    }
    val app = context.applicationContext as? Infinity ?: return fallback
    val flow = remember(app, themeType, fallback) {
        val dao = app.mRedditDataRoomDatabase.customThemeDaoKt()
        when (themeType) {
            DARK -> dao.getDarkCustomThemeFlow()
            AMOLED -> dao.getAmoledCustomThemeFlow()
            else -> dao.getLightCustomThemeFlow()
        }.map { it ?: fallback }
    }
    // Keep legacy screen content mounted while switching modes after the initial load.
    if (waitForSelection) return flow.collectAsStateWithLifecycle(initialValue = null).value
    return key(flow) { flow.collectAsStateWithLifecycle(initialValue = fallback).value }
}

/** Explicit theme entry point for previews and the custom theme editor. */
@Composable
fun KontinuumTheme(
    theme: CustomTheme,
    sharedPreferences: SharedPreferences,
    amoled: Boolean = theme.isAmoledTheme,
    dark: Boolean = theme.isDarkTheme || amoled,
    content: @Composable () -> Unit,
) {
    val fonts = rememberTypography(sharedPreferences)
    val typography = remember(fonts) { fonts.materialTypography() }
    val scheme = remember(theme, amoled, dark) { theme.kontinuumColorScheme(amoled, dark) }
    val colors = remember(theme) { KontinuumColors(theme) }
    CompositionLocalProvider(
        LocalAppTheme provides theme,
        LocalTypography provides fonts,
        LocalKontinuumColors provides colors,
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = kontinuumShapes, content = content)
    }
}

/** Call from onCreate, or from a LaunchedEffect keyed to both bar flags when the theme changes. */
fun ComponentActivity.KontinuumEdgeToEdge(theme: CustomTheme) {
    fun style(light: Boolean) = if (light) {
        SystemBarStyle.light(android.graphics.Color.TRANSPARENT, 0x66000000)
    } else {
        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
    }
    enableEdgeToEdge(
        statusBarStyle = style(theme.isLightStatusBar),
        navigationBarStyle = style(theme.isLightNavBar),
    )
}
