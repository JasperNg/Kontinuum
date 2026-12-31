package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.EditMultiRedditActivity
import ml.docilealligator.infinityforreddit.activities.SubscribedThingListingActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.multireddit.MultiReddit

class MultiRedditOptionsBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_MULTI_REDDIT = "EMR"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? SubscribedThingListingActivity ?: return invalidSheet()
        val feed = arguments.parcel<MultiReddit>(EXTRA_MULTI_REDDIT) ?: return invalidSheet()
        return sheetView { MultiRedditOptionsSheetContent(host, feed) }
    }

    @Composable
    private fun MultiRedditOptionsSheetContent(host: SubscribedThingListingActivity, feed: MultiReddit) {
        SheetList {
            action(R.string.copy_multi_reddit_path, R.drawable.ic_copy_day_night_24dp) {
                finishAction { host.copyToClipboard(feed.path, feed.path, R.string.copy_multi_reddit_path_failed) }
            }
            if (!feed.isFollowed) {
                action(R.string.edit_multi_reddit, R.drawable.ic_edit_day_night_24dp) {
                    finishAction {
                        startActivity(Intent(host, EditMultiRedditActivity::class.java).apply {
                            putExtra(EditMultiRedditActivity.EXTRA_MULTI_PATH, feed.path)
                        })
                    }
                }
            }
            action(R.string.delete_multi_reddit, R.drawable.ic_delete_day_night_24dp, destructive = true) {
                finishAction { host.deleteMultiReddit(feed) }
            }
        }
    }
}
