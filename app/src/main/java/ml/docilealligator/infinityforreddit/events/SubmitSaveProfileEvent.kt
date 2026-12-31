package ml.docilealligator.infinityforreddit.events

class SubmitSaveProfileEvent(
    @JvmField val isSuccess: Boolean,
    @JvmField val errorMessage: String,
)
