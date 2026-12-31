package ml.docilealligator.infinityforreddit.e2e.accounts

import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Base64
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.*
import com.kaspersky.kaspresso.testcases.api.testcase.TestCase
import io.github.kakaocup.kakao.intent.KIntent
import java.io.File
import ml.docilealligator.infinityforreddit.BuildConfig
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.MainActivity
import ml.docilealligator.infinityforreddit.activities.SettingsActivity
import ml.docilealligator.infinityforreddit.e2e.*
import ml.docilealligator.infinityforreddit.update.UpdateViewModel
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import mockwebserver3.MockResponse
import okio.Buffer
import org.hamcrest.Matchers.allOf
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class InAppUpdateE2eTest : TestCase() {
    @get:Rule val e2e = E2eTestRule {
        seedAnonymousSession()
        app.mSharedPreferences.edit().putBoolean(Keys.AUTO_CHECK_UPDATES, true)
            .putBoolean(Keys.INCLUDE_PRERELEASE_UPDATES, false).commit()
    }

    private val internal get() = e2e.app.mInternalSharedPreferences
    private val abi = Build.SUPPORTED_ABIS.first()
    private val fixture = Base64.decode(APK_FIXTURE, Base64.DEFAULT)

    private fun releases(tag: String = STABLE, beta: Boolean = false, apk: Boolean = true) {
        val assets = JSONArray()
        if (apk) {
            for (arch in setOf("arm64-v8a", abi)) {
                val filename = "kontinuum-$arch-${tag.removePrefix("v")}.apk"
                val path = "/JasperNg/Kontinuum/releases/download/$tag/$filename"
                assets.put(JSONObject().put("name", filename).put("size", fixture.size)
                    .put("browser_download_url", "https://github.com$path"))
                e2e.dispatcher.on("GET", path, "github.com") {
                    MockResponse.Builder().setHeader("Content-Type", APK_TYPE)
                        .body(Buffer().write(fixture)).build()
                }
            }
        }
        val release = JSONObject().put("tag_name", tag).put("name", "Kontinuum $tag")
            .put("body", NOTES).put("draft", false).put("prerelease", beta)
            .put("html_url", "$TAG_URL/$tag").put("assets", assets)
        e2e.dispatcher.on("GET", RELEASES, "api.github.com") { json(JSONArray().put(release)) }
    }

    private fun requestCount() = e2e.server.recordedRequests().count {
        it.originalHost == "api.github.com" && it.method == "GET" && it.url.encodedPath == RELEASES
    }

    private fun about(test: () -> Unit) {
        ActivityScenario.launch(SettingsActivity::class.java).use {
            clickPreference(R.string.settings_about_master_title)
            test()
        }
    }

    private fun checkNow() {
        val before = requestCount()
        clickPreference(R.string.settings_check_for_updates)
        e2e.waitUntil { requestCount() > before }
    }

    private fun noOffer(summary: Int) {
        e2e.assertTextDisplayed(e2e.app.getString(summary))
        onView(withText(R.string.update_skip)).check(doesNotExist())
        onView(withText(R.string.update_available)).check(doesNotExist())
    }

    private fun offer(tag: String = STABLE, action: Int = R.string.update_download_install) {
        e2e.assertTextDisplayed(e2e.app.getString(R.string.update_skip))
        val versions = e2e.app.getString(R.string.update_versions, BuildConfig.VERSION_NAME, tag)
        onView(withText(R.string.update_available)).inRoot(isDialog()).check(matches(isDisplayed()))
        onView(withText("$versions\n\nKontinuum $tag\n\n$NOTES")).inRoot(isDialog()).check(matches(isDisplayed()))
        onView(withText(action)).inRoot(isDialog()).check(matches(isDisplayed()))
    }

    // Wait for the actual asynchronous check to finish before making a negative UI assertion.
    private fun silentStartup(status: Int) {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var model: UpdateViewModel
            scenario.onActivity { model = ViewModelProvider(it, UpdateViewModel.factory)[UpdateViewModel::class.java] }
            e2e.waitUntil { model.status.value == status }
            assertNull(model.release)
            onView(withText(R.string.update_skip)).check(doesNotExist())
            onView(withText(R.string.update_check_failed)).check(doesNotExist())
            e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
        }
    }

    @Test fun installedVersionIsUpToDate() = run {
        step("Check the installed version from Settings > About") {
            releases("v8.4.1.1")
            about { checkNow(); noOffer(R.string.update_up_to_date) }
        }
    }

    @Test fun skipSuppressesOnlyAutomaticOffers() = run {
        step("Review the changelog and skip the release") {
            releases()
            about {
                checkNow()
                offer()
                onView(withText(R.string.update_skip)).perform(click())
                assertEquals(STABLE, internal.getString(Keys.SKIPPED_UPDATE_TAG, null))
            }
        }
        step("Startup fetches the skipped tag silently, manual checks still offer it") {
            silentStartup(R.string.update_up_to_date)
            assertEquals(2, requestCount())
            about { checkNow(); offer() }
        }
    }

    @Test fun downloadMatchesSelectedAbiAndHandsOffToInstallerOrSettings() = run {
        step("Download the device split and intercept both OS handoffs") {
            releases()
            val install = KIntent { hasAction(Intent.ACTION_VIEW); hasType(APK_TYPE) }
            val settings = KIntent { hasAction(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES) }
            val dir = File(e2e.app.cacheDir, "updates")
            val previousFiles = dir.listFiles().orEmpty().toSet()
            withStubbedIntents(install, settings) { recorded ->
                try {
                    about {
                        checkNow()
                        offer()
                        onView(withText(R.string.update_download_install)).perform(click())
                        val path = "/JasperNg/Kontinuum/releases/download/$STABLE/kontinuum-$abi-99.0.0.apk"
                        e2e.waitUntil {
                            e2e.server.recordedRequests().any {
                                it.originalHost == "github.com" && it.method == "GET" && it.url.encodedPath == path
                            }
                        }
                        fun downloadedApk() = dir.listFiles().orEmpty().singleOrNull {
                            it.extension == "apk" && it !in previousFiles && it.length() == fixture.size.toLong()
                        }
                        e2e.waitUntil { downloadedApk() != null }
                        val cached = requireNotNull(downloadedApk())
                        assertArrayEquals(fixture, cached.readBytes())

                        if (Build.VERSION.SDK_INT >= 26 && !e2e.app.packageManager.canRequestPackageInstalls()) {
                            // The positive button is hidden during transfer and reused for Open Settings.
                            val action = onView(withId(android.R.id.button1)).inRoot(isDialog())
                            val ready = allOf(withText(R.string.update_open_settings), isDisplayed())
                            e2e.waitUntil {
                                var shown = false
                                action.check { view, error ->
                                    if (error != null) throw error
                                    shown = ready.matches(view)
                                }
                                shown
                            }
                            action.perform(click())
                            assertEquals("package:${e2e.app.packageName}", recorded.single {
                                it.action == Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES
                            }.dataString)
                        } else {
                            fun installerIntents() = recorded.filter { it.action == Intent.ACTION_VIEW && it.type == APK_TYPE }
                            e2e.waitUntil { installerIntents().isNotEmpty() }
                            val intent = installerIntents().single()
                            assertEquals("content", intent.data?.scheme)
                            assertEquals("${e2e.app.packageName}.provider", intent.data?.authority)
                            assertTrue(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
                        }
                    }
                } finally {
                    dir.listFiles().orEmpty().filter { it.extension == "apk" && it !in previousFiles }.forEach { it.delete() }
                }
            }
        }
    }

    @Test fun prereleaseRequiresOptIn() = run {
        step("Check the same beta before and after enabling pre-releases") {
            val beta = "v99.1.0-beta.1"
            releases(beta, beta = true)
            about {
                checkNow()
                noOffer(R.string.update_up_to_date)
                clickPreference(R.string.settings_include_prerelease_updates)
                assertTrue(e2e.app.mSharedPreferences.getBoolean(Keys.INCLUDE_PRERELEASE_UPDATES, false))
                checkNow()
                offer(beta)
            }
        }
    }

    @Test fun missingAssetOpensReleasePage() = run {
        step("Open the GitHub release when no APK is attached") {
            releases(apk = false)
            withStubbedIntents(browserIntent) { recorded ->
                about {
                    checkNow()
                    offer(action = R.string.update_open_release)
                    onView(withText(R.string.update_open_release)).perform(click())
                    assertEquals("$TAG_URL/$STABLE", recorded.single { it.action == Intent.ACTION_VIEW }.dataString)
                }
            }
        }
    }

    @Test fun startupRecordsCheckAndThrottlesSecondLaunch() = run {
        step("Dismiss the automatic offer and launch Main again within a day") {
            releases()
            val start = System.currentTimeMillis()
            ActivityScenario.launch(MainActivity::class.java).use {
                offer()
                onView(withText(R.string.update_later)).perform(click())
            }
            val last = internal.getLong(Keys.LAST_AUTO_UPDATE_CHECK, 0L)
            assertTrue(last in start..System.currentTimeMillis())
            silentStartup(R.string.update_up_to_date)
            assertEquals(last, internal.getLong(Keys.LAST_AUTO_UPDATE_CHECK, 0L))
            assertEquals(1, requestCount())
        }
    }

    @Test fun serverErrorShowsManualFeedbackButStartupIsSilent() = run {
        step("Fail both checks and retry from About") {
            e2e.dispatcher.on("GET", RELEASES, "api.github.com") { json(JSONObject(), 500) }
            silentStartup(R.string.update_check_failed)
            assertEquals(1, requestCount())
            about {
                checkNow()
                noOffer(R.string.update_check_failed)
                releases("v8.4.1.1")
                checkNow()
                noOffer(R.string.update_up_to_date)
            }
        }
    }

    private companion object {
        const val RELEASES = "/repos/JasperNg/Kontinuum/releases"
        const val TAG_URL = "https://github.com/JasperNg/Kontinuum/releases/tag"
        const val STABLE = "v99.0.0"
        const val NOTES = "Improved gallery navigation and offline reading."
        const val APK_TYPE = "application/vnd.android.package-archive"

        // Unsigned, code-free APK built with aapt2 link (SDK 36). The manifest declares
        // test.kontinuum.fixture v99.0.0, versionCode 99, minSdk 23, targetSdk 36, hasCode=false.
        const val APK_FIXTURE = """
            UEsDBAAAAAAIAAAAIQBOGXISyQEAAJAEAAATAAAAQW5kcm9pZE1hbmlmZXN0LnhtbJWUvU4bQRSFz9iAFzDGoIgQhZIiipSF
            NChQUEAXIZpI9MjEwYLdrNbrKCUlJUWegTJKmWehpuQRkOCb6wEvKyzBjI5m5ty/s3dGW1ekiwnJaUX/a9KiRuOotPf8Ovga
            +HPwF1yDG3ALWk76AM7AH3AJrkCLvNugoWMdqq9d/STHdyLmlKinVN84n+gALsfew55indWvJ8wormrZJ29ilrYK9rl+cCrG
            5F1Qh12iDOYU2/Ne717g9aAofaxf02dtsE5pkxnTs9j61sAjxTcnomcdnIXJmKecO+yLx8of6VPBzLSlNWYf+zHZE+teXMkU
            B51rlu+ENce3b+enFSPLkHLqmkdhujK4DnGH1jNp2TR5PV0ic2J2NLAeHI35+tfEjG5qCe+hipjq3lbYWxgwE7gup99wA/se
            r36At4/4BPxd+HHmIq2yNuVcs+bce7ACMpBPOtcHcm0U+jcu3TGmrfvcFfy/Eu9Hk/0bZiO8e/ML9ojn1Qlc3RQZ6lHgJkt+
            q4Gbsh4P/RrBPmfvdMi1A9eqxPr9fIlrB717Fb0LQW+tpNeV4t4GbqKSv17pyUMuX+NLhZ8JNVyphkb57JfxXL6ZMbzvsRtz
            J/dQSwMEAAAAAAAAAAAhAAtQNhMoAAAAKAAAAA4AAgByZXNvdXJjZXMuYXJzYwAAAgAMACgAAAAAAAAAAQAcABwAAAAAAAAA
            AAAAAAABAAAcAAAAAAAAAFBLAQIAAAAAAAAIAAAAIQBOGXISyQEAAJAEAAATAAAAAAAAAAAAAAAAAAAAAABBbmRyb2lkTWFu
            aWZlc3QueG1sUEsBAgAAAAAAAAAAAAAhAAtQNhMoAAAAKAAAAA4AAAAAAAAAAAAAAAAA+gEAAHJlc291cmNlcy5hcnNjUEsF
            BgAAAAACAAIAfQAAAFACAAAAAA==
        """
    }
}
