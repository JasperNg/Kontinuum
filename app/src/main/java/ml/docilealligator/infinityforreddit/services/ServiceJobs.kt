package ml.docilealligator.infinityforreddit.services

import android.app.job.JobParameters
import android.app.job.JobService
import androidx.core.app.NotificationManagerCompat
import java.util.concurrent.Executor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import okhttp3.Call
import okhttp3.Interceptor
import retrofit2.Retrofit

/** One service instance can run multiple jobs on an executor shared with the rest of the app. */
internal class ServiceJobs(private val service: JobService) {
    private class Work(val params: JobParameters, val notificationId: Int, val job: Job) {
        var call: Call? = null
    }

    private val scope = CoroutineScope(SupervisorJob())
    private val running = mutableMapOf<Int, Work>()

    fun execute(params: JobParameters, notificationId: Int, executor: Executor, work: () -> Unit) {
        val job = scope.launch(executor.asCoroutineDispatcher(), start = CoroutineStart.LAZY) {
            runInterruptible { work() }
        }
        // Register before dispatch, even if the executor runs the work immediately.
        stop(params)
        synchronized(running) { running[params.jobId] = Work(params, notificationId, job) }
        job.start()
    }

    // A thread interrupt alone cannot reliably wake a socket read. Keep the call until the
    // next request or job completion, since the body is streamed after intercept() returns.
    fun trackCall(params: JobParameters) = Interceptor { chain ->
        track(params, chain.call())
        chain.proceed(chain.request())
    }

    // Wrap injected clients without cancelling other jobs that share their dispatcher.
    fun tracked(params: JobParameters, retrofit: Retrofit): Retrofit {
        val factory = retrofit.callFactory()
        return retrofit.newBuilder().callFactory { request ->
            factory.newCall(request).also { track(params, it) }
        }.build()
    }

    private fun track(params: JobParameters, call: Call) {
        synchronized(running) {
            val work = running[params.jobId]
            if (work != null && work.params === params) {
                work.call = call
                return
            }
        }
        call.cancel()
    }

    fun active(params: JobParameters): Boolean =
        synchronized(running) { running[params.jobId]?.params === params }

    fun finish(params: JobParameters, removeNotification: Boolean = false) {
        val work = synchronized(running) {
            if (running[params.jobId]?.params !== params) return
            running.remove(params.jobId)
        } ?: return
        if (removeNotification) NotificationManagerCompat.from(service).cancel(work.notificationId)
        service.jobFinished(params, false)
    }

    fun stop(params: JobParameters) {
        // onStopJob can receive a different parcel for the same job id.
        val work = synchronized(running) { running.remove(params.jobId) } ?: return
        work.job.cancel()
        work.call?.cancel()
        NotificationManagerCompat.from(service).cancel(work.notificationId)
    }

    fun destroy() {
        val pending = synchronized(running) { running.values.map { it.params } }
        pending.forEach(::stop)
        scope.cancel()
    }
}
