package ml.docilealligator.infinityforreddit.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.Fragment
import javax.inject.Inject
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ViewPostDetailActivity
import ml.docilealligator.infinityforreddit.customtheme.CustomThemeWrapper
import ml.docilealligator.infinityforreddit.post.LoadingMorePostsStatus
import ml.docilealligator.infinityforreddit.ui.components.KontinuumEmptyView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumErrorView
import ml.docilealligator.infinityforreddit.ui.components.KontinuumLoadingView

class MorePostsInfoFragment : Fragment() {
    companion object {
        const val EXTRA_STATUS = "ES"
    }

    @Inject lateinit var mCustomThemeWrapper: CustomThemeWrapper

    private var currentStatus by mutableStateOf<Int?>(null)

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val host = requireActivity() as ViewPostDetailActivity
        (host.application as Infinity).appComponent.inject(this)
        val initial = arguments?.getInt(EXTRA_STATUS, LoadingMorePostsStatus.LOADING)
        return host.listingView(mCustomThemeWrapper) {
            when (currentStatus ?: initial ?: LoadingMorePostsStatus.LOADING) {
                LoadingMorePostsStatus.LOADING -> KontinuumLoadingView()
                LoadingMorePostsStatus.FAILED -> KontinuumErrorView(
                    stringResource(R.string.load_more_posts_failed), { host.fetchMorePosts(true) },
                )
                LoadingMorePostsStatus.NO_MORE_POSTS -> KontinuumEmptyView(stringResource(R.string.no_more_posts))
            }
        }
    }

    fun setStatus(@LoadingMorePostsStatus status: Int) {
        currentStatus = status
    }
}
