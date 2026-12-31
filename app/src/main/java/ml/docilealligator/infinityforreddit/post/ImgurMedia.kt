package ml.docilealligator.infinityforreddit.post

import android.os.Parcel
import android.os.Parcelable

class ImgurMedia private constructor(
    val id: String,
    val title: String,
    val description: String,
    val link: String,
    val type: Int,
) : Parcelable {
    constructor(id: String, title: String, description: String, type: String, link: String) :
        this(id, title, description, link, if ("mp4" in type) TYPE_VIDEO else TYPE_IMAGE)

    private constructor(parcel: Parcel) : this(
        requireNotNull(parcel.readString()), requireNotNull(parcel.readString()),
        requireNotNull(parcel.readString()), requireNotNull(parcel.readString()), parcel.readInt(),
    )

    override fun describeContents() = 0

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(title)
        parcel.writeString(description)
        parcel.writeString(link)
        parcel.writeInt(type)
    }

    companion object {
        const val TYPE_IMAGE = 0
        const val TYPE_VIDEO = 1

        @JvmField
        val CREATOR = object : Parcelable.Creator<ImgurMedia> {
            override fun createFromParcel(parcel: Parcel) = ImgurMedia(parcel)
            override fun newArray(size: Int) = arrayOfNulls<ImgurMedia>(size)
        }
    }
}
