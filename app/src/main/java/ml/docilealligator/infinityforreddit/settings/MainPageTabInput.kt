package ml.docilealligator.infinityforreddit.settings

import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys

/** Gson persists these field names. Java tab editors also mutate the order and titles in place. */
class MainPageTabInput(
    @JvmField var postType: Int = 0,
    name: String? = null,
    @JvmField var source: Int = 0,
) {
    @JvmField var name: String = name.orEmpty()
    @JvmField var displayName: String? = null
    @JvmField var customTitle: String? = null

    fun isGroup(): Boolean = source != Keys.MAIN_PAGE_TAB_SOURCE_USER
}
