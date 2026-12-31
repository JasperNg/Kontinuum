# Test Kontinuum

## Local checks

Follow the [build setup](README.md#build-from-source) first. Run JVM tests with `./gradlew :app:testDebugUnitTest`. For the full app check without a device, use `./gradlew :app:check -PskipDeviceTests=true`. This still checks the packaged subreddit lists and Roborazzi screenshots.

## Device tests

The instrumentation suite uses [Kaspresso](https://github.com/KasperskyLab/Kaspresso), Espresso and UI Automator. It was started by [manunia](https://github.com/manunia).

Use a dedicated test device with USB debugging authorized. The default device task uses Bash, adb and the ARM64 debug APK. It reinstalls the app with `adb install -r` to preserve the signed-in test account.

```sh
./gradlew :app:check
./gradlew :app:deviceTests
```

Both commands run `UserProfileTest`. Without a device they fail. To run a specific class after building the debug and test APKs, use the script directly.

```sh
scripts/run-device-tests.sh --serial emulator-5556 --class ru.otus.pandina.tests.SettingsTest
```

The script selects a device by `--serial`, then `ANDROID_SERIAL`, then `deviceSerial` in the local `local.properties` file, then the sole attached device.

Use `./gradlew :app:connectedDebugAndroidTest` deliberately. It targets all connected devices and can remove the existing debug installation and its data. Some tests require network access or a fresh anonymous install.

`APIKeysTest` uses a placeholder by default. To override it, set `REDDIT_CLIENT_ID` in the ignored root `test.properties` file to a 22-character test value different from the built-in ID. Keep real credentials out of test data and logs.

## Instrumentation tests
* APIKeysTest.kt
  - addRedditClientIdTest, tests the ability to enter a `client ID`
* LoginTest.kt
  - loginTest, tests that the `Email or username` field is available in the login screen
* MainTest.kt
  - popularPostFilterTest, tests post filters by toggling the `Text` and `Link` off
* SettingsTest.kt
  - setFontTest, tests setting a font
  - disableNotificationTest, tests the ability to disable notifications
  - setLightThemeTest, tests the ability to switch to the light theme
  - setDarkThemeTest, tests the ability to switch to the dark theme
* UserProfileTest.kt
  - otherUserProfileHeaderIsCompleteInPortrait, opens another user's profile and checks the whole
    header inflated, with the save ribbon shown
  - otherUserProfileHeaderIsCompleteInLandscape, the same in landscape, which inflates
    `layout-land/activity_view_user_detail.xml`
  - ownProfileHeaderIsCompleteInPortrait, opens the signed-in account's own profile, where the save
    ribbon is present but hidden
  - ownProfileHeaderIsCompleteInLandscape, the same in landscape

  These are the on-device half of the regression tests for upstream issue #369. Previously, a view added to `layout/` and not
  to `layout-land/` or `layout-sw600dp/` made `ViewUserDetailActivity.onCreate` throw on every
  tablet and every phone in landscape. They assert the views are *present*, not merely that nothing
  crashed, so null-guarding the crash away without restoring the feature still fails.
  `layout-sw600dp` is out of reach on a phone; that configuration is covered by the
  `userProfileHeader` Roborazzi goldens and by `LayoutVariantIdParityTest`.
