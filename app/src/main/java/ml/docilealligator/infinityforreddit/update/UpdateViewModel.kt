package ml.docilealligator.infinityforreddit.update

import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R

internal sealed interface DownloadState {
    data object Idle : DownloadState
    data class Downloading(val percent: Int?) : DownloadState
    data class Ready(val file: File) : DownloadState
    data object Failed : DownloadState
}

/** Owned by MainActivity for startup checks, or by the About screen for manual checks. */
internal class UpdateViewModel(private val updater: AppUpdater) : ViewModel() {
    val includePrereleases get() = updater.includePrereleases
    private val offer = MutableStateFlow<GitHubRelease?>(null)
    val release get() = offer.value
    val status = MutableStateFlow(R.string.update_check_summary)
    val download = MutableStateFlow<DownloadState>(DownloadState.Idle)
    private var transfer: Job? = null

    fun check(automatic: Boolean) {
        if (status.value == R.string.update_checking || release != null) return
        status.value = R.string.update_checking
        viewModelScope.launch {
            try {
                offer.value = updater.check(automatic)
                status.value = if (release == null) R.string.update_up_to_date else R.string.update_available
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                status.value = R.string.update_check_failed
            }
        }
    }

    fun startDownload(cacheDir: File, asset: ApkAsset) {
        if (transfer?.isActive == true) return
        transfer = viewModelScope.launch {
            download.value = DownloadState.Downloading(null)
            try {
                val file = updater.download(cacheDir, asset) { percent ->
                    download.value = DownloadState.Downloading(percent)
                }
                download.value = DownloadState.Ready(file)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                download.value = DownloadState.Failed
            }
        }
    }

    fun close(skip: Boolean = false) {
        if (skip) release?.let { updater.skip(it.tag) }
        transfer?.cancel()
        download.value = DownloadState.Idle
        offer.value = null
    }

    fun observeOffers(owner: LifecycleOwner, manager: FragmentManager, automatic: Boolean) {
        owner.lifecycleScope.launch {
            owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                offer.collect { release ->
                    if (release == null || manager.isStateSaved || manager.findFragmentByTag(TAG) != null) {
                        return@collect
                    }
                    // The user may have changed preferences or skipped this tag while Main was stopped.
                    if (automatic && updater.shouldSuppress(release.tag)) close()
                    else UpdateDialogFragment().show(manager, TAG)
                }
            }
        }
    }

    companion object {
        private const val TAG = "app_update"

        val factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as Infinity
                UpdateViewModel(application.appComponent.appUpdater())
            }
        }
    }
}
