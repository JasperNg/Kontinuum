package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.BaseActivity
import ml.docilealligator.infinityforreddit.customtheme.OnlineCustomThemeMetadata
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class CustomThemeOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_THEME_NAME = "ETN"
        const val EXTRA_ONLINE_CUSTOM_THEME_METADATA = "ECT"
        const val EXTRA_INDEX_IN_THEME_LIST = "EIITL"
    }

    interface CustomThemeOptionsBottomSheetFragmentListener {
        fun editTheme(themeName: String, onlineCustomThemeMetadata: OnlineCustomThemeMetadata?, indexInThemeList: Int)
        fun changeName(oldThemeName: String)
        fun shareTheme(themeName: String)
        fun shareTheme(onlineCustomThemeMetadata: OnlineCustomThemeMetadata)
        fun delete(themeName: String)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? CustomThemeOptionsBottomSheetFragmentListener ?: return invalidSheet()
        val name = arguments?.getString(EXTRA_THEME_NAME) ?: return invalidSheet()
        val metadata = arguments.parcel<OnlineCustomThemeMetadata>(EXTRA_ONLINE_CUSTOM_THEME_METADATA)
        val index = arguments?.getInt(EXTRA_INDEX_IN_THEME_LIST, -1) ?: -1
        return sheetView { CustomThemeOptionsSheetContent(host, name, metadata, index) }
    }

    @Composable
    private fun CustomThemeOptionsSheetContent(
        host: CustomThemeOptionsBottomSheetFragmentListener,
        name: String,
        metadata: OnlineCustomThemeMetadata?,
        index: Int,
    ) {
        SheetList {
            heading(name)
            val editable = metadata == null || metadata.username == (activity as? BaseActivity)?.accountName
            if (editable) {
                action(R.string.edit_theme, R.drawable.ic_edit_day_night_24dp) {
                    finishAction { host.editTheme(name, metadata, index) }
                }
                action(R.string.change_theme_name, R.drawable.ic_edit_day_night_24dp) {
                    finishAction { host.changeName(name) }
                }
            }
            action(R.string.share_theme, R.drawable.ic_share_day_night_24dp) {
                finishAction { if (metadata == null) host.shareTheme(name) else host.shareTheme(metadata) }
            }
            action(R.string.delete_theme, R.drawable.ic_delete_day_night_24dp, destructive = true) {
                finishAction { host.delete(name) }
            }
        }
    }
}
