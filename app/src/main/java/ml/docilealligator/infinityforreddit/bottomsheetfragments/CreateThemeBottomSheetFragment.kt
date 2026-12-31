package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.CustomizeThemeActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class CreateThemeBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    fun interface SelectBaseThemeBottomSheetFragmentListener {
        fun importTheme()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SelectBaseThemeBottomSheetFragmentListener ?: return invalidSheet()
        return sheetView { CreateThemeSheetContent(host) }
    }

    @Composable
    private fun CreateThemeSheetContent(host: SelectBaseThemeBottomSheetFragmentListener) {
        SheetList {
            action(R.string.import_theme, R.drawable.ic_import_day_night_24dp) {
                finishAction { host.importTheme() }
            }
            action(R.string.create_light_theme, R.drawable.ic_light_theme_preference_day_night_24dp) {
                finishAction { createTheme(R.string.theme_name_indigo) }
            }
            action(R.string.create_dark_theme, R.drawable.ic_dark_theme_preference_day_night_24dp) {
                finishAction { createTheme(R.string.theme_name_indigo_dark) }
            }
            action(R.string.create_amoled_theme, R.drawable.ic_amoled_theme_preference_day_night_24dp) {
                finishAction { createTheme(R.string.theme_name_indigo_amoled) }
            }
            item(key = "info", contentType = "info") {
                Text(stringResource(R.string.create_theme_info), Modifier.padding(20.dp))
            }
        }
    }

    private fun createTheme(theme: Int) {
        startActivity(Intent(requireContext(), CustomizeThemeActivity::class.java).apply {
            putExtra(CustomizeThemeActivity.EXTRA_CREATE_THEME, true)
            putExtra(CustomizeThemeActivity.EXTRA_IS_PREDEFIINED_THEME, true)
            putExtra(CustomizeThemeActivity.EXTRA_THEME_NAME, getString(theme))
        })
    }
}
