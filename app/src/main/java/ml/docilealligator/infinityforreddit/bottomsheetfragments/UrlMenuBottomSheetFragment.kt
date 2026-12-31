package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.compose.runtime.Composable
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.LinkResolverActivity
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.NewWindowUtils
import ml.docilealligator.infinityforreddit.utils.RedditLinkUtils

class UrlMenuBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_URL = "EU"

        @JvmStatic
        fun newInstance(url: String?) = UrlMenuBottomSheetFragment().apply {
            arguments = Bundle().apply { putString(EXTRA_URL, url) }
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val raw = arguments?.getString(EXTRA_URL)?.takeIf { it.isNotBlank() } ?: return invalidSheet()
        val uri = Uri.parse(raw)
        val url = if (uri.scheme == null && uri.host == null) APIUtils.API_BASE_URI + raw else raw
        // Keep the original host for the resolver, even when sharing via an embed fixer.
        val shared = RedditLinkUtils.applyShareDomain(requireContext(), url)
        return sheetView { UrlMenuSheetContent(url, shared) }
    }

    @Composable
    private fun UrlMenuSheetContent(url: String, shared: String) {
        SheetList {
            heading(shared)
            action(R.string.open_link, R.drawable.ic_open_link_day_night_24dp) {
                finishAction { openLink(url, false) }
            }
            if (LinkResolverActivity.opensPostDetail(url)) {
                action(R.string.open_in_new_window, R.drawable.ic_open_in_new_window_day_night_24dp) {
                    finishAction { openLink(url, true) }
                }
            }
            action(R.string.copy_link, R.drawable.ic_copy_day_night_24dp) {
                finishAction { requireContext().copyToClipboard(shared) }
            }
            action(R.string.share_link, R.drawable.ic_share_day_night_24dp) {
                finishAction {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shared)
                    }
                    try {
                        startActivity(Intent.createChooser(intent, null))
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, R.string.no_app, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun openLink(url: String, newWindow: Boolean) {
        val intent = Intent(requireContext(), LinkResolverActivity::class.java).setData(Uri.parse(url))
        startActivity(if (newWindow) NewWindowUtils.addNewWindowFlags(intent) else intent)
    }
}
