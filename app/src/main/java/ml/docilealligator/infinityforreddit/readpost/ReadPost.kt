package ml.docilealligator.infinityforreddit.readpost

import android.os.Parcelable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import kotlinx.parcelize.Parcelize
import ml.docilealligator.infinityforreddit.account.Account

@Entity(
    tableName = "read_posts",
    primaryKeys = ["username", "id", "read_post_type"],
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["username"],
            childColumns = ["username"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
@Parcelize
class ReadPost(
    @ColumnInfo(name = "username") var username: String,
    @ColumnInfo(name = "id") var id: String,
    @ColumnInfo(name = "time") var time: Long,
    @field:ReadPostType @param:ReadPostType
    @ColumnInfo(name = "read_post_type") val readPostType: Int,
) : Parcelable {
    @Ignore
    constructor(username: String, id: String, @ReadPostType readPostType: Int) :
        this(username, id, System.currentTimeMillis(), readPostType)

    override fun equals(other: Any?): Boolean = other is ReadPost && other.id == id

    override fun hashCode(): Int = id.hashCode()
}
