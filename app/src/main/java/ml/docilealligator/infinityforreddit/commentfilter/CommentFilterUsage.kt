package ml.docilealligator.infinityforreddit.commentfilter

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import kotlinx.parcelize.Parcelize

@Entity(
    tableName = "comment_filter_usage",
    primaryKeys = ["name", "username", "usage", "name_of_usage"],
    foreignKeys = [
        ForeignKey(
            entity = CommentFilter::class,
            parentColumns = ["name", "username"],
            childColumns = ["name", "username"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
@Parcelize
class CommentFilterUsage(
    @JvmField @ColumnInfo(name = "name") var name: String,
    @JvmField @ColumnInfo(name = "username") var username: String,
    @JvmField @ColumnInfo(name = "usage") var usage: Int,
    @JvmField @ColumnInfo(name = "name_of_usage") var nameOfUsage: String,
) : Parcelable {

    companion object {
        const val SUBREDDIT_TYPE = 1
    }
}
