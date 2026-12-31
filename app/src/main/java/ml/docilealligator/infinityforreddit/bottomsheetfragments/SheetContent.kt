package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.view.View
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.rememberNestedScrollInteropConnection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.BundleCompat
import androidx.fragment.app.DialogFragment
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.ui.components.KontinuumSheetActionItem
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme

/** The fragment already supplies the modal window, back handling and drag behavior. */
@OptIn(ExperimentalMaterial3Api::class)
internal fun DialogFragment.sheetView(content: @Composable () -> Unit): View {
    val app = requireContext().applicationContext as Infinity
    return ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            KontinuumTheme(app.customThemeWrapper, app.mSharedPreferences) {
                Surface(shape = BottomSheetDefaults.ExpandedShape) {
                    Column(
                        Modifier.fillMaxWidth().navigationBarsPadding().imePadding()
                            .nestedScroll(rememberNestedScrollInteropConnection())
                    ) {
                        BottomSheetDefaults.DragHandle(Modifier.align(Alignment.CenterHorizontally))
                        content()
                    }
                }
            }
        }
    }
}

// The expanded sheet superclass needs a view in onStart, even for invalid restored arguments.
internal fun DialogFragment.invalidSheet(): View = View(requireContext()).apply {
    post { if (isAdded) dismissAllowingStateLoss() }
}

internal inline fun <reified T : Parcelable> Bundle?.parcel(key: String): T? =
    this?.let { BundleCompat.getParcelable(it, key, T::class.java) }

internal inline fun <reified T : Parcelable> Bundle?.parcels(key: String): ArrayList<T>? =
    this?.let { BundleCompat.getParcelableArrayList(it, key, T::class.java) }

@Composable
internal fun SheetList(content: LazyListScope.() -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 12.dp),
        content = content,
    )
}

internal fun LazyListScope.action(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    destructive: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    item(key = label, contentType = "action") {
        KontinuumSheetActionItem(stringResource(label), icon, destructive = destructive, enabled = enabled, onClick = onClick)
    }
}

internal fun LazyListScope.heading(title: String) {
    item(key = "heading", contentType = "heading") {
        Text(title, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), style = MaterialTheme.typography.titleLarge)
    }
}

internal inline fun DialogFragment.finishAction(block: () -> Unit) {
    if (!isAdded || isRemoving) return
    block()
    dismissAllowingStateLoss()
}

internal fun Context.copyToClipboard(text: String, success: String? = null, @StringRes failure: Int = R.string.copy_link_failed) {
    val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    if (clipboard != null) {
        clipboard.setPrimaryClip(ClipData.newPlainText("simple text", text))
        if (success != null || Build.VERSION.SDK_INT < 33) {
            Toast.makeText(this, success ?: getString(R.string.copy_success), Toast.LENGTH_SHORT).show()
        }
    } else {
        Toast.makeText(this, failure, Toast.LENGTH_SHORT).show()
    }
}
