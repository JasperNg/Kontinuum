package ml.docilealligator.infinityforreddit.fragments

import ml.docilealligator.infinityforreddit.postfilter.PostFilter

interface FragmentCommunicator {
    fun refresh() {}
    fun changeNSFW(nsfw: Boolean) {}
    fun stopRefreshProgressbar() {}
    fun applyTheme()
    fun hideReadPosts() {}
    fun changePostFilter(postFilter: PostFilter) {}
    fun getPostFilter(): PostFilter? = null
    fun filterPosts() {}
}
