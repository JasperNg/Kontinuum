# Kontinuum offline instrumented tests

Use the debug app on a disposable emulator. **The rule clears the target app's Room tables, SharedPreferences, saved resume state and Glide cache before and after each test.** It starts an in-process MockWebServer on a fresh loopback port. No host server, adb reverse, credentials or internet access are required to run the fixtures.

Add tests in `ml.docilealligator.infinityforreddit.e2e`, or import that package's helpers. Use a single rule per test process. Workers can author tests independently and run them in separate emulator instances. Run methods sequentially when sharing one installation.

## Kaspresso, Espresso and ActivityScenario

```kotlin
import androidx.test.core.app.ActivityScenario
import com.kaspersky.kaspresso.testcases.api.testcase.TestCase
import ml.docilealligator.infinityforreddit.activities.MainActivity
import ml.docilealligator.infinityforreddit.e2e.*
import org.junit.Rule
import org.junit.Test

class HomeTest : TestCase() {
    @get:Rule val e2e = E2eTestRule()

    @Test fun home() = run {
        step("Read the anonymous Home feed") {
            ActivityScenario.launch(MainActivity::class.java).use {
                e2e.assertTextDisplayed(RedditFixtures.ANONYMOUS_TITLE)
                e2e.server.assertRequestMade("GET", "/r/Kotlin/")
            }
        }
    }
}
```

The default setup calls `seedAnonymousSession()` with a local Kotlin subscription. Pass `E2eTestRule { seedAnonymousSession(subscribe = false) }` for empty Home. With ActivityScenario, seed and install overrides before launch. Close every scenario with `use`. The existing Pandina base class launches its own activity, so extend Kaspresso's `TestCase` directly.

## Compose and signed-in sessions

```kotlin
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import ml.docilealligator.infinityforreddit.activities.ModMailActivity
import ml.docilealligator.infinityforreddit.e2e.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain

class ModMailTest {
    private val e2e = E2eTestRule { seedSignedInAccount(withSampleData = true) }
    private val compose = createAndroidComposeRule<ModMailActivity>()
    @get:Rule val rules: RuleChain = RuleChain.outerRule(e2e).around(compose)

    @Test fun openMail() {
        compose.assertTextDisplayed("Question about the rules")
        compose.onNodeWithText("Question about the rules").performClick()
        e2e.waitUntil { e2e.server.recordedRequests().any { it.target.contains("/conversations/mail1") } }
    }
}
```

The outer rule runs its setup lambda before the inner rule launches. Use the same ordering with `ActivityScenarioRule`. A custom setup replaces the default anonymous setup. JUnit `@Before` runs after automatic launch.

- `seedSignedInAccount(username = "TestUser", accessToken = "fake_token", refreshToken = "fake_refresh", isMod = true, karma = 1234)` syncs the account row, preferences and fake profile. Pass `subscribe = false` to omit Kotlin or call `seedSubscription(username, "Android")` to add another community.
- `withSampleData = true` or `seedSampleData(username)` adds the tech multireddit, Sample filter, a reply draft, a read post and a recently visited subreddit. Use `db` and `app` in setup for other rows and preferences. All three built-in theme rows and their preferences are initialized.
- The rule suppresses the startup notification request and periodic notifications. Call `grantNotificationPermission()` before opening notification settings if needed. The OS grant persists. `dismissSystemDialogsIfPresent()` handles an already visible Android permission prompt.
- `e2e.waitUntil(timeoutMs = 10_000) { ... }` polls on the test thread and reports captured requests on timeout. Use Compose's own wait helpers for semantics. Keep Room and network work off the UI thread.

## Fixtures and request assertions

`e2e.server` is the running `FakeBackendServer`. Its `FakeRedditDispatcher` is available as `e2e.dispatcher`. To use the network layer alone, call `FakeBackendServer(FakeRedditDispatcher()).use { it.start() /* exercise an app client here */ }` outside the rule.

```kotlin
val e2e = E2eTestRule {
    seedSignedInAccount()
    dispatcher.on("GET", "/best", host = "oauth.reddit.com") {
        json(RedditFixtures.listing(RedditFixtures.post(title = "Unique title")))
    }
    dispatcher.overrideRoute { request ->
        if (request.url.queryParameter("q") == "unavailable") json("""{"error":503}""", 503)
        else null
    }
}
```

Overrides run newest first, before defaults, on server threads. Match the exact encoded path without the query in `on`. Return `null` in `overrideRoute` to fall through. Keep state in the test, using thread-safe counters for retries or pagination. Default writes return success fixtures. For a change that must survive a refresh, override the follow-up read too. `RedditFixtures` builds fresh org.json objects. Post IDs abc101 through abc108 cover text, link, image, gallery, video, crosspost, NSFW and spoiler.

```kotlin
e2e.waitUntil { e2e.server.recordedRequests().any { it.target.startsWith("/api/vote") } }
e2e.server.assertRequestMade("POST", "/api/vote")
val vote = e2e.server.recordedRequests().first { it.url.encodedPath == "/api/vote" }
check(vote.originalHost == "oauth.reddit.com")
check(vote.body?.utf8()?.contains("dir=1") == true)
```

The dispatcher accepts Reddit paths with and without `.json`. It serves themes on original host `127.0.0.1`, GitHub release metadata and a non-installable APK payload, image bytes and media metadata. Supply media bytes via an override for actual video playback. Unknown reads return a local JSON 404. Normal app OkHttp traffic retains the method, query and body. Headers identify the original scheme and host after anonymous OAuth rewriting. Unexpected redirect destinations are blocked before DNS. `assertOnlyLocalRequests()` checks the routing guard and recorded requests automatically after a successful test.

In-app WebView HTTP(S) requests receive a local HTML page and can be overridden using `X-E2E-WebView`. WebView provides no POST body. The harness omits browser credentials. External browsers, Custom Tabs and OS services run outside the app routing hook. Stub external intents in tests that leave the app.

## Build and smoke check

Use PowerShell at the repository root.

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:JAVA_HOME = "$env:USERPROFILE\.gradle\jdks\eclipse_adoptium-25-amd64-windows.2"
.\gradlew.bat :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:assembleDebug :app:assembleDebugAndroidTest
.\gradlew.bat :app:compileDebugUnitTestKotlin
```

On Pixel_10a_256GB, install the compatible debug split and test APK, then select `ml.docilealligator.infinityforreddit.e2e.E2eHarnessSmokeTest` with the existing KaspressoRunner. It exercises anonymous Home, signed-in Home with subscription sync, fixture parsing, Glide's derived client and a route override.
