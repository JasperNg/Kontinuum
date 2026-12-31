package ml.docilealligator.infinityforreddit.thing

interface SortTypeSelectionCallback {
    fun sortTypeSelected(sortType: SortType) {}
    fun sortTypeSelected(sortType: String) {}
    fun searchUserAndSubredditSortTypeSelected(sortType: SortType, fragmentPosition: Int) {}
}
