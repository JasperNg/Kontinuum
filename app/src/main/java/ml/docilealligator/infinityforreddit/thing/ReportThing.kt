package ml.docilealligator.infinityforreddit.thing

import ml.docilealligator.infinityforreddit.apis.RedditAPI
import ml.docilealligator.infinityforreddit.utils.APIUtils
import retrofit2.Retrofit

object ReportThing {
    interface ReportThingListener {
        fun success()
        fun failed()
    }

    @JvmStatic
    fun reportThing(
        oauthRetrofit: Retrofit,
        accessToken: String?,
        thingFullname: String,
        subredditName: String,
        reasonType: String,
        reason: String,
        listener: ReportThingListener,
    ) {
        val selected = when (reasonType) {
            ReportReason.REASON_TYPE_SITE_REASON -> ReportReason.REASON_SITE_REASON_SELECTED
            ReportReason.REASON_TYPE_RULE_REASON -> ReportReason.REASON_RULE_REASON_SELECTED
            else -> ReportReason.REASON_OTHER
        }
        val params = mapOf(
            APIUtils.THING_ID_KEY to thingFullname,
            APIUtils.SR_NAME_KEY to subredditName,
            reasonType to reason,
            APIUtils.REASON_KEY to selected,
            APIUtils.API_TYPE_KEY to APIUtils.API_TYPE_JSON,
        )
        oauthRetrofit.create(RedditAPI::class.java).report(APIUtils.getOAuthHeader(accessToken), params)
            .enqueueSuccess(listener::failed) { listener.success() }
    }
}
