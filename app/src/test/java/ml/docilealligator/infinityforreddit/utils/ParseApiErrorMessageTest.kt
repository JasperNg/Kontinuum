package ml.docilealligator.infinityforreddit.utils

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pins [APIUtils.parseApiErrorMessage], the shared helper that lets `EditPostActivity`
 * and `EditCommentActivity` detect a Reddit `api_type=json` failure returned inside an
 * otherwise-HTTP-200 body. Robolectric supplies the real `org.json` — the stub would return
 * defaults and make every case look error-free, which is precisely the failure the helper exists to
 * catch. The envelope shapes below are the ones `/api/editusertext` returns with
 * `api_type=json`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class ParseApiErrorMessageTest {

    @Test
    fun errorEnvelopeReturnsCapitalizedMessage() {
        val body = """{"json":{"errors":[["ARCHIVED","that comment is archived","reason"]],"data":{}}}"""
        assertEquals("That comment is archived", APIUtils.parseApiErrorMessage(body))
    }

    @Test
    fun multipleErrorsReturnsTheLast() {
        val body = """{"json":{"errors":[["A","first message",null],["B","second message",null]]}}"""
        assertEquals("Second message", APIUtils.parseApiErrorMessage(body))
    }

    @Test
    fun errorWithOnlyACodeFallsBackToTheCode() {
        val body = """{"json":{"errors":[["RATELIMIT"]]}}"""
        assertEquals("RATELIMIT", APIUtils.parseApiErrorMessage(body))
    }

    @Test
    fun successEnvelopeWithEmptyErrorsIsNull() {
        val body = """{"json":{"errors":[],"data":{"things":[{"kind":"t1","data":{"id":"abc"}}]}}}"""
        assertNull(APIUtils.parseApiErrorMessage(body))
    }

    @Test
    fun rawThingWithoutJsonEnvelopeIsNull() {
        val body = """{"id":"abc","body":"edited text"}"""
        assertNull(APIUtils.parseApiErrorMessage(body))
    }

    @Test
    fun nullBodyIsNull() {
        assertNull(APIUtils.parseApiErrorMessage(null))
    }

    @Test
    fun malformedBodyIsNull() {
        assertNull(APIUtils.parseApiErrorMessage("not json at all"))
    }
}
