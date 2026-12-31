package ml.docilealligator.infinityforreddit.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import ml.docilealligator.infinityforreddit.R

@Composable
fun KontinuumLoadingView(
    modifier: Modifier = Modifier,
    skeleton: Boolean = false,
    label: String = stringResource(R.string.loading),
) {
    Box(modifier.fillMaxSize().semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        if (skeleton) LoadingSkeleton() else CircularProgressIndicator()
    }
}

@Composable
private fun LoadingSkeleton() {
    val offset by rememberInfiniteTransition(label = "Loading").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing)),
        label = "Highlight",
    )
    val color = MaterialTheme.colorScheme.onSurface
    val line = Modifier.clip(MaterialTheme.shapes.small).drawWithCache {
        val gradient = Brush.horizontalGradient(
            listOf(color.copy(alpha = 0f), color.copy(alpha = 0.13f), color.copy(alpha = 0f))
        )
        onDrawBehind {
            drawRect(color, alpha = 0.08f)
            translate(left = size.width * offset) { drawRect(gradient) }
        }
    }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(4) {
            Spacer(Modifier.fillMaxWidth(0.45f).height(18.dp).then(line))
            Spacer(Modifier.fillMaxWidth().height(14.dp).then(line))
            Spacer(Modifier.fillMaxWidth(0.8f).height(14.dp).then(line))
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
fun KontinuumErrorView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.ic_error_outline_black_day_night_24dp,
    retryLabel: String = stringResource(R.string.retry),
) = KontinuumEmptyView(
    title = message,
    modifier = modifier,
    icon = icon,
    actionLabel = retryLabel,
    onAction = onRetry,
)

@Composable
fun KontinuumEmptyView(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    @DrawableRes icon: Int = R.drawable.ic_inbox_day_night_24dp,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Icon(painterResource(icon), null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (!subtitle.isNullOrBlank()) {
            Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
        if (onAction != null && actionLabel != null) Button(onClick = onAction) { Text(actionLabel) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KontinuumPullToRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
        content = content,
    )
}
