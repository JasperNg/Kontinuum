package ml.docilealligator.infinityforreddit.bottomsheetfragments

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.customviews.LandscapeExpandedRoundedBottomSheetDialogFragment
import ml.docilealligator.infinityforreddit.ui.theme.KontinuumTheme

class CopyTextBottomSheetFragment : LandscapeExpandedRoundedBottomSheetDialogFragment() {
    companion object {
        const val EXTRA_RAW_TEXT = "ERT"
        const val EXTRA_MARKDOWN = "EM"

        @JvmStatic
        fun show(fragmentManager: FragmentManager, rawText: String?, markdown: String?) {
            if (fragmentManager.isStateSaved) return
            CopyTextBottomSheetFragment().apply {
                arguments = Bundle().apply {
                    putString(EXTRA_RAW_TEXT, rawText)
                    putString(EXTRA_MARKDOWN, markdown)
                }
            }.show(fragmentManager, null)
        }

        @JvmStatic
        fun showCopyDialog(activity: AppCompatActivity, text: String?) {
            if (text == null || activity.supportFragmentManager.isStateSaved) return
            CopySelectionDialog().apply {
                arguments = Bundle().apply { putString(EXTRA_RAW_TEXT, text) }
            }.show(activity.supportFragmentManager, null)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = activity as? AppCompatActivity ?: return invalidSheet()
        val raw = arguments?.getString(EXTRA_RAW_TEXT)
        val markdown = arguments?.getString(EXTRA_MARKDOWN)
        if (raw == null && markdown == null) return invalidSheet()
        return sheetView { CopyTextSheetContent(host, raw, markdown) }
    }

    @Composable
    private fun CopyTextSheetContent(host: AppCompatActivity, raw: String?, markdown: String?) {
        SheetList {
            if (raw != null) {
                action(R.string.copy_raw_text, R.drawable.ic_text_day_night_24dp) {
                    finishAction { showCopyDialog(host, raw) }
                }
            }
            if (markdown != null) {
                action(R.string.copy_markdown, R.drawable.ic_text_day_night_24dp) {
                    finishAction { showCopyDialog(host, markdown) }
                }
            }
            if (raw != null) {
                action(R.string.copy_all_raw_text, R.drawable.ic_copy_day_night_24dp) {
                    finishAction { host.copyToClipboard(raw) }
                }
            }
            if (markdown != null) {
                action(R.string.copy_all_markdown, R.drawable.ic_copy_day_night_24dp) {
                    finishAction { host.copyToClipboard(markdown) }
                }
            }
        }
    }

    class CopySelectionDialog : DialogFragment() {
        override fun onCreate(savedInstanceState: Bundle?) {
            super.onCreate(savedInstanceState)
            setStyle(STYLE_NO_TITLE, 0)
        }

        // A full-height window gives the selection toolbar room above the first line.
        override fun onStart() {
            super.onStart()
            dialog?.window?.apply {
                setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }
        }

        override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
            val text = arguments?.getString(EXTRA_RAW_TEXT) ?: return invalidSheet()
            val app = requireActivity().application as Infinity
            return ComposeView(requireContext()).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    KontinuumTheme(app.customThemeWrapper, app.mSharedPreferences) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Spacer(Modifier.matchParentSize().clickable { dismissAllowingStateLoss() })
                            Surface(Modifier.padding(24.dp).widthIn(max = 560.dp), shape = MaterialTheme.shapes.extraLarge) {
                                CopySelectionContent(text)
                            }
                        }
                    }
                }
            }
        }

        @Composable
        private fun CopySelectionContent(text: String) {
            Column(Modifier.fillMaxWidth().padding(20.dp)) {
                Text(stringResource(R.string.copy_text), style = MaterialTheme.typography.titleLarge)
                SelectionContainer(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    Text(text, Modifier.padding(vertical = 16.dp))
                }
                Row(Modifier.align(Alignment.End)) {
                    TextButton(onClick = { dismissAllowingStateLoss() }) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = { finishAction { requireContext().copyToClipboard(text) } }) {
                        Text(stringResource(R.string.copy_all))
                    }
                }
            }
        }
    }
}
