package ml.docilealligator.infinityforreddit.user

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey
import com.google.gson.annotations.SerializedName

@Entity(tableName = "users")
class UserData(
    @PrimaryKey @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "icon") @SerializedName("iconUrl") val storedIconUrl: String?,
    @ColumnInfo(name = "banner") @SerializedName("banner") val storedBanner: String?,
    @ColumnInfo(name = "link_karma") val linkKarma: Int,
    @ColumnInfo(name = "comment_karma") val commentKarma: Int,
    @ColumnInfo(name = "awarder_karma") val awarderKarma: Int,
    @ColumnInfo(name = "awardee_karma") val awardeeKarma: Int,
    @ColumnInfo(name = "total_karma") val totalKarma: Int,
    @ColumnInfo(name = "created_utc") val cakeday: Long,
    @ColumnInfo(name = "is_gold") val isGold: Boolean,
    @ColumnInfo(name = "is_friend") val isFriend: Boolean,
    @ColumnInfo(name = "can_be_followed") @SerializedName("canBeFollowed") val isCanBeFollowed: Boolean,
    @ColumnInfo(name = "over_18") val isNSFW: Boolean,
    @ColumnInfo(name = "description") @SerializedName("description") val storedDescription: String?,
    @ColumnInfo(name = "title") @SerializedName("title") val storedTitle: String?,
) {
    // Legacy Room columns allow null. UI callers expect non-null strings.
    val iconUrl: String get() = storedIconUrl.orEmpty()
    val banner: String get() = storedBanner.orEmpty()
    val description: String get() = storedDescription.orEmpty()
    val title: String get() = storedTitle.orEmpty()

    @Ignore var isSelected = false
    @Ignore var isMod = false
        private set

    @Ignore
    constructor(
        name: String,
        iconUrl: String?,
        banner: String?,
        linkKarma: Int,
        commentKarma: Int,
        awarderKarma: Int,
        awardeeKarma: Int,
        totalKarma: Int,
        cakeday: Long,
        isGold: Boolean,
        isFriend: Boolean,
        isCanBeFollowed: Boolean,
        isNSFW: Boolean,
        description: String?,
        title: String?,
        isMod: Boolean,
    ) : this(
        name, iconUrl, banner, linkKarma, commentKarma, awarderKarma, awardeeKarma,
        totalKarma, cakeday, isGold, isFriend, isCanBeFollowed, isNSFW, description, title,
    ) {
        this.isMod = isMod
    }
}
