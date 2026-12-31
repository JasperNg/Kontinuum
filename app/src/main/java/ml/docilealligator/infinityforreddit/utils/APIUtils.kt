package ml.docilealligator.infinityforreddit.utils

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.util.HashMap
import java.util.concurrent.atomic.AtomicReference
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.account.Account
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject

/** Created by alex on 2/23/18. */
object APIUtils {
    const val OAUTH_URL = "https://www.reddit.com/api/v1/authorize.compact"
    const val OAUTH_API_BASE_URI = "https://oauth.reddit.com"
    const val API_BASE_URI = "https://www.reddit.com"
    const val API_UPLOAD_MEDIA_URI = "https://reddit-uploaded-media.s3-accelerate.amazonaws.com"
    const val API_UPLOAD_VIDEO_URI = "https://reddit-uploaded-video.s3-accelerate.amazonaws.com"
    const val REDGIFS_API_BASE_URI = "https://api.redgifs.com"
    const val OH_MY_DL_BASE_URI = "https://ohmydl.com"
    const val IMGUR_API_BASE_URI = "https://api.imgur.com/3/"
    const val STREAMABLE_API_BASE_URI = "https://api.streamable.com"
    const val SERVER_API_BASE_URI = "http://127.0.0.1"
    const val ARCTIC_SHIFT_API_BASE_URI = "https://arctic-shift.photon-reddit.com/"

    const val CLIENT_ID_KEY = "client_id"
    const val CLIENT_SECRET_KEY = "client_secret"
    const val IMGUR_CLIENT_ID = "Client-ID cc671794e0ab397"
    const val RESPONSE_TYPE_KEY = "response_type"
    const val RESPONSE_TYPE = "code"
    const val STATE_KEY = "state"
    const val REDIRECT_URI_KEY = "redirect_uri"
    const val DEFAULT_REDIRECT_URI = "redreader://rr_oauth_redir"
    @JvmField var REDIRECT_URI = DEFAULT_REDIRECT_URI
    const val DURATION_KEY = "duration"
    const val DURATION = "permanent"
    const val SCOPE_KEY = "scope"

    private val SCOPE_LIST =
        arrayOf(
            "account",
            "creddits",
            "edit",
            "flair",
            "history",
            "identity",
            "livemanage",
            "modconfig",
            "modcontributors",
            "modflair",
            "modlog",
            "modmail",
            "modothers",
            "modposts",
            "modwiki",
            "modself",
            "mysubreddits",
            "privatemessages",
            "read",
            "report",
            "save",
            "submit",
            "subscribe",
            "vote",
            "wikiedit",
            "wikiread",
        )

    @JvmField val SCOPE = SCOPE_LIST.joinToString(" ")

    const val ACCESS_TOKEN_KEY = "access_token"
    const val ERROR_KEY = "error"

    const val AUTHORIZATION_KEY = "Authorization"
    const val AUTHORIZATION_BASE = "bearer "
    const val USER_AGENT_KEY = "User-Agent"
    @JvmField var ANONYMOUS_USER_AGENT = "org.quantumbadger.redreader/1.25.2"
    const val DEFAULT_USER_AGENT = "org.quantumbadger.redreader/1.25.2"
    @JvmField var USER_AGENT = DEFAULT_USER_AGENT
    const val USERNAME_KEY = "username"

    const val GRANT_TYPE_KEY = "grant_type"
    const val GRANT_TYPE_REFRESH_TOKEN = "refresh_token"
    const val GRANT_TYPE_CLIENT_CREDENTIALS = "client_credentials"
    // Application-only ("userless") OAuth grant for installed apps. Used for anonymous browsing
    // now that Reddit has shut down the unauthenticated www.reddit.com/*.json endpoints.
    const val GRANT_TYPE_INSTALLED_CLIENT = "https://oauth.reddit.com/grants/installed_client"
    const val REFRESH_TOKEN_KEY = "refresh_token"

    const val DEVICE_ID_KEY = "device_id"
    // Privacy-respecting sentinel accepted by Reddit in place of a unique per-device id.
    const val DEVICE_ID_DO_NOT_TRACK = "DO_NOT_TRACK_THIS_DEVICE"

    const val DIR_KEY = "dir"
    const val ID_KEY = "id"
    const val RANK_KEY = "rank"
    const val DIR_UPVOTE = "1"
    const val DIR_UNVOTE = "0"
    const val DIR_DOWNVOTE = "-1"
    const val RANK = "10"

    const val ACTION_KEY = "action"
    const val SR_NAME_KEY = "sr_name"

    const val API_TYPE_KEY = "api_type"
    const val API_TYPE_JSON = "json"
    const val RETURN_RTJSON_KEY = "return_rtjson"
    const val TEXT_KEY = "text"
    const val URL_KEY = "url"
    const val VIDEO_POSTER_URL_KEY = "video_poster_url"
    const val THING_ID_KEY = "thing_id"

    const val SR_KEY = "sr"
    const val TITLE_KEY = "title"
    const val FLAIR_TEXT_KEY = "flair_text"
    const val SPOILER_KEY = "spoiler"
    const val NSFW_KEY = "nsfw"
    const val CROSSPOST_FULLNAME_KEY = "crosspost_fullname"
    const val SEND_REPLIES_KEY = "sendreplies"
    const val KIND_KEY = "kind"
    const val KIND_SELF = "self"
    const val KIND_LINK = "link"
    const val KIND_IMAGE = "image"
    const val KIND_VIDEO = "video"
    const val KIND_VIDEOGIF = "videogif"
    const val KIND_CROSSPOST = "crosspost"
    const val RICHTEXT_JSON_KEY = "richtext_json"

    const val FILEPATH_KEY = "filepath"
    const val MIMETYPE_KEY = "mimetype"

    const val LINK_KEY = "link"
    const val FLAIR_TEMPLATE_ID_KEY = "flair_template_id"
    const val FLAIR_ID_KEY = "flair_id"

    const val MAKE_FAVORITE_KEY = "make_favorite"

    const val MULTIPATH_KEY = "multipath"
    const val MODEL_KEY = "model"
    const val FROM_KEY = "from"
    const val DISPLAY_NAME_KEY = "display_name"
    const val DESCRIPTION_MD_KEY = "description_md"

    const val REASON_KEY = "reason"

    const val SUBJECT_KEY = "subject"
    const val TO_KEY = "to"

    const val NAME_KEY = "name"

    const val ORIGIN_KEY = "Origin"
    const val REVEDDIT_ORIGIN = "https://www.reveddit.com"
    const val REFERER_KEY = "Referer"
    const val REVEDDIT_REFERER = "https://www.reveddit.com/"

    // Whether the user has opted in to using their custom Client ID / User Agent / Redirect URI.
    // Defaults to false, so the built-in defaults are used unless overrides are explicitly enabled.
    @JvmStatic
    private fun areOverridesEnabled(sharedPreferences: SharedPreferences): Boolean =
        sharedPreferences.getBoolean(
            SharedPreferencesUtils.ENABLE_API_KEY_OVERRIDES_PREF_KEY,
            false,
        )

    // Method to retrieve Client ID from SharedPreferences
    @JvmStatic
    fun getClientId(context: Context): String {
        // Explicitly get SharedPreferences by file name to ensure consistency with the
        // PreferenceFragment
        val sharedPreferences =
            context.getSharedPreferences(
                SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE,
                Context.MODE_PRIVATE,
            )

        val defaultClientId = context.getString(R.string.default_client_id)
        if (!areOverridesEnabled(sharedPreferences)) {
            return defaultClientId
        }
        return sharedPreferences.getString(
            SharedPreferencesUtils.CLIENT_ID_PREF_KEY,
            defaultClientId,
        ) ?: defaultClientId
    }

    // Method to retrieve User Agent from SharedPreferences
    @JvmStatic
    fun getUserAgent(context: Context): String {
        val sharedPreferences =
            context.getSharedPreferences(
                SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE,
                Context.MODE_PRIVATE,
            )
        if (!areOverridesEnabled(sharedPreferences)) {
            return DEFAULT_USER_AGENT
        }
        val userAgent =
            sharedPreferences.getString(
                SharedPreferencesUtils.USER_AGENT_PREF_KEY,
                DEFAULT_USER_AGENT,
            )
        if (userAgent == null || userAgent.isEmpty()) {
            return DEFAULT_USER_AGENT
        }
        return userAgent
    }

    // Method to retrieve Redirect URI from SharedPreferences
    @JvmStatic
    fun getRedirectUri(context: Context): String {
        val sharedPreferences =
            context.getSharedPreferences(
                SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE,
                Context.MODE_PRIVATE,
            )
        val defaultRedirectUri = context.getString(R.string.default_redirect_uri)
        if (!areOverridesEnabled(sharedPreferences)) {
            return defaultRedirectUri
        }
        val redirectUri =
            sharedPreferences.getString(
                SharedPreferencesUtils.REDIRECT_URI_PREF_KEY,
                defaultRedirectUri,
            )
        if (redirectUri == null || redirectUri.isEmpty()) {
            return defaultRedirectUri
        }
        return redirectUri
    }

    // The API Keys screen's file, held for the settings read where there is no Context to open it
    // with. Null until initConfigurableFields runs, as in unit tests that never start the app.
    private var apiKeysSharedPreferences: SharedPreferences? = null

    // Initialize mutable configurable fields from SharedPreferences at app startup
    @JvmStatic
    fun initConfigurableFields(context: Context) {
        USER_AGENT = getUserAgent(context)
        REDIRECT_URI = getRedirectUri(context)
        apiKeysSharedPreferences =
            context.getSharedPreferences(
                SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE,
                Context.MODE_PRIVATE,
            )
    }

    /**
     * The "Use /api/info the Old Way" setting, on the API Keys screen and the same for every
     * account. Reddit refuses /api/info and /api/morechildren for some client IDs (issues #475
     * and #476). Off, the default, Load More Comments and a logged-in account's lookups by id
     * (History, Local Saved, random subreddits) go around both, at a request per thing; on, they
     * use them as before, and fail while Reddit refuses them. The anonymous account asks /api/info
     * first either way. Read live, so a change takes effect without a restart.
     *
     * An override like the Client ID it goes with: the screen greys it out unless Enable Overrides
     * is on, and it counts for nothing until then either, or a stored value nobody can reach to
     * switch off would keep applying.
     */
    @JvmStatic
    fun useOldApiInfo(): Boolean {
        val sharedPreferences = apiKeysSharedPreferences
        return sharedPreferences != null &&
            areOverridesEnabled(sharedPreferences) &&
            sharedPreferences.getBoolean(SharedPreferencesUtils.USE_OLD_API_INFO_PREF_KEY, false)
    }

    // Method to retrieve Giphy API Key from SharedPreferences
    @JvmStatic
    fun getGiphyApiKey(context: Context): String {
        // Explicitly get SharedPreferences by file name to ensure consistency
        val sharedPreferences =
            context.getSharedPreferences(
                SharedPreferencesUtils.DEFAULT_PREFERENCES_FILE,
                Context.MODE_PRIVATE,
            )
        val customKey =
            sharedPreferences.getString(SharedPreferencesUtils.GIPHY_API_KEY_PREF_KEY, null)

        // Return custom key if set and not empty, otherwise return the default from strings.xml
        if (customKey != null && !customKey.isEmpty()) {
            return customKey
        } else {
            return context.getString(R.string.default_giphy_api_key)
        }
    }

    const val SPAM_KEY = "spam"
    const val HOW_KEY = "how"
    const val HOW_YES = "yes"
    const val HOW_NO = "no"

    const val PLATFORM_KEY = "platform"

    const val BODY_KEY = "body"
    const val IS_AUTHOR_HIDDEN_KEY = "isAuthorHidden"
    const val IS_INTERNAL_KEY = "isInternal"
    const val CONVERSATION_IDS_KEY = "conversationIds"
    const val NUM_HOURS_KEY = "num_hours"
    const val TYPE_KEY = "type"
    const val TYPE_BANNED = "banned"
    const val BAN_MESSAGE_KEY = "ban_message"
    const val BAN_REASON_KEY = "ban_reason"
    const val NOTE_KEY = "note"
    const val SRNAME_KEY = "srName"

    @JvmStatic
    fun getHttpBasicAuthHeader(context: Context): MutableMap<String, String> {
        // Ensure we use the application context to avoid potential lifecycle issues with the passed
        // context
        val appContext = context.applicationContext

        val params = HashMap<String, String>()
        val clientId = getClientId(appContext)
        val credentials = String.format("%s:%s", clientId, "")
        val auth =
            "Basic " +
                Base64.encodeToString(
                    credentials.toByteArray(StandardCharsets.UTF_8),
                    Base64.NO_WRAP,
                )
        params[APIUtils.AUTHORIZATION_KEY] = auth

        return params
    }

    @JvmStatic
    fun getOAuthHeader(accessToken: String?): MutableMap<String, String> {
        val params = HashMap<String, String>()
        params[APIUtils.AUTHORIZATION_KEY] = APIUtils.AUTHORIZATION_BASE + accessToken
        params[APIUtils.USER_AGENT_KEY] = APIUtils.USER_AGENT

        return params
    }

    @JvmStatic
    fun getServerHeader(
        serverAccessToken: String,
        accountName: String,
        anonymous: Boolean,
    ): MutableMap<String, String> {
        if (accountName.equals(Account.ANONYMOUS_ACCOUNT) || anonymous) {
            return HashMap()
        }

        val params = HashMap<String, String>()
        params[APIUtils.AUTHORIZATION_KEY] = APIUtils.AUTHORIZATION_BASE + serverAccessToken
        params[APIUtils.USERNAME_KEY] = accountName

        return params
    }

    @JvmStatic
    fun getRedgifsOAuthHeader(redgifsAccessToken: String?): MutableMap<String, String> {
        val params = HashMap<String, String>()
        params[APIUtils.AUTHORIZATION_KEY] = APIUtils.AUTHORIZATION_BASE + redgifsAccessToken

        return params
    }

    @JvmStatic
    fun getRequestBody(s: String): RequestBody = s.toRequestBody("text/plain".toMediaType())

    @JvmStatic
    fun getRevedditHeader(): MutableMap<String, String> {
        val params = HashMap<String, String>()
        params[APIUtils.ORIGIN_KEY] = APIUtils.REVEDDIT_ORIGIN
        params[APIUtils.REFERER_KEY] = APIUtils.REVEDDIT_REFERER
        params[APIUtils.USER_AGENT_KEY] = APIUtils.USER_AGENT

        return params
    }

    // Concatenated subreddit name works too
    @JvmStatic fun subredditAPICallLimit(subredditName: String?): Int = 100

    /**
     * Extracts the human-readable error from a Reddit `api_type=json` response envelope (
     * `{"json":{"errors":[[code,message,field],...]`}}). Returns the last error's message (falling
     * back to its code) with the first letter capitalized, or `null` when the body carries no error
     * — an empty `errors` array, no `json` envelope, or an unparseable body. Reddit reports
     * API-level failures (archived thing, rate limit, …) inside an otherwise HTTP-200 body, so
     * callers of endpoints sent with `api_type=json` must consult this even when
     * `response.isSuccessful()` is true.
     */
    @JvmStatic
    fun parseApiErrorMessage(responseBody: String?): String? {
        if (responseBody == null) {
            return null
        }
        try {
            val errors =
                JSONObject(responseBody)
                    .getJSONObject(JSONUtils.JSON_KEY)
                    .getJSONArray(JSONUtils.ERRORS_KEY)
            if (errors.length() == 0) {
                return null
            }
            val error = errors.getJSONArray(errors.length() - 1)
            if (error.length() == 0) {
                return null
            }
            return Utils.capitalizeFirstLetter(
                (if (error.length() >= 2) error.getString(1) else error.getString(0))
            )
        } catch (e: JSONException) {
            return null
        }
    }

    // Application-only (anonymous/userless) Reddit OAuth token management
    @JvmField
    val ANONYMOUS_TOKEN = AtomicReference<ApplicationOnlyToken>(ApplicationOnlyToken("", 0))

    class ApplicationOnlyToken {
        @JvmField val token: String
        private val expireAt: Long

        internal constructor(token: String, expireAt: Long) {
            this.token = token
            this.expireAt = expireAt
        }

        val isValid: Boolean
            get() = token.isNotEmpty() && expireAt > SystemClock.uptimeMillis()

        companion object {
            // Reddit application-only tokens are valid for expiresInSeconds (typically 3600s / 1
            // hour).
            // Expire a few minutes early to give a safety margin before the real expiry.
            @JvmStatic
            fun expireIn(token: String, expiresInSeconds: Long): ApplicationOnlyToken {
                val leewayMillis: Long = 5 * 60 * 1000
                val lifetimeMillis: Long = Math.max(0, expiresInSeconds * 1000 - leewayMillis)
                return ApplicationOnlyToken(token, SystemClock.uptimeMillis() + lifetimeMillis)
            }
        }
    }

    // RedGifs token management
    @JvmField val REDGIFS_TOKEN = AtomicReference<RedgifsAuthToken>(RedgifsAuthToken("", 0))

    class RedgifsAuthToken {
        @JvmField val token: String
        private val expireAt: Long

        internal constructor(token: String, expireAt: Long) {
            this.token = token
            this.expireAt = expireAt
        }

        val isValid: Boolean
            get() = token.isNotEmpty() && expireAt > SystemClock.uptimeMillis()

        companion object {
            @JvmStatic
            fun expireIn1day(token: String): RedgifsAuthToken {
                // 23 not 24 to give an hour leeway
                val expireTime: Long = 1000 * 60 * 60 * 23
                return RedgifsAuthToken(token, SystemClock.uptimeMillis() + expireTime)
            }
        }
    }
}
