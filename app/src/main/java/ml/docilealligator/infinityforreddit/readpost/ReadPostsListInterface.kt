package ml.docilealligator.infinityforreddit.readpost

fun interface ReadPostsListInterface {
    fun getReadPostsIdsByIds(ids: List<String>): Set<String>
}
