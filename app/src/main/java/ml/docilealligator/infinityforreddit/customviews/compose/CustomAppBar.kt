package ml.docilealligator.infinityforreddit.customviews.compose

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowInsetsControllerCompat
import ml.docilealligator.infinityforreddit.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemedTopAppBar(
    modifier: Modifier = Modifier,
    titleStringResId: Int,
    isImmersiveInterfaceEnabled: Boolean,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    windowInsetsController: WindowInsetsControllerCompat,
    actions: @Composable RowScope.() -> Unit = {},
    onBack: () -> Unit
) {
    val customTheme = LocalAppTheme.current

    val primary = Color(customTheme.colorPrimary)
    val lightBars = customTheme.isLightStatusBar
    if (isImmersiveInterfaceEnabled && scrollBehavior != null &&
        customTheme.isChangeStatusBarIconColorAfterToolbarCollapsedInImmersiveInterface
    ) {
        LaunchedEffect(scrollBehavior, windowInsetsController, lightBars) {
            snapshotFlow { scrollBehavior.state.collapsedFraction > 0.5f }.collect { collapsed ->
                windowInsetsController.isAppearanceLightStatusBars = if (collapsed) !lightBars else lightBars
            }
        }
    }

    TopAppBar(
        modifier = modifier.drawBehind {
            drawRect(lerp(primary, Color.Transparent, scrollBehavior?.state?.collapsedFraction ?: 0f))
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            scrolledContainerColor = Color.Transparent,
            titleContentColor = Color(customTheme.toolbarPrimaryTextAndIconColor),
        ),
        title = {
            Text(
                stringResource(titleStringResId),
                fontFamily = LocalTypography.current.fontFamily
            )
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                ToolbarIcon(
                    contentDescription = stringResource(R.string.action_back_content_description)
                )
            }
        },
        actions = actions,
        scrollBehavior = scrollBehavior,
        windowInsets = if (isImmersiveInterfaceEnabled) TopAppBarDefaults.windowInsets else WindowInsets(0, 0, 0, 0)
    )
}
