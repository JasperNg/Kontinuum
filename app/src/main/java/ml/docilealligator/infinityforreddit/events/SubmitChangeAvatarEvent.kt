package ml.docilealligator.infinityforreddit.events

class SubmitChangeAvatarEvent(
    @JvmField val isSuccess: Boolean,
    @JvmField val errorMessage: String?,
)
