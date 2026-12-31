package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.SetAsWallpaperCallback
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class SetAsWallpaperBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_VIEW_PAGER_POSITION = "EVPP"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SetAsWallpaperCallback ?: return invalidSheet()
        val position = arguments?.getInt(EXTRA_VIEW_PAGER_POSITION, -1) ?: -1
        return sheetView { SetAsWallpaperSheetContent(host, position) }
    }

    @Composable
    private fun SetAsWallpaperSheetContent(host: SetAsWallpaperCallback, position: Int) {
        SheetList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                action(R.string.set_to_home_screen, R.drawable.ic_wallpaper_home_screen_day_night_24dp) {
                    finishAction { host.setToHomeScreen(position) }
                }
                action(R.string.set_to_lock_screen, R.drawable.ic_wallpaper_lock_screen_day_night_24dp) {
                    finishAction { host.setToLockScreen(position) }
                }
            }
            action(R.string.set_to_both, R.drawable.ic_wallpaper_both_day_night_24dp) {
                finishAction { host.setToBoth(position) }
            }
        }
    }
}
