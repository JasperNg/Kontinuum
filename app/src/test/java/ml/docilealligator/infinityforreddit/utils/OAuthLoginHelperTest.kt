package ml.docilealligator.infinityforreddit.utils

import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import ml.docilealligator.infinityforreddit.utils.OAuthLoginHelper.FailureType
import ml.docilealligator.infinityforreddit.utils.OAuthLoginHelper.RedirectAction
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import retrofit2.Response

/**
 * Pure (Context-free) tests for the parts of [OAuthLoginHelper] that don't parse JSON: HTTP
 * status classification, throwable classification, and the redirect decision. These run on plain
 * JUnit 5 with no Robolectric.
 *
 * The JSON-body classification deliberately lives in `OAuthLoginHelperJsonTest` (Robolectric)
 * instead — it must run against Android's `org.json`, which coerces JSON null differently from
 * a desktop org.json. Testing it here would exercise the wrong parser and miss real bugs.
 */
class OAuthLoginHelperTest {

    private fun error(code: Int): Response<String> =
        Response.error(code, "error body $code".toResponseBody())

    // ---- Non-2xx responses map to the right HTTP failure type, carrying the status code ----

    @Test
    fun http401IsUnauthorizedWithCode() {
        val result = OAuthLoginHelper.classifyTokenResponse(error(401))
        assertFalse(result.isSuccess())
        assertEquals(FailureType.UNAUTHORIZED, result.failureType)
        assertEquals(401, result.httpCode)
        assertNull(result.accessToken)
    }

    @Test
    fun http403IsUnauthorized() {
        val result = OAuthLoginHelper.classifyTokenResponse(error(403))
        assertEquals(FailureType.UNAUTHORIZED, result.failureType)
        assertEquals(403, result.httpCode)
    }

    @Test
    fun http429IsRateLimited() {
        val result = OAuthLoginHelper.classifyTokenResponse(error(429))
        assertEquals(FailureType.RATE_LIMITED, result.failureType)
        assertEquals(429, result.httpCode)
    }

    @Test
    fun http500IsServerError() {
        val result = OAuthLoginHelper.classifyTokenResponse(error(500))
        assertEquals(FailureType.SERVER_ERROR, result.failureType)
        assertEquals(500, result.httpCode)
    }

    @Test
    fun http503IsServerError() {
        assertEquals(FailureType.SERVER_ERROR, OAuthLoginHelper.classifyTokenResponse(error(503)).failureType)
    }

    @Test
    fun http400IsHttpOther() {
        val result = OAuthLoginHelper.classifyTokenResponse(error(400))
        assertEquals(FailureType.HTTP_OTHER, result.failureType)
        assertEquals(400, result.httpCode)
    }

    @Test
    fun http404IsHttpOther() {
        assertEquals(FailureType.HTTP_OTHER, OAuthLoginHelper.classifyTokenResponse(error(404)).failureType)
    }

    // ---- Empty bodies are detected before any JSON parsing, so they're safe to test purely ----

    @Test
    fun nullBodyIsEmptyResponse() {
        assertEquals(FailureType.EMPTY_RESPONSE,
            OAuthLoginHelper.classifyTokenResponse(Response.success<String>(null)).failureType)
    }

    @Test
    fun blankBodyIsEmptyResponse() {
        assertEquals(FailureType.EMPTY_RESPONSE,
            OAuthLoginHelper.classifyTokenResponse(Response.success("")).failureType)
    }

    // ---- onFailure throwables ----

    @Test
    fun ioExceptionIsNetworkFailure() {
        assertEquals(FailureType.NETWORK, OAuthLoginHelper.classifyThrowable(IOException("reset")).failureType)
    }

    @Test
    fun socketTimeoutIsNetworkFailure() {
        assertEquals(FailureType.NETWORK, OAuthLoginHelper.classifyThrowable(SocketTimeoutException()).failureType)
    }

    @Test
    fun unknownHostIsNetworkFailure() {
        assertEquals(FailureType.NETWORK, OAuthLoginHelper.classifyThrowable(UnknownHostException()).failureType)
    }

    @Test
    fun eofIsNetworkFailure() {
        assertEquals(FailureType.NETWORK, OAuthLoginHelper.classifyThrowable(EOFException()).failureType)
    }

    @Test
    fun nonIoThrowableIsUnknown() {
        assertEquals(FailureType.UNKNOWN, OAuthLoginHelper.classifyThrowable(IllegalStateException()).failureType)
    }

    @Test
    fun nullThrowableIsUnknown() {
        assertEquals(FailureType.UNKNOWN, OAuthLoginHelper.classifyThrowable(null).failureType)
    }

    // ---- Redirect decision ----

    @Test
    fun codeWithMatchingStateExchanges() {
        val result = OAuthLoginHelper.classifyRedirect("abc123", true, null)
        assertEquals(RedirectAction.EXCHANGE_CODE, result.action)
        assertEquals("abc123", result.authCode)
    }

    @Test
    fun codeWithWrongStateIsMismatch() {
        val result = OAuthLoginHelper.classifyRedirect("abc123", false, null)
        assertEquals(RedirectAction.STATE_MISMATCH, result.action)
        assertNull(result.authCode)
    }

    @Test
    fun emptyCodeIsTreatedAsAbsent() {
        val result = OAuthLoginHelper.classifyRedirect("", true, "access_denied")
        assertEquals(RedirectAction.ACCESS_DENIED, result.action)
    }

    @Test
    fun accessDeniedError() {
        val result = OAuthLoginHelper.classifyRedirect(null, false, "access_denied")
        assertEquals(RedirectAction.ACCESS_DENIED, result.action)
    }

    @Test
    fun otherErrorIsOauthError() {
        val result = OAuthLoginHelper.classifyRedirect(null, false, "invalid_request")
        assertEquals(RedirectAction.OAUTH_ERROR, result.action)
        assertEquals("invalid_request", result.errorValue)
    }

    @Test
    fun noCodeNoErrorIsNone() {
        assertEquals(RedirectAction.NONE, OAuthLoginHelper.classifyRedirect(null, false, null).action)
    }

    @Test
    fun codeTakesPrecedenceOverError() {
        val result = OAuthLoginHelper.classifyRedirect("abc123", true, "access_denied")
        assertEquals(RedirectAction.EXCHANGE_CODE, result.action)
        assertEquals("abc123", result.authCode)
    }

    @Test
    fun codeWithWrongStateIsMismatchEvenWithError() {
        val result = OAuthLoginHelper.classifyRedirect("abc123", false, "access_denied")
        assertEquals(RedirectAction.STATE_MISMATCH, result.action)
        assertNull(result.authCode)
    }

    // ---- State matching ----

    @Test
    fun sameStateMatches() {
        assertTrue(OAuthLoginHelper.stateMatches("Zm9vYmFy", "Zm9vYmFy"))
    }

    @Test
    fun differentStateDoesNotMatch() {
        assertFalse(OAuthLoginHelper.stateMatches("Zm9vYmFy", "23ro8xlxvzp4asqd"))
    }

    @Test
    fun missingStateDoesNotMatchNotCrash() {
        // The original WebView code did state.equals(STATE) and could NPE on a missing state.
        assertFalse(OAuthLoginHelper.stateMatches("Zm9vYmFy", null))
    }

    @Test
    fun nothingPendingMatchesNothing() {
        // No attempt in flight: a redirect must not get through by also leaving state out.
        assertFalse(OAuthLoginHelper.stateMatches(null, null))
        assertFalse(OAuthLoginHelper.stateMatches(null, "23ro8xlxvzp4asqd"))
    }

    @Test
    fun emptyPendingStateMatchesNothing() {
        assertFalse(OAuthLoginHelper.stateMatches("", ""))
    }

    // ---- Error-page detection (the WebView "{}" dead-end) ----

    @Test
    fun emptyJsonObjectLooksLikeErrorPage() {
        assertTrue(OAuthLoginHelper.looksLikeJsonErrorPage("{}"))
    }

    @Test
    fun jsonErrorBodyLooksLikeErrorPage() {
        assertTrue(OAuthLoginHelper.looksLikeJsonErrorPage("  {\"error\":\"invalid_grant\"}\n"))
    }

    @Test
    fun htmlPageIsNotErrorPage() {
        assertFalse(OAuthLoginHelper.looksLikeJsonErrorPage("Hey, user! would like to connect Accept Decline"))
    }

    @Test
    fun emptyOrNullIsNotErrorPage() {
        assertFalse(OAuthLoginHelper.looksLikeJsonErrorPage(""))
        assertFalse(OAuthLoginHelper.looksLikeJsonErrorPage("   "))
        assertFalse(OAuthLoginHelper.looksLikeJsonErrorPage(null))
    }

    @Test
    fun braceWithoutClosingIsNotErrorPage() {
        assertFalse(OAuthLoginHelper.looksLikeJsonErrorPage("{ this is just prose that opens a brace"))
    }
}
