package ml.docilealligator.infinityforreddit.post

import android.os.Parcel
import android.os.Parcelable
import com.google.gson.annotations.SerializedName
import java.util.Objects
import ml.docilealligator.infinityforreddit.thing.MediaMetadata
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.ImageHostUtils
import ml.docilealligator.infinityforreddit.utils.ShortClipHostUtils

class Post : Parcelable {
    companion object {
        const val NSFW_TYPE = -1
        const val TEXT_TYPE = 0
        const val IMAGE_TYPE = 1
        const val LINK_TYPE = 2
        const val VIDEO_TYPE = 3
        const val GIF_TYPE = 4
        const val NO_PREVIEW_LINK_TYPE = 5
        const val GALLERY_TYPE = 6

        @JvmField
        val CREATOR = object : Parcelable.Creator<Post> {
            override fun createFromParcel(parcel: Parcel) = Post(parcel)
            override fun newArray(size: Int) = arrayOfNulls<Post>(size)
        }
    }

    val id: String
    val fullName: String
    val subredditName: String
    val subredditNamePrefixed: String
    var subredditIconUrl: String? = null
    var author: String = ""
        set(value) {
            field = value
            authorNamePrefixed = "u/$value"
        }
    var authorFullname: String? = null
        private set
    var authorNamePrefixed: String = ""
        private set
    var authorIconUrl: String? = null
    var authorFlair: String
    var authorFlairHTML: String
    var title: String
    var selfText: String? = null
    var selfTextPlain: String? = null
    var selfTextPlainTrimmed: String? = null
    var url: String? = null
    var videoUrl: String? = null
    var videoDownloadUrl: String? = null
    var videoFallBackDirectUrl: String? = null
    var thumbnailUrl: String? = null
    var redgifsId: String? = null
    var streamableShortCode: String? = null
    @SerializedName("shortClipHost")
    private var shortClipHostName: String? = null
    var shortClipId: String? = null
    @SerializedName("imageHost")
    private var imageHostName: String? = null
    var imageHostId: String? = null
    @SerializedName("imageHostGalleryResolved")
    var isImageHostGalleryResolved: Boolean = false
        private set
    var isImgur: Boolean = false
        private set
    var isRedgifs: Boolean = false
        private set
    var isStreamable: Boolean = false
        private set
    var isTumblr: Boolean = false
        private set
    var isMlbClip: Boolean = false
        private set
    @SerializedName("loadedStreamableVideoAlready")
    var isLoadedStreamableVideoAlready: Boolean = false
    val permalink: String
    var flair: String
    val postTimeMillis: Long
    var editedTimeMillis: Long = 0L
    var score: Int = 0
    var postType: Int = 0
    var voteType: Int = 0
    @get:JvmName("commentCount")
    var nComments: Int = 0
    var upvoteRatio: Int = 0
    @SerializedName("hidden")
    var isHidden: Boolean = false
    @SerializedName("spoiler")
    var isSpoiler: Boolean = false
    @SerializedName("nsfw")
    var isNSFW: Boolean = false
    @SerializedName("stickied")
    var isStickied: Boolean = false
        private set
    @SerializedName("archived")
    val isArchived: Boolean
    @SerializedName("locked")
    var isLocked: Boolean = false
        private set
    @SerializedName("saved")
    var isSaved: Boolean = false
    @SerializedName("sendReplies")
    var isSendReplies: Boolean = false
    val isCrosspost: Boolean
    var isRead: Boolean = false
        private set
    var galleryPageIndex: Int = 0
    var isRecovered: Boolean = false
    var crosspostParentId: String? = null
    private var distinguished: String? = null
    val suggestedSort: String?
    var mp4Variant: String? = null
    var previews: ArrayList<Preview> = arrayListOf()
    @SerializedName("inlineBodyImagePreview")
    var isInlineBodyImagePreview: Boolean = false
    var selfTextPlainTrimmedBeforeInlineImage: String? = null
    var selfTextPlainTrimmedAfterInlineImage: String? = null
    var mediaMetadataMap: Map<String, MediaMetadata>? = null
    @set:JvmName("replaceGallery")
    var gallery: ArrayList<Gallery> = arrayListOf()
    @SerializedName("canModPost")
    var isCanModPost: Boolean = false
        private set
    @SerializedName("approved")
    var isApproved: Boolean = false
    var approvedAtUTC: Long = 0L
    var approvedBy: String? = null
    @SerializedName("removed")
    var isRemoved: Boolean = false
        private set
    @SerializedName("spam")
    var isSpam: Boolean = false
        private set

    constructor(
        id: String,
        fullName: String,
        subredditName: String,
        subredditNamePrefixed: String,
        author: String,
        authorFullname: String?,
        authorFlair: String,
        authorFlairHTML: String,
        postTimeMillis: Long,
        title: String,
        permalink: String,
        score: Int,
        postType: Int,
        voteType: Int,
        nComments: Int,
        upvoteRatio: Int,
        flair: String,
        isHidden: Boolean,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        isStickied: Boolean,
        isArchived: Boolean,
        isLocked: Boolean,
        isSaved: Boolean,
        isSendReplies: Boolean,
        isCrosspost: Boolean,
        isCanModPost: Boolean,
        isApproved: Boolean,
        approvedAtUTC: Long,
        approvedBy: String?,
        isRemoved: Boolean,
        isSpam: Boolean,
        distinguished: String?,
        suggestedSort: String?,
    ) {
        this.id = id
        this.fullName = fullName
        this.subredditName = subredditName
        this.subredditNamePrefixed = subredditNamePrefixed
        this.author = author
        this.authorFullname = authorFullname
        this.authorFlair = authorFlair
        this.authorFlairHTML = authorFlairHTML
        this.postTimeMillis = postTimeMillis
        this.title = title
        this.permalink = APIUtils.API_BASE_URI + permalink
        this.score = score
        this.postType = postType
        this.voteType = voteType
        this.nComments = nComments
        this.upvoteRatio = upvoteRatio
        this.flair = flair
        this.isHidden = isHidden
        this.isSpoiler = isSpoiler
        this.isNSFW = isNSFW
        this.isStickied = isStickied
        this.isArchived = isArchived
        this.isLocked = isLocked
        this.isSaved = isSaved
        this.isSendReplies = isSendReplies
        this.isCrosspost = isCrosspost
        this.isCanModPost = isCanModPost
        this.isApproved = isApproved
        this.approvedAtUTC = approvedAtUTC
        this.approvedBy = approvedBy
        this.isRemoved = isRemoved
        this.isSpam = isSpam
        this.distinguished = distinguished
        this.suggestedSort = suggestedSort
        isRead = false
        isRecovered = false
    }

    constructor(
        id: String,
        fullName: String,
        subredditName: String,
        subredditNamePrefixed: String,
        author: String,
        authorFullname: String?,
        authorFlair: String,
        authorFlairHTML: String,
        postTimeMillis: Long,
        title: String,
        url: String,
        permalink: String,
        score: Int,
        postType: Int,
        voteType: Int,
        nComments: Int,
        upvoteRatio: Int,
        flair: String,
        isHidden: Boolean,
        isSpoiler: Boolean,
        isNSFW: Boolean,
        isStickied: Boolean,
        isArchived: Boolean,
        isLocked: Boolean,
        isSaved: Boolean,
        isSendReplies: Boolean,
        isCrosspost: Boolean,
        isCanModPost: Boolean,
        isApproved: Boolean,
        approvedAtUTC: Long,
        approvedBy: String?,
        isRemoved: Boolean,
        isSpam: Boolean,
        distinguished: String?,
        suggestedSort: String?,
    ) : this(
        id, fullName, subredditName, subredditNamePrefixed, author, authorFullname, authorFlair,
        authorFlairHTML, postTimeMillis, title, permalink, score, postType, voteType, nComments,
        upvoteRatio, flair, isHidden, isSpoiler, isNSFW, isStickied, isArchived, isLocked, isSaved,
        isSendReplies, isCrosspost, isCanModPost, isApproved, approvedAtUTC, approvedBy, isRemoved, isSpam,
        distinguished, suggestedSort
    ) {
        this.url = url
    }

    constructor(
        postToBeCopied: Post,
    ) {
        this.id = postToBeCopied.id
        this.fullName = postToBeCopied.fullName
        this.subredditName = postToBeCopied.subredditName
        this.subredditNamePrefixed = postToBeCopied.subredditNamePrefixed
        this.subredditIconUrl = postToBeCopied.subredditIconUrl
        this.author = postToBeCopied.author
        this.authorFullname = postToBeCopied.authorFullname
        this.authorNamePrefixed = postToBeCopied.authorNamePrefixed
        this.authorIconUrl = postToBeCopied.authorIconUrl
        this.authorFlair = postToBeCopied.authorFlair
        this.authorFlairHTML = postToBeCopied.authorFlairHTML
        this.title = postToBeCopied.title
        this.selfText = postToBeCopied.selfText
        this.selfTextPlain = postToBeCopied.selfTextPlain
        this.selfTextPlainTrimmed = postToBeCopied.selfTextPlainTrimmed
        this.url = postToBeCopied.url
        this.videoUrl = postToBeCopied.videoUrl
        this.videoDownloadUrl = postToBeCopied.videoDownloadUrl
        this.videoFallBackDirectUrl = postToBeCopied.videoFallBackDirectUrl
        this.thumbnailUrl = postToBeCopied.thumbnailUrl
        this.redgifsId = postToBeCopied.redgifsId
        this.streamableShortCode = postToBeCopied.streamableShortCode
        this.shortClipHostName = postToBeCopied.shortClipHostName
        this.shortClipId = postToBeCopied.shortClipId
        this.imageHostName = postToBeCopied.imageHostName
        this.imageHostId = postToBeCopied.imageHostId
        this.isImageHostGalleryResolved = postToBeCopied.isImageHostGalleryResolved
        this.isImgur = postToBeCopied.isImgur
        this.isRedgifs = postToBeCopied.isRedgifs
        this.isStreamable = postToBeCopied.isStreamable
        this.isTumblr = postToBeCopied.isTumblr
        this.isMlbClip = postToBeCopied.isMlbClip
        this.isLoadedStreamableVideoAlready = postToBeCopied.isLoadedStreamableVideoAlready
        this.permalink = postToBeCopied.permalink
        this.flair = postToBeCopied.flair
        this.postTimeMillis = postToBeCopied.postTimeMillis
        this.editedTimeMillis = postToBeCopied.editedTimeMillis
        this.score = postToBeCopied.score
        this.postType = postToBeCopied.postType
        this.voteType = postToBeCopied.voteType
        this.nComments = postToBeCopied.nComments
        this.upvoteRatio = postToBeCopied.upvoteRatio
        this.isHidden = postToBeCopied.isHidden
        this.isSpoiler = postToBeCopied.isSpoiler
        this.isNSFW = postToBeCopied.isNSFW
        this.isStickied = postToBeCopied.isStickied
        this.isArchived = postToBeCopied.isArchived
        this.isLocked = postToBeCopied.isLocked
        this.isSaved = postToBeCopied.isSaved
        this.isSendReplies = postToBeCopied.isSendReplies
        this.isCrosspost = postToBeCopied.isCrosspost
        this.isRead = postToBeCopied.isRead
        this.galleryPageIndex = postToBeCopied.galleryPageIndex
        this.isRecovered = postToBeCopied.isRecovered
        this.crosspostParentId = postToBeCopied.crosspostParentId
        this.distinguished = postToBeCopied.distinguished
        this.suggestedSort = postToBeCopied.suggestedSort
        this.mp4Variant = postToBeCopied.mp4Variant
        this.previews = postToBeCopied.previews
        this.isInlineBodyImagePreview = postToBeCopied.isInlineBodyImagePreview
        this.selfTextPlainTrimmedBeforeInlineImage = postToBeCopied.selfTextPlainTrimmedBeforeInlineImage
        this.selfTextPlainTrimmedAfterInlineImage = postToBeCopied.selfTextPlainTrimmedAfterInlineImage
        this.mediaMetadataMap = postToBeCopied.mediaMetadataMap
        this.gallery = postToBeCopied.gallery
        this.isCanModPost = postToBeCopied.isCanModPost
        this.isApproved = postToBeCopied.isApproved
        this.approvedAtUTC = postToBeCopied.approvedAtUTC
        this.approvedBy = postToBeCopied.approvedBy
        this.isRemoved = postToBeCopied.isRemoved
        this.isSpam = postToBeCopied.isSpam
    }

    @Suppress("UNCHECKED_CAST")
    private constructor(parcel: Parcel) {
        id = requireNotNull(parcel.readString())
        fullName = requireNotNull(parcel.readString())
        subredditName = requireNotNull(parcel.readString())
        subredditNamePrefixed = requireNotNull(parcel.readString())
        subredditIconUrl = parcel.readString()
        author = requireNotNull(parcel.readString())
        authorFullname = parcel.readString()
        authorNamePrefixed = requireNotNull(parcel.readString())
        authorIconUrl = parcel.readString()
        authorFlair = requireNotNull(parcel.readString())
        authorFlairHTML = requireNotNull(parcel.readString())
        title = requireNotNull(parcel.readString())
        selfText = parcel.readString()
        selfTextPlain = parcel.readString()
        selfTextPlainTrimmed = parcel.readString()
        url = parcel.readString()
        videoUrl = parcel.readString()
        videoDownloadUrl = parcel.readString()
        videoFallBackDirectUrl = parcel.readString()
        thumbnailUrl = parcel.readString()
        redgifsId = parcel.readString()
        streamableShortCode = parcel.readString()
        shortClipHostName = parcel.readString()
        shortClipId = parcel.readString()
        imageHostName = parcel.readString()
        imageHostId = parcel.readString()
        isImageHostGalleryResolved = parcel.readByte().toInt() != 0
        isImgur = parcel.readByte().toInt() != 0
        isRedgifs = parcel.readByte().toInt() != 0
        isStreamable = parcel.readByte().toInt() != 0
        isTumblr = parcel.readByte().toInt() != 0
        isMlbClip = parcel.readByte().toInt() != 0
        isLoadedStreamableVideoAlready = parcel.readByte().toInt() != 0
        permalink = requireNotNull(parcel.readString())
        flair = requireNotNull(parcel.readString())
        postTimeMillis = parcel.readLong()
        editedTimeMillis = parcel.readLong()
        score = parcel.readInt()
        postType = parcel.readInt()
        voteType = parcel.readInt()
        nComments = parcel.readInt()
        upvoteRatio = parcel.readInt()
        isHidden = parcel.readByte().toInt() != 0
        isSpoiler = parcel.readByte().toInt() != 0
        isNSFW = parcel.readByte().toInt() != 0
        isStickied = parcel.readByte().toInt() != 0
        isArchived = parcel.readByte().toInt() != 0
        isLocked = parcel.readByte().toInt() != 0
        isSaved = parcel.readByte().toInt() != 0
        isSendReplies = parcel.readByte().toInt() != 0
        isCrosspost = parcel.readByte().toInt() != 0
        isCanModPost = parcel.readByte().toInt() != 0
        isApproved = parcel.readByte().toInt() != 0
        approvedAtUTC = parcel.readLong()
        approvedBy = parcel.readString()
        isRemoved = parcel.readByte().toInt() != 0
        isSpam = parcel.readByte().toInt() != 0
        isRead = parcel.readByte().toInt() != 0
        isRecovered = parcel.readByte().toInt() != 0
        crosspostParentId = parcel.readString()
        distinguished = parcel.readString()
        suggestedSort = parcel.readString()
        mp4Variant = parcel.readString()
        previews = requireNotNull(parcel.createTypedArrayList(Preview.CREATOR))
        mediaMetadataMap = parcel.readValue(javaClass.classLoader) as? Map<String, MediaMetadata>
        gallery = parcel.createTypedArrayList(Gallery.CREATOR) ?: arrayListOf()
        galleryPageIndex = parcel.readInt()
        isInlineBodyImagePreview = parcel.readByte().toInt() != 0
        selfTextPlainTrimmedBeforeInlineImage = parcel.readString()
        selfTextPlainTrimmedAfterInlineImage = parcel.readString()
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(id)
        dest.writeString(fullName)
        dest.writeString(subredditName)
        dest.writeString(subredditNamePrefixed)
        dest.writeString(subredditIconUrl)
        dest.writeString(author)
        dest.writeString(authorFullname)
        dest.writeString(authorNamePrefixed)
        dest.writeString(authorIconUrl)
        dest.writeString(authorFlair)
        dest.writeString(authorFlairHTML)
        dest.writeString(title)
        dest.writeString(selfText)
        dest.writeString(selfTextPlain)
        dest.writeString(selfTextPlainTrimmed)
        dest.writeString(url)
        dest.writeString(videoUrl)
        dest.writeString(videoDownloadUrl)
        dest.writeString(videoFallBackDirectUrl)
        dest.writeString(thumbnailUrl)
        dest.writeString(redgifsId)
        dest.writeString(streamableShortCode)
        dest.writeString(shortClipHostName)
        dest.writeString(shortClipId)
        dest.writeString(imageHostName)
        dest.writeString(imageHostId)
        dest.writeByte(if (isImageHostGalleryResolved) 1 else 0)
        dest.writeByte(if (isImgur) 1 else 0)
        dest.writeByte(if (isRedgifs) 1 else 0)
        dest.writeByte(if (isStreamable) 1 else 0)
        dest.writeByte(if (isTumblr) 1 else 0)
        dest.writeByte(if (isMlbClip) 1 else 0)
        dest.writeByte(if (isLoadedStreamableVideoAlready) 1 else 0)
        dest.writeString(permalink)
        dest.writeString(flair)
        dest.writeLong(postTimeMillis)
        dest.writeLong(editedTimeMillis)
        dest.writeInt(score)
        dest.writeInt(postType)
        dest.writeInt(voteType)
        dest.writeInt(nComments)
        dest.writeInt(upvoteRatio)
        dest.writeByte(if (isHidden) 1 else 0)
        dest.writeByte(if (isSpoiler) 1 else 0)
        dest.writeByte(if (isNSFW) 1 else 0)
        dest.writeByte(if (isStickied) 1 else 0)
        dest.writeByte(if (isArchived) 1 else 0)
        dest.writeByte(if (isLocked) 1 else 0)
        dest.writeByte(if (isSaved) 1 else 0)
        dest.writeByte(if (isSendReplies) 1 else 0)
        dest.writeByte(if (isCrosspost) 1 else 0)
        dest.writeByte(if (isCanModPost) 1 else 0)
        dest.writeByte(if (isApproved) 1 else 0)
        dest.writeLong(approvedAtUTC)
        dest.writeString(approvedBy)
        dest.writeByte(if (isRemoved) 1 else 0)
        dest.writeByte(if (isSpam) 1 else 0)
        dest.writeByte(if (isRead) 1 else 0)
        dest.writeByte(if (isRecovered) 1 else 0)
        dest.writeString(crosspostParentId)
        dest.writeString(distinguished)
        dest.writeString(suggestedSort)
        dest.writeString(mp4Variant)
        dest.writeTypedList(previews)
        dest.writeValue(mediaMetadataMap)
        dest.writeTypedList(gallery)
        dest.writeInt(galleryPageIndex)
        dest.writeByte(if (isInlineBodyImagePreview) 1 else 0)
        dest.writeString(selfTextPlainTrimmedBeforeInlineImage)
        dest.writeString(selfTextPlainTrimmedAfterInlineImage)
    }

    val isAuthorDeleted get() = author == "[deleted]"
    val isEdited get() = editedTimeMillis != 0L
    val isModerator get() = distinguished == "moderator"
    val isAdmin get() = distinguished == "admin"

    // Keep the original host name in parcels and caches even if an enum entry disappears.
    var shortClipHost: ShortClipHostUtils.Host?
        get() = shortClipHostName?.let { name -> ShortClipHostUtils.Host.entries.find { it.name == name } }
        set(value) { shortClipHostName = value?.name }
    val isShortClip get() = shortClipHostName != null

    var imageHost: ImageHostUtils.Host?
        get() = imageHostName?.let { name -> ImageHostUtils.Host.entries.find { it.name == name } }
        set(value) { imageHostName = value?.name }
    val isImageHostAlbum get() = imageHostName != null
    val isNormalVideo get() = postType == VIDEO_TYPE && !isImgur && !isRedgifs &&
        !isStreamable && !isShortClip && !isMlbClip
    val isMediaPost get() = postType == IMAGE_TYPE || postType == GIF_TYPE ||
        postType == VIDEO_TYPE || postType == GALLERY_TYPE

    fun getNComments() = nComments
    fun setIsModerator(value: Boolean) { distinguished = if (value) "moderator" else null }
    fun setGallery(value: ArrayList<Gallery>?) { gallery = value ?: arrayListOf() }
    fun setResolvedImageHostGallery(resolved: ArrayList<Gallery>) {
        gallery = resolved
        isImageHostGalleryResolved = true
    }

    fun demoteToLinkPost() {
        shortClipHost = null
        shortClipId = null
        imageHost = null
        imageHostId = null
        isImageHostGalleryResolved = false
        postType = if (previews.isEmpty()) NO_PREVIEW_LINK_TYPE else LINK_TYPE
    }

    fun setRemoved(removed: Boolean, spam: Boolean) {
        isRemoved = removed
        isSpam = spam
    }

    fun markAsRead() { isRead = true }
    fun markAsUnread() { isRead = false }
    fun hasInlineImageSnippetSplit() = selfTextPlainTrimmedBeforeInlineImage != null ||
        selfTextPlainTrimmedAfterInlineImage != null
    fun embedsInlineBodyMedia() = !mediaMetadataMap.isNullOrEmpty()
    fun hasGalleryGif() = gallery.any { it.mediaType == Gallery.TYPE_GIF }
    fun setIsImgur(value: Boolean) { isImgur = value }
    fun setIsRedgifs(value: Boolean) { isRedgifs = value }
    fun setIsStreamable(value: Boolean) { isStreamable = value }
    fun setIsTumblr(value: Boolean) { isTumblr = value }
    fun setIsMlbClip(value: Boolean) { isMlbClip = value }
    fun setIsStickied(value: Boolean) { isStickied = value }
    fun setIsLocked(value: Boolean) { isLocked = value }

    override fun equals(other: Any?) = other is Post && other.id == id
                && isNSFW == other.isNSFW
                && isSpoiler == other.isSpoiler
                && isRead == other.isRead
                && isSaved == other.isSaved
                && isHidden == other.isHidden
                && voteType == other.voteType
                && isStickied == other.isStickied
                && isApproved == other.isApproved
                && approvedAtUTC == other.approvedAtUTC
                && Objects.equals(approvedBy, other.approvedBy)
                && isRemoved == other.isRemoved
                && isSpam == other.isSpam
                && isLocked == other.isLocked
                && Objects.equals(distinguished, other.distinguished)
                && Objects.equals(selfText, other.selfText)

    override fun hashCode() = Objects.hash(
                id, isNSFW, isSpoiler, isRead, isSaved, isHidden, voteType,
                isStickied, isApproved, approvedAtUTC, approvedBy, isRemoved,
                isSpam, isLocked, distinguished
        )

    class Gallery : Parcelable {
        companion object {
            const val TYPE_IMAGE = 0
            const val TYPE_GIF = 1
            const val TYPE_VIDEO = 2

            @JvmStatic
            fun isStillImage(mimeType: String) = mimeType.startsWith("image/") && "gif" !in mimeType

            @JvmField
            val CREATOR = object : Parcelable.Creator<Gallery> {
                override fun createFromParcel(parcel: Parcel) = Gallery(parcel)
                override fun newArray(size: Int) = arrayOfNulls<Gallery>(size)
            }
        }

        @JvmField var mimeType: String
        @JvmField var url: String
        @JvmField var fallbackUrl: String
        private var hasFallback = false
        @JvmField var feedPreviewUrl: String? = null
        @JvmField var downscales: ArrayList<Preview>? = null
        @JvmField var sourceWidth = 0
        @JvmField var sourceHeight = 0
        @JvmField var fileName: String
        @JvmField var mediaType: Int
        @JvmField var caption: String
        @JvmField var captionUrl: String

        constructor(mimeType: String, url: String, fallbackUrl: String, fileName: String,
                    caption: String, captionUrl: String) {
            this.mimeType = mimeType
            this.url = url
            this.fallbackUrl = fallbackUrl
            this.fileName = fileName
            mediaType = when {
                "gif" in mimeType -> TYPE_GIF
                isStillImage(mimeType) -> TYPE_IMAGE
                else -> TYPE_VIDEO
            }
            this.caption = caption
            this.captionUrl = captionUrl
        }

        fun setFallbackUrl(value: String) { fallbackUrl = value }
        fun setHasFallback(value: Boolean) { hasFallback = value }
        fun hasFallback() = hasFallback

        private constructor(parcel: Parcel) {
            mimeType = requireNotNull(parcel.readString())
            url = requireNotNull(parcel.readString())
            fallbackUrl = requireNotNull(parcel.readString())
            hasFallback = parcel.readByte().toInt() != 0
            feedPreviewUrl = parcel.readString()
            downscales = parcel.createTypedArrayList(Preview.CREATOR)
            sourceWidth = parcel.readInt()
            sourceHeight = parcel.readInt()
            fileName = requireNotNull(parcel.readString())
            mediaType = parcel.readInt()
            caption = requireNotNull(parcel.readString())
            captionUrl = requireNotNull(parcel.readString())
        }

        override fun describeContents() = 0

        override fun writeToParcel(parcel: Parcel, flags: Int) {
            parcel.writeString(mimeType)
            parcel.writeString(url)
            parcel.writeString(fallbackUrl)
            parcel.writeByte(if (hasFallback) 1 else 0)
            parcel.writeString(feedPreviewUrl)
            parcel.writeTypedList(downscales)
            parcel.writeInt(sourceWidth)
            parcel.writeInt(sourceHeight)
            parcel.writeString(fileName)
            parcel.writeInt(mediaType)
            parcel.writeString(caption)
            parcel.writeString(captionUrl)
        }
    }

    class Preview(
        previewUrl: String?,
        var previewWidth: Int,
        var previewHeight: Int,
        var previewCaption: String,
        var previewCaptionUrl: String,
    ) : Parcelable {
        var previewUrl: String = previewUrl.orEmpty()

        companion object {
            @JvmField
            val CREATOR = object : Parcelable.Creator<Preview> {
                override fun createFromParcel(parcel: Parcel) = Preview(parcel)
                override fun newArray(size: Int) = arrayOfNulls<Preview>(size)
            }
        }

        private constructor(parcel: Parcel) : this(
            requireNotNull(parcel.readString()), parcel.readInt(), parcel.readInt(),
            requireNotNull(parcel.readString()), requireNotNull(parcel.readString()),
        )

        override fun describeContents() = 0

        override fun writeToParcel(parcel: Parcel, flags: Int) {
            parcel.writeString(previewUrl)
            parcel.writeInt(previewWidth)
            parcel.writeInt(previewHeight)
            parcel.writeString(previewCaption)
            parcel.writeString(previewCaptionUrl)
        }
    }
}
