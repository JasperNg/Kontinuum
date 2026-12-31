package ml.docilealligator.infinityforreddit.settings

import androidx.compose.runtime.Immutable
import androidx.fragment.app.Fragment
import java.util.Locale

@Immutable
data class SettingsSearchItem(
    @JvmField val title: String,
    @JvmField val summary: String?,
    @JvmField val breadcrumb: String,
    /** Null for navigation rows, whose own key belongs to the parent screen. */
    @JvmField val key: String?,
    @JvmField val fragmentClass: Class<out Fragment>,
    @JvmField val fragmentTitle: String,
) {
    // Fold once, independently of the current locale (particularly Turkish I).
    @JvmField val titleLower = title.lowercase(Locale.ROOT)
    @JvmField val searchHaystack = listOfNotNull(title, summary, breadcrumb)
        .joinToString("\n").lowercase(Locale.ROOT)
}
