package ml.docilealligator.infinityforreddit.thing

import android.os.Handler
import java.util.concurrent.CancellationException
import java.util.concurrent.Executor
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

internal fun Call<String>.enqueueResult(
    onFailure: (Throwable) -> Unit,
    onResponse: (Response<String>) -> Unit,
) {
    enqueue(object : Callback<String> {
        override fun onResponse(call: Call<String>, response: Response<String>) = onResponse(response)
        override fun onFailure(call: Call<String>, t: Throwable) = onFailure(t)
    })
}

internal fun Call<String>.enqueueSuccess(onFailure: () -> Unit, onSuccess: (String?) -> Unit) {
    enqueueResult({ onFailure() }) { response ->
        if (response.isSuccessful) onSuccess(response.body()) else onFailure()
    }
}

/** Run blocking work on the supplied worker and deliver exactly one result on the caller's handler. */
internal fun <T> Executor.deliver(
    handler: Handler, failure: (Exception) -> Unit, success: (T) -> Unit, work: () -> T,
) {
    execute {
        val result = try {
            work()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handler.post { failure(e) }
            return@execute
        }
        handler.post { success(result) }
    }
}
