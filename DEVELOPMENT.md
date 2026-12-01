# Onechat Android Development

Open this directory in Android Studio. Use JDK 21 and install Android SDK Platform 36.

```sh
./gradlew testDebugUnitTest assembleDebug
```

The debug app uses package `com.onechat.app.debug`. Its default API and WebSocket hosts point to port 8000 on the emulator host via `10.0.2.2`. For a USB-connected device, run `adb reverse tcp:8000 tcp:8000` and build with these overrides.

```sh
./gradlew assembleDebug \
  -PonechatDebugApiBaseUrl=http://localhost:8000 \
  -PonechatDebugWsBaseUrl=ws://localhost:8000
```

Set `onechatApiBaseUrl` and `onechatWsBaseUrl` to the HTTPS and WSS backend origins for release builds. These values are embedded in the APK. The WebSocket route is `/api/ws`. Confirm release signing and the version code against the distributed app before packaging an upgrade.

The website APK at `../frontend/public/onechat.apk` has version code 1 and an Android Debug signing certificate. Version code 2 is the scaffold baseline. Confirm that this APK matches user installs. An upgrade needs the same signing identity. A new signing identity requires a separate distribution or reinstall plan.

## Install a GitHub preview on a phone

Every update to `main` runs **Build Android preview** and publishes its APK as a GitHub release after the build succeeds. GitHub's workflow build number identifies the preview version. Manual builds remain available for branch testing.

[Download the latest Android preview](https://github.com/Adii9669/onechat/releases/latest/download/Onechat-Preview.apk). Run **Build Android preview** in GitHub Actions to publish a new APK. Leave **Show this APK under GitHub Latest release** on for the direct download link, or turn it off to publish a separate prerelease. The APK is a debug preview connected to the live Go API and installs as `com.onechat.app.debug`. Enable the group invites option only when the live API supports it.

GitHub builds use one reusable preview signing key so updates retain the local session and cache. Before the first signed preview, configure the repository Actions secrets `ONECHAT_PREVIEW_KEYSTORE_BASE64` (base64-encoded PKCS#12 keystore with alias `onechat-preview`) and `ONECHAT_PREVIEW_KEYSTORE_PASSWORD`. Keep a private backup and use the same key for every preview. If the installed preview was signed with a temporary runner key, switching to the reusable key requires a one-time reinstall, which clears local session and cache.

Use the existing preview keystore if one was already issued. Run the `keytool` command only for the first signing key. From a trusted terminal with JDK 21 and an authenticated GitHub CLI, upload the keystore and enter its password when prompted. Then rerun the failed workflow job.

```sh
keytool -genkeypair -keystore "$HOME/onechat-preview.p12" -storetype PKCS12 \
  -alias onechat-preview -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 "$HOME/onechat-preview.p12" |
  gh secret set ONECHAT_PREVIEW_KEYSTORE_BASE64 --repo Adii9669/onechat
gh secret set ONECHAT_PREVIEW_KEYSTORE_PASSWORD --repo Adii9669/onechat
```

## Test auth on a phone

With a development backend listening on port 8000, run the USB reverse and debug build commands above. Then install the new APK and launch it.

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.onechat.app.debug/com.onechat.app.MainActivity
```

Use a development account to sign up or sign in. Force-stop and reopen the app to check session restoration. Sign out and reopen again to check that the login form returns. With the updated backend, sign in to web and Android with the same development account, then sign out on Android and verify that web still refreshes and can load chats.

## Test the signed-in screens

After signing in with a development account, verify that Chats lists the account’s channels and friends. Open an existing conversation, refresh the history, and load older messages if available. Create a channel from Channels and confirm that it appears immediately. In Friends, open Add friends to search by username, send requests and view incoming or outgoing requests. Plans lists existing plans. Sign out through Account.

## Test text messages

Restart or rebuild the development backend from the current Go source before testing. For versioned edits and quoted replies, run `FEATURE_MESSAGE_ACTIONS=true go run .` from `backend` and build Android with `-PonechatMessageActions=true`. The existing backend executables may predate these routes. The composer uses the new `POST /api/messages` route. Rebuild and reinstall the Android app with the USB commands above, then send a message to a second test account from a DM or channel. Verify that the bubble appears and that the web account receives it. Reply from the web account and confirm that Android shows the reply without Refresh. Background Android, send another reply, then reopen the same thread to check reconnect and history catch-up. Long-press a bubble to test Copy or deletion. When testing with custom build properties, use the same API and WebSocket origin, with the corresponding HTTP/WS or HTTPS/WSS schemes.

## Test attachments

The development backend needs configured object storage for file operations. Open a DM or channel, tap **Attach**, select a file, optionally enter a caption, and tap **Send**. Check progress and confirm the attachment appears on Android and web. Use **Preview** for a supported image or **Save** to choose a destination on Android. The limit is 50 MB. In a local HTTP setup, the object storage URL returned by the backend must be reachable from the phone and use the same hostname as the configured API. HTTPS object storage URLs are also supported.

## Test typing and receipts

Use two test accounts. Open the same channel on both clients, type in one Android composer, and watch the other Android client for the typing indicator. Check that it clears after a pause or thread switch. For receipts, send a DM to an Android client and open that conversation on the recipient device. The sender should see Read when the recipient sees the bubble. Reopen the sender’s DM and confirm the read state persists. Use a recipient Android build for this check because the existing web UI does not actively report reads.

## Test plans and polls

Open a DM or channel and tap **Create plan**. Enter details and local times, review the participants and save. The plan card should appear in the chat timeline, and plans you created should appear on the **Plans** calendar. Open the card with another account to RSVP and vote. As the creator, test editing, status changes, poll creation and deletion. Keep one client open while changing the plan on the other to check that details refresh. Reopen after changing the device timezone to verify that the same scheduled instant displays in local time.

## Test conversation details and Jam

Use **Details** in a conversation to inspect plans, files, links and media from loaded history. As a channel owner or admin, test rename, directly adding members, and member removal. As owner, promote a member to admin and verify the change with a separate account. Use the updated Go backend to test the repaired role route.

After Jam returns to the Android UI in Phase 9, open **Jam** and try Radio and Audius, add a track to the queue, and test the mini-player. Check background playback and lock-screen controls. Return to a conversation while something is playing and tap **Share Jam**. Open the card on another client and select **Tune in**. The first build with Jam requires Gradle to download the Media3 modules.

## Test offline history

Sign in while the development backend is reachable, open Chats, and open a conversation so it has recent history. Disconnect the phone from the backend, force-stop and reopen Onechat, and check that the **Offline** banner and saved conversation are visible. Reconnect and refresh to verify that recent events reconcile. Sign out, then try with a different account. The second account should never see the first account's cached conversations.

## Test notifications in development

1. In the authorized Firebase project, register the Android package `com.onechat.app.debug` and put its Android client configuration at `app/src/debug/google-services.json`. The release package `com.onechat.app` requires its own client configuration at `app/src/release/google-services.json` when release push is enabled.
2. Apply the additive push-device migration to the **development database** through the existing `go run . migrate` entry point in `backend`. It also starts the API after migrating. Use the existing development database configuration.
3. To enable FCM sending, start the development Go backend with `FCM_PROJECT_ID` and `GOOGLE_APPLICATION_CREDENTIALS` pointing to an approved Firebase service-account JSON file outside the repository. The service account needs permission to send FCM messages in that project. This file belongs on the backend only. Chat builds can run without Firebase client or server configuration.
4. Rebuild and install the debug APK with the USB steps above. Sign in, open **Account** and turn on **Notifications**, and grant Android permission. Background the app and send a message or create a plan from a second account. Tap the alert and verify it opens the authorized conversation or plan. Sign out and check that Onechat alerts for the earlier account stop appearing.

## Check release packaging

From `android-native`, use a regular terminal with network access for dependencies.

```sh
./gradlew testDebugUnitTest assembleDebug assembleRelease
```

The release task runs with minification. Configure the approved HTTPS/WSS origins, distribution signing and version code before performing an in-place upgrade test. No signing credentials belong in the project.

## Rebuild and verify without Firebase

Start the development Go API against your existing development database. From the backend directory, `go run .` starts the API, and `go run . migrate` applies the additive migrations before starting it. Then run this in your regular terminal with your phone connected and USB debugging authorized.

```sh
cd ~/Projects/miloverse/android-native
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
curl -fsS http://127.0.0.1:8000/health &&
  adb reverse tcp:8000 tcp:8000 &&
  ./gradlew testDebugUnitTest assembleDebug assembleRelease \
    -PonechatDebugApiBaseUrl=http://localhost:8000 \
    -PonechatDebugWsBaseUrl=ws://localhost:8000 &&
  adb install -r app/build/outputs/apk/debug/app-debug.apk &&
  adb shell am start -n com.onechat.app.debug/com.onechat.app.MainActivity
```

Use the debug build for the phone checks. With two seeded development accounts, verify chat previews, recent-first sort, DM unread counts, live messaging and attachments, plan updates, and offline history. Use the same test account on web and Android to verify independent refresh and logout. For Jam, check playback in the background and from lock-screen controls. Firebase settings and approved signing details are needed only for live push and signed upgrade acceptance.

## Test channel unread counts, request cancellation and places

Run `go run . migrate` against your development database before testing channel unread counts. From a second account, send a channel message while the first account is in Chats. Refresh and check the unread count. Open the channel, bring the message into view, return to Chats, and check the count again. In **Friends → Add friends → Outgoing**, cancel a pending request and confirm it disappears for both accounts. In chat, tap **Share place**, search for a result or use the typed location, then review the link before tapping **Send**.

## Test group invites

Use a development database and two test accounts. Start the updated Go backend with `FEATURE_GROUP_INVITES=true go run . migrate`. Add `-PonechatGroupInvites=true` to the debug Gradle command. For a local web client, set `NEXT_PUBLIC_FEATURE_GROUP_INVITES=true` before launching it. Open **Group invites** from Chats or Channels and copy the recipient's user ID. As an owner or admin, open a channel's **Options → Conversation details → Group invites**, find the exact ID and send the invitation. Keep Android open on the recipient account and send the invite from the second client. Check that the badge and an open Android inbox update without tapping Refresh. Then accept or decline. Check that accepting adds the channel to navigation and that declining or cancelling removes the pending invite. Test both web-to-Android and Android-to-web before enabling the feature elsewhere.

For the non-Jam device pass, check the conversation loading announcement with TalkBack and navigate by headings. Check long names and Settings at larger font sizes. Switch conversations and rotate the device while a draft and an older scroll position are present. Repeat the composer check with the keyboard open under gesture and three-button navigation.

## Run non-Jam acceptance on pixel35

Start the existing `pixel35` AVD from Android Studio Device Manager or with `"$HOME/Android/Sdk/emulator/emulator" -avd pixel35`. If it is already running, use that instance. In the host terminal, verify `adb devices -l` lists the emulator and `adb shell getprop sys.boot_completed` returns `1`. Start the development API on host port 8000, then build and install from this directory.

```sh
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/platform-tools:$PATH"
./gradlew testDebugUnitTest assembleDebug assembleRelease -PonechatGroupInvites=true &&
  adb -e install -r app/build/outputs/apk/debug/app-debug.apk &&
  adb -e shell am start -n com.onechat.app.debug/com.onechat.app.MainActivity
```

The emulator build defaults to `10.0.2.2:8000`, so it can reach the host development API without USB reverse. Use the invite, chat, plans, offline and accessibility checks above. Device checks need a fresh install of the current APK. Push and signed upgrade still require their separately approved configuration.

## Identify the redesigned debug build

The current native build opens with a dark **Onechat** sign-in card with amber controls. After sign-in, Chats has circular avatars, slim row dividers, Iris unread badges and an icon-based bottom bar. If those changes are absent, use the pixel35 rebuild and install commands above and launch the native debug package explicitly.
