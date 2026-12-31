package ml.docilealligator.infinityforreddit.update

import android.app.Dialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.R

/** Both steps use standard intents so the host's ActivityResultRegistry can intercept them in tests. */
internal object ApkInstaller {
    fun canInstall(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
        context.packageManager.canRequestPackageInstalls()

    fun settings(context: Context) =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())

    fun view(context: Context, apk: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", apk)
        return Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
}

class UpdateDialogFragment : DialogFragment() {
    private val model by viewModels<UpdateViewModel>({ parentFragment ?: requireActivity() }) { UpdateViewModel.factory }
    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        // Returning from Settings resumes the collector below, which checks permission again.
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val builder = MaterialAlertDialogBuilder(requireContext(), R.style.MaterialAlertDialogTheme)
        val release = model.release ?: return builder.create().also { dismiss() }
        val asset = release.apkFor(Build.SUPPORTED_ABIS.toList())
        val notes = listOf(
            getString(R.string.update_versions, BuildConfig.VERSION_NAME, release.tag),
            release.name,
            release.body,
        ).filter { it.isNotBlank() }.joinToString("\n\n")
        val action = if (asset == null) R.string.update_open_release else R.string.update_download_install
        // AlertDialog's standard message panel scrolls independently of its actions.
        val dialog = builder.setTitle(R.string.update_available)
            .setMessage(notes)
            .setPositiveButton(action, null)
            .setNegativeButton(R.string.update_later) { _, _ -> model.close() }
            .setNeutralButton(R.string.update_skip) { _, _ -> model.close(skip = true) }
            .create()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                val positive = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                val negative = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
                val skip = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
                model.download.collect { state ->
                    val loading = state is DownloadState.Downloading
                    positive.isVisible = !loading
                    skip.isVisible = state == DownloadState.Idle
                    negative.setText(if (loading) R.string.cancel else R.string.update_later)
                    when (state) {
                        DownloadState.Idle, DownloadState.Failed -> {
                            if (state == DownloadState.Failed) {
                                dialog.setMessage(getString(R.string.update_download_failed))
                                positive.setText(R.string.retry)
                            }
                            positive.setOnClickListener {
                                if (asset != null) model.startDownload(requireContext().cacheDir, asset)
                                else launchIntent(Intent(Intent.ACTION_VIEW, release.htmlUrl.toUri()))
                            }
                        }
                        is DownloadState.Downloading -> {
                            dialog.setMessage(state.percent?.let { getString(R.string.update_progress, it) }
                                ?: getString(R.string.update_downloading))
                        }
                        is DownloadState.Ready -> {
                            if (ApkInstaller.canInstall(requireContext())) {
                                launchIntent(ApkInstaller.view(requireContext(), state.file))
                            } else {
                                dialog.setTitle(R.string.update_install_permission)
                                dialog.setMessage(getString(R.string.update_install_explanation))
                                positive.setText(R.string.update_open_settings)
                                positive.setOnClickListener {
                                    launchIntent(ApkInstaller.settings(requireContext()), close = false)
                                }
                            }
                        }
                    }
                }
            }
        }
        return dialog
    }

    override fun onCancel(dialog: DialogInterface) {
        model.close()
        super.onCancel(dialog)
    }

    private fun launchIntent(intent: Intent, close: Boolean = true) {
        try {
            launcher.launch(intent)
            if (!close) return
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.no_app, Toast.LENGTH_LONG).show()
        } catch (_: SecurityException) {
            Toast.makeText(requireContext(), R.string.update_launch_failed, Toast.LENGTH_LONG).show()
        }
        model.close()
        dismiss()
    }
}
