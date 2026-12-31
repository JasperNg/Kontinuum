package ml.docilealligator.infinityforreddit.comment

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.Utils

class Comment : Parcelable {
    var id: String? = null
        private set
    val fullName: String
    var author: String? = null
    var authorFullName: String? = null
        private set
    var authorFlair: String? = null
    var authorFlairHTML: String? = null
    var authorIconUrl: String? = null
    var linkAuthor: String? = null
        private set
    // Present in listings, usually absent in a thread.
    var linkTitle: String? = null
        private set
    var commentTimeMillis: Long = 0
        private set
    var commentMarkdown: String? = null
    var commentRawText: String? = null
    var linkId: String? = null
        private set
    var subredditName: String? = null
        private set
    var parentId: String? = null
    var score: Int = 0
    var voteType: Int = 0
    @set:JvmName("setSubmittedByAuthor") var isSubmitter: Boolean = false
    private var distinguished: String? = null
    var permalink: String? = null
        private set
    var depth: Int = 0
        private set
    var childCount: Int = 0
    @SerializedName("collapsed") var isCollapsed: Boolean = false
        private set
    private var hasReply: Boolean = false
    @SerializedName("scoreHidden") var isScoreHidden: Boolean = false
        private set
    @SerializedName("saved") var isSaved: Boolean = false
    @SerializedName("sendReplies") var isSendReplies: Boolean = false
        private set
    @SerializedName("locked") var isLocked: Boolean = false
    @SerializedName("canModComment") var isCanModComment: Boolean = false
        private set
    @SerializedName("approved") var isApproved: Boolean = false
    var approvedAtUTC: Long = 0
    var approvedBy: String? = null
    @SerializedName("removed") var isRemoved: Boolean = false
        private set
    var isRecovered: Boolean = false
    @SerializedName("spam") var isSpam: Boolean = false
        private set
    var isExpanded: Boolean = false
        set(value) {
            field = value
            if (value) hasExpandedBefore = true
        }
    private var hasExpandedBefore: Boolean = false
    @set:JvmName("setIsFilteredOut") var isFilteredOut: Boolean = false
    // Copies share this list with the thread tree.
    val children: ArrayList<Comment>
    var moreChildrenIds: ArrayList<String>? = null
    var moreChildrenCount: Int = 0
    var placeholderType: Int = 0
        private set
    var isLoadingMoreChildren: Boolean = false
    @SerializedName("loadMoreChildrenFailed") var isLoadMoreChildrenFailed: Boolean = false
    var editedTimeMillis: Long = 0
        private set
    var mediaMetadataMap: Map<String, MediaMetadata>? = null

    constructor(
        id: String,
        fullName: String,
        author: String,
        authorFullName: String,
        authorFlair: String,
        authorFlairHTML: String,
        linkAuthor: String?,
        linkTitle: String?,
        commentTimeMillis: Long,
        commentMarkdown: String,
        commentRawText: String,
        linkId: String,
        subredditName: String,
        parentId: String,
        score: Int,
        voteType: Int,
        isSubmitter: Boolean,
        distinguished: String,
        permalink: String,
        depth: Int,
        collapsed: Boolean,
        hasReply: Boolean,
        scoreHidden: Boolean,
        saved: Boolean,
        sendReplies: Boolean,
        locked: Boolean,
        canModComment: Boolean,
        approved: Boolean,
        approvedAtUTC: Long,
        approvedBy: String?,
        removed: Boolean,
        spam: Boolean,
        edited: Long,
        mediaMetadataMap: Map<String, MediaMetadata>?,
    ) {
        children = ArrayList()
        this.id = id
        this.fullName = fullName
        this.author = author
        this.authorFullName = authorFullName
        this.authorFlair = authorFlair
        this.authorFlairHTML = authorFlairHTML
        this.linkAuthor = linkAuthor
        this.linkTitle = linkTitle
        this.commentTimeMillis = commentTimeMillis
        this.commentMarkdown = commentMarkdown
        this.commentRawText = commentRawText
        this.linkId = linkId
        this.subredditName = subredditName
        this.parentId = parentId
        this.score = score
        this.voteType = voteType
        this.isSubmitter = isSubmitter
        this.distinguished = distinguished
        this.permalink = APIUtils.API_BASE_URI + permalink
        this.depth = depth
        this.isCollapsed = collapsed
        this.hasReply = hasReply
        this.isScoreHidden = scoreHidden
        this.isSaved = saved
        this.isSendReplies = sendReplies
        this.isLocked = locked
        this.isCanModComment = canModComment
        this.isApproved = approved
        this.approvedAtUTC = approvedAtUTC
        this.approvedBy = approvedBy
        this.isRemoved = removed
        this.isSpam = spam
        this.editedTimeMillis = edited
        this.mediaMetadataMap = mediaMetadataMap
    }

    constructor(parentFullName: String, depth: Int, placeholderType: Int) {
        children = ArrayList()
        fullName = parentFullName
        if (placeholderType != PLACEHOLDER_LOAD_MORE_COMMENTS) {
            parentId = Utils.idFromFullname(parentFullName)
        }
        this.depth = depth
        this.placeholderType = placeholderType
    }

    constructor(other: Comment) {
        id = other.id
        fullName = other.fullName
        author = other.author
        authorFullName = other.authorFullName
        authorFlair = other.authorFlair
        authorFlairHTML = other.authorFlairHTML
        authorIconUrl = other.authorIconUrl
        linkAuthor = other.linkAuthor
        linkTitle = other.linkTitle
        commentTimeMillis = other.commentTimeMillis
        commentMarkdown = other.commentMarkdown
        commentRawText = other.commentRawText
        linkId = other.linkId
        subredditName = other.subredditName
        parentId = other.parentId
        score = other.score
        voteType = other.voteType
        isSubmitter = other.isSubmitter
        distinguished = other.distinguished
        permalink = other.permalink
        depth = other.depth
        childCount = other.childCount
        isCollapsed = other.isCollapsed
        hasReply = other.hasReply
        isScoreHidden = other.isScoreHidden
        isSaved = other.isSaved
        isSendReplies = other.isSendReplies
        isLocked = other.isLocked
        isCanModComment = other.isCanModComment
        isApproved = other.isApproved
        approvedAtUTC = other.approvedAtUTC
        approvedBy = other.approvedBy
        isRemoved = other.isRemoved
        isRecovered = other.isRecovered
        isSpam = other.isSpam
        isExpanded = other.isExpanded
        hasExpandedBefore = other.hasExpandedBefore
        isFilteredOut = other.isFilteredOut
        children = other.children
        moreChildrenIds = other.moreChildrenIds
        moreChildrenCount = other.moreChildrenCount
        placeholderType = other.placeholderType
        isLoadingMoreChildren = other.isLoadingMoreChildren
        isLoadMoreChildrenFailed = other.isLoadMoreChildrenFailed
        editedTimeMillis = other.editedTimeMillis
        mediaMetadataMap = other.mediaMetadataMap
    }

    val isAuthorDeleted: Boolean get() = author == "[deleted]"
    val isModerator: Boolean get() = distinguished == "moderator"
    val isAdmin: Boolean get() = distinguished == "admin"
    val isEdited: Boolean get() = editedTimeMillis != 0L

    fun setIsModerator(value: Boolean) {
        distinguished = if (value) "moderator" else null
    }

    fun hasReply() = hasReply
    fun setHasReply(value: Boolean) { hasReply = value }
    fun hasExpandedBefore() = hasExpandedBefore
    fun toggleSendReplies() { isSendReplies = !isSendReplies }

    fun setRemoved(removed: Boolean, spam: Boolean) {
        isRemoved = removed
        isSpam = spam
    }

    fun addChildren(moreChildren: ArrayList<Comment>) {
        val index = if (children.lastOrNull()?.placeholderType == PLACEHOLDER_LOAD_MORE_COMMENTS) {
            children.lastIndex
        } else {
            children.size
        }
        children.addAll(index, moreChildren)
        for (child in moreChildren) childCount += 1 + child.childCount
        assertChildrenDepth()
    }

    fun addChild(comment: Comment) {
        addChild(comment, 0)
        childCount++
    }

    fun addChild(comment: Comment, position: Int) {
        children.add(position, comment)
        assertChildrenDepth()
    }

    private fun assertChildrenDepth() {
        if (BuildConfig.DEBUG) {
            for (child in children) {
                check(child.depth == depth + 1) { "Child depth is not one more than parent depth" }
            }
        }
    }

    // Reddit's count includes nested replies, but must cover at least the remaining IDs.
    val pendingReplyCount: Int
        get() {
            val size = moreChildrenIds?.size ?: 0
            return if (size == 0) 0 else maxOf(moreChildrenCount, size)
        }

    fun hasMoreChildrenIds() = moreChildrenIds != null
    fun removeMoreChildrenIds() { moreChildrenIds?.clear() }

    // Kotlin callers also use the original methods alongside property access.
    @JvmName("readChildCount")
    fun getChildCount() = childCount
    @JvmName("readParentId")
    fun getParentId() = parentId
    @JvmName("updateChildCount")
    fun setChildCount(value: Int) { childCount = value }
    @JvmName("updateAuthor")
    fun setAuthor(value: String?) { author = value }
    @JvmName("updateAuthorFlair")
    fun setAuthorFlair(value: String?) { authorFlair = value }
    @JvmName("updateAuthorFlairHTML")
    fun setAuthorFlairHTML(value: String?) { authorFlairHTML = value }
    @JvmName("updateExpanded")
    fun setExpanded(value: Boolean) { isExpanded = value }
    @JvmName("updateMoreChildrenIds")
    fun setMoreChildrenIds(value: ArrayList<String>?) { moreChildrenIds = value }
    @JvmName("updateCommentRawText")
    fun setCommentRawText(value: String?) { commentRawText = value }
    @JvmName("updateRecovered")
    fun setRecovered(value: Boolean) { isRecovered = value }

    @Suppress("UNCHECKED_CAST", "DEPRECATION")
    private constructor(source: Parcel) {
        id = source.readString()
        fullName = requireNotNull(source.readString())
        author = source.readString()
        authorFullName = source.readString()
        authorFlair = source.readString()
        authorFlairHTML = source.readString()
        authorIconUrl = source.readString()
        linkAuthor = source.readString()
        linkTitle = source.readString()
        commentTimeMillis = source.readLong()
        commentMarkdown = source.readString()
        commentRawText = source.readString()
        linkId = source.readString()
        subredditName = source.readString()
        parentId = source.readString()
        score = source.readInt()
        voteType = source.readInt()
        isSubmitter = source.readByte().toInt() != 0
        distinguished = source.readString()
        permalink = source.readString()
        depth = source.readInt()
        childCount = source.readInt()
        isCollapsed = source.readByte().toInt() != 0
        hasReply = source.readByte().toInt() != 0
        isScoreHidden = source.readByte().toInt() != 0
        isSaved = source.readByte().toInt() != 0
        isSendReplies = source.readByte().toInt() != 0
        isLocked = source.readByte().toInt() != 0
        isCanModComment = source.readByte().toInt() != 0
        isApproved = source.readByte().toInt() != 0
        approvedAtUTC = source.readLong()
        approvedBy = source.readString()
        isRemoved = source.readByte().toInt() != 0
        isRecovered = source.readByte().toInt() != 0
        isSpam = source.readByte().toInt() != 0
        isExpanded = source.readByte().toInt() != 0
        hasExpandedBefore = source.readByte().toInt() != 0
        editedTimeMillis = source.readLong()
        isFilteredOut = source.readByte().toInt() != 0
        children = ArrayList()
        source.readTypedList(children, CREATOR)
        moreChildrenIds = ArrayList<String>().also { source.readStringList(it) }
        placeholderType = source.readInt()
        isLoadingMoreChildren = source.readByte().toInt() != 0
        isLoadMoreChildrenFailed = source.readByte().toInt() != 0
        moreChildrenCount = source.readInt()
        mediaMetadataMap = source.readValue(javaClass.classLoader) as? Map<String, MediaMetadata>
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(fullName)
        dest.writeString(author)
        dest.writeString(authorFullName)
        dest.writeString(authorFlair)
        dest.writeString(authorFlairHTML)
        dest.writeString(authorIconUrl)
        dest.writeString(linkAuthor)
        dest.writeString(linkTitle)
        dest.writeLong(commentTimeMillis)
        dest.writeString(commentMarkdown)
        dest.writeString(commentRawText)
        dest.writeString(linkId)
        dest.writeString(subredditName)
        dest.writeString(parentId)
        dest.writeInt(score)
        dest.writeInt(voteType)
        dest.writeByte(if (isSubmitter) 1 else 0)
        dest.writeString(distinguished)
        dest.writeString(permalink)
        dest.writeInt(depth)
        dest.writeInt(childCount)
        dest.writeByte(if (isCollapsed) 1 else 0)
        dest.writeByte(if (hasReply) 1 else 0)
        dest.writeByte(if (isScoreHidden) 1 else 0)
        dest.writeByte(if (isSaved) 1 else 0)
        dest.writeByte(if (isSendReplies) 1 else 0)
        dest.writeByte(if (isLocked) 1 else 0)
        dest.writeByte(if (isCanModComment) 1 else 0)
        dest.writeByte(if (isApproved) 1 else 0)
        dest.writeLong(approvedAtUTC)
        dest.writeString(approvedBy)
        dest.writeByte(if (isRemoved) 1 else 0)
        dest.writeByte(if (isRecovered) 1 else 0)
        dest.writeByte(if (isSpam) 1 else 0)
        dest.writeByte(if (isExpanded) 1 else 0)
        dest.writeByte(if (hasExpandedBefore) 1 else 0)
        dest.writeLong(editedTimeMillis)
        dest.writeByte(if (isFilteredOut) 1 else 0)
        dest.writeTypedList(children)
        dest.writeStringList(moreChildrenIds)
        dest.writeInt(placeholderType)
        dest.writeByte(if (isLoadingMoreChildren) 1 else 0)
        dest.writeByte(if (isLoadMoreChildrenFailed) 1 else 0)
        dest.writeInt(moreChildrenCount)
        dest.writeValue(mediaMetadataMap)
    }

    companion object {
        const val VOTE_TYPE_NO_VOTE = 0
        const val VOTE_TYPE_UPVOTE = 1
        const val VOTE_TYPE_DOWNVOTE = -1
        const val NOT_PLACEHOLDER = 0
        const val PLACEHOLDER_LOAD_MORE_COMMENTS = 1
        const val PLACEHOLDER_CONTINUE_THREAD = 2

        @JvmField
        val CREATOR = object : Parcelable.Creator<Comment> {
            override fun createFromParcel(source: Parcel) = Comment(source)
            override fun newArray(size: Int): Array<Comment?> = arrayOfNulls(size)
        }
    }
}
