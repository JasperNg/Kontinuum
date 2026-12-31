package ml.docilealligator.infinityforreddit.events

class SubmitChangeBannerEvent(
    @JvmField val isSuccess: Boolean,
    @JvmField val errorMessage: String?,
)
