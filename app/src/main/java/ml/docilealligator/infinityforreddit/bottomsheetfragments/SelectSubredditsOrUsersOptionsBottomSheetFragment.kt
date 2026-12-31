package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.SelectedSubredditsAndUsersActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class SelectSubredditsOrUsersOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SelectedSubredditsAndUsersActivity ?: return invalidSheet()
        return sheetView { SelectSubredditsOrUsersOptionsSheetContent(host) }
    }

    @Composable
    private fun SelectSubredditsOrUsersOptionsSheetContent(host: SelectedSubredditsAndUsersActivity) {
        SheetList {
            action(R.string.subreddit, R.drawable.ic_subreddit_day_night_24dp) {
                finishAction { host.selectSubreddits() }
            }
            action(R.string.user, R.drawable.ic_user_day_night_24dp) {
                finishAction { host.selectUsers() }
            }
        }
    }
}
