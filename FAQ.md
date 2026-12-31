# Kontinuum FAQ

## Why won't the APK install?

Check that the [APK matches your device](README.md#try-the-preview) (`arm64-v8a` for 64-bit ARM devices, `armeabi-v7a` for 32-bit ARM devices). If upgrading an earlier Kontinuum build signed with a different key, back up your settings first and uninstall the previous build before installing the new one. A [debug build](README.md#build-from-source) uses a separate package ID (`io.github.jasperng.kontinuum.debug`) from the release build (`io.github.jasperng.kontinuum`).

## Why can't I sign in?

Check your [API overrides and redirect URI](SETUP.md#common-errors). Try switching between WebView and external browser login. For a blank or unresponsive login page, check for Android System WebView and browser updates.

## Why is mature content missing?

Check **Settings → Content NSFW Filter** and the mature content and search preferences for the current Reddit account. The app can only display content Reddit makes available to it.
