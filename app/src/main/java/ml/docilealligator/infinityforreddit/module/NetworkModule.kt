package ml.docilealligator.infinityforreddit.module

import android.content.Context
import android.content.SharedPreferences
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import dagger.Module
import dagger.Provides
import java.io.IOException
import java.net.Proxy
import java.net.ProxySelector
import java.net.SocketAddress
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Named
import javax.inject.Singleton
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.apimonitor.ApiCallTracker
import ml.docilealligator.infinityforreddit.apimonitor.ApiMonitorEventListener
import ml.docilealligator.infinityforreddit.apis.StreamableAPI
import ml.docilealligator.infinityforreddit.apis.StreamableAPIKt
import ml.docilealligator.infinityforreddit.database.RedditDataRoomDatabase
import ml.docilealligator.infinityforreddit.network.AccessTokenAuthenticator
import ml.docilealligator.infinityforreddit.network.AnonymousAccessTokenInterceptor
import ml.docilealligator.infinityforreddit.network.PreferenceProxySelector
import ml.docilealligator.infinityforreddit.network.RedgifsAccessTokenAuthenticator
import ml.docilealligator.infinityforreddit.network.ServerAccessTokenAuthenticator
import ml.docilealligator.infinityforreddit.network.SortTypeConverterFactory
import ml.docilealligator.infinityforreddit.utils.APIUtils
import okhttp3.ConnectionPool
import okhttp3.EventListener
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.adapter.guava.GuavaCallAdapterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory

@Module(includes = [AppModule::class])
object NetworkModule {
    private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

    // Infinity can construct singleton clients before a JUnit rule runs. Consult the hook
    // at call time, including on newBuilder() copies. Release clients have no extra interceptor.
    internal interface TestRouting : Interceptor {
        val proxySelector: ProxySelector
        val anonymousToken: AtomicReference<String?>
        fun webResponse(request: WebResourceRequest): WebResourceResponse?
    }

    @Volatile
    internal var testRouting: TestRouting? = null
        get() = if (BuildConfig.DEBUG) field else null

    internal fun clientBuilder(selector: ProxySelector? = null): OkHttpClient.Builder =
        OkHttpClient.Builder().apply {
            if (BuildConfig.DEBUG) {
                addInterceptor { chain -> testRouting?.intercept(chain) ?: chain.proceed(chain.request()) }
                val normal = selector ?: ProxySelector.getDefault()
                proxySelector(object : ProxySelector() {
                    override fun select(uri: URI) =
                        (testRouting?.proxySelector ?: normal)?.select(uri) ?: listOf(Proxy.NO_PROXY)

                    override fun connectFailed(uri: URI, address: SocketAddress, error: IOException) {
                        (testRouting?.proxySelector ?: normal)?.connectFailed(uri, address, error)
                    }
                })
            } else if (selector != null) {
                proxySelector(selector)
            }
        }

    @JvmStatic
    @Provides
    @Named("base")
    @Singleton
    fun provideBaseOkhttp(
        @Named("proxy") mProxySharedPreferences: SharedPreferences,
        apiCallTracker: ApiCallTracker,
    ): OkHttpClient {
        // The selector picks up preference changes for the lifetime of this client.
        val proxySelector = PreferenceProxySelector.get(mProxySharedPreferences)
        val client = clientBuilder(proxySelector)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .eventListenerFactory(ApiMonitorEventListener.Factory(apiCallTracker))
            .addInterceptor { chain ->
                val request = chain.request()
                val outgoing = if (request.header("User-Agent") == null) {
                    request.newBuilder().header("User-Agent", APIUtils.USER_AGENT).build()
                } else {
                    request
                }
                chain.proceed(outgoing)
            }
            .build()
        return proxySelector.track(client)
    }

    @JvmStatic
    @Provides
    @Named("base")
    @Singleton
    fun provideBaseRetrofit(@Named("base") okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(APIUtils.API_BASE_URI)
            .client(okHttpClient)
            .addConverterFactory(ScalarsConverterFactory.create())
            .addConverterFactory(SortTypeConverterFactory.create())
            .addCallAdapterFactory(GuavaCallAdapterFactory.create())
            .build()

    @JvmStatic
    @Provides
    @Named("github")
    @Singleton
    fun provideGitHubRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder()
            .baseUrl("https://api.github.com/")
            .build()

    @JvmStatic
    @Provides
    fun provideConnectionPool(@Named("proxy") proxySharedPreferences: SharedPreferences): ConnectionPool {
        // OkHttp's default pool: keep up to 5 idle connections alive for 5 minutes so requests
        // reuse warm TCP/TLS connections instead of paying a fresh DNS+TCP+TLS handshake every call.
        // The previous ConnectionPool(0, 1, NANOSECONDS) disabled keep-alive entirely as a 2020-era
        // workaround for stale-connection timeouts in okhttp3, which modern OkHttp (5.x) handles.
        // Tracked so a proxy change drops connections made through the old one.
        return PreferenceProxySelector.get(proxySharedPreferences).track(ConnectionPool())
    }

    @JvmStatic
    @Provides
    @Named("no_oauth")
    fun provideRetrofit(
        @Named("base") retrofit: Retrofit,
        @Named("anonymous") okHttpClient: OkHttpClient,
    ): Retrofit =
        retrofit.newBuilder()
            .client(okHttpClient)
            .build()

    @JvmStatic
    @Provides
    @Named("oauth")
    fun provideOAuthRetrofit(
        @Named("base") retrofit: Retrofit,
        @Named("default") okHttpClient: OkHttpClient,
    ): Retrofit =
        retrofit.newBuilder().baseUrl(APIUtils.OAUTH_API_BASE_URI).client(okHttpClient).build()

    @JvmStatic
    @Provides
    @Named("anonymous")
    @Singleton
    fun provideCookieOkHttpClient(
        context: Context,
        @Named("base") httpClient: OkHttpClient,
        @Named("base") retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        connectionPool: ConnectionPool,
    ): OkHttpClient =
        httpClient.newBuilder()
            .apply {
                val auth = AnonymousAccessTokenInterceptor(context, retrofit, redditDataRoomDatabase)
                // In debug, auth must see www.reddit.com before a test rewrites the destination.
                if (BuildConfig.DEBUG) interceptors().add(0, auth) else addInterceptor(auth)
            }
            .connectionPool(connectionPool)
            .build()

    @JvmStatic
    @Provides
    @Named("default")
    @Singleton
    fun provideOkHttpClient(
        context: Context,
        @Named("base") httpClient: OkHttpClient,
        @Named("base") retrofit: Retrofit,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        connectionPool: ConnectionPool,
    ): OkHttpClient {
        val authenticator = AccessTokenAuthenticator(
            APIUtils.getClientId(context), retrofit, redditDataRoomDatabase, currentAccountSharedPreferences,
        )
        return httpClient.newBuilder()
            .authenticator(authenticator)
            .connectionPool(connectionPool)
            .build()
    }

    @JvmStatic
    @Provides
    @Named("server")
    @Singleton
    fun provideServerOkHttpClient(
        @Named("base") httpClient: OkHttpClient,
        redditDataRoomDatabase: RedditDataRoomDatabase,
        @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
        connectionPool: ConnectionPool,
    ): OkHttpClient =
        httpClient.newBuilder()
            .authenticator(ServerAccessTokenAuthenticator(redditDataRoomDatabase, currentAccountSharedPreferences))
            .connectionPool(connectionPool)
            .build()

    @JvmStatic
    @Provides
    @Named("media3")
    @Singleton
    fun provideMedia3OkHttpClient(
        @Named("base") httpClient: OkHttpClient,
        connectionPool: ConnectionPool,
    ): OkHttpClient {
        return httpClient.newBuilder()
            .connectionPool(connectionPool)
            .followRedirects(false)
            .addInterceptor { chain ->
                var request = chain.request()
                var response = chain.proceed(request)
                var redirectCount = 0
                while (response.code in REDIRECT_CODES && redirectCount < 5) {
                    val location = response.header("Location") ?: break
                    val newUrl = response.request.url.resolve(location) ?: break
                    request = request.newBuilder().url(newUrl).build()
                    response.close()
                    response = chain.proceed(request)
                    redirectCount++
                }
                response
            }
            .build()
    }

    @JvmStatic
    @Provides
    @Named("oauth_without_authenticator")
    @Singleton
    fun provideOauthWithoutAuthenticatorRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder().baseUrl(APIUtils.OAUTH_API_BASE_URI).build()

    @JvmStatic
    @Provides
    @Named("short_clip")
    @Singleton
    fun provideShortClipOkHttpClient(@Named("base") httpClient: OkHttpClient): OkHttpClient {
        // The short-clip resolver reads pages and probes MP4s on five third-party clip hosts. Same
        // reasoning as provideTitleSuggestionRetrofit below: the bare base client keeps Reddit
        // credentials off hosts that have no business seeing them, and detaching the event listener
        // keeps their traffic out of the API monitor's stats.
        return httpClient.newBuilder()
            .eventListenerFactory { EventListener.NONE }
            .build()
    }

    @JvmStatic
    @Provides
    @Named("image_host")
    @Singleton
    fun provideImageHostOkHttpClient(@Named("base") httpClient: OkHttpClient): OkHttpClient {
        // The image-host resolver scrapes imgchest and imgbb landing pages for the CDN links behind
        // them. Same reasoning as provideShortClipOkHttpClient above: the bare base client keeps
        // Reddit credentials off hosts that have no business seeing them, and detaching the event
        // listener keeps their traffic out of the API monitor's stats. Separate from the short-clip
        // client so that neither feature's timeouts or interceptors can drift into the other's.
        return httpClient.newBuilder()
            .eventListenerFactory { EventListener.NONE }
            .build()
    }

    @JvmStatic
    @Provides
    @Named("title_suggestion")
    @Singleton
    fun provideTitleSuggestionRetrofit(
        @Named("base") retrofit: Retrofit,
        @Named("base") httpClient: OkHttpClient,
    ): Retrofit {
        // Title suggestion fetches whatever URL the user typed into the link field. The bare base
        // client keeps Reddit credentials off those third-party hosts, and detaching the event
        // listener keeps them out of the API monitor's stats. The localhost base URL is never
        // resolved against — every @Url is absolute — but it stops a hypothetical relative one
        // from silently resolving against a Reddit host.
        return retrofit.newBuilder()
            .baseUrl("http://localhost/")
            .client(httpClient.newBuilder()
                    .eventListenerFactory { EventListener.NONE }
                    .build())
            .build()
    }

    @JvmStatic
    @Provides
    @Named("upload_media")
    @Singleton
    fun provideUploadMediaRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder().baseUrl(APIUtils.API_UPLOAD_MEDIA_URI).build()

    @JvmStatic
    @Provides
    @Named("upload_video")
    @Singleton
    fun provideUploadVideoRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder().baseUrl(APIUtils.API_UPLOAD_VIDEO_URI).build()

    @JvmStatic
    @Provides
    @Named("download_media")
    @Singleton
    fun provideDownloadRedditVideoRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder().baseUrl("http://localhost/").build()

    @JvmStatic
    @Provides
    @Named("RedgifsAccessTokenAuthenticator")
    fun redgifsAccessTokenAuthenticator(
        @Named("current_account") currentAccountSharedPreferences: SharedPreferences,
    ): Interceptor =
        RedgifsAccessTokenAuthenticator(currentAccountSharedPreferences)

    @JvmStatic
    @Provides
    @Named("redgifs")
    @Singleton
    fun provideRedgifsRetrofit(
        @Named("RedgifsAccessTokenAuthenticator") accessTokenAuthenticator: Interceptor,
        @Named("base") httpClient: OkHttpClient,
        @Named("base") retrofit: Retrofit,
        connectionPool: ConnectionPool,
    ): Retrofit {
        val client = httpClient.newBuilder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder().header("User-Agent", APIUtils.USER_AGENT).build()
                chain.proceed(request)
            }
            .addInterceptor(accessTokenAuthenticator)
            .connectionPool(connectionPool)
            .build()

        return retrofit.newBuilder()
            .baseUrl(APIUtils.REDGIFS_API_BASE_URI)
            .client(client)
            .build()
    }

    @JvmStatic
    @Provides
    @Named("imgur")
    @Singleton
    fun provideImgurRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder().baseUrl(APIUtils.IMGUR_API_BASE_URI).build()

    @JvmStatic
    @Provides
    @Named("vReddIt")
    @Singleton
    fun provideVReddItRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder().baseUrl("http://localhost/").build()

    @JvmStatic
    @Provides
    @Named("streamable")
    @Singleton
    fun provideStreamableRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder().baseUrl(APIUtils.STREAMABLE_API_BASE_URI).build()

    @JvmStatic
    @Provides
    @Named("arctic_shift")
    @Singleton
    fun provideArcticShiftRetrofit(@Named("base") retrofit: Retrofit): Retrofit =
        retrofit.newBuilder().baseUrl(APIUtils.ARCTIC_SHIFT_API_BASE_URI).build()

    @JvmStatic
    @Provides
    @Named("online_custom_themes")
    @Singleton
    fun provideOnlineCustomThemesRetrofit(
        @Named("base") retrofit: Retrofit,
        @Named("server") httpClient: OkHttpClient,
    ): Retrofit =
        retrofit.newBuilder().baseUrl(APIUtils.SERVER_API_BASE_URI).client(httpClient).build()

    @JvmStatic
    @Provides
    @Singleton
    fun provideStreamableApi(@Named("streamable") streamableRetrofit: Retrofit): StreamableAPI =
        streamableRetrofit.create(StreamableAPI::class.java)

    @JvmStatic
    @Provides
    @Singleton
    fun provideStreamableApiKt(@Named("streamable") streamableRetrofit: Retrofit): StreamableAPIKt =
        streamableRetrofit.create(StreamableAPIKt::class.java)
}
