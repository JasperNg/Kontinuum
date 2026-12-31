package ml.docilealligator.infinityforreddit.subreddit

import android.os.Parcel
import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "subreddits")
class SubredditData(
    @PrimaryKey @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") @SerializedName("name") val storedName: String?,
    @ColumnInfo(name = "icon") @SerializedName("iconUrl") val storedIconUrl: String?,
    @ColumnInfo(name = "banner") @SerializedName("bannerUrl") val storedBannerUrl: String?,
    @ColumnInfo(name = "description") @SerializedName("description") val storedDescription: String?,
    @ColumnInfo(name = "sidebar_description") @SerializedName("sidebarDescription") val storedSidebarDescription: String?,
    @ColumnInfo(name = "subscribers_count") val nSubscribers: Int,
    @ColumnInfo(name = "created_utc") val createdUTC: Long,
    @ColumnInfo(name = "suggested_comment_sort") @SerializedName("suggestedCommentSort") val storedSuggestedCommentSort: String?,
    @ColumnInfo(name = "over18") val isNSFW: Boolean,
) : Parcelable {
    // Legacy Room columns allow null. UI callers expect non-null strings.
    val name: String get() = storedName.orEmpty()
    val iconUrl: String get() = storedIconUrl.orEmpty()
    val bannerUrl: String get() = storedBannerUrl.orEmpty()
    val description: String get() = storedDescription.orEmpty()
    val sidebarDescription: String get() = storedSidebarDescription.orEmpty()
    val suggestedCommentSort: String get() = storedSuggestedCommentSort.orEmpty()

    @Ignore var isSelected = false

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        source.readString(),
        source.readString(),
        source.readString(),
        source.readString(),
        source.readString(),
        source.readInt(),
        source.readLong(),
        source.readString(),
        source.readByte().toInt() != 0
    ) {
        isSelected = source.readByte().toInt() != 0
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(storedName)
        dest.writeString(storedIconUrl)
        dest.writeString(storedBannerUrl)
        dest.writeString(storedDescription)
        dest.writeString(storedSidebarDescription)
        dest.writeInt(nSubscribers)
        dest.writeLong(createdUTC)
        dest.writeString(storedSuggestedCommentSort)
        dest.writeByte(if (isNSFW) 1 else 0)
        dest.writeByte(if (isSelected) 1 else 0)
    }

    companion object {
        @JvmField
        val CREATOR = object : Parcelable.Creator<SubredditData> {
            override fun createFromParcel(source: Parcel) = SubredditData(source)
            override fun newArray(size: Int): Array<SubredditData?> = arrayOfNulls(size)
        }
    }
}
