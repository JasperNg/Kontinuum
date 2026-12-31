package ml.docilealligator.infinityforreddit.utils

import android.app.Application
import android.content.Context
import java.io.IOException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import retrofit2.Response

/**
 * Robolectric tests that verify the user-facing messages — including the diagnostic HTTP/Reddit
 * codes — resolve from the real string resources. The classification branching itself is covered by
 * the pure `OAuthLoginHelperTest`.
 */
@RunWith(RobolectricTestRunner::class)
// Use the stock Application (not Infinity) — we only need a Context for getString, and the real
// Application's onCreate installs a global EventBus that throws when reused across test methods.
@Config(sdk = [33], application = Application::class)
class OAuthLoginHelperMessageTest {

    private val context: Context = RuntimeEnvironment.getApplication()

    private fun success(body: String): Response<String> = Response.success(body)

    private fun error(code: Int, body: String): Response<String> =
        Response.error(code, body.toResponseBody())

    private fun messageFor(response: Response<String>): String {
        val result = OAuthLoginHelper.classifyTokenResponse(response)
        return OAuthLoginHelper.describeFailure(context, result)
    }

    @Test
    fun unauthorizedMessageIncludesHttpCode() {
        val message = messageFor(error(401, "Unauthorized"))
        assertTrue(message, message.contains("Invalid API Client ID"))
        assertTrue(message, message.contains("401"))
    }

    @Test
    fun rateLimitedMessage() {
        assertTrue(messageFor(error(429, "slow down")).contains("rate-limiting"))
    }

    @Test
    fun serverErrorMessageIncludesHttpCode() {
        val message = messageFor(error(500, "boom"))
        assertTrue(message, message.contains("server error"))
        assertTrue(message, message.contains("500"))
    }

    @Test
    fun genericHttpMessageIncludesHttpCode() {
        val message = messageFor(error(418, "teapot"))
        assertTrue(message, message.contains("Could not retrieve login token"))
        assertTrue(message, message.contains("418"))
    }

    @Test
    fun emptyResponseMessage() {
        assertTrue(messageFor(success("")).contains("empty login response"))
    }

    @Test
    fun redditErrorMessageIncludesRawError() {
        assertTrue(messageFor(success("""{"error":"invalid_grant"}""")).contains("invalid_grant"))
    }

    @Test
    fun missingTokensMessage() {
        // The issue #246 / "{}" case now gets a correct, specific message.
        assertTrue(messageFor(success("{}")).contains("did not contain an access token"))
    }

    @Test
    fun malformedJsonMessage() {
        assertEquals("Error occurred when parsing the JSON response", messageFor(success("nope")))
    }

    @Test
    fun networkMessage() {
        val result = OAuthLoginHelper.classifyThrowable(IOException("reset"))
        assertTrue(OAuthLoginHelper.describeFailure(context, result).contains("Network error"))
    }

    @Test
    fun unknownThrowableMessage() {
        val result = OAuthLoginHelper.classifyThrowable(IllegalStateException())
        assertEquals("Error Retrieving the token", OAuthLoginHelper.describeFailure(context, result))
    }
}
