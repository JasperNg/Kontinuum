package ml.docilealligator.infinityforreddit.fragments

import ml.docilealligator.infinityforreddit.multireddit.MultiReddit

/** The pager distinguishes saved feeds from the account's own feeds by fragment type. */
class FollowedMultiRedditListingFragment : MultiRedditListingFragment()

internal fun List<MultiReddit>.groupByFeedOwner(): Map<String, List<MultiReddit>> {
    val groups = sortedMapOf<String, MutableList<MultiReddit>>(String.CASE_INSENSITIVE_ORDER)
    for (feed in this) {
        // The database owner is the account that saved the feed. Reddit's path names its creator.
        val owner = feed.path.takeIf { it.startsWith("/user/") }
            ?.removePrefix("/user/")?.substringBefore('/')?.takeIf { it.isNotBlank() } ?: feed.owner
        groups.getOrPut(owner) { mutableListOf() }.add(feed)
    }
    groups.values.forEach { it.sortWith(compareBy(String.CASE_INSENSITIVE_ORDER) { feed -> feed.displayName }) }
    return groups
}
