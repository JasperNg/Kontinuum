package ml.docilealligator.infinityforreddit.e2e

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.Closeable
import java.io.IOException
import java.net.InetAddress
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicReference
import ml.docilealligator.infinityforreddit.module.NetworkModule
import mockwebserver3.MockWebServer
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.junit.Assert.assertTrue

/** Single-use server. The rule owns this for the full lifetime of each ActivityScenario. */
class FakeBackendServer(val dispatcher: FakeRedditDispatcher = FakeRedditDispatcher()) : Closeable {
    private val server = MockWebServer().also { it.dispatcher = dispatcher }
    private val blocked = ConcurrentLinkedQueue<URI>()
    private val routing = object : NetworkModule.TestRouting {
        override val anonymousToken = AtomicReference<String?>(null)

        // WebView supplies no request body. Never forward cookies or form data from a real profile.
        private val webClient by lazy {
            OkHttpClient.Builder().proxy(Proxy.NO_PROXY).followRedirects(false).addInterceptor(this).build()
        }

        override fun webResponse(request: WebResourceRequest): WebResourceResponse? {
            if (request.url.scheme !in setOf("http", "https")) return null
            try {
                val body = if (request.method in setOf("GET", "HEAD")) null else ByteArray(0).toRequestBody()
                val call = Request.Builder().url(request.url.toString()).method(request.method, body)
                    .header("X-E2E-WebView", "true").build()
                webClient.newCall(call).execute().use {
                    val mime = it.header("Content-Type")?.substringBefore(';') ?: "text/html"
                    // Android's WebResourceResponse cannot represent an HTTP redirect.
                    val code = if (it.code in 300..399) 502 else it.code
                    return WebResourceResponse(mime, "UTF-8", code, "Fixture", emptyMap(), it.body.bytes().inputStream())
                }
            } catch (_: IOException) {
                return WebResourceResponse("text/plain", "UTF-8", 502, "Offline", emptyMap(), null)
            }
        }

        // OkHttp follows redirects below application interceptors. Fail closed before DNS
        // (including on absolute redirect targets) and bypass device and preference proxies.
        override val proxySelector = object : ProxySelector() {
            override fun select(uri: URI): List<Proxy> {
                if (uri.scheme != "http" || uri.host != LOOPBACK || uri.port != server.port) {
                    blocked.add(uri)
                    throw IOException("Unexpected E2E connection to $uri")
                }
                return listOf(Proxy.NO_PROXY)
            }

            override fun connectFailed(uri: URI, address: SocketAddress, error: IOException) = Unit
        }

        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val url = request.url.newBuilder().scheme("http").host(LOOPBACK).port(server.port).build()
            val routed = request.newBuilder().url(url).removeHeader("Host")
                .header("X-Original-Host", request.url.host)
                .header("X-Original-Scheme", request.url.scheme)
                .build()
            return chain.proceed(routed).newBuilder().request(request).build()
        }
    }

    fun start() {
        synchronized(NetworkModule) {
            check(NetworkModule.testRouting == null) { "Use one E2E rule per instrumentation process" }
            server.start(InetAddress.getByName(LOOPBACK), 0)
            NetworkModule.testRouting = routing
        }
    }

    fun recordedRequests() = dispatcher.recordedRequests()

    fun assertRequestMade(method: String, pathContains: String) = dispatcher.assertRequestMade(method, pathContains)

    fun assertOnlyLocalRequests() {
        assertTrue("Blocked non-local connections: $blocked", blocked.isEmpty())
        for (request in recordedRequests()) {
            assertTrue("Unrouted request: $request", request.url.host == LOOPBACK && request.url.port == server.port &&
                request.headers["X-Original-Host"] != null && request.headers["X-Original-Scheme"] != null)
        }
    }

    override fun close() {
        try {
            server.close()
        } finally {
            synchronized(NetworkModule) {
                if (NetworkModule.testRouting === routing) NetworkModule.testRouting = null
            }
        }
    }

    private companion object {
        const val LOOPBACK = "127.0.0.1"
    }
}
