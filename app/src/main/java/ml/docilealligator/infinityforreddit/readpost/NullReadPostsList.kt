package ml.docilealligator.infinityforreddit.readpost

object NullReadPostsList : ReadPostsListInterface {
    @JvmStatic
    fun getInstance(): NullReadPostsList = this

    override fun getReadPostsIdsByIds(ids: List<String>): Set<String> = emptySet()
}
