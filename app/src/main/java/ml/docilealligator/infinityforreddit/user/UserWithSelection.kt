package ml.docilealligator.infinityforreddit.user

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import ml.docilealligator.infinityforreddit.subscribeduser.SubscribedUserData

class UserWithSelection(val name: String, val iconUrl: String) : Parcelable {
    @SerializedName("selected") var isSelected = false

    fun compareName(other: UserWithSelection?): Int = other?.let { name.compareTo(it.name, ignoreCase = true) } ?: -1

    override fun equals(other: Any?): Boolean =
        other is UserWithSelection && name.equals(other.name, ignoreCase = true)

    // Match compareToIgnoreCase's one-character folding, including dotted I.
    override fun hashCode(): Int = name.fold(0) { hash, ch ->
        31 * hash + ch.uppercaseChar().lowercaseChar().code
    }

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
    ) {
        isSelected = source.readByte().toInt() != 0
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(name)
        dest.writeString(iconUrl)
        dest.writeByte(if (isSelected) 1 else 0)
    }

    companion object {
        @JvmStatic
        fun convertSubscribedUsers(items: List<SubscribedUserData>): ArrayList<UserWithSelection> =
            items.mapTo(ArrayList()) { UserWithSelection(it.name, it.iconUrl.orEmpty()) }

        @JvmStatic
        fun convertUser(data: UserData) = UserWithSelection(data.name, data.iconUrl)

        @JvmField
        val CREATOR = object : Parcelable.Creator<UserWithSelection> {
            override fun createFromParcel(source: Parcel) = UserWithSelection(source)
            override fun newArray(size: Int): Array<UserWithSelection?> = arrayOfNulls(size)
        }
    }
}
