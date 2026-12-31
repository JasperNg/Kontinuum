# Report a Kontinuum crash

Open **Settings → Crash Reports** to review saved reports. In [a Kontinuum bug report](https://github.com/JasperNg/Kontinuum/issues/new?template=bug_report.yml), include the version and package from **Settings → About**, your device and Android version, and the steps that triggered the crash.

Share only the relevant stack trace. Remove account names, tokens, cookies, API keys, Client IDs, private URLs and personal content. Review screenshots as well.

## Capture logs over USB

Install [Android SDK Platform Tools](https://developer.android.com/tools/releases/platform-tools), enable USB debugging and authorize your computer. Connect one device, open the app and run `adb devices` to confirm the connection.

Start logging **before** reproducing the issue. These examples use the debug package. For release or beta builds, replace it with `io.github.jasperng.kontinuum` or `io.github.jasperng.kontinuum.beta` respectively.

### Linux and macOS

```sh
app_pid=$(adb shell pidof -s io.github.jasperng.kontinuum.debug)
if [ -n "$app_pid" ]; then adb logcat --pid="$app_pid"; fi
```

### Windows PowerShell

```powershell
$appPid = adb shell pidof -s io.github.jasperng.kontinuum.debug
if ($appPid) { adb logcat --pid=$appPid }
```

If logging exits immediately, check the package and make sure the app is running. Stop with **Ctrl+C**. After an app restart, rerun the command to capture the new process.
