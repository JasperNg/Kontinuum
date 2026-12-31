package ml.docilealligator.infinityforreddit.multireddit

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.Index
import ml.docilealligator.infinityforreddit.account.Account

@Entity(tableName = "multi_reddits", primaryKeys = ["path", "username"],
        foreignKeys = [ForeignKey(entity = Account::class, parentColumns = ["username"],
                childColumns = ["username"], onDelete = ForeignKey.CASCADE)],
        indices = [Index(value = ["username"])])
class MultiReddit(
    @ColumnInfo(name = "path") var path: String,
    @ColumnInfo(name = "display_name") var displayName: String,
    @ColumnInfo(name = "name") var name: String,
    @ColumnInfo(name = "description") var description: String?,
    @ColumnInfo(name = "copied_from") var copiedFrom: String?,
    @ColumnInfo(name = "icon_url") var iconUrl: String?,
    @ColumnInfo(name = "visibility") var visibility: String?,
    @ColumnInfo(name = "username") var owner: String,
    @ColumnInfo(name = "n_subscribers") var nSubscribers: Int,
    @ColumnInfo(name = "created_UTC") var createdUTC: Long,
    @ColumnInfo(name = "over_18") @SerializedName("over18") var isOver18: Boolean,
    @ColumnInfo(name = "is_subscriber") var isSubscriber: Boolean,
    @ColumnInfo(name = "is_favorite") var isFavorite: Boolean,
) : Parcelable {
    @ColumnInfo(name = "is_followed", defaultValue = "0")
    var isFollowed = false

    @Ignore
    var subreddits: ArrayList<ExpandedSubredditInMultiReddit>? = null

    @Ignore
    constructor(
        path: String,
        displayName: String,
        name: String,
        description: String?,
        copiedFrom: String?,
        iconUrl: String?,
        visibility: String?,
        owner: String,
        nSubscribers: Int,
        createdUTC: Long,
        isOver18: Boolean,
        isSubscriber: Boolean,
        isFavorite: Boolean,
        subreddits: ArrayList<ExpandedSubredditInMultiReddit>?,
    ) : this(
        path, displayName, name, description, copiedFrom, iconUrl, visibility,
        owner, nSubscribers, createdUTC, isOver18, isSubscriber, isFavorite,
    ) {
        this.subreddits = subreddits
    }

    fun setSubredditNames(subredditNames: ArrayList<String>) {
        subreddits = subredditNames.mapTo(ArrayList()) { ExpandedSubredditInMultiReddit(it, null) }
    }

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        source.readString(),
        source.readString(),
        source.readString(),
        source.readString(),
        requireNotNull(source.readString()),
        source.readInt(),
        source.readLong(),
        source.readByte().toInt() != 0,
        source.readByte().toInt() != 0,
        source.readByte().toInt() != 0
    ) {
        isFollowed = source.readByte().toInt() != 0
        subreddits = source.createTypedArrayList(ExpandedSubredditInMultiReddit.CREATOR)
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(path)
        dest.writeString(displayName)
        dest.writeString(name)
        dest.writeString(description)
        dest.writeString(copiedFrom)
        dest.writeString(iconUrl)
        dest.writeString(visibility)
        dest.writeString(owner)
        dest.writeInt(nSubscribers)
        dest.writeLong(createdUTC)
        dest.writeByte(if (isOver18) 1 else 0)
        dest.writeByte(if (isSubscriber) 1 else 0)
        dest.writeByte(if (isFavorite) 1 else 0)
        dest.writeByte(if (isFollowed) 1 else 0)
        dest.writeTypedList(subreddits)
    }

    companion object {
        @JvmStatic
        fun getDummyMultiReddit(multiPath: String?): MultiReddit? {
            if (multiPath == null) return null
            val name = multiPath.substring(multiPath.lastIndexOf("/", multiPath.length - 2) + 1)
            return MultiReddit(
                multiPath, name, multiPath, null, null, null, null, Account.ANONYMOUS_ACCOUNT,
                0, 0, true, false, false,
            )
        }

        @JvmField
        val CREATOR = object : Parcelable.Creator<MultiReddit> {
            override fun createFromParcel(source: Parcel) = MultiReddit(source)
            override fun newArray(size: Int): Array<MultiReddit?> = arrayOfNulls(size)
        }
    }
}
