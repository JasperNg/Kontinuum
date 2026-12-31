package ml.docilealligator.infinityforreddit.postfilter

import android.os.Parcel
import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "post_filter_usage",
    primaryKeys = ["name", "username", "usage", "name_of_usage"],
    foreignKeys = [
        ForeignKey(
            entity = PostFilter::class,
            parentColumns = ["name", "username"],
            childColumns = ["name", "username"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
class PostFilterUsage(
    @JvmField @ColumnInfo(name = "name") var name: String,
    @JvmField @ColumnInfo(name = "username") var username: String,
    @JvmField @ColumnInfo(name = "usage") var usage: Int,
    nameOfUsage: String?,
) : Parcelable {
    @JvmField @ColumnInfo(name = "name_of_usage")
    var nameOfUsage: String = nameOfUsage.orEmpty().ifEmpty { NO_USAGE }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(name)
        dest.writeString(username)
        dest.writeInt(usage)
        dest.writeString(nameOfUsage)
    }

    companion object {
        const val HOME_TYPE = 1
        const val SUBREDDIT_TYPE = 2
        const val USER_TYPE = 3
        const val MULTIREDDIT_TYPE = 4
        const val SEARCH_TYPE = 5
        const val HISTORY_TYPE = 6
        const val UPVOTED_TYPE = 7
        const val DOWNVOTED_TYPE = 8
        const val HIDDEN_TYPE = 9
        const val SAVED_TYPE = 10
        const val HISTORY_TYPE_USAGE_READ_POSTS = "-read-posts"
        const val NO_USAGE = "--"

        @JvmField
        val CREATOR = object : Parcelable.Creator<PostFilterUsage> {
            override fun createFromParcel(source: Parcel) = PostFilterUsage(
                requireNotNull(source.readString()),
                requireNotNull(source.readString()),
                source.readInt(),
                source.readString(),
            )

            override fun newArray(size: Int) = arrayOfNulls<PostFilterUsage>(size)
        }
    }
}
