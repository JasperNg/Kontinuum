package ml.docilealligator.infinityforreddit.thing

import android.os.Parcel
import android.os.Parcelable

class GiphyGif private constructor(@JvmField val id: String) : Parcelable {
    constructor(id: String, modifyId: Boolean) : this(if (modifyId) "giphy|$id|downsized" else id)

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString())
    )

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
    }

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<GiphyGif> {
            override fun createFromParcel(source: Parcel) = GiphyGif(source)
            override fun newArray(size: Int): Array<GiphyGif?> = arrayOfNulls(size)
        }
    }
}
