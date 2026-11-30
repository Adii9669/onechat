# Onechat Android Learning Guide

Follow Onechat from source code to an installed app, then from sign-in to the Chats screen. Each topic explains what the concept does, why Onechat uses it, and how to find it in the project. Add new project decisions to this file as the app evolves.

## Android APKs and the launcher icon

**What.** An APK is the installable Android package. It contains the compiled app, resources, manifest, and a digital signature. The manifest tells Android which screen to launch and which icon to display.

**Why.** The Kotlin app has its own Android package identity. The GitHub preview uses `com.onechat.app.debug`, which lets it sit next to the regular Onechat package, `com.onechat.app`.

**How.** Gradle builds the APK from the project source. Android reads `android:icon` from the manifest. The adaptive icon combines a purple background and a chat-bubble foreground so launchers can apply their own icon shape. [Android Manifest](app/src/main/AndroidManifest.xml) · [Launcher icon resource](app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml)

## APK signing and updates

**What.** A signing key proves which publisher built an APK. A keystore is the file that holds the private key. The password unlocks the keystore, and the alias identifies the key inside it. Android checks the package identity and signing certificate when installing an update. A higher version code identifies a newer build.

**Why.** The original GitHub previews could be signed by a temporary debug key on each runner. Android rejected an update when the next APK used a different key. A reusable preview key lets Android install newer previews over the existing app, keeping its local session and cache.

**How.** Onechat uses a private `onechat-preview.p12` file with the alias `onechat-preview`. GitHub Actions reads two repository secrets. `ONECHAT_PREVIEW_KEYSTORE_BASE64` carries the encoded keystore file, and `ONECHAT_PREVIEW_KEYSTORE_PASSWORD` unlocks it. Base64 makes a binary file safe to pass as text. The signing key remains private because the file and password are stored in Actions secrets and the runner removes its temporary copy. A preview already installed with a different signing key may need a one-time reinstall. [One-time signing setup](DEVELOPMENT.md#install-a-github-preview-on-a-phone)

## GitHub Actions and release versions

**What.** A workflow is a recipe GitHub runs on a temporary machine. A GitHub release associates a version tag with downloadable files.

**Why.** Building on GitHub gives each update to `main` a repeatable path to an APK that can be installed from a browser on a phone.

**How.** When `main` changes, the preview workflow sets up Java and the Android SDK, runs the Gradle unit-test and APK tasks, verifies the APK signature, and uploads `Onechat-Preview.apk` to Releases. The workflow run number appears in the version name and increases the Android version code. A name like `0.1.0-preview.21` identifies build 21. Manual runs can test a branch before merging it. [Preview workflow](.github/workflows/android-preview.yml) · [Gradle app configuration](app/build.gradle.kts)

## Gradle and the Android build tools

**What.** The Gradle wrapper selects the Gradle version. The Android Gradle Plugin adds Android build tasks. The Android SDK supplies Android APIs and tools, and D8 converts compiled code into the bytecode Android runs.

**Why.** A compatible set of tools lets a clean GitHub runner and a local machine build from the same source. Caching lets later builds reuse downloaded tools and dependencies.

**How.** The preview workflow uses Java 21, Android Platform 36, and Gradle through `./gradlew`. One run reached D8 and failed with `Java heap space` while merging dependencies. The workflow now grants Gradle a 4 GB heap and caps workers at two to reduce concurrent memory pressure. The error tells you the build reached compilation and packaging, which is a different stage from installing the SDK. [Gradle wrapper settings](gradle/wrapper/gradle-wrapper.properties) · [Preview workflow](.github/workflows/android-preview.yml)

## The app, the web frontend, and the backend

**What.** The GitHub APK is the Android client. The web app is another client. The Go backend owns accounts, conversations, invitations, and other shared data.

**Why.** Both clients can use the same account and see the same conversations because they talk to the same backend.

**How.** The GitHub preview uses `https://milocore.onrender.com` for HTTP and `wss://milocore.onrender.com` for live events. The local emulator build can use `10.0.2.2:8000` to reach an API on the emulator host. A physical phone can use the GitHub preview and the live API directly. The API's `/health` response tells you the server is reachable. For a Chats problem, check the authenticated conversation endpoint as well. [App build configuration](app/build.gradle.kts) · [Development setup](DEVELOPMENT.md)

## Sign-in, cookies, and session expiry

**What.** A session is how the server remembers a successful sign-in. An access cookie authorizes normal requests, and a refresh cookie lets the client request a new access cookie when needed.

**Why.** The app can restart and continue using the session without storing your password. The refresh cookie is scoped to its own endpoint, and Android uses the Keystore to protect the cookies saved on the device.

**How.** The app sends sign-in to `/auth/login`, restores identity with `/api/me`, and refreshes through `/auth/refresh`. One Channels error returned HTTP `401` for a backend failure, which sent the app back to sign-in. Android now checks whether the session is still valid before clearing it after a request returns `401`. The backend uses `503` for a channel-loading service failure. [Session requests](app/src/main/java/com/onechat/app/auth/AuthSession.kt) · [Encrypted cookie storage](app/src/main/java/com/onechat/app/auth/SessionCookies.kt)

## Loading the Chats list

**What.** Chat summaries combine direct messages and channels with the latest preview, activity time, and unread count. The offline cache stores previous data for the current account.

**Why.** Loading Friends and Channels directly gives Android the same conversation sources as web. A slower summary query can add previews and unread counts after the list is on screen.

**How.** Chats loads `/api/friends` and `/api/channels/` and displays whichever results it gets. A separate request to `/api/conversations` adds metadata only to entries already in that list. It preserves the existing cache after a partial response. A failed load has a Retry action, while a successful response with zero results shows an empty state. [Conversation requests](app/src/main/java/com/onechat/app/connect/ConnectApi.kt) · [Offline cache](app/src/main/java/com/onechat/app/storage/ConversationCache.kt)

## Feature flags and database migrations

**What.** A feature flag controls whether code is available to users. A database migration changes the shape of stored data so new code can use it.

**Why.** Group invites need the Android UI, the Go routes, and a table to store pending and completed invitations. Enabling the feature after these pieces are ready avoids showing controls that lead to failing requests.

**How.** The preview workflow includes a group-invites option. The Go service also needs `FEATURE_GROUP_INVITES=true` and the migration that creates `channel_invites`. Check deployment settings and migration results separately when a feature works locally and fails on the live server. [Group invite setup](DEVELOPMENT.md#test-group-invites)

The chat summary query also relies on database schema changes. In a local test, PostgreSQL returned `SQLSTATE 42703` because `channel_members.last_read_at` was missing. The summary route was running and accepted the user's session. Applying the channel read-marker migration adds the fields that record the last message a member read. After a migration, test the same signed-in request again and check that it returns HTTP `200`.

## Adding what you learn next

For each new topic, record what the concept does, the Onechat problem it solves, where it lives in code or configuration, and one way to verify it. Include the error that led to a decision when it helps explain the fix.
