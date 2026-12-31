package ml.docilealligator.infinityforreddit.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.ui.theme.LocalKontinuumColors
import ml.docilealligator.infinityforreddit.ui.theme.contrastingText

/** score excludes the active vote, as in Post and Comment. Tapping an active vote sends 0. */
@Composable
fun VoteBar(
    score: Int,
    vote: Int,
    onVote: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    haptics: Boolean = true,
    scoreLabel: String = (score.toLong() + vote.coerceIn(-1, 1)).toString(),
) {
    val colors = LocalKontinuumColors.current
    val feedback = LocalHapticFeedback.current
    val neutral = if (enabled) colors.postInfo else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    val up by animateColorAsState(if (vote > 0) colors.upvote else neutral, label = "Upvote")
    val down by animateColorAsState(if (vote < 0) colors.downvote else neutral, label = "Downvote")
    fun send(target: Int) {
        if (haptics) feedback.performHapticFeedback(HapticFeedbackType.LongPress)
        onVote(if (target == vote) 0 else target)
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        IconToggleButton(checked = vote > 0, onCheckedChange = { send(1) }, enabled = enabled) {
            Icon(
                painterResource(if (vote > 0) R.drawable.ic_upvote_filled_24dp else R.drawable.ic_upvote_24dp),
                stringResource(R.string.upvote), tint = up,
            )
        }
        Text(
            scoreLabel,
            color = if (vote < 0) down else up,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
        )
        IconToggleButton(checked = vote < 0, onCheckedChange = { send(-1) }, enabled = enabled) {
            Icon(
                painterResource(if (vote < 0) R.drawable.ic_downvote_filled_24dp else R.drawable.ic_downvote_24dp),
                stringResource(R.string.downvote), tint = down,
            )
        }
    }
}

@Composable
fun FlairBadge(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = LocalKontinuumColors.current.flair,
    foreground: Color = LocalKontinuumColors.current.onFlair,
) {
    if (text.isBlank()) return
    Surface(modifier, shape = MaterialTheme.shapes.extraSmall, color = background, contentColor = foreground) {
        Text(
            text,
            Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun NsfwBadge(modifier: Modifier = Modifier) {
    val colors = LocalKontinuumColors.current
    FlairBadge(stringResource(R.string.nsfw), modifier, colors.nsfw, colors.onNsfw)
}

@Composable
fun SpoilerBadge(modifier: Modifier = Modifier) {
    val colors = LocalKontinuumColors.current
    FlairBadge(stringResource(R.string.spoiler), modifier, colors.spoiler, colors.onSpoiler)
}

@Composable
fun StickiedBadge(modifier: Modifier = Modifier, label: String = "Sticky") {
    val color = LocalKontinuumColors.current.stickied
    FlairBadge(label, modifier, color, color.contrastingText())
}

@Composable
fun CrosspostBadge(modifier: Modifier = Modifier, label: String = stringResource(R.string.action_crosspost)) {
    val color = LocalKontinuumColors.current.crosspost
    FlairBadge(label, modifier, color, color.contrastingText())
}

@Composable
fun DomainChip(domain: String, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    if (domain.isBlank()) return
    val label: @Composable () -> Unit = { Text(domain, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    if (onClick != null) SuggestionChip(onClick, label, modifier)
    else FlairBadge(domain, modifier, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
}

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
private fun Avatar(url: String?, description: String?, modifier: Modifier, size: Dp, @DrawableRes fallback: Int) {
    val fallbackImage = remember(fallback) { placeholder(fallback) }
    GlideImage(
        model = url?.takeUnless { it.isBlank() } ?: fallback,
        contentDescription = description,
        modifier = modifier.size(size).clip(CircleShape),
        contentScale = ContentScale.Crop,
        loading = fallbackImage,
        failure = fallbackImage,
    )
}

@Composable
fun SubredditAvatar(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 36.dp,
) = Avatar(url, contentDescription, modifier, size, R.drawable.subreddit_default_icon)

@Composable
fun UserAvatar(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 36.dp,
) = Avatar(url, contentDescription, modifier, size, R.drawable.ic_account_circle_day_night_24dp)

/** A wrapping toolbar keeps actions reachable at narrow widths and large font scales. */
@Composable
fun PostActionBar(
    score: Int,
    vote: Int,
    commentCount: Int,
    saved: Boolean,
    onVote: (Int) -> Unit,
    onComments: () -> Unit,
    onSave: (Boolean) -> Unit,
    onShare: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    onAward: (() -> Unit)? = null,
    votingEnabled: Boolean = true,
    haptics: Boolean = true,
    scoreLabel: String = (score.toLong() + vote.coerceIn(-1, 1)).toString(),
) {
    val colors = LocalKontinuumColors.current
    CompositionLocalProvider(LocalContentColor provides colors.postInfo) {
        FlowRow(
            modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            VoteBar(score, vote, onVote, enabled = votingEnabled, haptics = haptics, scoreLabel = scoreLabel)
            Row(
                Modifier.clickable(onClick = onComments).sizeIn(minHeight = 48.dp, minWidth = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(painterResource(R.drawable.ic_comment_day_night_24dp), stringResource(R.string.comments))
                Text(commentCount.coerceAtLeast(0).toString(), style = MaterialTheme.typography.labelLarge)
            }
            IconToggleButton(checked = saved, onCheckedChange = onSave) {
                Icon(
                    painterResource(if (saved) R.drawable.ic_bookmark_day_night_24dp else R.drawable.ic_bookmark_border_day_night_24dp),
                    stringResource(if (saved) R.string.action_unsave_post else R.string.action_save_post),
                )
            }
            IconButton(onClick = onShare) {
                Icon(painterResource(R.drawable.ic_share_day_night_24dp), stringResource(R.string.share))
            }
            if (onAward != null) IconButton(onClick = onAward) {
                Icon(painterResource(R.drawable.ic_give_award_day_night_24dp), stringResource(R.string.action_give_award), tint = colors.award)
            }
            IconButton(onClick = onMore) {
                Icon(painterResource(R.drawable.ic_more_vert_grey_24dp), stringResource(R.string.action_more_options))
            }
        }
    }
}

/** Pass already localized score and timestamp labels (including hidden scores). */
@Composable
fun CommentMetadataRow(
    author: String,
    score: String,
    timestamp: String,
    modifier: Modifier = Modifier,
    isOp: Boolean = false,
    isModerator: Boolean = false,
    isAdmin: Boolean = false,
    flair: String? = null,
    collapsedCount: Int = 0,
    onAuthorClick: (() -> Unit)? = null,
) {
    val colors = LocalKontinuumColors.current
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        val click = if (onAuthorClick != null) Modifier.clickable(onClick = onAuthorClick) else Modifier
        Text(author, click, color = colors.username, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (isOp) FlairBadge("OP", background = colors.submitter, foreground = colors.submitter.contrastingText())
        if (isModerator) FlairBadge("MOD", background = colors.moderator, foreground = colors.moderator.contrastingText())
        if (isAdmin) FlairBadge("ADMIN", background = MaterialTheme.colorScheme.error, foreground = MaterialTheme.colorScheme.onError)
        if (!flair.isNullOrBlank()) FlairBadge(flair, foreground = colors.authorFlair)
        Text(score, style = MaterialTheme.typography.labelMedium, color = colors.commentInfo)
        Text(timestamp, style = MaterialTheme.typography.labelMedium, color = colors.commentInfo)
        if (collapsedCount > 0) Text("(+$collapsedCount)", style = MaterialTheme.typography.labelMedium, color = colors.commentInfo)
    }
}

/** Put beside a comment in a Row with height(IntrinsicSize.Min). Root comments have depth 0. */
@Composable
fun CommentDepthRail(depth: Int, modifier: Modifier = Modifier, maxRails: Int = 7, spacing: Dp = 8.dp) {
    val colors = LocalKontinuumColors.current
    val count = depth.coerceIn(0, maxRails.coerceIn(0, 32))
    if (count == 0) return
    Row(modifier.fillMaxHeight()) {
        repeat(count) { index ->
            Spacer(
                Modifier.width(spacing).fillMaxHeight().padding(end = (spacing - 2.dp).coerceAtLeast(0.dp))
                    .background(colors.commentDepth(depth - count + index))
            )
        }
    }
}

@Immutable
data class SwipeAction(
    val label: String,
    @param:DrawableRes val icon: Int,
    val color: Color,
    val onAction: () -> Unit,
)

/** Logical directions respect RTL. Reset after each action, including non-destructive votes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeActionContainer(
    modifier: Modifier = Modifier,
    startToEnd: SwipeAction? = null,
    endToStart: SwipeAction? = null,
    content: @Composable () -> Unit,
) {
    // A completed gesture is transient. Restoring a dismissed state could replay its action.
    val state = remember {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            positionalThreshold = { it * 0.4f },
        )
    }
    val scope = rememberCoroutineScope()
    fun action(direction: SwipeToDismissBoxValue) = when (direction) {
        SwipeToDismissBoxValue.StartToEnd -> startToEnd
        SwipeToDismissBoxValue.EndToStart -> endToStart
        SwipeToDismissBoxValue.Settled -> null
    }
    val accessibilityActions = remember(startToEnd, endToStart) {
        listOfNotNull(startToEnd, endToStart).map { action ->
            CustomAccessibilityAction(action.label) {
                action.onAction()
                true
            }
        }
    }
    SwipeToDismissBox(
        state = state,
        modifier = modifier.semantics { customActions = accessibilityActions },
        enableDismissFromStartToEnd = startToEnd != null,
        enableDismissFromEndToStart = endToStart != null,
        gesturesEnabled = startToEnd != null || endToStart != null,
        onDismiss = { direction ->
            scope.launch { state.reset() }
            action(direction)?.onAction?.invoke()
        },
        backgroundContent = {
            val direction = state.dismissDirection
            val current = action(direction)
            if (current != null) {
                val start = direction == SwipeToDismissBoxValue.StartToEnd
                Box(
                    Modifier.fillMaxSize().background(current.color).padding(horizontal = 20.dp),
                    contentAlignment = if (start) Alignment.CenterStart else Alignment.CenterEnd,
                ) {
                    Icon(painterResource(current.icon), null, tint = current.color.contrastingText())
                }
            }
        },
    ) { content() }
}
