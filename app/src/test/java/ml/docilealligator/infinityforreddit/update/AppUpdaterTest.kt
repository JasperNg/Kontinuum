package ml.docilealligator.infinityforreddit.update

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Looper
import android.provider.Settings
import androidx.appcompat.app.AlertDialog
import androidx.core.content.FileProvider
import androidx.preference.Preference
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.Infinity
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.module.AppComponent
import ml.docilealligator.infinityforreddit.module.DaggerAppComponent
import ml.docilealligator.infinityforreddit.module.NetworkModule
import ml.docilealligator.infinityforreddit.settings.AboutPreferenceFragment
import ml.docilealligator.infinityforreddit.shadows.ShadowContextImplWithDisplay
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import ml.docilealligator.infinityforreddit.viewmodels.awaitMainUntil
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser
import retrofit2.HttpException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class)
class AppUpdaterTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val prefs = context.getSharedPreferences("default", Context.MODE_PRIVATE)
    private val internal = context.getSharedPreferences("internal", Context.MODE_PRIVATE)
    private val requests = mutableListOf<String>()
    private val endpoint = "https://api.github.com/repos/JasperNg/Kontinuum/releases"
    private val downloadUrl = "https://github.com/JasperNg/Kontinuum/releases/download/99/app.apk"
    private val bytes = ByteArray(50000) { it.toByte() }
    private val asset = ApkAsset("app.apk", downloadUrl, bytes.size.toLong())
    private val updates = File(context.cacheDir, "updates")
    private var code = 200
    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        val url = request.url.toString()
        requests.add(url)
        val body = when (url) {
            endpoint -> """
                [
                  {"tag_name":"v100.0.0","prerelease":true,"html_url":"https://github.com/beta"},
                  {"tag_name":"v99.0.0","html_url":"https://github.com/stable","assets":[
                     {"name":"app.apk","size":50000,"browser_download_url":"$downloadUrl"}
                  ]},
                  {"tag_name":"v98.0.0","html_url":"https://github.com/older"}
                ]
            """.trimIndent().toResponseBody()
            downloadUrl -> bytes.toResponseBody()
            else -> error("Unexpected request $url")
        }
        Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("test")
            .body(body).build()
    }.build()
    private val github = NetworkModule.provideGitHubRetrofit(NetworkModule.provideBaseRetrofit(client))
    private val updater = AppUpdater(github, prefs, internal)

    @Test
    fun checksOncePerDayAcrossInstancesAndRecoversAfterClockRollback() {
        val day = TimeUnit.DAYS.toMillis(1)
        assertTrue(updater.claimAutoCheck(day))
        val recreated = AppUpdater(github, prefs, internal)
        assertFalse(recreated.claimAutoCheck(day * 2 - 1))
        assertTrue(recreated.claimAutoCheck(day * 2))
        assertTrue(recreated.claimAutoCheck(day))
    }

    @Test
    fun disabledChecksDoNotClaimTheIntervalOrPreventManualChecks() = runBlocking {
        prefs.edit().putBoolean(Keys.AUTO_CHECK_UPDATES, false).apply()
        assertNull(updater.check(true))
        assertTrue(requests.isEmpty())
        assertEquals("v99.0.0", updater.check(false)?.tag)
        assertFalse(internal.contains(Keys.LAST_AUTO_UPDATE_CHECK))
    }

    @Test
    fun skippedLatestDoesNotFallBackToOlderUpdateAndManualIgnoresSkip() = runBlocking {
        updater.skip("v99.0.0")
        assertNull(AppUpdater(github, prefs, internal).check(true))
        assertNull(updater.check(true))
        assertEquals("v99.0.0", updater.check(false)?.tag)
        assertEquals(listOf(endpoint, endpoint), requests)
    }

    @Test
    fun prereleaseSettingAndNewerTagOverrideSkippedStableVersion() = runBlocking {
        assertEquals(BuildConfig.APPLICATION_ID.endsWith(".beta"), updater.includePrereleases)
        updater.skip("v99.0.0")
        prefs.edit().putBoolean(Keys.INCLUDE_PRERELEASE_UPDATES, true).apply()
        assertEquals("v100.0.0", updater.check(true)?.tag)
        prefs.edit().putBoolean(Keys.INCLUDE_PRERELEASE_UPDATES, false).apply()
        assertEquals("v99.0.0", updater.check(false)?.tag)
    }

    @Test
    fun failedAutoCheckStillThrottles() = runBlocking {
        code = 403
        assertTrue(runCatching { updater.check(true) }.exceptionOrNull() is HttpException)
        assertNull(updater.check(true))
        assertEquals(listOf(endpoint), requests)
    }

    @Test
    fun sameClientHandlesApiAndApkAndReplacesOldFileWithProgress() = runBlocking {
        updates.mkdirs()
        val old = File(updates, "old.apk").apply { writeText("old") }
        val selected = requireNotNull(updater.check(false)?.apkFor(listOf("arm64-v8a")))
        val progress = mutableListOf<Int?>()
        val apk = updater.download(context.cacheDir, selected) { progress.add(it) }
        assertEquals(listOf(endpoint, downloadUrl), requests)
        assertEquals(updates, apk.parentFile)
        assertFalse(old.exists())
        assertArrayEquals(bytes, apk.readBytes())
        assertTrue(progress.size > 1)
        assertEquals(100, progress.last())
    }

    @Test
    fun partialDownloadsAndHttpErrorsNeverYieldInstallableFiles() = runBlocking {
        val oversized = asset.copy(size = asset.size + 1)
        assertTrue(runCatching { updater.download(context.cacheDir, oversized) {} }.exceptionOrNull() is IOException)
        code = 404
        assertTrue(runCatching { updater.download(context.cacheDir, asset) {} }.exceptionOrNull() is IOException)
        assertTrue(updates.listFiles().orEmpty().isEmpty())
    }

    @Test
    fun cancellationRemovesPartialApk() = runBlocking {
        val transfer = launch {
            updater.download(context.cacheDir, asset) { cancel() }
        }
        transfer.join()
        assertTrue(transfer.isCancelled)
        assertTrue(updates.listFiles().orEmpty().isEmpty())
    }

    @Test
    @Config(application = UpdateApplication::class, shadows = [ShadowContextImplWithDisplay::class])
    fun manualCheckDownloadsAndContinuesOnReturnFromPermissionSettings() {
        (context as UpdateApplication).stub = updater
        shadowOf(context.packageManager).setCanRequestPackageInstalls(false)
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        try {
            val activity = controller.get()
            shadowOf(Looper.getMainLooper()).idle()
            val about = AboutPreferenceFragment()
            activity.navigateToSettingsFragment(about, "About")
            awaitMainUntil { about.isResumed }
            val check = requireNotNull(about.findPreference<Preference>(Keys.CHECK_FOR_UPDATES))
            check.performClick()
            awaitStatus(check, R.string.update_available)
            awaitMainUntil { about.childFragmentManager.fragments.any { it is UpdateDialogFragment && it.isResumed } }
            val fragment = about.childFragmentManager.fragments.filterIsInstance<UpdateDialogFragment>().single()
            val dialog = fragment.requireDialog() as AlertDialog
            val button = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            assertEquals(context.getString(R.string.update_download_install), button.text)
            button.performClick()
            awaitMainUntil { button.text == context.getString(R.string.update_open_settings) }
            button.performClick()
            assertEquals(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, shadowOf(activity).nextStartedActivity.action)
            controller.pause()
            shadowOf(context.packageManager).setCanRequestPackageInstalls(true)
            withProvider {
                controller.resume()
                awaitMainUntil { !fragment.isAdded }
            }
            val install = shadowOf(activity).nextStartedActivity
            assertEquals(Intent.ACTION_VIEW, install.action)
            assertEquals("application/vnd.android.package-archive", install.type)
            assertEquals(listOf(endpoint, downloadUrl), requests)
        } finally {
            controller.close()
        }
    }

    @Test
    @Config(application = UpdateApplication::class, shadows = [ShadowContextImplWithDisplay::class])
    fun manualCheckRecoversFromErrorAndCanReopenSkippedReleaseInBrowser() {
        (context as UpdateApplication).stub = updater
        prefs.edit().putBoolean(Keys.INCLUDE_PRERELEASE_UPDATES, true).apply()
        val controller = Robolectric.buildActivity(SettingsActivity::class.java).setup()
        try {
            val activity = controller.get()
            shadowOf(Looper.getMainLooper()).idle()
            val about = AboutPreferenceFragment()
            activity.navigateToSettingsFragment(about, "About")
            awaitMainUntil { about.isResumed }
            val check = requireNotNull(about.findPreference<Preference>(Keys.CHECK_FOR_UPDATES))
            code = 503
            check.performClick()
            awaitStatus(check, R.string.update_check_failed)
            assertTrue(check.isEnabled)
            code = 200
            fun openOffer(): AlertDialog {
                check.performClick()
                awaitStatus(check, R.string.update_available)
                val fragments = about.childFragmentManager
                awaitMainUntil { fragments.fragments.any { it is UpdateDialogFragment && it.isResumed } }
                return fragments.fragments.filterIsInstance<UpdateDialogFragment>().single().requireDialog() as AlertDialog
            }
            openOffer().getButton(AlertDialog.BUTTON_NEUTRAL).performClick()
            awaitMainUntil { about.childFragmentManager.fragments.isEmpty() }
            assertEquals("v100.0.0", internal.getString(Keys.SKIPPED_UPDATE_TAG, null))
            val open = openOffer().getButton(AlertDialog.BUTTON_POSITIVE)
            assertEquals(context.getString(R.string.update_open_release), open.text)
            open.performClick()
            assertEquals("https://github.com/beta", shadowOf(activity).nextStartedActivity.dataString)
            assertEquals(listOf(endpoint, endpoint, endpoint), requests)
        } finally {
            controller.close()
        }
    }

    private fun awaitStatus(check: Preference, status: Int) {
        val expected = context.getString(status)
        try {
            awaitMainUntil { check.summary?.toString() == expected }
        } catch (timeout: AssertionError) {
            throw AssertionError("Expected $expected, saw ${check.summary} after $requests", timeout)
        }
    }

    @Test
    fun manifestProviderExposesOnlyTheUpdatesSubdirectoryOfCache() {
        val pm = context.packageManager
        @Suppress("DEPRECATION")
        val provider = requireNotNull(pm.resolveContentProvider(context.packageName + ".provider", PackageManager.GET_META_DATA))
        assertFalse(provider.exported)
        assertTrue(provider.grantUriPermissions)
        val roots = mutableListOf<Pair<String, String>>()
        requireNotNull(provider.loadXmlMetaData(pm, "android.support.FILE_PROVIDER_PATHS")).use { xml ->
            while (xml.next() != XmlPullParser.END_DOCUMENT) {
                if (xml.eventType == XmlPullParser.START_TAG && xml.name == "cache-path") {
                    roots += xml.getAttributeValue(null, "name") to xml.getAttributeValue(null, "path")
                }
            }
        }
        assertEquals(listOf("updates" to "updates/"), roots)
    }

    @Test
    fun installerRequiresPermissionAndOffersOnlyReadAccessToCacheFile() {
        shadowOf(context.packageManager).setCanRequestPackageInstalls(false)
        assertFalse(ApkInstaller.canInstall(context))
        val settings = ApkInstaller.settings(context)
        assertEquals(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, settings.action)
        assertEquals("package:" + context.packageName, settings.dataString)
        shadowOf(context.packageManager).setCanRequestPackageInstalls(true)
        assertTrue(ApkInstaller.canInstall(context))
        updates.mkdirs()
        val apk = File(updates, "test.apk").apply { writeBytes(bytes) }
        val install = withProvider { ApkInstaller.view(context, apk) }
        assertEquals(Intent.ACTION_VIEW, install.action)
        assertEquals("application/vnd.android.package-archive", install.type)
        assertEquals("content://" + context.packageName + ".provider/updates/test.apk", install.dataString)
        assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, install.flags)
    }

    // AndroidX checks root + '/' even on Windows, where Robolectric uses native backslashes.
    // Keep the real provider on Unix and verify the authority and file location on Windows.
    private fun <T> withProvider(block: () -> T): T {
        if (File.separatorChar == '/') return block()
        return Mockito.mockStatic(FileProvider::class.java) { call ->
            if (call.method.name != "getUriForFile") return@mockStatic call.callRealMethod()
            val authority = call.getArgument<String>(1)
            val file = call.getArgument<File>(2)
            assertEquals(context.packageName + ".provider", authority)
            assertEquals(updates.canonicalFile, file.canonicalFile.parentFile)
            assertTrue(file.isFile)
            Uri.parse("content://$authority/updates/" + file.name)
        }.use { block() }
    }

    /** Keep the real app graph, replacing only the update service with the intercepted client. */
    class UpdateApplication : Infinity() {
        lateinit var stub: AppUpdater
        private lateinit var graph: AppComponent

        override fun onCreate() {
            val real = DaggerAppComponent.factory().create(this)
            real.inject(this)
            graph = object : AppComponent by real {
                override fun appUpdater() = stub
            }
        }

        override fun getAppComponent() = graph
    }
}
