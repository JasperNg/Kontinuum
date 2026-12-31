package ml.docilealligator.infinityforreddit.message

import android.util.Log
import androidx.annotation.WorkerThread
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import ml.docilealligator.infinityforreddit.utils.APIUtils
import ml.docilealligator.infinityforreddit.utils.JSONUtils
import ml.docilealligator.infinityforreddit.utils.Utils
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

object ParseMessage {
    @JvmStatic
    @WorkerThread
    fun parseMessages(messageArray: JSONArray, locale: Locale, messageType: Int): ArrayList<Message> =
        parseMessages(messageArray, SimpleDateFormat("MMM d, yyyy, HH:mm", locale), messageType)

    private fun parseMessages(items: JSONArray, format: SimpleDateFormat, messageType: Int): ArrayList<Message> {
        val messages = ArrayList<Message>(items.length())
        for (i in 0 until items.length()) {
            try {
                parseSingleMessage(items.getJSONObject(i), format, messageType)?.let(messages::add)
            } catch (e: JSONException) {
                Log.e("ParseMessage", "Skipping invalid message", e)
            }
        }
        return messages
    }

    @JvmStatic
    @WorkerThread
    @Throws(JSONException::class)
    fun parseSingleMessage(messageJSON: JSONObject, locale: Locale, messageType: Int): Message? =
        parseSingleMessage(messageJSON, SimpleDateFormat("MMM d, yyyy, HH:mm", locale), messageType)

    private fun parseSingleMessage(item: JSONObject, format: SimpleDateFormat, messageType: Int): Message? {
        val kind = item.getString(JSONUtils.KIND_KEY)
        if (messageType == FetchMessage.MESSAGE_TYPE_INBOX && kind == Message.TYPE_MESSAGE ||
            messageType == FetchMessage.MESSAGE_TYPE_PRIVATE_MESSAGE && kind != Message.TYPE_MESSAGE
        ) return null

        return with(item.getJSONObject(JSONUtils.DATA_KEY)) {
            val time = getLong(JSONUtils.CREATED_UTC_KEY) * 1000
            val message = Message(
                kind, getString(JSONUtils.SUBREDDIT_KEY), getString(JSONUtils.SUBREDDIT_NAME_PREFIX_KEY),
                getString(JSONUtils.ID_KEY), getString(JSONUtils.NAME_KEY), getString(JSONUtils.SUBJECT_KEY),
                getString(JSONUtils.AUTHOR_KEY), getString(JSONUtils.DEST_KEY), getString(JSONUtils.PARENT_ID_KEY),
                if (has(JSONUtils.LINK_TITLE_KEY)) getString(JSONUtils.LINK_TITLE_KEY) else null,
                Utils.modifyMarkdown(getString(JSONUtils.BODY_KEY)), getString(JSONUtils.CONTEXT_KEY),
                getString(JSONUtils.DISTINGUISHED_KEY), format.format(Date(time)),
                getBoolean(JSONUtils.WAS_COMMENT_KEY), getBoolean(JSONUtils.NEW_KEY), getInt(JSONUtils.SCORE_KEY),
                if (isNull(JSONUtils.NUM_COMMENTS_KEY)) -1 else getInt(JSONUtils.NUM_COMMENTS_KEY), time,
            )
            optJSONObject(JSONUtils.REPLIES_KEY)?.let { replies ->
                val children = replies.getJSONObject(JSONUtils.DATA_KEY).getJSONArray(JSONUtils.CHILDREN_KEY)
                message.replies = parseMessages(children, format, messageType)
            }
            message
        }
    }

    @JvmStatic
    @WorkerThread
    fun parseRepliedMessageErrorMessage(response: String?): String? = APIUtils.parseApiErrorMessage(response)
}
