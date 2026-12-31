# Set up Kontinuum

## Use your own Reddit Client ID

Kontinuum uses built-in settings until you enable overrides. To supply your own, use a Reddit application you are authorized to use. You need its Client ID, matching redirect URI and user agent. These settings apply to all accounts on the device.

1. Open **Settings → API Keys** and turn on **Enable Overrides**.
2. Select **Reddit API Client ID**. Paste your 22-character ID or scan its QR code with the camera button, then tap **OK**.
3. Set **Redirect URI** to the exact value registered for your application. Set **User Agent** to identify your client. Empty fields fall back to the built-in values.
4. Press **Back** to restart Kontinuum and apply the changes.

To return to the built-in configuration, turn off **Enable Overrides** and press **Back**. The optional [GIPHY key](GIPHY.md) is independent of this switch.

## Common errors

- **The Client ID field is disabled.** Turn on **Enable Overrides** first.
- **OK stays disabled.** The app removes whitespace and expects exactly 22 characters. It rejects the built-in ID as a custom value.
- **Browsing works but sign-in fails.** Check the redirect URI against the registration, including its scheme and trailing slash. If the browser cannot hand the redirect back to the app, try WebView login.

For other problems, see the [FAQ](FAQ.md) or [collect a redacted log](DEBUGGING.md). Keep credentials, QR codes and screenshots of the API Keys screen out of public reports.
