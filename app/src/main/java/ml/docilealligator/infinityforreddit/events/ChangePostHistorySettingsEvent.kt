package ml.docilealligator.infinityforreddit.events

class ChangePostHistorySettingsEvent(
    @JvmField var markPostsAsRead: Boolean,
    @JvmField var markPostsAsReadAfterVoting: Boolean,
    @JvmField var markPostsAsReadOnScroll: Boolean,
)
