# Onechat — Kotlin (Jetpack Compose) Native Android Migration Plan

## Implementation Status

Updated 2026-11-28. This is the working plan and implementation log. Update the phase status, evidence and remaining work here after each change. A checked box records completed work. A phase passes only after its acceptance checks pass.

| Phase | Status | Remaining |
| --- | --- | --- |
| 0 · Baseline | Cookie lifecycle passed in-process | Run the live web and Android session flow, collect sanitized fixtures, and confirm the actual distribution and signing channel. |
| 1 · Scaffold | Debug build passed and phone launch reported | Verify insets, TalkBack, large text and coexistence on the device. |
| 2 · Auth and session | Phone sign-in confirmed by user | Verify signup, process restart, refresh failure and sign-out against a reachable development backend. |
| 3 · Navigation | Signed-in shell and batched conversation summaries implemented | Verify the PostgreSQL query and the phone list against development data. |
| 4 · Realtime chat | Core chat, attachments, channel typing and DM receipts implemented | Verify live Android/web behavior, file storage, keyboard and long threads on devices. |
| 5 · Plans and polls | Plan and poll UI implemented, including timeline RSVP counts | Verify cross-client flows on devices. |
| 6 · Friends and details | Group invite API and Android inbox wired behind flags | Validate state transitions on development PostgreSQL and check web/Android invitations on devices. Verify realtime invite refresh and the pending badge on devices. |
| 7 · Android UI | Visual redesign and non-Jam state/recreation implemented | Rebuild and review the current APK on pixel35 or phone. Device layout and accessibility acceptance remain open. |
| 8 · Offline, push and release | Room cache, FCM registration and sends, and release minification implemented | Verify offline and account switching on devices, apply the device-table migration in development, supply authorized Firebase configuration and verify signed release. |
| 9 · Jam | Deferred until the Android UI is complete. Media3 and the draft Jam UI are available as a starting point. | Finish Android playback, media controls and cross-client sharing after Phase 7 passes. |

### Work completed

- Reviewed the Go router, auth handlers, DTOs and WebSocket code. The REST paths and incoming frame shapes below come from source inspection. The first Android release uses the existing cookie flow.
- Created the standalone Kotlin and Compose scaffold. It uses Gradle 8.14.3, AGP 8.13.0, Kotlin 2.2.21 and SDK 36. The main activity applies the Onechat color palette and consumes system bar insets.
- Configured debug package `com.onechat.app.debug` for side-by-side installation. Build properties set API and WebSocket origins. Debug cleartext is limited to the emulator host and USB reverse via localhost. See [build and device setup](DEVELOPMENT.md).
- Inspected the repository website APK at `../frontend/public/onechat.apk`. It declares `com.onechat.app`, version code `1`, and an Android Debug signer. Its certificate SHA-256 is `0040e769ff75523417a807610f5971d4f85fd85505d8d13971182f01bdc16163`. The native scaffold uses version code `2`. Confirm the certificate on actual installed copies before committing to an upgrade.
- Ran `go test ./...` successfully in the backend. Parsed Android XML and syntax-checked the wrapper script. Added [an in-process Go session contract test](../backend/internals/handlers/auth/session_contract_test.go). It exercises the real handlers and middleware with a cookie jar and in-memory repositories. It verifies login, authenticated identity, refresh-cookie path scoping, the missing-access-cookie refresh signal, logout and refresh revocation. The full Go suite passed again. Production code had no changes.

- Added the Android login and signup forms, a retained auth ViewModel, and a signed-in screen with sign-out. The ViewModel serializes auth operations and moves network and storage work off the main thread. OkHttp shares a cookie jar across auth calls. The jar uses Android Keystore AES-GCM and an atomic file excluded from backup. The app restores via `GET /api/me`, refreshes once on the expired-token signal, and clears local credentials on logout. The focused Go session contract test passed. The new Android build could not start from this session due to the Gradle socket restriction.

- The user installed the updated build and confirmed that sign-in reached the signed-in account screen on a physical phone. Signup, restart, refresh and logout still need device verification.

- Replaced the signed-in placeholder with Chats, Channels, Friends and Plans tabs and an Account dialog. Android uses the existing authenticated session for REST lists, channel creation, history pagination, friend search, and friend request sending, acceptance and rejection. Chats shows existing channels and accepted friends. Plans lists existing plans. A later increment added text sending through the same authenticated session.

- Added the Android message composer and authenticated `POST /api/messages`. The backend reuses its text-message service and publishes the saved message through its existing WebSocket hub. Android adds the bubble using the returned server ID, keeps the draft when sending fails, and does not auto-resend. Corrected history page order on Android and the Go timestamp cursor to point to the oldest message in each page. The Go suite and standalone Android Kotlin/Compose compilation passed. Phone-to-web verification remains pending.

- Connected the foreground Android conversation to `/api/ws` using the existing authenticated cookie jar. The Android client filters events to the active thread, merges persisted IDs, reconnects with capped backoff, and fetches up to 20 history pages to recover a gap. Older pages stay available on demand. Long-press now exposes copy and scoped deletion.
- The Go server checks channel membership before acknowledging a room subscription and revokes subscriptions when a member or channel is removed. Room state and socket delivery run through the hub loop. Browser handshakes use the existing web-origin allowlist. The backend tests cover join acceptance, denial, revocation and origin handling.

- Added Android file selection with an explicit Send action, optional caption, streamed upload with a 50 MB limit, and progress feedback. Existing messages, send responses and live events use the same attachment model. Supported images open in a sampled preview, and Android's document picker lets users save attachments locally. Downloads resolve the Go API's signed redirect using a separate client with no session cookies. This increment reused the existing Go file routes.

- Added channel typing with debounced outgoing signals and automatic expiry of remote indicators. Added persisted DM Sent, Delivered and Read states. Android reports delivery for incoming realtime DMs and reports reads for incoming bubbles visible in the active foreground thread. The Go backend accepts receipts only from the DM recipient, persists monotonic state, and notifies the sender. The focused authorization test covers the sender, unrelated users, channel messages and duplicate receipts. Go tests and standalone Kotlin/Compose compilation passed.

- Replaced the read-only Plans list with a local-time calendar and status filters. Added plan cards to the chat timeline in creation order, a four-step editor with discard confirmation, participant details and RSVP actions, creator-only edit/status/delete controls, and poll creation and multi-select voting. Android sends the server revision when editing or changing status. Active chat and calendar views deduplicate the existing Go plan events and reload the affected views. The backend contract is unchanged.

- Added lazy RSVP summary counts to visible plan cards. Conversation plan events invalidate the affected card, and the app reloads summaries on reconnect.
- Added friend removal and an About, Plans, Files, Links and Media dialog for DMs and channels. Files, links and media are drawn from loaded chat history. Members can see the channel roster. Permitted roles can rename channels and add or remove members, and owners can change member roles. The Go role handler now uses the registered `userID` route parameter. The new handler regression test and full Go suite passed. Kotlin/Compose compilation passed for this increment before the Media3 dependency was introduced.
- Drafted the Jam tab, Media3 playback service, queue and mini-player, Radio Browser and Audius catalogs, account-scoped favorites and recents, and compatible Jam share cards. All 16 HTTPS web fallback radio stations were ported. The Gradle task fails during socket initialization and this sandbox cannot resolve Google's Maven host. Full compilation and playback are pending.

- Added an origin- and account-scoped Room cache for recent conversation lists and the latest 50 messages per chat. It restores saved data if the session has local credentials and validation fails transiently, reconciles from REST and WebSocket, removes cached channel content after an access denial, and clears the prior account's entries during logout or account change. Cached history is read-only.
- Added FCM Android opt-in, rotation, notification channels, logout cleanup and authenticated navigation from taps. The Go backend stores device registrations by installation and authenticated user and uses FCM HTTP v1 to send generic message and plan notifications. Invalid FCM tokens are removed. The authenticated registration/removal regression test passed.
- Enabled R8 minification for release builds. Checked that the cached Android dependencies include Media3, Room and Firebase, and compiled the Android source with those libraries. Full Gradle packaging remains pending due to this session's socket restriction. No Firebase environment or signing changes were made.

- Login, refresh, WebSocket and media use one Android cookie jar. Go now creates independent refresh sessions on the same account and includes a signed session ID in new or refreshed access tokens. Logout revokes only that session. Cookie routes and attributes stay compatible. Legacy access tokens without a session ID still clear cookies on logout, and a refresh upgrades them to a session-aware access token. An already issued access token expires on its normal short lifetime. A transient refresh database failure returns 503 so Android can retain the session, and the existing daily cleanup removes expired refresh rows.
- Added authenticated `GET /api/conversations` for one database round trip across accepted DMs and accessible channels. Android uses it for latest activity, previews and DM unread counts, with a list fallback when talking to an older server. Android now advances a separate channel read marker for each member. The summaries include DM and channel unread counts. The endpoint excludes messages hidden by the current user.
- Added a separate outgoing cancellation route that atomically deletes only a pending request from its sender. Acceptance and rejection are conditional on the request still being pending. Added Android place search via the same Photon API as web. Users can choose a result or use typed text, review the Google Maps link in the composer, then send it. Android prefixes the message with `Place:` so web renders the place card. The web card also displays the existing draft text below the location. Frontend type checking and parser assertions passed.
- Added per-member channel read markers and server-backed channel unread counts. The current user can advance only their own marker to a message in that channel. The marker advances monotonically and the count excludes the user's own messages, hidden messages and messages from before joining. Existing databases need the additive migration before the new summary query can run.
- Group invite discovery confirmed that the web client already calls invite routes, while the Go router has no invite endpoints. The existing invite plan defines pending state, expiration and acceptance checks. These are the next functional implementation items before the UI redesign.

- Added the flagged Go channel invitation lifecycle and Android inbox and owner/admin controls. The implementation uses the existing web UUID share ID and web response envelopes. Channel-row locking serializes acceptance and direct add, acceptance creates membership in the same transaction, and removing or demoting an inviter cancels pending invites. The existing direct-add route remains available when the feature is off. Focused tests cover response ownership, expiry, final states and the shared per-account lookup and creation limiter. Development PostgreSQL concurrency and two-client flows still need verification. The Go suite and standalone Kotlin/Compose compile passed. The flag-enabled Gradle build could not start in this session because Gradle's file-lock socket was denied.
- Started Phase 7 with non-Jam navigation fixes. The chat title now truncates on narrow screens and overflow actions sit in one menu. Chat and home-list scroll state are keyed to their destination, text drafts survive conversation switching, and denied notification permission gives a visible explanation. The existing place card format and Jam sources were preserved.

- Added authenticated WebSocket invite invalidation after create, accept, decline, cancel, direct add, inviter revocation and channel deletion. Android refreshes its inbox, admin pending list and badge, and reconciles on reconnect and expiration. The focused hub test verifies that unrelated accounts receive no event and that repeated recipients receive one event. Phase 7 now announces conversation loading and exposes the main header as a heading. Device layout and accessibility acceptance remain open.

- Finished the non-Jam Compose styling pass. The shared Onechat theme now covers dialog and control surfaces, shape and contrast. Auth, chat, friend/invite, plan, details and place screens use the same accessible notice treatment. Navigation has selected-tab semantics and a 48 dp minimum height. The composer keeps Send visible with large text, shows the chosen attachment name and keeps attachment and place actions accessible in a scrollable row. Account settings expose notification opt-in as a switch.
- Preserved sign-in input across rotation in the ViewModel, without saving passwords in Android saved state. Poll selections and place search survive recreation. Existing per-conversation drafts, saved scroll positions and calendar state remain in use.
- Fixed the web invite contract at the normal WebSocket entry point. The web shell consumes `group_invites.changed`, refreshes invite and roster queries, and reconciles on reconnect. Processing continues after the bounded event buffer fills. The candidate-list and bulk-add web API helpers remain unused; the shipped web screen calls the existing single-member add route.

- Redesigned the visible native UI after the earlier styling pass. Onechat now uses a navy/blue palette with a branded sign-in panel, contextual headers, icon-based navigation, avatar-led conversation cards, unread badges and a dedicated chat canvas with new bubbles. Plan, group invite, friend request, details, place results and account surfaces use the same styles. The Jam package source was left as-is.

- Replaced the navy styling with a neutral charcoal palette. Text fields, cards, dialogs and chat bubbles use lighter charcoal surfaces, and labels use off-white or light gray. The logo and avatars use the neutral palette as well. Source checks cover all non-Jam text-field entry points and contrast for the main text, bubble and field colors.

- Aligned the native look with the web app's source styles. The signed-in UI uses the web's Natural Dark and Iris colors, compact dividing-line rows with circular avatars, circular navigation indicators, and charcoal/incoming and Iris/outgoing message bubbles. The compact composer uses a plus menu, text entry and send action. Auth uses the web form's warm dark surfaces and amber accent while keeping Android registration dark.

### Build and device verification

#### 2026-11-28 · Non-Jam acceptance recheck

- The host debug APK at 14:20 passed ZIP and signature verification. It declares `com.onechat.app.debug`, version code 2, minimum SDK 26, target SDK 36 and launcher `com.onechat.app.MainActivity`. Its SHA-256 is `9d1be94d65a6db55b65c9d3f56245781ca3ceb03ef1137e6d8515b7b90811e54`. Its Android Debug signer matches the repository Capacitor APK's certificate, but the packages differ and this APK predates the current source changes. There was no release APK to verify.
- Retried `testDebugUnitTest assembleDebug assembleRelease -PonechatGroupInvites=true`. Gradle still failed before project configuration at the wildcard IP step of its file-lock service. The installed `pixel35` AVD is the primary acceptance device. ADB's listener failed with `Operation not permitted`. With `/dev/kvm` unavailable, a software-mode read-only launch also failed. It logged a denied socket operation and reported another instance using the AVD. No boot or UI session was verified. The API probe at `127.0.0.1:8000/health` could not connect. No Firebase client configuration was present in the Android module.
- Fixed history pagination at equal timestamps. Android opts into a timestamp-plus-message-ID cursor, and the Go repository orders and filters by the same tuple. Existing callers can still send and receive timestamp-only cursors. The independent tests cover cursor round trips, legacy compatibility and PostgreSQL query generation without a database connection.
- Improved calendar day accessibility with localized dates, plan counts, selected semantics and taller targets. Calendar selection and scroll state stay associated with the Plans tab. Screen-reader output, real touch targets and keyboard insets still need a `pixel35` run. The final standalone Kotlin/Compose compilation and Go race suite passed.

| Acceptance area | Independent evidence | External requirement |
| --- | --- | --- |
| Build, UI and accessibility | Prior APK package/signature and current source checks. | Fresh Gradle package on the host and ADB access to `pixel35` or a phone. Check TalkBack, large text and small screens, keyboard, navigation modes, rotation and account states. |
| Auth, invites and unread | Go cookie, invite state/targeted invalidation, summary handler and channel read-marker tests. | Flag-enabled development Go API, migrated PostgreSQL, and separate sender, recipient, administrator and ordinary-member accounts. |
| Chat, attachments and plans | Go WebSocket, receipt, file and plan tests, plus cursor round-trip and SQL dry-run tests. | Development API, object storage, web and Android clients. Test cross-client data, reconnect, multi-page history, plans and timezone changes. |
| Offline | Room source compiles. | Device and populated development cache to validate disconnected cold start, refresh and sign-out/account switching. |
| Push | Authenticated Go device-registration contract and Android source compile. | Approved Firebase client and server configuration, migrated development database, and a device with permission enabled. |
| Minified release and upgrade | Release minification is configured. The available artifact is debug and has a different package from the distributed app. | Host release build, approved HTTPS/WSS origins, distribution signer and verified version code, and an upgrade test on device. |

#### 2026-11-28 · APK acceptance recheck

The inspected 14:02 APK predates the follow-up for channel unread counts, outgoing friend-request cancellation and place sharing. The uncached Go suite passed again with those backend changes, including the channel read-marker handler and sender-scoped request cancellation tests. Live PostgreSQL and cross-client checks remain open.

- Inspected the existing 14:02 local debug APK, `app/build/outputs/apk/debug/app-debug.apk`. Its timestamp is newer than the inspected app sources and Gradle inputs. ZIP integrity and APK signature verification passed. The manifest declares `com.onechat.app.debug`, version code 2, min SDK 26, target SDK 36, `MainActivity`, `JamService` and `OnechatMessagingService`. The repository Capacitor APK declares `com.onechat.app`, version code 1. Both APKs have the Android Debug certificate with SHA-256 `0040e769ff75523417a807610f5971d4f85fd85505d8d13971182f01bdc16163`. Debug APK SHA-256 is `3788a962b0a350835356925d8f9ff4c471b6724d2baa51e30042e473a5d88b37`.
- A fresh `testDebugUnitTest assembleDebug assembleRelease` invocation with `--offline --no-daemon` stopped before project configuration. Gradle's file-lock contention service could not determine a usable wildcard IP. The x86_64 `pixel35` AVD is installed and `/dev/kvm` is absent. Forced software emulation reached emulator initialization, then aborted after ADB and port setup failed. ADB's listener returned `Operation not permitted`. The local development API health probe could not connect. No release APK or Firebase client configuration was present.
- The uncached backend suite (`go test -count=1 ./...`) passed, including auth session, conversation summary handler, chat and WebSocket, plan, friend service, channel role and push registration tests. These are in-process results. Device, PostgreSQL, object storage and cross-client acceptance remain open.

| Phase | Verified in this recheck | Prerequisites for remaining acceptance |
| --- | --- | --- |
| 0 · Baseline | Cookie contract passed. Compared repository APK package, version and certificate with native debug. | Socket-capable Gradle host, live development API and web client for sanitized fixtures, and the actual distribution artifact and channel. |
| 1 · Scaffold | APK integrity, signer, launcher and distinct debug package verified. | Working ADB with `pixel35` or a phone, plus the existing app for coexistence and on-device inset, TalkBack and text scaling checks. |
| 2 · Auth | In-process session contract passed. | Reachable development API and test accounts for signup, restart, refresh races, account switching and web/Android logout independence. |
| 3 · Navigation | Authenticated conversation-summary handler test passed. | Seeded development PostgreSQL for sort, hidden messages and unread counts, plus Android navigation state and authenticated deep-link checks. |
| 4 · Chat | Backend tests passed for message sends, room authorization and revocation, DM routing and receipts, and file handling. | Separate Android and web development accounts, configured object storage, and a device for reconnect, pagination, typing, receipt and keyboard checks. |
| 5 · Plans | Plan handler, service and event routing tests passed. | Live Android and web clients with channel and DM fixtures for RSVP, polls, permissions, event replay and timezone behavior. |
| 6 · Friends | Friend service and channel role tests passed. | Separate accounts with owner, admin and member roles. Invite SQL and cross-client state transitions still need the flag-enabled development database and separate accounts. |
| 9 · Jam | Media3 service is declared in the debug APK. | After Android UI acceptance, use an Android runtime with network access for Radio Browser and Audius, background playback, media controls and web card exchange. |
| 8 · Offline, push and release | FCM service is declared in the APK and authenticated registration/removal tests passed. The APK's target SDK 36 meets the current Google Play phone submission target. [Google Play target API requirements](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en-en) | Device and seeded API data for offline and account isolation, development push-table migration and approved Firebase client/server setup for live push, and a minified build with approved origins and signing for the upgrade test. |

A host-generated debug APK at 13:48 local time was inspected and contains both the Jam and Firebase messaging services. Its timestamp precedes the final notification-locking and release-minification edits. The final Kotlin/Compose sources compiled separately against cached dependencies, and the Gradle build was retried with `--offline --no-daemon`. This sandbox still denies Gradle's file-lock socket and ADB's server socket. Its HTTP probe could not reach the development API at `127.0.0.1:8000/health`. No Firebase client configuration was present under `app/` during the check. The development migration, FCM delivery, device install and signed release remain unverified.


The signed-in UI source passed a standalone Kotlin and Compose compilation against the cached Android SDK and dependencies. Gradle packaging from this session still fails at file-lock socket initialization. A new host debug build and the phone checks in the README are pending.

Gradle fails before project configuration with `SocketException: Operation not permitted (Socket creation failed)` while initializing its file-lock listener. The offline retry hits the same error. ADB also fails to start its local listener. The local backend health check was unreachable and Maven DNS resolution failed from the sandbox. The host terminal reported `BUILD SUCCESSFUL` for `testDebugUnitTest assembleDebug`. The user then confirmed that the app launched on their phone. The generated 8.9 MiB APK was inspected with `aapt`, which confirmed the package `com.onechat.app.debug` and launcher activity `com.onechat.app.MainActivity`. Direct device inspection from this session remains blocked by the ADB socket restriction.

Exercise Phase 0 against a reachable development backend before treating the auth flow as verified. Complete the remaining Phase 1 device checks on the phone.

> **Purpose:** Complete, self-contained blueprint for building the native Android Onechat app in **Kotlin + Jetpack Compose** while keeping the existing **Go backend** and **Next.js web app** intact. Designed so an AI coding agent (or developer) can execute it phase-by-phase without missing API contracts, UI tokens, or edge cases.

---

## 1. Strategic Architecture

- **Backend:** Reuse the existing Go REST + WebSocket backend (`/home/adii/Projects/miloverse/backend`). All clients (Next.js Web and Kotlin Android) talk to the same API and `/api/ws` endpoint.
- **Web App:** **Keep** `milonext` (`/home/adii/Projects/miloverse/frontend`) as the Next.js web application.
- **Native Android App:** **Create a new standalone Android project** (e.g., `/home/adii/Projects/miloverse/android-native`), separate from the Capacitor scaffold in `frontend/android/`.
  - Use `applicationId = "com.onechat.app"` so it matches the existing Onechat app identity.
  - Keep release credentials outside Git. Verify the signing certificate and version code on the distributed APK before choosing the upgrade path. For Play App Signing, distinguish the upload key from the certificate used to sign installed APKs. Use a higher `versionCode` for every release. Give local debug installs an `applicationIdSuffix` so they can coexist with the existing app.

---

## 2. Recommended Kotlin Tech Stack

| Layer | Library / Choice | Why |
| :--- | :--- | :--- |
| **Language** | Kotlin 2.1+ | Null safety, Coroutines, `StateFlow`/`SharedFlow` |
| **UI** | Jetpack Compose + Material 3 | Declarative UI, 60/120fps `LazyColumn`, native animations |
| **Navigation** | Navigation Compose (Type-safe `@Serializable` routes) | Clean back-stack & deep links |
| **DI** | Hilt (`dagger.hilt.android`) | Standard Android DI for ViewModels, repos, singletons |
| **HTTP + JSON** | OkHttp + Retrofit + `kotlinx.serialization` | Reliable interceptors, `Authenticator` for 401 refresh, fast JSON |
| **WebSockets** | OkHttp `WebSocket` wrapped in a singleton `WebSocketManager` | Native control over reconnect backoff, ping/pong, and room joins |
| **Local Storage** | Room for account-scoped cache + Android Keystore-backed encrypted cookie storage | Instant offline startup + secure token storage |
| **Images** | Coil 3 (`coil-compose`) | Async image caching, thumbnails, avatars |
| **Background Audio (Jam)** | AndroidX Media3 (`media3-exoplayer`, `media3-session`, `media3-exoplayer-hls`) | Replaces Capacitor `MediaPlaybackService.java` + `hls.js`; native HLS/MP3/AAC, lock-screen controls, seek/position events |
| **Push Notifications** | Firebase Cloud Messaging (FCM) | Background message and plan alerts |
| **SDK Targets** | `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` as the initial baseline | Verify the installed SDK, toolchain compatibility, and Play requirements before release |

---

## 3. Android Session Contract

Use the existing cookie contract for the first native release. Share one OkHttp cookie jar across REST, WebSocket and authenticated media requests. Store `access_token` and `refresh_token` in private storage encrypted with a Keystore-held key. Exclude credential and chat cache files from backup. Apply cookie host, path, expiry, and Secure rules. Keep production traffic on HTTPS/WSS and scope any local cleartext exception to debug builds.

1. `POST /auth/login` takes `{ username, password }` and sets both cookies. `POST /auth/refresh` reads the path-scoped refresh cookie and sets a new access cookie. Use `GET /api/me` to restore identity on launch. Confirm signup messaging against the deployed OTP policy. The source currently bypasses verification at login while registration still tells users to verify.
2. On a protected request or WebSocket handshake that returns `401` with `X-Token-Expired: true`, coordinate one refresh per session and retry once. Use a refresh client without the authenticator or retries that could recurse. If another request already refreshed the access cookie, reuse it. Clear the session on a definitive refresh rejection and preserve it on a transient transport or server failure. Discard refresh results from earlier sessions after logout or account change.
3. `POST /api/logout` revokes only the refresh session identified by the signed access token. Login and refresh issue session-aware access tokens, so web and Android can maintain independent sessions. Legacy access tokens can still clear local cookies on logout. Verify independent refresh and sign-out on live web and Android clients. Always close the socket and clear local credentials, cached account data and notifications on local logout. Offline logout can clear local state immediately. Server revocation requires a successful request.
4. Keep credentials out of URLs and logs. Before production, restrict browser WebSocket origins to authorized web origins and test that native clients without an Origin header still connect with valid authentication.

---

## 4. Visual Design System & Tokens

Port the exact Onechat dark theme from `ONECHAT_CONTEXT.md` into `ui/theme/Color.kt` and `Theme.kt`:

| Token Name | Hex | Usage |
| :--- | :--- | :--- |
| `OcBgApp` | `#0A0A0D` | Root app shell / background |
| `OcBgSidebar` | `#141418` | Navigation drawer / details sheet |
| `OcBgChatCanvas` | `#292929` | Chat timeline canvas |
| `OcBgElevated` | `#202024` | Cards, modals, plan cards |
| `OcBgInput` | `#1C1C20` | Text inputs, message composer |
| `OcBgHover` | `#1E1E24` | Pressed / selected list rows |
| `OcBorder` | `#72727C` | Primary dividers & card strokes |
| `OcBorderSubtle` | `#222228` | Subtle hairline borders |
| `OcBubbleOutgoing` | `#6E53CC` | Sent message bubble fill (with `1.dp` border `#8069D2`) |
| `OcBubbleIncoming` | `#1F1F1F` | Received message bubble fill |
| `OcTextPrimary` | `#F4F4F5` | Main text |
| `OcTextSecondary` | `#A1A1AA` | Subtitles, timestamps |
| `OcTextMuted` | `#A1A1AA` | Placeholders, disabled labels |
| `OcAccent` | `#6E53CC` | Primary action / links |
| `OcAccentHover` | `#A78BFA` | Secondary highlight |
| `OcJamAccent` | `#6E53CC` | Onechat Jam primary Iris accent (`#A78BFA` light) |
| `OcOnline` | `#22C55E` | Online status dot |
| `OcDestructive` | `#FCA5A5` | Delete / error / leave actions |

**Message Bubble Geometry:**
- Outgoing: `RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomEnd = 2.dp, bottomStart = 8.dp)`, padding `horizontal = 12.dp, vertical = 8.dp`.
- Incoming: `RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomEnd = 8.dp, bottomStart = 2.dp)`, padding `horizontal = 12.dp, vertical = 8.dp`.

---

## 5. Kotlin Models (`kotlinx.serialization`)

Use these as UI/domain model sketches. Derive wire DTOs from Go handlers and sanitized fixtures, including envelopes, nullable or missing fields, empty collections, mixed error bodies and timestamp formats. Keep optimistic UI state local. Decode history and WebSocket messages with separate DTOs and normalize them into the same timeline model.

```kotlin
@Serializable
data class User(
    val id: String,
    val name: String,
    val email: String,
    val status: String
)

@Serializable
data class Friend(
    val id: String,
    val name: String,
    val username: String? = null,
    val email: String? = null,
    val avatar: String? = null,
    val image: String? = null,
    val online: Boolean? = null,
    val status: String // "pending" | "accepted" | "blocked"
)

@Serializable
data class Channel(
    val id: String,
    val name: String,
    val ownerId: String,
    val createdAt: String,
    val role: String // "member" | "admin" | "owner"
)

@Serializable
data class ChannelMember(
    val userID: String,
    val username: String,
    val role: String
)

@Serializable
data class MessageSender(
    val id: String,
    val name: String
)

@Serializable
data class Message(
    val id: String,
    val type: String, // "channel" | "dm"
    val content: String,
    val createdAt: String,
    val isMine: Boolean? = null,
    val isOptimistic: Boolean? = null,
    val sender: MessageSender? = null,
    val channelId: String? = null,
    val receiverId: String? = null,
    val status: String? = null, // "sent" | "delivered" | "read"
    val fileUrl: String? = null,
    val filePreviewUrl: String? = null,
    val fileName: String? = null,
    val fileSize: Long? = null,
    val mimeType: String? = null
)

@Serializable
data class PaginatedMessages(
    val messages: List<Message>,
    val nextCursor: String? = null,
    val hasMore: Boolean
)
```

Also mirror `Plan`, `CreatePlanInput`, `UpdatePlanInput`, `PlanParticipationSummary`, `PlanParticipant`, `PlanPoll`, and `Station` (`JamProviderId`: `radio`, `audius`, `jamendo`, `spotify`, `soundcloud`, `youtube`).

---

## 6. REST API & WebSocket Contract

### REST Endpoints (Base URL from `BuildConfig.API_BASE_URL`)
- **Auth:**
  - `POST /auth/login`
  - `POST /auth/register`
  - `POST /auth/refresh`
  - `POST /api/logout`
  - `POST /auth/verify-otp` and `POST /auth/resend-otp` when verification is required
- **Users:**
  - `GET /api/me`
  - `GET /api/users?username={query}`
- **Friends:**
  - `GET /api/friends`
  - `DELETE /api/friends/{friendId}`
  - `GET /api/friend-requests?type=incoming|outgoing`
  - `POST /api/friend-requests` (`{ userId }`)
  - `PUT /api/friend-requests/{id}/accept`
  - `DELETE /api/friend-requests/{requestID}/` (rejects incoming requests)
  - `DELETE /api/friend-requests/{requestID}/outgoing` (cancels an outgoing pending request)
- **Channels:**
  - `GET /api/channels/`
  - `POST /api/channels/` (`{ name }`)
  - `DELETE /api/channels/{id}/`
  - `PUT /api/channels/{id}/` (rename)
  - `GET /api/channels/{id}/members/`
  - `POST /api/channels/{id}/members/{userID}`
  - `PUT /api/channels/{id}/members/{userID}/role`
  - `DELETE /api/channels/{id}/members/{userID}/`
- **Messages & Files:**
  - `GET /api/conversations` returns accepted DMs and accessible channels with last activity, preview and DM or channel unread count.
  - `PUT /api/chats/channel/{channelId}/read` takes `{ messageId }` to advance the signed-in member's read marker.
  - `GET /api/chats/channel/{channelId}?limit=50&cursor={cursor}`
  - `GET /api/chats/dm/{userId}?limit=50&cursor={cursor}`
  - `POST /api/messages` takes `{ type, content, receiverId }` for a DM or `{ type, content, channelId }` for a channel and returns the persisted message with HTTP 201.
  - `DELETE /api/messages/{messageId}` takes JSON `{ scope }` with `me` or `everyone`.
  - `POST /api/files/upload` (multipart `file`, `type`, optional `caption`, and `receiverId` or `channelId`)
  - `GET /api/files/{messageID}/download` and `GET /api/files/{messageID}/preview` (authenticated)
- **Plans & Polls:**
  - `GET/POST /api/chats/channel/{channelId}/plans`
  - `GET/POST /api/chats/dm/{userId}/plans`
  - `GET /api/plans/mine`
  - `GET/PUT/DELETE /api/plans/{planId}`
  - `PUT /api/plans/{planId}/status` (`open`, `confirmed`, `completed`, `cancelled`)
  - `GET /api/plans/{planId}/participants`
  - `PUT /api/plans/{planId}/response` (`{ response: "in" | "maybe" | "cant_make_it" }`)
  - `GET/POST /api/plans/{planId}/poll`
  - `PUT /api/plans/{planId}/poll/votes`

### WebSocket Protocol (`${WS_BASE_URL}/api/ws`)
- **Outgoing:**
  - DM: `{"type":"dm","receiverId":"uuid","content":"..."}`
  - Channel: `{"type":"channel_message","channelId":"uuid","content":"..."}`
  - Typing: `{"type":"typing_start"|"typing_stop","channelId":"uuid"}`
  - Room sub: `{"type":"join_channel"|"leave_channel","channelId":"uuid"}`
  - Receipts: `{"type":"delivered"|"read","messageId":"uuid"}`
- **Incoming (`event` + `data`):**
  - `channel.joined` / `channel.join_denied` carry `{ channelId }` and report authorization or revocation.
  - `message` → new DM/channel message
  - `message.deleted` → `{ messageId, senderId }`
  - Handle `plan.created`, `plan.updated`, `plan.deleted`, `plan.response_changed`, `plan.status_changed`, `plan.poll_changed`, `plan.confirmed` and `plan.cancelled`. Deduplicate by `eventId`. Route channel plans by `channelId` and DM plans by `dmUserLowId` and `dmUserHighId`.
- **Other incoming frames:** The current backend broadcasts typing as a top-level frame with `type`, `channelId` and `user_id`. Status frames use top-level `type: "message.status"`, `message_id` and `status`. Verify receipt routing before displaying it. Refresh the channel list via REST on foreground and local mutations.
- **Reconciliation:**
  - Upsert persisted messages by server ID and apply receipts and deletions separately. Verify which events are emitted and their payloads with captured frames. A channel room join only restores live delivery. Subscribe first, then fetch and merge history for the gap. Capture and replay live events received during catch-up so deletions win over stale history.
  - Treat `nextCursor` as an opaque server value. Test equal timestamps across pages. Migrate to a stable timestamp-and-ID cursor before relying on lossless pagination if the current time-only cursor skips rows.

---

## 7. Project Folder Structure

```text
app/src/main/java/com/onechat/app/
├── OnechatApplication.kt                 # @HiltAndroidApp
├── MainActivity.kt                       # Single-activity Compose host + edge-to-edge
├── core/
│   ├── config/AppConfig.kt               # API_BASE_URL, WS_BASE_URL
│   ├── network/
│   │   ├── SessionCookieJar.kt           # Shared, encrypted session cookies
│   │   ├── TokenAuthenticator.kt         # Single-flight 401 X-Token-Expired refresh
│   │   ├── NetworkModule.kt              # OkHttp, Retrofit, Json, WebSocket
│   │   └── WebSocketManager.kt           # Reconnect backoff, room tracking, SharedFlow events
│   ├── storage/
│   │   ├── SessionStore.kt               # Keystore-backed credentials
│   │   └── OnechatDatabase.kt            # Room DB (cached messages, channels, friends)
│   └── ui/theme/
│       ├── Color.kt, Type.kt, Theme.kt   # Exact Onechat dark tokens
├── feature/
│   ├── auth/                             # LoginScreen, SignupScreen, AuthViewModel, AuthRepo
│   ├── connect/                          # HomeShell (BottomBar), ConversationListScreen, CreateChannelSheet
│   ├── chat/                             # ChatScreen, ChatViewModel, MessageBubble, ComposerBar, DetailsSheet
│   ├── plans/                            # PlanCard, CreatePlanSheet (4 steps), PlansCalendarScreen, PlanPollSheet
│   ├── friends/                          # FriendsScreen, UserSearchSheet, FriendRequestsScreen
│   └── jam/                              # JamService (Media3), JamController, JamSheet, MiniPlayer, JamChatCard
└── service/
    └── OnechatMessagingService.kt        # FCM push notifications
```

---

## 8. Phased Execution and Acceptance Checks

Run `./gradlew testDebugUnitTest assembleDebug` after each Android phase. Run backend tests for any backend changes. Record manual checks against a development backend with separate web and Android accounts. Keep existing frontend work in its current working tree.

Finish group invites and the non-Jam Android UI first. Run development data, offline, push and release checks as their environments become available. Resume Android Jam implementation after the non-Jam UI passes Phase 7. Existing Jam code records work already done.

### Phase 0 — Verify backend and release baseline

- [x] Verify the backend cookie lifecycle in an in-process Go handler test.
- [ ] Capture sanitized REST fixtures and WebSocket frames from the development backend. Exercise login, signup, refresh, logout, `GET /api/me`, cookie expiry, and reconnect using the exact paths above. Verify browser auth and WebSocket behavior alongside Android.
- [ ] Record the deployed Capacitor version code, signing certificate, and distribution channel. Inventory any local data worth carrying forward and decide whether existing users will sign in again. Confirm which unpublished web features are parity targets.
- [x] Confirm JDK 21 and SDK 36 are present. Pin Gradle, AGP, Kotlin and Compose in the scaffold and add its wrapper.
- [ ] Confirm the pinned toolchain resolves and builds successfully.

### Phase 1 — Scaffold and theme

- [x] Create `android-native/` with a single-activity Compose app, Material 3 and the Onechat design tokens. Introduce networking, storage and media libraries in the phases that first use them.
- [x] Configure API and WebSocket hosts per build variant. Document the emulator and physical-device development endpoints without storing credentials in build config.
- [x] Build the debug APK and launch it on a physical phone (host output and user confirmation).
- [ ] Verify edge-to-edge insets, TalkBack labels, large text, and side-by-side installation with the existing app.

### Phase 2 — Auth and session

- [x] Implement login, signup, startup session restoration, local logout and retry feedback. Serialize auth actions and retry a protected request once after a successful refresh.
- [x] Reuse the session cookie jar for realtime and authenticated attachment requests. Give new and refreshed web and Android sessions independent logout behavior.
- [x] Verify independent login, refresh and logout with separate cookie jars, including a transient refresh failure, in the Go handler contract test.
- [ ] On-device, verify cookie persistence after process restart, concurrent refresh, logout during refresh, and switching accounts.

### Phase 3 — Navigation and conversation list

- [x] Build Chats, Channels, Friends and Plans navigation, open existing conversations, and create channels.
- [x] Hide Jam in the current UI. Restore its tab, mini-player and chat controls when Phase 9 resumes.
- [x] Implement the batched conversation-summary contract for last-message previews, activity sorting and DM/channel unread counts.
- [ ] Verify summary ordering, hidden messages and unread counts against a development PostgreSQL instance.
- [ ] Verify loading, empty and error states, pull-to-refresh, tab restoration and deep-link routing with authentication and membership checks.

### Phase 4 — Realtime chat and files

- [x] Enforce channel membership for subscriptions and require an authorized subscription for typing broadcasts. Revoke rooms on channel/member removal. Add focused backend tests.
- [x] Authorize DM receipts by recipient and include persisted status in DM history.
- [ ] Verify permission changes and receipt routing with separate accounts on live clients.
- [x] Render REST history with stable message IDs, manual refresh and older-page loading.
- [x] Connect for the active foreground conversation, rejoin after backoff, catch up history and merge live changes by server message ID.
- [ ] Verify keyboard and scroll position under a sustained incoming stream on-device.
- [x] Add server-confirmed text sends over authenticated REST, with pending feedback, draft preservation on failure and no automatic resend.
- [ ] Verify phone-to-web sends and unknown-send recovery with a running backend. Add optimistic retry only after the server can correlate and deduplicate a client-generated message ID.
- [x] Add long-press copy and scoped message deletion.
- [x] Implement file selection, optional captions, streaming upload progress, authenticated preview and save.
- [ ] Verify upload, preview, save and revoked access against configured object storage on a phone.
- [x] Implement channel typing and authorized DM receipts. Confirm receipt behavior after reopening history before promising persistent checkmarks.
- [ ] Verify web-to-Android and Android-to-web sends, attachments and deletions, disconnect during send, duplicate frames, more than one page of missed messages, empty history, and keyboard insets with a long timeline.

### Phase 5 — Plans and polls

- [x] Render chat plan cards, a four-step creation/editor flow, a month calendar with status filters, and plan details with participants.
- [x] Implement RSVP, creator-only status changes and deletion, and poll creation and voting. Send the revision token for plan edits and status changes.
- [x] Refresh the active chat or calendar on deduplicated plan WebSocket events.
- [x] Include RSVP summary counts on timeline cards and invalidate them when plans change.
- [ ] Verify channel and DM plans, duplicate events, poll updates, cancellation and deletion, timezone boundaries, and participant permissions across clients.

### Phase 6 — Friends and conversation details

- [x] Implement friend search, outgoing and incoming lists, sending requests, and accept/decline.
- [x] Add friend removal.
- [x] Add outgoing friend-request cancellation and cover its sender scoping in a Go service test.
- [ ] Verify friend removal and outgoing cancellation on a phone.
- [x] Implement channel details, member and role operations, and the About, Plans, Files, Links and Media tabs. Render existing Google Maps links and open them through Android's URI handler.
- [x] Add place search and typed fallback using the web-compatible Maps message format.
- [x] Add flagged Go invite routes for lookup, create, pending list, inbox, accept, decline and cancel. Add the Android owner/admin and recipient flows with expiry display and manual refresh.
- [ ] Verify SQL-level duplicate and concurrency behavior in development PostgreSQL, including accept versus decline/cancel/direct-add and role revocation. Verify both directions between web and Android.
- [x] Add targeted invite WebSocket invalidation and a pending badge. Refresh on reconnect and at the next invite expiry.
- [ ] Verify live badge and inbox updates across Android and web actions with separate accounts.
- [ ] Verify place search and typed fallback on the phone.
- [ ] Verify requester, recipient, owner, admin and member flows with separate accounts.

### Phase 7 — Finish the Android UI

- [x] Inventory the non-Jam screens and flows. Use the existing Onechat tokens and current Android flows as the baseline. Cover auth and account, Chats and Channels, message timeline and composer, attachments and place sharing, Friends and invites, plan/calendar/poll flows, conversation details and notification settings.
- [x] Adjust the chat header and retain drafts and scroll positions across navigation. Add feedback for notification permission denial.
- [x] Mark the main header as a heading and make the first-load conversation state readable to TalkBack. Add localized calendar semantics and preserve calendar state across tab changes.
- [x] Finish shared navigation, typography, spacing, theme shapes, component colors and notice styling for non-Jam screens.
- [x] Implement recreation handling for password input in memory, poll selections and place searches, with the existing draft and scroll preservation.
- [ ] On device, exercise loading, empty, retry, offline and permission states. Verify draft, form input and scroll restoration across navigation and recreation.
- [ ] Build a fresh debug APK and verify the finished UI on `pixel35` or a phone. Check TalkBack labels and focus order, large text, touch targets, small screens, keyboard/insets with gesture and three-button navigation, and the main authenticated flows. Record evidence and any remaining issues in this plan before starting Phase 9.

### Phase 8 — Offline, push and release

- [x] Implement recent conversation data and the last 50 messages per chat in Room, reconciliation on reconnect, account-scoped logout cleanup and read-only offline access.
- [ ] Verify disconnected cold start, reconnect, channel access changes and account isolation on a phone.
- [x] Implement authenticated FCM registration and removal, server-side sends, invalid-token cleanup, opt-in permission, token rotation and account-checked notification taps.
- [ ] Apply the development push-table migration, configure approved Firebase settings, and verify notifications, logout and taps on a phone. Call alerts remain deferred.
- [x] Enable R8 minification for the release build type.
- [ ] Verify a minified release build and signed upgrade over the distributed build or an equivalent test track. Verify current Play SDK requirements and release signing before distribution.

### Phase 9 — Android Jam after UI completion

The current app hides Jam navigation, playback and sharing controls. Older audio shares remain readable as text. The Jam playback implementation stays available for this phase.

- [ ] Resume after Phase 7 passes. Use the existing Media3 `MediaSessionService`, queue, mini-player and catalog code as the starting point. Finish audio focus, background playback, notification and headset controls, seekable media, live-stream controls and bounded recovery for Radio Browser and Audius.
- [ ] Finish discover, favorites, recents and web-compatible Jam cards. Schedule other providers after confirming their playback and sharing contracts.
- [ ] Verify live radio and on-demand tracks, app backgrounding, lock-screen controls, interruption and reconnect, and Jam cards shared with web.

---

## 9. Implementation Guardrails

1. **Never block the main thread:** Use the libraries’ asynchronous APIs and move blocking file and storage work off the main thread.
2. **Always use stable keys in `LazyColumn`:** `items(messages, key = { it.id })` and `contentType` (`"text"`, `"image"`, `"plan"`, `"jam"`, `"divider"`) to maximize Compose node reuse.
3. **Deduplicate WebSocket events:** Upsert messages by server ID. Use a bounded set for plan event IDs and reset it on account changes. Apply receipts and deletions independently of message deduplication.
4. **Edge-to-edge & Keyboard:** Consume system bar and IME insets once across the screen and composer. Verify with both gesture and three-button navigation.
5. **No silent swallows:** Surface network/WebSocket errors cleanly in UI state (snackbar/banner) and preserve the composer draft until the send outcome is known.
