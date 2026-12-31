package ml.docilealligator.infinityforreddit.post

import com.google.gson.annotations.SerializedName
import ml.docilealligator.infinityforreddit.subreddit.Flair

class PollPayload(
    subredditName: String,
    title: String,
    options: Array<String>,
    duration: Int,
    isNsfw: Boolean,
    isSpoiler: Boolean,
    flair: Flair?,
    richTextJSON: String?,
    text: String?,
    sendReplies: Boolean,
    submitType: String,
) {
    @SerializedName("api_type") @JvmField var apiType = "json"
    @SerializedName("duration") @JvmField var duration = duration
    @SerializedName("nsfw") @JvmField var isNsfw = isNsfw
    @JvmField var options = options
    @SerializedName("flair_id") @JvmField var flairId = flair?.id
    @SerializedName("flair_text") @JvmField var flairText = flair?.text
    @SerializedName("raw_rtjson") @JvmField var richTextJSON = richTextJSON
    @SerializedName("post_to_twitter") @JvmField var postToTwitter = false
    @SerializedName("sendreplies") @JvmField var sendReplies = sendReplies
    @SerializedName("show_error_list") @JvmField var showErrorList = true
    @SerializedName("spoiler") @JvmField var isSpoiler = isSpoiler
    @SerializedName("sr") @JvmField var subredditName = subredditName
    @SerializedName("submit_type") @JvmField var submitType = submitType
    @JvmField var text = text
    @JvmField var title = title
    @SerializedName("validate_on_submit") @JvmField var validateOnSubmit = true

    constructor(
        subredditName: String,
        title: String,
        options: Array<String>,
        duration: Int,
        isNsfw: Boolean,
        isSpoiler: Boolean,
        flair: Flair?,
        sendReplies: Boolean,
        submitType: String,
    ) : this(subredditName, title, options, duration, isNsfw, isSpoiler, flair, null, null, sendReplies, submitType)
}
