package ml.docilealligator.infinityforreddit.settings

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.preference.Preference
import androidx.preference.PreferenceScreen
import androidx.recyclerview.widget.RecyclerView
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Named
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.preference.CustomFontPreferenceFragmentCompat
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

private val locationKeys = listOf(
    Keys.IMAGE_DOWNLOAD_LOCATION, Keys.GIF_DOWNLOAD_LOCATION,
    Keys.VIDEO_DOWNLOAD_LOCATION, Keys.NSFW_DOWNLOAD_LOCATION,
)

class DownloadLocationPreferenceFragment : CustomFontPreferenceFragmentCompat() {
    @Inject @Named("default") lateinit var sharedPreferences: SharedPreferences

    private val pickers = locationKeys.associateWith { key ->
        registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
            if (uri == null) return@registerForActivityResult
            try {
                mActivity.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
                sharedPreferences.edit().putString(key, uri.toString()).apply()
                findPreference<Preference>(key)?.summary = formatDownloadPath(uri.toString())
            } catch (_: SecurityException) {
                Toast.makeText(mActivity, R.string.something_went_wrong, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        (mActivity.application as Infinity).appComponent.inject(this)
        setPreferencesFromResource(R.xml.download_location_preferences, rootKey)
        for ((key, picker) in pickers) {
            val location = sharedPreferences.getString(key, null)
            findPreference<Preference>(key)?.summary = if (location.isNullOrEmpty()) {
                getString(R.string.settings_download_location_not_set)
            } else formatDownloadPath(location)
            onSettingClick(key) { picker.launch(null) }
        }
    }

    private fun formatDownloadPath(uri: String): String {
        val prefix = "content://com.android.externalstorage.documents/tree/primary%3A"
        if (!uri.startsWith(prefix)) return uri
        return try {
            "/" + URLDecoder.decode(uri.removePrefix(prefix), StandardCharsets.UTF_8.name())
        } catch (_: IllegalArgumentException) {
            uri
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val list = listView ?: return
        var consumed = false
        val detector = GestureDetector(mActivity, object : GestureDetector.SimpleOnGestureListener() {
            override fun onLongPress(event: MotionEvent) {
                val child = list.findChildViewUnder(event.x, event.y) ?: return
                val position = list.getChildAdapterPosition(child)
                val screen = preferenceScreen ?: return
                if (position !in 0 until screen.preferenceCount) return
                val row = screen.getPreference(position)
                if (row.key !in locationKeys) return
                resetLocation(row, sharedPreferences)
                consumed = true
            }
        })
        list.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
            override fun onInterceptTouchEvent(rv: RecyclerView, event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_DOWN) consumed = false
                detector.onTouchEvent(event)
                return consumed
            }

            override fun onTouchEvent(rv: RecyclerView, event: MotionEvent) {
                detector.onTouchEvent(event)
                if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
                    consumed = false
                }
            }
        })
    }
}

private fun resetLocation(row: Preference, preferences: SharedPreferences) {
    preferences.edit().remove(row.key).apply()
    row.setSummary(R.string.settings_download_location_not_set)
}

@Composable
fun DownloadLocationSettingsScreen(
    screen: PreferenceScreen,
    preferences: SharedPreferences,
    modifier: Modifier = Modifier,
) {
    SettingsPreferences(screen, modifier) { row ->
        if (row.key in locationKeys) resetLocation(row, preferences)
    }
}
