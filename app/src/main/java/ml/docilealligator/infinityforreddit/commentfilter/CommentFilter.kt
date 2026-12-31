package ml.docilealligator.infinityforreddit.commentfilter

import android.os.Parcelable
import androidx.annotation.IntDef
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import kotlinx.parcelize.Parcelize
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.comment.Comment

@Parcelize
@Entity(tableName = "comment_filter", primaryKeys = ["name", "username"])
class CommentFilter(
    @JvmField @ColumnInfo(name = "username") var username: String,
    @JvmField var name: String,
    @JvmField @field:DisplayMode @ColumnInfo(name = "display_mode") var displayMode: Int,
    @JvmField @ColumnInfo(name = "max_vote") var maxVote: Int,
    @JvmField @ColumnInfo(name = "min_vote") var minVote: Int,
    @JvmField @ColumnInfo(name = "exclude_strings") var excludeStrings: String?,
    @JvmField @ColumnInfo(name = "exclude_users") var excludeUsers: String?,
) : Parcelable {
    @Ignore
    constructor() : this(Account.ANONYMOUS_ACCOUNT, "", DisplayMode.REMOVE_COMMENT, -1, -1, null, null)

    @IntDef(DisplayMode.REMOVE_COMMENT, DisplayMode.COLLAPSE_COMMENT)
    @Retention(AnnotationRetention.SOURCE)
    annotation class DisplayMode {
        companion object {
            const val REMOVE_COMMENT = 0
            const val COLLAPSE_COMMENT = 10
        }
    }

    companion object {
        @JvmStatic
        fun isCommentAllowed(comment: Comment, commentFilter: CommentFilter): Boolean {
            val score = comment.voteType + comment.score
            if (commentFilter.maxVote > 0 && score > commentFilter.maxVote) return false
            if (commentFilter.minVote > 0 && score < commentFilter.minVote) return false

            val keywords = commentFilter.excludeStrings
            if (!keywords.isNullOrEmpty()) {
                // Use invariant case folding so I matches i even under a Turkish device locale.
                val text = comment.commentRawText?.lowercase()
                if (text != null && keywords.anyTerm { text.contains(it.lowercase()) }) return false
            }
            return commentFilter.excludeUsers?.anyTerm { it.equals(comment.author, ignoreCase = true) } != true
        }

        private inline fun String.anyTerm(matches: (String) -> Boolean): Boolean {
            var start = 0
            while (start < length) {
                val end = indexOf(',', start).let { if (it < 0) length else it }
                val term = substring(start, end).trim { it <= ' ' }
                if (term.isNotEmpty() && matches(term)) return true
                start = end + 1
            }
            return false
        }

        @JvmStatic
        fun mergeCommentFilter(commentFilterList: List<CommentFilter>): CommentFilter {
            if (commentFilterList.size == 1) return commentFilterList.first()
            return CommentFilter().apply {
                name = "Merged"
                for (filter in commentFilterList) {
                    displayMode = maxOf(displayMode, filter.displayMode)
                    // Only positive bounds apply. An unset maximum must never override an active cap.
                    if (filter.maxVote > 0 && (maxVote <= 0 || filter.maxVote < maxVote)) {
                        maxVote = filter.maxVote
                    }
                    minVote = maxOf(minVote, filter.minVote)
                    excludeStrings = appendTerms(excludeStrings, filter.excludeStrings)
                    excludeUsers = appendTerms(excludeUsers, filter.excludeUsers)
                }
            }
        }

        private fun appendTerms(current: String?, extra: String?): String? =
            if (extra.isNullOrEmpty()) current else "${current.orEmpty()},$extra"
    }
}
