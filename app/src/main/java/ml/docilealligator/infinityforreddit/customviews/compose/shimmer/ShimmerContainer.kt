package ml.docilealligator.infinityforreddit.customviews.compose.shimmer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer

@Composable
fun ShimmerContainer(
    modifier: Modifier = Modifier,
    isLoading: Boolean = LocalShimmerLoading.current,
    content: @Composable () -> Unit
) {
    val shimmer = if (isLoading) {
        val theme = LocalShimmerTheme.current
        val offset by rememberInfiniteTransition(label = "Shimmer").animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(theme.durationMillis.coerceAtLeast(1), easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "Highlight",
        )
        Modifier.graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithCache {
                val brush = Brush.linearGradient(
                    colors = listOf(theme.backgroundColor, theme.shimmerColor, theme.backgroundColor),
                    start = Offset.Zero,
                    end = Offset(size.width.coerceAtLeast(1f), size.height),
                )
                onDrawWithContent {
                    drawContent()
                    // Only invalidate drawing on each frame. Keep the gradient and its shader.
                    val x = size.width * offset
                    val y = size.height * offset
                    translate(x, y) {
                        drawRect(brush, topLeft = Offset(-x, -y), size = size, blendMode = BlendMode.SrcAtop)
                    }
                }
            }
    } else Modifier
    Box(modifier.then(shimmer)) { content() }
}
