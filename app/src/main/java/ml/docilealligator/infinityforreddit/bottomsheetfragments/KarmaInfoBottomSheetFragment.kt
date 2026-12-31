package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment

class KarmaInfoBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_POST_KARMA = "EPK"
        const val EXTRA_COMMENT_KARMA = "ECK"
        const val EXTRA_AWARDER_KARMA = "EARK"
        const val EXTRA_AWARDEE_KARMA = "EAEK"

        @JvmStatic
        fun newInstance(postKarma: Int, commentKarma: Int, awarderKarma: Int, awardeeKarma: Int) =
            KarmaInfoBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putInt(EXTRA_POST_KARMA, postKarma)
                    putInt(EXTRA_COMMENT_KARMA, commentKarma)
                    putInt(EXTRA_AWARDER_KARMA, awarderKarma)
                    putInt(EXTRA_AWARDEE_KARMA, awardeeKarma)
                }
            }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val args = arguments ?: return invalidSheet()
        val scores = listOf(
            R.string.post_karma to args.getInt(EXTRA_POST_KARMA),
            R.string.comment_karma to args.getInt(EXTRA_COMMENT_KARMA),
            R.string.awarder_karma to args.getInt(EXTRA_AWARDER_KARMA),
            R.string.awardee_karma to args.getInt(EXTRA_AWARDEE_KARMA),
        )
        return sheetView { KarmaInfoSheetContent(scores) }
    }

    @Composable
    private fun KarmaInfoSheetContent(scores: List<Pair<Int, Int>>) {
        SheetList {
            items(scores, key = { it.first }, contentType = { "karma" }) { (label, value) ->
                ListItem(
                    headlineContent = { Text(stringResource(label)) },
                    trailingContent = { Text(value.toString(), style = MaterialTheme.typography.titleMedium) },
                )
            }
        }
    }
}
