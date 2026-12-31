package ml.docilealligator.infinityforreddit.module

import okhttp3.EventListener
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory

class NetworkModuleTest {
    @Test
    fun titleSuggestionClientCarriesNoApiMonitorListener() {
        val marker = object : EventListener() {}
        val baseClient = OkHttpClient.Builder()
            .eventListenerFactory { marker }
            .build()
        val baseRetrofit = Retrofit.Builder()
            .baseUrl("https://www.reddit.com/")
            .client(baseClient)
            .addConverterFactory(ScalarsConverterFactory.create())
            .build()

        // Arbitrary URLs typed by a user must stay out of the API monitor's stats.
        val titleSuggestion = NetworkModule.provideTitleSuggestionRetrofit(baseRetrofit, baseClient)
        val client = titleSuggestion.callFactory() as OkHttpClient
        val request = Request.Builder().url("https://example.com/").build()
        val listener = client.eventListenerFactory.create(client.newCall(request))

        assertSame(EventListener.NONE, listener)
        assertEquals("http://localhost/", titleSuggestion.baseUrl().toString())
    }
}
