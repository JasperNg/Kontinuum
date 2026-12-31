package ml.docilealligator.infinityforreddit.message

import android.os.Parcel
import android.os.Parcelable

class Message(
    val kind: String,
    val subredditName: String,
    val subredditNamePrefixed: String,
    val id: String,
    val fullname: String,
    val subject: String,
    val author: String,
    val destination: String,
    val parentFullName: String,
    val title: String?,
    val body: String,
    val context: String,
    val distinguished: String,
    val formattedTime: String,
    private val wasComment: Boolean,
    var isNew: Boolean,
    val score: Int,
    @get:JvmName("getnComments") val nComments: Int,
    val timeUTC: Long,
) : Parcelable {
    var replies: ArrayList<Message>? = null

    fun getRecipient(accountName: String): String = when {
        author == "null" -> if (subredditName == "null") destination else subredditName
        author != accountName -> author
        destination.startsWith("#") -> subredditName
        else -> destination
    }

    val isRecipientASubreddit: Boolean
        get() = (author == "null" || destination.startsWith("#")) && subredditName != "null"

    val isAuthorDeleted: Boolean get() = author == "[deleted]"
    val isDestinationDeleted: Boolean get() = destination == "[deleted]"
    fun wasComment() = wasComment

    fun addReply(reply: Message) {
        val thread = replies ?: ArrayList<Message>().also { replies = it }
        thread.add(reply)
    }

    val displayedMessage: Message get() = replies?.lastOrNull() ?: this

    private constructor(source: Parcel) : this(
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        source.readString(),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        requireNotNull(source.readString()),
        source.readByte().toInt() != 0,
        source.readByte().toInt() != 0,
        source.readInt(),
        source.readInt(),
        source.readLong()
    ) {
        replies = source.createTypedArrayList(CREATOR)
    }

    override fun describeContents() = 0

    override fun writeToParcel(dest: Parcel, flags: Int) {
        dest.writeString(kind)
        dest.writeString(subredditName)
        dest.writeString(subredditNamePrefixed)
        dest.writeString(id)
        dest.writeString(fullname)
        dest.writeString(subject)
        dest.writeString(author)
        dest.writeString(destination)
        dest.writeString(parentFullName)
        dest.writeString(title)
        dest.writeString(body)
        dest.writeString(context)
        dest.writeString(distinguished)
        dest.writeString(formattedTime)
        dest.writeByte(if (wasComment) 1 else 0)
        dest.writeByte(if (isNew) 1 else 0)
        dest.writeInt(score)
        dest.writeInt(nComments)
        dest.writeLong(timeUTC)
        dest.writeTypedList(replies)
    }

    companion object {
        const val TYPE_COMMENT = "t1"
        const val TYPE_ACCOUNT = "t2"
        const val TYPE_LINK = "t3"
        const val TYPE_MESSAGE = "t4"
        const val TYPE_SUBREDDIT = "t5"
        const val TYPE_AWARD = "t6"

        @JvmField
        val CREATOR = object : Parcelable.Creator<Message> {
            override fun createFromParcel(source: Parcel) = Message(source)
            override fun newArray(size: Int): Array<Message?> = arrayOfNulls(size)
        }
    }
}
