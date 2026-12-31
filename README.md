<p align="center">
  <img width="128" height="128" alt="Kontinuum" src="assets/logo/kontinuum.svg">
</p>

<h1 align="center">Kontinuum</h1>

<p align="center"><strong>Continuum but Kotlin.</strong></p>

Kontinuum is a Reddit client for Android, rewritten in pure Kotlin with Jetpack Compose. It builds on Continuum, a fork of [Infinity for Reddit](https://github.com/Docile-Alligator/Infinity-For-Reddit). Some screens still use Android Views and XML layouts.

**Limited public release.** This preview is for people willing to test everyday browsing, sign-in and account switching. Expect rough edges and changes between builds. If something goes wrong, [report it to Kontinuum](https://github.com/JasperNg/Kontinuum/issues/new?template=bug_report.yml) with the build you tested and steps to reproduce it.

## Try the preview

1. Check [Kontinuum releases](https://github.com/JasperNg/Kontinuum/releases) for available APKs and build-specific notes. If no APK is posted, you can build from source below.
2. Use Android 7.0 (API 24) or newer. Choose `arm64-v8a` for 64-bit ARM devices or `armeabi-v7a` for 32-bit ARM devices.
3. To use your own Reddit Client ID, open **Settings → API Keys** and follow the [setup guide](SETUP.md). You can change the ID, redirect URI and user agent without rebuilding.

Kontinuum uses its own Android application ID (`io.github.jasperng.kontinuum`, or `io.github.jasperng.kontinuum.debug` for debug builds), so it can be installed alongside other Reddit clients.

### Verification

You can verify release APKs with [AppVerifier](https://github.com/soupslurpr/AppVerifier):

```text
io.github.jasperng.kontinuum EB:23:15:8B:DF:C6:B9:3E:9F:CB:60:84:88:84:EC:6B:57:87:94:14:CC:BB:6B:83:92:A4:B5:5E:97:65:1B:24
```

See the [FAQ](FAQ.md) for sign-in and installation help, or [configure an optional GIPHY key](GIPHY.md).

## Build from source

Use JDK 25 for the Gradle daemon and install Android SDK Platform 37. Set `ANDROID_HOME` or configure `sdk.dir` in a local `local.properties` file.

The app packages two subreddit lists through symbolic links. Clone both repositories into the same parent directory on a filesystem that supports symlinks.

```sh
git clone https://github.com/cygnusx-1-org/subreddit-lists.git
git clone https://github.com/JasperNg/Kontinuum.git
cd Kontinuum
./gradlew :app:assembleDebug
```

On Windows, enable symbolic link creation and use `git clone -c core.symlinks=true` for Kontinuum. Check that the files under `app/src/main/assets/random_subreddits/` resolve to the actual lists, then run `.\gradlew.bat :app:assembleDebug` in PowerShell.

Debug builds use `io.github.jasperng.kontinuum.debug` and need no release signing credentials. Look in `app/build/outputs/apk/debug/` for the two ARM APKs (`kontinuum-arm64-v8a-*.apk` and `kontinuum-armeabi-v7a-*.apk`).

## Feedback and contributions

- [Search existing issues](https://github.com/JasperNg/Kontinuum/issues) or [suggest a feature](https://github.com/JasperNg/Kontinuum/issues/new?template=feature_request.md).
- For a crash, include the device, Android version and a short, redacted log excerpt. The [debugging guide](DEBUGGING.md) explains how to collect one.
- Open a [pull request](https://github.com/JasperNg/Kontinuum/pulls) against `main`. Describe what changed and how you tested it. See [Tests](TESTS.md) for local and device checks.

## License and history

Kontinuum continues the work of the Continuum and Infinity for Reddit contributors under the [GNU Affero General Public License v3.0](LICENSE) (AGPL-3.0). See [PRIVACY.md](PRIVACY.md) for privacy details and the [inherited changelog](CHANGELOG.md) for upstream release history.
