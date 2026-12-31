package ml.docilealligator.infinityforreddit.asynctasks

import android.view.Menu
import java.lang.ref.WeakReference
import retrofit2.Retrofit

/**
 * Drives the "flair is required for this subreddit" UI:
 *  - fetches /api/v1/{sub}/post_requirements when the target sub or account changes
 *  - keeps the submit menu item enabled iff (not posting) AND (flair present OR not required)
 *  - tells the host activity to refresh its flair label/color via the onStateChanged callback
 *
 * The host is responsible for actually rendering the flair label/color, since each activity has
 * its own binding name. It can call isFlairRequired() to decide whether to use the warning style.
 */
class FlairRequirementController(
    private val oauthRetrofit: Retrofit,
    private val sendItemId: Int,
    private val listener: StateChangeListener?,
) {

    fun interface StateChangeListener {
        fun onFlairRequirementStateChanged()
    }

    private var menu: Menu? = null
    private var isFlairRequired = false
    private var hasFlair = false
    private var isPosting = false
    /**
     * Bumped on every [onSubredditChanged] call so a slower in-flight fetch cannot overwrite
     * a newer one. Comparing subreddit names is not enough: switching account re-fetches the same
     * subreddit, so both responses would otherwise be accepted and the older one could win.
     */
    private var requestGeneration = 0

    fun isFlairRequired(): Boolean {
        return isFlairRequired
    }

    fun setMenu(menu: Menu) {
        this.menu = menu
        updateMenu()
    }

    fun setPosting(posting: Boolean) {
        this.isPosting = posting
        updateMenu()
    }

    fun setHasFlair(hasFlair: Boolean) {
        this.hasFlair = hasFlair
        updateMenu()
    }

    fun onSubredditChanged(subName: String?, isUser: Boolean, accessToken: String?) {
        isFlairRequired = false
        val generation = ++requestGeneration
        notifyChanged()
        if (isUser || subName == null || subName.isEmpty() || accessToken == null) {
            return
        }
        // The request must not keep the menu or its host activity alive.
        val owner = WeakReference(this)
        val client = oauthRetrofit
        TaskRunner.launch(work = { FetchPostRequirements.fetch(client, accessToken, subName) }) { required ->
            val controller = owner.get()
            if (controller != null && required != null && generation == controller.requestGeneration) {
                controller.isFlairRequired = required
                controller.notifyChanged()
            }
        }
    }

    private fun notifyChanged() {
        listener?.onFlairRequirementStateChanged()
        updateMenu()
    }

    private fun updateMenu() {
        val item = menu?.findItem(sendItemId) ?: return
        val enabled = !isPosting && !(isFlairRequired && !hasFlair)
        item.isEnabled = enabled
        item.icon?.alpha = if (enabled) 255 else 130
    }
}
