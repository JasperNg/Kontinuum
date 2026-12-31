package ml.docilealligator.infinityforreddit.e2e.settings

import android.app.Activity
import android.app.Instrumentation.ActivityResult
import android.content.Intent
import android.view.KeyEvent
import android.view.WindowManager
import androidx.appcompat.widget.Toolbar
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.preference.Preference
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBack
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.RootMatchers.isDialog
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.intent.IntentStubberRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import java.util.concurrent.CopyOnWriteArrayList
import ml.docilealligator.infinityforreddit.R
import ml.docilealligator.infinityforreddit.activities.ApiStatisticsActivity
import ml.docilealligator.infinityforreddit.activities.LockScreenActivity
import ml.docilealligator.infinityforreddit.activities.MainActivity
import ml.docilealligator.infinityforreddit.apimonitor.ApiCallClassifier
import ml.docilealligator.infinityforreddit.e2e.RedditFixtures
import ml.docilealligator.infinityforreddit.e2e.assertTextDisplayed
import ml.docilealligator.infinityforreddit.e2e.json
import ml.docilealligator.infinityforreddit.events.ChangeAppLockEvent
import ml.docilealligator.infinityforreddit.events.ToggleSecureModeEvent
import ml.docilealligator.infinityforreddit.network.ImageOkHttpClient
import ml.docilealligator.infinityforreddit.settings.*
import ml.docilealligator.infinityforreddit.utils.SharedPreferencesUtils as Keys
import okhttp3.Request
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.not
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class SecurityBackupAndDrawerSettingsE2eTest : SettingsE2eTest() {
    private val security get() = file(Keys.SECURITY_SHARED_PREFERENCES_FILE)
    private val device get() = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())

    private fun canAuthenticate() = BiometricManager.from(e2e.app)
        .canAuthenticate(BIOMETRIC_STRONG or DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS

    @Test fun securityVisibilityMatchesDeviceAuthenticatorAndUnsupportedLockExits() {
        val enrolled = canAuthenticate()
        settings {
            assertEquals(enrolled, main {
                (current() as MainPreferenceFragment).findPreference<Preference>("security")!!.isVisible
            })
            if (enrolled) pref("security")
        }
        if (!enrolled) {
            ActivityScenario.launch(LockScreenActivity::class.java).use {
                e2e.waitUntil { it.state == Lifecycle.State.DESTROYED }
            }
        }
    }

    // Android owns the credential. Only run credential entry on a pre-enrolled disposable PIN
    // emulator explicitly configured with -e e2eDevicePin. Never enroll or change a device lock.
    private fun testPin(): String {
        val pin = InstrumentationRegistry.getArguments().getString("e2eDevicePin").orEmpty()
        assumeTrue("Requires the disposable emulator PIN argument", pin.matches(Regex("[0-9]{4,16}")))
        assumeTrue("Requires Android device credential enrollment", canAuthenticate())
        return pin
    }

    private val pinEntry get() = By.clazz("android.widget.EditText").pkg("com.android.systemui")

    private fun waitForPin() {
        val usePin = By.text(Pattern.compile("(?i).*use pin.*")).pkg("com.android.systemui")
        e2e.waitUntil { device.hasObject(pinEntry) || device.hasObject(usePin) }
        device.findObject(usePin)?.click()
        assertTrue(device.wait(Until.hasObject(pinEntry), 5_000))
    }

    private fun submitPin(pin: String) {
        waitForPin()
        for (digit in pin) device.pressKeyCode(KeyEvent.KEYCODE_0 + digit.digitToInt())
        device.pressEnter()
    }

    @Test fun lockRejectsWrongPinAndOnlyFinishesAfterSuccessfulRetry() {
        val pin = testPin()
        security.edit().putBoolean(Keys.APP_LOCK, true).putString(Keys.APP_LOCK_TIMEOUT, "0").commit()
        ActivityScenario.launch(LockScreenActivity::class.java).use { scenario ->
            try {
                waitForPin()
                device.pressBack()
                e2e.waitUntil { main { resumed()?.hasWindowFocus() == true } }
                node(R.string.lock_screen_text)
                device.pressBack()
                node(R.string.unlock).performClick()
                val invalid = (if (pin.first() == '0') "1" else "0") + pin.drop(1)
                submitPin(invalid)
                val error = By.text(Pattern.compile("(?i).*(wrong|incorrect|invalid).*pin.*"))
                assertTrue(device.wait(Until.hasObject(error), 5_000))
                assertNotEquals(Lifecycle.State.DESTROYED, scenario.state)
                submitPin(pin)
                e2e.waitUntil { scenario.state == Lifecycle.State.DESTROYED }
            } finally {
                if (device.hasObject(pinEntry)) device.pressBack()
                security.edit().clear().commit()
            }
        }
    }

    @Test fun authenticatedSecurityTogglesDrawerProtectionSecureWindowsAndLockTimeout() {
        val pin = testPin()
        try {
            settings {
                open<SecurityPreferenceFragment>()
                submitPin(pin)
                e2e.waitUntil {
                    main {
                        val screen = current() as? SecurityPreferenceFragment
                        screen?.preferenceScreen != null && screen.listView.adapter != null &&
                            screen.requireActivity().hasWindowFocus()
                    }
                }
                val drawer = Keys.REQUIRE_AUTHENTICATION_TO_GO_TO_ACCOUNT_SECTION_IN_NAVIGATION_DRAWER
                toggle(drawer, security, drawer)
                toggle(Keys.SECURE_MODE, security, Keys.SECURE_MODE)
                assertTrue(main {
                    resumed()!!.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
                })
                toggle(Keys.APP_LOCK, security, Keys.APP_LOCK)
                pref(Keys.APP_LOCK_TIMEOUT).perform(click())
                val immediate = e2e.app.resources.getStringArray(R.array.settings_app_lock_timeout).first()
                onView(withText(immediate)).inRoot(isDialog()).perform(click())
                assertEquals("0", security.getString(Keys.APP_LOCK_TIMEOUT, null))
                toggle(Keys.APP_LOCK, security, Keys.APP_LOCK)
                toggle(Keys.SECURE_MODE, security, Keys.SECURE_MODE)
                toggle(drawer, security, drawer)
            }
        } finally {
            if (device.hasObject(pinEntry)) device.pressBack()
            security.edit().clear().commit()
            // The application caches event values independently from the files cleared by the rule.
            main {
                e2e.app.onToggleSecureModeEvent(ToggleSecureModeEvent(false))
                e2e.app.onChangeAppLockEvent(ChangeAppLockEvent(false, 600_000L))
            }
        }
    }

    @Test fun drawerSectionAndThemeToggleSurviveReopening() = settings {
        open<InterfacePreferenceFragment>()
        open<NavigationDrawerPreferenceFragment>()
        val drawer = file(Keys.NAVIGATION_DRAWER_SHARED_PREFERENCES_FILE)
        toggle("collapse_preferences_section", drawer)
        toggle("show_theme_toggle_in_navigation_drawer", drawer)
        back<InterfacePreferenceFragment>()
        open<NavigationDrawerPreferenceFragment>()
        for (key in listOf("collapse_preferences_section", "show_theme_toggle_in_navigation_drawer")) {
            pref(key)
            assertEquals(drawer.all[scoped(key)], main {
                (current() as NavigationDrawerPreferenceFragment)
                    .findPreference<androidx.preference.TwoStatePreference>(key)!!.isChecked
            })
        }
    }

    @Suppress("DEPRECATION")
    @Test fun backupValidatesPasswordAndBothDocumentPickersCanBeCancelled() = settings {
        open<BackupAndRestorePreferenceFragment>()
        // espresso-intents isn't on the androidTest classpath. Use the same AndroidX runner
        // interception point directly, including the outer chooser used by restore.
        val launched = CopyOnWriteArrayList<Intent>()
        val pickers = setOf(Intent.ACTION_CREATE_DOCUMENT, Intent.ACTION_OPEN_DOCUMENT,
            Intent.ACTION_OPEN_DOCUMENT_TREE, Intent.ACTION_GET_CONTENT, Intent.ACTION_CHOOSER)
        IntentStubberRegistry.load { intent ->
            if (intent.action !in pickers) null else {
                launched.add(Intent(intent))
                ActivityResult(Activity.RESULT_CANCELED, null)
            }
        }
        try {
            pref("backup_settings").perform(click())
            onView(withText(R.string.backup_password_dialog_title)).inRoot(isDialog()).check(matches(isDisplayed()))
            val password = onView(withHint(R.string.enter_backup_password)).inRoot(isDialog())
            val confirm = onView(withId(android.R.id.button1)).inRoot(isDialog())
            confirm.check(matches(not(isEnabled())))
            password.perform(replaceText(" 12345 "))
            confirm.check(matches(not(isEnabled())))
            password.perform(replaceText("a".repeat(33)))
            confirm.check(matches(not(isEnabled())))
            password.perform(replaceText("abcdef"), closeSoftKeyboard())
            onView(withText(R.string.show_password)).inRoot(isDialog()).perform(click()).check(matches(isChecked()))
            confirm.check(matches(isEnabled())).perform(click())
            assertEquals(Intent.ACTION_OPEN_DOCUMENT_TREE, launched.single().action)
            pref("restore_settings").perform(click())
            val chooser = launched.single { it.action == Intent.ACTION_CHOOSER }
            val content = requireNotNull(chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT))
            assertEquals(Intent.ACTION_GET_CONTENT, content.action)
            assertEquals("application/zip", content.type)
            pref("backup_settings")
            pref("restore_settings")
        } finally {
            IntentStubberRegistry.reset()
        }
    }

    @Test fun debugStatisticsIncludeSignedInHomeRequests() {
        ActivityScenario.launch(MainActivity::class.java).use {
            e2e.assertTextDisplayed(RedditFixtures.HOME_TITLE)
            e2e.server.assertRequestMade("GET", "/best")
            e2e.waitUntil {
                e2e.db.apiCallRecordDao().getWindowStats(0, 0, 0, 0).any {
                    it.section == ApiCallClassifier.SECTION_LISTINGS && it.endpoint == "/{sort}"
                }
            }
        }
        settings {
            open<DebugPreferenceFragment>()
            pref("api_statistics").perform(click())
            e2e.waitUntil { main { resumed() is ApiStatisticsActivity } }
            try {
                val id = R.id.recycler_view_api_statistics_activity
                val endpoint = allOf(withId(R.id.endpoint_item_api_statistics_row), withText("/{sort}"))
                // The screen orders sections by traffic volume, which varies with feed prefetch.
                e2e.waitUntil {
                    main {
                        val list = resumed()?.findViewById<RecyclerView>(id) ?: return@main false
                        val found = hasDescendant(allOf(endpoint, isDisplayed())).matches(list)
                        if (!found && list.canScrollVertically(1)) list.scrollBy(0, list.height / 2)
                        found
                    }
                }
                onView(endpoint).check(matches(isDisplayed()))
            } finally {
                pressBack()
            }
            awaitScreen<DebugPreferenceFragment>()
        }
    }

    // Dispatch through the activity's toolbar menu so Espresso needn't choose between
    // the activity window and AppCompat's separate overflow popup.
    private fun statisticsAction(id: Int, title: Int) {
        main {
            val menu = (resumed() as ApiStatisticsActivity)
                .findViewById<Toolbar>(R.id.toolbar_api_statistics_activity).menu
            val action = requireNotNull(menu.findItem(id))
            assertTrue(action.isVisible && action.isEnabled)
            assertEquals(label(title), action.title.toString())
            assertTrue(menu.performIdentifierAction(id, 0))
        }
    }

    @Test fun statisticsShowRecordedMediaCallsErrorsAndClearToEmpty() {
        val image = Request.Builder().url(RedditFixtures.IMAGE).build()
        val client = ImageOkHttpClient.get(e2e.app)
        client.newCall(image).execute().use { assertTrue(it.isSuccessful) }
        e2e.dispatcher.on("GET", "/kotlin.png", host = "i.redd.it") { json("{}", 503) }
        client.newCall(image).execute().use { assertEquals(503, it.code) }
        e2e.server.assertRequestMade("GET", "/kotlin.png")
        e2e.waitUntil {
            e2e.db.apiCallRecordDao().getWindowStats(0, 0, 0, 0)
                .any { it.endpoint == "i.redd.it" && it.count1w == 2 && it.errors1w == 1 }
        }
        ActivityScenario.launch(ApiStatisticsActivity::class.java).use {
            e2e.assertTextDisplayed(ApiCallClassifier.SECTION_MEDIA_IMAGE)
            onView(withId(R.id.endpoint_item_api_statistics_row)).check(matches(withText("i.redd.it")))
            val summary = e2e.app.getString(R.string.api_statistics_section_summary, 2) +
                e2e.app.getString(R.string.api_statistics_errors_suffix, 1)
            onView(withId(R.id.section_summary_item_api_statistics_header)).check(matches(withText(summary)))
            onView(withId(R.id.chart_item_api_statistics_row)).check(matches(isDisplayed()))
            onView(withId(R.id.checkbox_good_api_statistics_activity)).perform(click()).check(matches(not(isChecked())))
            statisticsAction(R.id.action_toggle_monitoring_api_statistics_activity,
                R.string.api_statistics_enable_monitoring)
            assertEquals(false, defaults.all[Keys.API_MONITORING_ENABLED])
            statisticsAction(R.id.action_clear_api_statistics_activity, R.string.api_statistics_clear)
            e2e.assertTextDisplayed(label(R.string.api_statistics_empty))
            assertTrue(e2e.db.apiCallRecordDao().getWindowStats(0, 0, 0, 0).isEmpty())
        }
    }
}
