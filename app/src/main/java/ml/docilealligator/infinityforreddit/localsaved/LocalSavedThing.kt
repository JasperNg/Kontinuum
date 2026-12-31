package ml.docilealligator.infinityforreddit.localsaved

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import ml.docilealligator.infinityforreddit.account.Account

@Entity(
    tableName = "local_saved",
    primaryKeys = ["username", "full_name"],
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["username"],
            childColumns = ["username"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["username"])],
)
class LocalSavedThing(
    @ColumnInfo(name = "username") var username: String,
    @ColumnInfo(name = "full_name") var fullName: String,
    @field:LocalSavedState @param:LocalSavedState
    @ColumnInfo(name = "state") var state: Int,
    @ColumnInfo(name = "time") var time: Long,
) {
    /** Parent post ID without t3_, needed to fetch a comment via its focused thread. */
    @ColumnInfo(name = "link_id")
    var linkId: String? = null
}
