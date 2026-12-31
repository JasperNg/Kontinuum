package ml.docilealligator.infinityforreddit.bottomsheetfragments

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.thing.SortType
import ml.docilealligator.infinityforreddit.ui.components.KontinuumSheetActionItem

internal fun LazyListScope.sortOption(label: Int, type: SortType.Type, current: String?, onClick: () -> Unit) {
    val checked = current == type.fullName
    item(key = type.name, contentType = "sort") {
        KontinuumSheetActionItem(
            stringResource(label),
            if (checked) R.drawable.ic_check_circle_day_night_24dp else when (type) {
                SortType.Type.BEST, SortType.Type.CONFIDENCE, SortType.Type.RELEVANCE -> R.drawable.ic_best_24
                SortType.Type.HOT -> R.drawable.ic_hot_24dp
                SortType.Type.TOP -> R.drawable.ic_top_24
                SortType.Type.NEW -> R.drawable.ic_new_24
                SortType.Type.RISING -> R.drawable.ic_rising_24dp
                SortType.Type.CONTROVERSIAL -> R.drawable.ic_controversial_24
                SortType.Type.RANDOM -> R.drawable.ic_random_day_night_24dp
                SortType.Type.COMMENTS -> R.drawable.ic_comment_day_night_24dp
                else -> R.drawable.ic_sort_day_night_24dp
            },
            modifier = Modifier.semantics { selected = checked },
            onClick = onClick,
        )
    }
}
