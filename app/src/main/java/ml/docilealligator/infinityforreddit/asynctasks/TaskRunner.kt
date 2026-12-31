package ml.docilealligator.infinityforreddit.asynctasks

import android.content.Context
import android.os.Handler
import android.util.Log
import java.util.concurrent.Executor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ml.docilealligator.infinityforreddit.utils.AppRestartHelper
import retrofit2.Response

/** Compatibility boundary for Java callers. New callers own their jobs via the suspend APIs. */
internal object TaskRunner {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun restartAfterRestore(context: Context) {
        scope.launch(Dispatchers.Main) {
            delay(2_000)
            AppRestartHelper.triggerAppRestart(context)
        }
    }

    fun <T> launch(
        executor: Executor? = null,
        handler: Handler? = null,
        work: suspend (CoroutineDispatcher) -> T,
        complete: (T) -> Unit,
    ) {
        val dispatcher = executor?.asCoroutineDispatcher() ?: Dispatchers.IO
        scope.launch(dispatcher) task@{
            val result = try {
                work(dispatcher)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("TaskRunner", "Background task failed", e)
                return@task
            }
            withContext(handler?.asCoroutineDispatcher() ?: Dispatchers.Main) { complete(result) }
        }
    }
}

internal inline fun <T> requestOrNull(request: () -> T?): T? = try {
    request()
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Log.w("TaskRunner", "Request failed", e)
    null
}

internal fun Response<String>.successBody(): String? = if (isSuccessful) body() else null

/** Compare case-insensitively without sorting or mutating the caller's list. */
internal inline fun <T> missingNames(previous: List<T>, current: List<T>, name: (T) -> String?): List<String> {
    val retained = current.mapNotNullTo(sortedSetOf(String.CASE_INSENSITIVE_ORDER)) { name(it) }
    return previous.mapNotNull { name(it)?.takeUnless(retained::contains) }
}
