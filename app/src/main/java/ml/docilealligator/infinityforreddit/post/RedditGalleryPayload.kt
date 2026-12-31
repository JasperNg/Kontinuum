package ml.docilealligator.infinityforreddit.post

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import ml.docilealligator.infinityforreddit.subreddit.Flair

class RedditGalleryPayload(
    subredditName: String,
    submitType: String,
    title: String,
    text: String,
    isSpoiler: Boolean,
    isNSFW: Boolean,
    sendReplies: Boolean,
    flair: Flair?,
    items: ArrayList<Item>,
) {
    @SerializedName("sr") @JvmField var subredditName = subredditName
    @SerializedName("submit_type") @JvmField var submitType = submitType
    @SerializedName("api_type") @JvmField var apiType = "json"
    @SerializedName("show_error_list") @JvmField var showErrorList = true
    @JvmField var title = title
    @JvmField var text = text
    @SerializedName("spoiler") @JvmField var isSpoiler = isSpoiler
    @SerializedName("nsfw") @JvmField var isNSFW = isNSFW
    @JvmField var kind = "self"
    @SerializedName("original_content") @JvmField var originalContent = false
    @SerializedName("post_to_twitter") @JvmField var postToTwitter = false
    @SerializedName("sendreplies") @JvmField var sendReplies = sendReplies
    @SerializedName("validate_on_submit") @JvmField var validateOnSubmit = true
    @SerializedName("flair_id") @JvmField var flairId = flair?.id
    @SerializedName("flair_text") @JvmField var flairText = flair?.text
    @JvmField var items = items

    class Item(
        @JvmField var caption: String,
        @SerializedName("outbound_url") @JvmField var outboundUrl: String,
        @SerializedName("media_id") @JvmField var mediaId: String,
    ) : Parcelable {
        private constructor(parcel: Parcel) : this(
            requireNotNull(parcel.readString()), requireNotNull(parcel.readString()),
            requireNotNull(parcel.readString()),
        )

        fun getCaption() = caption
        fun setCaption(value: String?) { caption = value.orEmpty() }
        fun getOutboundUrl() = outboundUrl
        fun setOutboundUrl(value: String) { outboundUrl = value }

        override fun describeContents() = 0

        override fun writeToParcel(parcel: Parcel, flags: Int) {
            parcel.writeString(caption)
            parcel.writeString(outboundUrl)
            parcel.writeString(mediaId)
        }

        companion object {
            @JvmField
            val CREATOR = object : Parcelable.Creator<Item> {
                override fun createFromParcel(parcel: Parcel) = Item(parcel)
                override fun newArray(size: Int) = arrayOfNulls<Item>(size)
            }
        }
    }
}
