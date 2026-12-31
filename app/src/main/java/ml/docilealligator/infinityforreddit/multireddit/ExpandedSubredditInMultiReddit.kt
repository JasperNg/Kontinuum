package ml.docilealligator.infinityforreddit.multireddit

import android.os.Parcel
import android.os.Parcelable

class ExpandedSubredditInMultiReddit(val name: String, val iconUrl: String?) : Parcelable {
    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        source.readString()
    )

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(name)
        dest.writeString(iconUrl)
    }

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<ExpandedSubredditInMultiReddit> {
            override fun createFromParcel(source: Parcel) = ExpandedSubredditInMultiReddit(source)
            override fun newArray(size: Int): Array<ExpandedSubredditInMultiReddit?> = arrayOfNulls(size)
        }
    }
}
