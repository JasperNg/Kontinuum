package ml.docilealligator.infinityforreddit.readpost

import androidx.annotation.WorkerThread

class ReadPostsList(
    private val readPostDao: ReadPostDao,
    private val accountName: String,
    private val readPostsDisabled: Boolean,
) : ReadPostsListInterface {
    @WorkerThread
    override fun getReadPostsIdsByIds(ids: List<String>): HashSet<String> =
        if (readPostsDisabled) hashSetOf() else HashSet(readPostDao.getReadPostsIdsByIds(ids, accountName))
}
