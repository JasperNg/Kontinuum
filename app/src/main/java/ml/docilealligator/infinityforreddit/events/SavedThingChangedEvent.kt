package ml.docilealligator.infinityforreddit.events

/**
 * A successful save or unsave invalidates the matching Saved tabs' in-memory search caches.
 * The caller clears the persistent SavedPostCache separately for posts.
 */
class SavedThingChangedEvent(@JvmField val kind: Kind) {
    enum class Kind { POST, COMMENT }
}
