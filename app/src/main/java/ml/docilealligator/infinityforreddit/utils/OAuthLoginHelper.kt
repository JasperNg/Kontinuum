package ml.docilealligator.infinityforreddit.utils

import android.content.Context
import android.content.SharedPreferences
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.Base64
import android.util.Log
import java.io.IOException
import java.security.SecureRandom
import ml.docilealligator.infinityforreddit.R
import org.json.JSONException
import org.json.JSONObject
import retrofit2.Response

/**
 * Shared, stateless error handling for the OAuth token-exchange step, used by both the WebView (
 * `LoginActivity`) and Custom Tab ( `LoginChromeCustomTabActivity`) login paths so the two stay in
 * lockstep.
 *
 * The branching logic lives in [classifyTokenResponse] / [classifyThrowable], which are
 * Context-free and unit-testable. [describeFailure] maps a classified result to a friendly,
 * localized message that includes a diagnostic code (HTTP status or Reddit error) when one is
 * available. Logs exclude response bodies because they may contain tokens.
 *
 * It also owns the one piece of login state: the random `state` of the attempt in flight
 * ([newPendingState] / [consumePendingState]), which every authorize URL carries and every redirect
 * is checked against.
 */
object OAuthLoginHelper {
    const val TAG = "OAuthLogin"

    /** Random bytes in a login attempt's `state`: 128 bits, 22 URL-safe characters. */
    private const val STATE_BYTES = 16
    private val SECURE_RANDOM = SecureRandom()

    /** The kind of failure that occurred during the token exchange. */
    enum class FailureType {
        /** Non-2xx with HTTP 401/403 — usually a bad/unknown API Client ID or bad Basic auth. */
        UNAUTHORIZED,
        /** Non-2xx with HTTP 429 — Reddit is rate-limiting login attempts. */
        RATE_LIMITED,
        /** Non-2xx with HTTP >= 500 — a Reddit server-side error. */
        SERVER_ERROR,
        /** Any other non-2xx response. */
        HTTP_OTHER,
        /** A 2xx response with a null or empty body. */
        EMPTY_RESPONSE,
        /** A 2xx response whose JSON carried an `"error"` field. */
        REDDIT_ERROR,
        /**
         * A 2xx response whose JSON parsed but lacked an access or refresh token (the #246 case).
         */
        MISSING_TOKENS,
        /** A 2xx response whose body was not valid JSON. */
        MALFORMED_JSON,
        /** The call itself failed with an [IOException] — typically no connectivity. */
        NETWORK,
        /** The call failed with a non-IO throwable. */
        UNKNOWN,
    }

    /**
     * Result of classifying a token exchange. Exactly one of (access+refresh token) or
     * [failureType] is populated; check [isSuccess].
     */
    class TokenResult {
        @JvmField val accessToken: String?
        @JvmField val refreshToken: String?
        @JvmField val failureType: FailureType?
        /** HTTP status for the HTTP_* failures, otherwise -1. */
        @JvmField val httpCode: Int
        /** The raw Reddit `error` value for [FailureType.REDDIT_ERROR], otherwise null. */
        @JvmField val redditError: String?

        private constructor(
            accessToken: String?,
            refreshToken: String?,
            failureType: FailureType?,
            httpCode: Int,
            redditError: String?,
        ) {
            this.accessToken = accessToken
            this.refreshToken = refreshToken
            this.failureType = failureType
            this.httpCode = httpCode
            this.redditError = redditError
        }

        fun isSuccess(): Boolean = failureType == null

        companion object {
            @JvmStatic
            fun success(accessToken: String, refreshToken: String): TokenResult =
                TokenResult(accessToken, refreshToken, null, -1, null)

            @JvmStatic
            fun failure(type: FailureType): TokenResult = TokenResult(null, null, type, -1, null)

            @JvmStatic
            fun httpFailure(type: FailureType, httpCode: Int): TokenResult =
                TokenResult(null, null, type, httpCode, null)

            @JvmStatic
            fun redditError(redditError: String): TokenResult =
                TokenResult(null, null, FailureType.REDDIT_ERROR, -1, redditError)
        }
    }

    /**
     * Classifies a token-endpoint response into either both tokens or a [FailureType]. Covers
     * non-2xx responses (with HTTP code), empty bodies, Reddit `{"error":...`} bodies, missing
     * tokens, and malformed JSON. Logs exclude response bodies because they may contain tokens.
     */
    @JvmStatic
    fun classifyTokenResponse(response: Response<String>): TokenResult {
        if (!response.isSuccessful) {
            val code = response.code()
            response.errorBody()?.close()
            Log.e(TAG, "Token exchange failed: HTTP " + code)
            val failure =
                when (code) {
                    401,
                    403 -> FailureType.UNAUTHORIZED
                    429 -> FailureType.RATE_LIMITED
                    in 500..Int.MAX_VALUE -> FailureType.SERVER_ERROR
                    else -> FailureType.HTTP_OTHER
                }
            return TokenResult.httpFailure(failure, code)
        }

        val body = response.body()
        if (body == null || body.isEmpty()) {
            Log.e(TAG, "Token exchange returned an empty body")
            return TokenResult.failure(FailureType.EMPTY_RESPONSE)
        }

        try {
            val responseJSON = JSONObject(body)

            // !isNull guards against an explicit JSON null error (e.g. {"error":null}), which
            // is not a real failure and should fall through to the token check below.
            if (responseJSON.has(APIUtils.ERROR_KEY) && !responseJSON.isNull(APIUtils.ERROR_KEY)) {
                val redditError = responseJSON.optString(APIUtils.ERROR_KEY)
                Log.e(TAG, "Token exchange returned an error field")
                return TokenResult.redditError(redditError)
            }

            val accessToken = responseJSON.optString(APIUtils.ACCESS_TOKEN_KEY)
            val refreshToken = responseJSON.optString(APIUtils.REFRESH_TOKEN_KEY)
            // isNull is essential: Android's org.json coerces a JSON null to the string "null"
            // (non-empty), so optString alone would accept {"access_token":null} as a valid token.
            if (
                responseJSON.isNull(APIUtils.ACCESS_TOKEN_KEY) ||
                    responseJSON.isNull(APIUtils.REFRESH_TOKEN_KEY) ||
                    accessToken.isEmpty() ||
                    refreshToken.isEmpty()
            ) {
                Log.e(TAG, "Token exchange response was missing tokens")
                return TokenResult.failure(FailureType.MISSING_TOKENS)
            }

            return TokenResult.success(accessToken, refreshToken)
        } catch (e: JSONException) {
            Log.e(TAG, "Failed to parse token exchange response")
            return TokenResult.failure(FailureType.MALFORMED_JSON)
        }
    }

    /**
     * Classifies an `onFailure` throwable from the token-exchange call. Network failures
     * (IOException) map to [FailureType.NETWORK]; anything else to {@link FailureType#UNKNOWN}.
     */
    @JvmStatic
    fun classifyThrowable(t: Throwable?): TokenResult {
        Log.e(TAG, "Token exchange call failed", t)
        if (t is IOException) {
            return TokenResult.failure(FailureType.NETWORK)
        }
        return TokenResult.failure(FailureType.UNKNOWN)
    }

    /**
     * Maps a failed [TokenResult] to a friendly, localized message that includes the HTTP status or
     * Reddit error code when available.
     */
    @JvmStatic
    fun describeFailure(context: Context, result: TokenResult): String {
        return when (result.failureType) {
            FailureType.UNAUTHORIZED ->
                context.getString(R.string.oauth_error_invalid_credentials, result.httpCode)
            FailureType.RATE_LIMITED -> context.getString(R.string.oauth_error_rate_limited)
            FailureType.SERVER_ERROR ->
                context.getString(R.string.oauth_error_server, result.httpCode)
            FailureType.HTTP_OTHER ->
                context.getString(R.string.oauth_error_http_generic, result.httpCode)
            FailureType.EMPTY_RESPONSE -> context.getString(R.string.oauth_error_empty_response)
            FailureType.REDDIT_ERROR ->
                context.getString(R.string.oauth_error_reddit_error, result.redditError)
            FailureType.MISSING_TOKENS -> context.getString(R.string.oauth_error_missing_tokens)
            FailureType.MALFORMED_JSON -> context.getString(R.string.parse_json_response_error)
            FailureType.NETWORK -> context.getString(R.string.oauth_error_network)
            FailureType.UNKNOWN,
            null -> context.getString(R.string.retrieve_token_error)
        }
    }

    /** What the OAuth redirect URI tells us to do. */
    enum class RedirectAction {
        /** A valid `code` with the pending attempt's `state` — proceed to the token exchange. */
        EXCHANGE_CODE,
        /**
         * A `code` arrived but its `state` was missing or not the pending attempt's — a forged
         * redirect (login CSRF), or one from an attempt that has since been replaced.
         */
        STATE_MISMATCH,
        /** `error=access_denied` — the user declined, or Reddit auto-denied. */
        ACCESS_DENIED,
        /** Some other `error=...` value. */
        OAUTH_ERROR,
        /** No `code` and no `error` — not a redirect we act on (keep loading). */
        NONE,
    }

    /** Result of [classifyRedirect]. */
    class RedirectResult {
        @JvmField val action: RedirectAction
        /** The auth code for [RedirectAction.EXCHANGE_CODE], otherwise null. */
        @JvmField val authCode: String?
        /** The raw error value for [RedirectAction.OAUTH_ERROR], otherwise null. */
        @JvmField val errorValue: String?

        internal constructor(action: RedirectAction, authCode: String?, errorValue: String?) {
            this.action = action
            this.authCode = authCode
            this.errorValue = errorValue
        }
    }

    /**
     * Starts a login attempt: makes a fresh, unguessable `state` for its authorize URL and
     * remembers it, so [consumePendingState] can tell the redirect this attempt causes from one
     * another app or a web page forges. The Custom Tab activity is exported for every supported
     * redirect URI, so with a fixed value anyone could hand the app an auth code for their own
     * account and switch it to that account (OAuth login CSRF). Kept in the internal preferences,
     * not in memory, because the process can die while the user is in the browser. A new attempt
     * replaces any earlier one.
     */
    @JvmStatic
    fun newPendingState(context: Context): String {
        val bytes = ByteArray(STATE_BYTES)
        SECURE_RANDOM.nextBytes(bytes)
        val state =
            Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        internalPreferences(context)
            .edit()
            .putString(SharedPreferencesUtils.OAUTH_PENDING_STATE, state)
            .apply()
        return state
    }

    /**
     * Whether a redirect's `state` is the one [newPendingState] handed out for the login attempt in
     * flight. A match ends that attempt — the state is cleared, so the same redirect cannot be
     * replayed — while a mismatch leaves it in place, so a forged redirect cannot cancel a real
     * login either.
     */
    @JvmStatic
    fun consumePendingState(context: Context, state: String?): Boolean {
        val preferences = internalPreferences(context)
        if (
            !stateMatches(
                preferences.getString(SharedPreferencesUtils.OAUTH_PENDING_STATE, null),
                state,
            )
        ) {
            return false
        }
        preferences.edit().remove(SharedPreferencesUtils.OAUTH_PENDING_STATE).apply()
        return true
    }

    /** Null-safe: no attempt in flight, or a redirect without a `state`, never matches. */
    @JvmStatic
    fun stateMatches(pendingState: String?, state: String?): Boolean =
        pendingState != null && !pendingState.isEmpty() && pendingState.equals(state)

    @JvmStatic
    private fun internalPreferences(context: Context): SharedPreferences =
        context.getSharedPreferences(
            SharedPreferencesUtils.INTERNAL_SHARED_PREFERENCES_FILE,
            Context.MODE_PRIVATE,
        )

    /**
     * Decides what to do with an OAuth redirect from its `code` and `error` query parameters and
     * whether its `state` passed [consumePendingState]. Context-/Uri-free so both login activities
     * can share it and it can be unit-tested directly. A present `code` takes precedence, and is
     * only exchanged when the state matched.
     */
    @JvmStatic
    fun classifyRedirect(code: String?, stateMatches: Boolean, error: String?): RedirectResult {
        if (code != null && !code.isEmpty()) {
            if (stateMatches) {
                return RedirectResult(RedirectAction.EXCHANGE_CODE, code, null)
            }
            return RedirectResult(RedirectAction.STATE_MISMATCH, null, null)
        }
        if ("access_denied".equals(error)) {
            return RedirectResult(RedirectAction.ACCESS_DENIED, null, null)
        }
        if (error != null && !error.isEmpty()) {
            return RedirectResult(RedirectAction.OAUTH_ERROR, null, error)
        }
        return RedirectResult(RedirectAction.NONE, null, null)
    }

    /**
     * Heuristic: does this WebView page text look like a bare JSON body (e.g. `{`} or
     * `{"error":...`}) rather than an HTML page? Reddit renders such a body in the WebView when the
     * OAuth flow dead-ends instead of redirecting to our scheme — typically a misconfigured API
     * Client ID or Redirect URI. A normal consent/login page's text does not start with '{'.
     */
    @JvmStatic
    fun looksLikeJsonErrorPage(pageText: String?): Boolean {
        if (pageText == null) {
            return false
        }
        val trimmed = pageText.trim()
        return trimmed.length >= 2 &&
            trimmed.length < 2000 &&
            trimmed[0] == '{' &&
            trimmed[trimmed.length - 1] == '}'
    }

    /**
     * Builds the API-Keys-style alert text: a "⚠" glyph enlarged 2x and tinted with {@code
     * accentColor}, two spaces, then `text`. Matches `APIKeysPreferenceFragment`'s restart-warning
     * banner so login alerts read consistently.
     */
    @JvmStatic
    fun warningText(accentColor: Int, text: CharSequence): CharSequence {
        val symbol = "⚠"
        val spanned = SpannableString(symbol + "  " + text)
        spanned.setSpan(RelativeSizeSpan(2f), 0, symbol.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        spanned.setSpan(
            ForegroundColorSpan(accentColor),
            0,
            symbol.length,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
        )
        return spanned
    }
}
