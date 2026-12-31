package ml.docilealligator.infinityforreddit.postfilter

import android.os.Parcel
import android.os.Parcelable
import android.util.Log
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Ignore
import java.util.Locale
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException
import ml.docilealligator.infinityforreddit.account.Account
import ml.docilealligator.infinityforreddit.post.Post

@Entity(tableName = "post_filter", primaryKeys = ["name", "username"])
class PostFilter() : Parcelable {
    @JvmField @ColumnInfo(name = "username") var username = Account.ANONYMOUS_ACCOUNT
    @JvmField @ColumnInfo(name = "name") var name = ""
    @JvmField @ColumnInfo(name = "max_vote") var maxVote = -1
    @JvmField @ColumnInfo(name = "min_vote") var minVote = -1
    @JvmField @ColumnInfo(name = "max_comments") var maxComments = -1
    @JvmField @ColumnInfo(name = "min_comments") var minComments = -1
    @JvmField @ColumnInfo(name = "max_awards") var maxAwards = -1
    @JvmField @ColumnInfo(name = "min_awards") var minAwards = -1
    @JvmField @Ignore var allowNSFW = false
    @JvmField @ColumnInfo(name = "only_nsfw") var onlyNSFW = false
    @JvmField @ColumnInfo(name = "only_spoiler") var onlySpoiler = false
    @JvmField @ColumnInfo(name = "post_title_excludes_regex") var postTitleExcludesRegex: String? = null
    @JvmField @ColumnInfo(name = "post_title_contains_regex") var postTitleContainsRegex: String? = null
    @JvmField @ColumnInfo(name = "post_title_excludes_strings") var postTitleExcludesStrings: String? = null
    @JvmField @ColumnInfo(name = "post_title_contains_strings") var postTitleContainsStrings: String? = null
    @JvmField @ColumnInfo(name = "exclude_subreddits") var excludeSubreddits: String? = null
    @JvmField @ColumnInfo(name = "contain_subreddits") var containSubreddits: String? = null
    @JvmField @ColumnInfo(name = "exclude_users") var excludeUsers: String? = null
    @JvmField @ColumnInfo(name = "contain_users") var containUsers: String? = null
    @JvmField @ColumnInfo(name = "contain_flairs") var containFlairs: String? = null
    @JvmField @ColumnInfo(name = "exclude_flairs") var excludeFlairs: String? = null
    @JvmField @ColumnInfo(name = "exclude_domains") var excludeDomains: String? = null
    @JvmField @ColumnInfo(name = "contain_domains") var containDomains: String? = null
    @JvmField @ColumnInfo(name = "contain_text_type") var containTextType = true
    @JvmField @ColumnInfo(name = "contain_link_type") var containLinkType = true
    @JvmField @ColumnInfo(name = "contain_image_type") var containImageType = true
    @JvmField @ColumnInfo(name = "contain_gif_type") var containGifType = true
    @JvmField @ColumnInfo(name = "contain_video_type") var containVideoType = true
    @JvmField @ColumnInfo(name = "contain_gallery_type") var containGalleryType = true
    @JvmField @Ignore var postTitleExcludesRegexes = arrayListOf<String>()
    @JvmField @Ignore var postTitleContainsRegexes = arrayListOf<String>()

    // Feed-specific state survives process recreation but stays out of Gson backups.
    @JvmField @Transient @Ignore var wildcardSubredditMatchingEnabled = false
    @JvmField @Transient @Ignore var subredditTermOwners: Map<String, String> = emptyMap()

    @Ignore
    private constructor(source: Parcel) : this() {
        username = requireNotNull(source.readString())
        name = requireNotNull(source.readString())
        maxVote = source.readInt()
        minVote = source.readInt()
        maxComments = source.readInt()
        minComments = source.readInt()
        maxAwards = source.readInt()
        minAwards = source.readInt()
        allowNSFW = source.readByte().toInt() != 0
        onlyNSFW = source.readByte().toInt() != 0
        onlySpoiler = source.readByte().toInt() != 0
        postTitleExcludesRegex = source.readString()
        postTitleContainsRegex = source.readString()
        postTitleExcludesStrings = source.readString()
        postTitleContainsStrings = source.readString()
        excludeSubreddits = source.readString()
        containSubreddits = source.readString()
        excludeUsers = source.readString()
        containUsers = source.readString()
        containFlairs = source.readString()
        excludeFlairs = source.readString()
        excludeDomains = source.readString()
        containDomains = source.readString()
        containTextType = source.readByte().toInt() != 0
        containLinkType = source.readByte().toInt() != 0
        containImageType = source.readByte().toInt() != 0
        containGifType = source.readByte().toInt() != 0
        containVideoType = source.readByte().toInt() != 0
        containGalleryType = source.readByte().toInt() != 0
        source.readStringList(postTitleExcludesRegexes)
        source.readStringList(postTitleContainsRegexes)
        wildcardSubredditMatchingEnabled = source.readByte().toInt() != 0
        val count = source.readInt()
        if (count > 0) {
            subredditTermOwners = buildMap {
                repeat(count) {
                    val term = source.readString()
                    val owner = source.readString()
                    if (term != null && owner != null) put(term, owner)
                }
            }
        }
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(username)
        dest.writeString(name)
        dest.writeInt(maxVote)
        dest.writeInt(minVote)
        dest.writeInt(maxComments)
        dest.writeInt(minComments)
        dest.writeInt(maxAwards)
        dest.writeInt(minAwards)
        dest.writeByte(if (allowNSFW) 1 else 0)
        dest.writeByte(if (onlyNSFW) 1 else 0)
        dest.writeByte(if (onlySpoiler) 1 else 0)
        dest.writeString(postTitleExcludesRegex)
        dest.writeString(postTitleContainsRegex)
        dest.writeString(postTitleExcludesStrings)
        dest.writeString(postTitleContainsStrings)
        dest.writeString(excludeSubreddits)
        dest.writeString(containSubreddits)
        dest.writeString(excludeUsers)
        dest.writeString(containUsers)
        dest.writeString(containFlairs)
        dest.writeString(excludeFlairs)
        dest.writeString(excludeDomains)
        dest.writeString(containDomains)
        dest.writeByte(if (containTextType) 1 else 0)
        dest.writeByte(if (containLinkType) 1 else 0)
        dest.writeByte(if (containImageType) 1 else 0)
        dest.writeByte(if (containGifType) 1 else 0)
        dest.writeByte(if (containVideoType) 1 else 0)
        dest.writeByte(if (containGalleryType) 1 else 0)
        dest.writeStringList(postTitleExcludesRegexes)
        dest.writeStringList(postTitleContainsRegexes)
        dest.writeByte(if (wildcardSubredditMatchingEnabled) 1 else 0)
        dest.writeInt(subredditTermOwners.size)
        for ((term, owner) in subredditTermOwners) {
            dest.writeString(term)
            dest.writeString(owner)
        }
    }

    private fun allows(post: Post): Boolean {
        if (post.isNSFW && !allowNSFW) return false
        val score = post.voteType + post.score
        if (maxVote > 0 && score > maxVote || minVote > 0 && score < minVote) return false
        if (maxComments > 0 && post.nComments > maxComments) return false
        if (minComments > 0 && post.nComments < minComments) return false
        // With both switches enabled, matching either alone ends the check immediately.
        if (onlyNSFW && !post.isNSFW) return onlySpoiler && post.isSpoiler
        if (onlySpoiler && !post.isSpoiler) return onlyNSFW && post.isNSFW

        val typeAllowed = when (post.postType) {
            Post.TEXT_TYPE -> containTextType
            Post.LINK_TYPE, Post.NO_PREVIEW_LINK_TYPE -> containLinkType
            Post.IMAGE_TYPE -> containImageType
            Post.GIF_TYPE -> containGifType
            Post.VIDEO_TYPE -> containVideoType
            Post.GALLERY_TYPE -> containGalleryType
            else -> true
        }
        if (!typeAllowed || !allowsTitle(post.title)) return false
        if (!allowsSubreddit(post.subredditName)) return false
        if (excludeUsers.anyTerm { it.isNotEmpty() && it.equals(post.author, ignoreCase = true) }) return false
        if (!containUsers.isNullOrEmpty() &&
            !containUsers.anyTerm { it.isNotEmpty() && it.equals(post.author, ignoreCase = true) }
        ) return false

        if (!excludeFlairs.isNullOrEmpty() || !containFlairs.isNullOrEmpty()) {
            val flair = post.flair.trim { it <= ' ' }
            if (excludeFlairs.anyTerm { it.isNotEmpty() && it.equals(flair, ignoreCase = true) }) return false
            val required = containFlairs
            if (!required.isNullOrEmpty() && required.any { it != ',' } &&
                !required.anyTerm { it.isNotEmpty() && it.equals(flair, ignoreCase = true) }
            ) return false
        }

        val url = post.url
        if (url != null && (!excludeDomains.isNullOrEmpty() || !containDomains.isNullOrEmpty())) {
            val lowerUrl = url.lowercase(Locale.US)
            if (excludeDomains.anyTerm { it.isNotEmpty() && lowerUrl.contains(it.lowercase(Locale.US)) }) return false
            if (!containDomains.isNullOrEmpty() && !containDomains.anyTerm { lowerUrl.contains(it.lowercase(Locale.US)) }) {
                return false
            }
        }
        return true
    }

    private fun allowsTitle(title: String): Boolean {
        if (postTitleExcludesRegexes.isEmpty()) {
            postTitleExcludesRegex?.takeIf { it.isNotEmpty() }?.let { postTitleExcludesRegexes.add(it) }
        }
        if (postTitleExcludesRegexes.any { matchesTitle(it, title) }) return false
        if (postTitleContainsRegexes.isEmpty()) {
            postTitleContainsRegex?.takeIf { it.isNotEmpty() }?.let { postTitleContainsRegexes.add(it) }
        }
        if (postTitleContainsRegexes.isNotEmpty() && postTitleContainsRegexes.none { matchesTitle(it, title) }) {
            return false
        }
        if (postTitleExcludesStrings.isNullOrEmpty() && postTitleContainsStrings.isNullOrEmpty()) return true
        // Invariant folding keeps keywords independent of the device locale.
        val lowerTitle = title.lowercase()
        if (postTitleExcludesStrings.anyTerm { it.isNotEmpty() && lowerTitle.contains(it.lowercase()) }) return false
        return postTitleContainsStrings.isNullOrEmpty() || postTitleContainsStrings.anyTerm {
            lowerTitle.contains(it.lowercase())
        }
    }

    private fun allowsSubreddit(subreddit: String): Boolean {
        if (excludeSubreddits.anyTerm { term -> excludesSubreddit(subreddit, term) }) return false
        var hasUsableTerm = false
        val matched = containSubreddits.anyTerm { term ->
            if (term.isEmpty() || !wildcardSubredditMatchingEnabled && SubredditMatcher.isWildcard(term)) {
                return@anyTerm false
            }
            hasUsableTerm = true
            SubredditMatcher.matches(subreddit, term)
        }
        // An inert wildcard on an unscoped feed cannot make the entire feed disappear.
        return !hasUsableTerm || matched
    }

    private fun excludesSubreddit(subreddit: String, term: String): Boolean {
        if (term.isEmpty()) return false
        val wildcard = SubredditMatcher.isWildcard(term)
        if (wildcard && !wildcardSubredditMatchingEnabled) return false
        if (!SubredditMatcher.matches(subreddit, term)) return false
        if (!wildcard) return true

        if (subreddit.lowercase(Locale.ENGLISH) in neverHideSubredditsLowerCase) return false
        val owner = subredditTermOwners[term.lowercase(Locale.ENGLISH)] ?: name
        if (exceptionKey(owner, term, subreddit) in wildcardExceptionKeys) return false
        PostFilterBlockRecorder.record(owner, username, term, subreddit)
        return true
    }

    private fun collectTermOwners(owners: MutableMap<String, String>) {
        val terms = excludeSubreddits ?: return
        for (raw in terms.splitToSequence(',')) {
            val term = raw.trim { it <= ' ' }
            // First writer wins when filters share a wildcard rule.
            if (term.isNotEmpty() && SubredditMatcher.isWildcard(term)) {
                owners.putIfAbsent(term.lowercase(Locale.ENGLISH), name)
            }
        }
    }

    private fun merge(other: PostFilter) {
        maxVote = strictestMaximum(maxVote, other.maxVote)
        minVote = maxOf(minVote, other.minVote)
        maxComments = strictestMaximum(maxComments, other.maxComments)
        minComments = maxOf(minComments, other.minComments)
        maxAwards = strictestMaximum(maxAwards, other.maxAwards)
        minAwards = maxOf(minAwards, other.minAwards)

        onlyNSFW = onlyNSFW || other.onlyNSFW
        onlySpoiler = onlySpoiler || other.onlySpoiler
        other.postTitleExcludesRegex?.takeIf { it.isNotEmpty() }?.let {
            postTitleExcludesRegexes.add(it)
            postTitleExcludesRegex = it
        }
        other.postTitleContainsRegex?.takeIf { it.isNotEmpty() }?.let {
            postTitleContainsRegexes.add(it)
            postTitleContainsRegex = it
        }

        postTitleExcludesStrings = appendTerms(postTitleExcludesStrings, other.postTitleExcludesStrings)
        postTitleContainsStrings = appendTerms(postTitleContainsStrings, other.postTitleContainsStrings)
        excludeSubreddits = appendTerms(excludeSubreddits, other.excludeSubreddits)
        containSubreddits = appendTerms(containSubreddits, other.containSubreddits)
        excludeUsers = appendTerms(excludeUsers, other.excludeUsers)
        containUsers = appendTerms(containUsers, other.containUsers)
        containFlairs = appendTerms(containFlairs, other.containFlairs)
        excludeFlairs = appendTerms(excludeFlairs, other.excludeFlairs)
        excludeDomains = appendTerms(excludeDomains, other.excludeDomains)
        containDomains = appendTerms(containDomains, other.containDomains)

        containTextType = containTextType && other.containTextType
        containLinkType = containLinkType && other.containLinkType
        containImageType = containImageType && other.containImageType
        containGifType = containGifType && other.containGifType
        containVideoType = containVideoType && other.containVideoType
        containGalleryType = containGalleryType && other.containGalleryType
    }

    companion object {
        /** Replaced as whole snapshots when resolving a feed so paging threads see complete sets. */
        @JvmField @Volatile var neverHideSubredditsLowerCase: Set<String> = emptySet()
        @JvmField @Volatile var wildcardExceptionKeys: Set<String> = emptySet()

        @JvmField
        val CREATOR = object : Parcelable.Creator<PostFilter> {
            override fun createFromParcel(source: Parcel) = PostFilter(source)
            override fun newArray(size: Int) = arrayOfNulls<PostFilter>(size)
        }

        /** Explicit filtering applies to stickied threads as well as ordinary posts. */
        @JvmStatic
        fun isPostAllowed(post: Post?, postFilter: PostFilter?): Boolean =
            post == null || postFilter == null || postFilter.allows(post)

        @JvmStatic
        fun mergePostFilter(postFilterList: List<PostFilter>): PostFilter {
            val owners = mutableMapOf<String, String>()
            val merged = postFilterList.singleOrNull() ?: PostFilter().apply { name = "Merged" }
            for (filter in postFilterList) {
                if (filter !== merged) merged.merge(filter)
                filter.collectTermOwners(owners)
            }
            merged.subredditTermOwners = owners
            return merged
        }

        /** NUL separates free-text components without colliding with punctuation in filter names. */
        @JvmStatic
        fun exceptionKey(filterName: String, term: String, subredditName: String): String =
            filterName.lowercase(Locale.ENGLISH) + '\u0000' + term.lowercase(Locale.ENGLISH) +
                '\u0000' + subredditName.lowercase(Locale.ENGLISH)

        // Only positive bounds are active. A minimum against the initial -1 would discard every cap.
        private fun strictestMaximum(running: Int, candidate: Int): Int = when {
            candidate <= 0 -> running
            running <= 0 -> candidate
            else -> minOf(running, candidate)
        }

        private fun appendTerms(current: String?, extra: String?): String? =
            if (extra.isNullOrEmpty()) current else "${current.orEmpty()},$extra"

        // Match String.split(",", 0) including interior blanks, without allocating a list per post.
        private inline fun String?.anyTerm(matches: (String) -> Boolean): Boolean {
            if (isNullOrEmpty()) return false
            var limit = length
            while (limit > 0 && this[limit - 1] == ',') limit--
            var start = 0
            while (start < limit) {
                val end = indexOf(',', start).let { if (it < 0) limit else it }
                if (matches(substring(start, end).trim { it <= ' ' })) return true
                start = end + 1
            }
            return false
        }

        // A feed tests the same patterns against many titles. Patterns are thread-safe, matchers are local.
        private val patterns = object : LinkedHashMap<String, Pattern?>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Pattern?>) = size > 32
        }

        private fun matchesTitle(regex: String, title: String): Boolean {
            val pattern = synchronized(patterns) {
                if (regex !in patterns) {
                    patterns[regex] = try {
                        Pattern.compile(regex)
                    } catch (error: PatternSyntaxException) {
                        Log.e("PostFilter", "Invalid title filter", error)
                        null
                    }
                }
                patterns[regex]
            }
            return pattern?.matcher(title)?.find() == true
        }
    }
}
