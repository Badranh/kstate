# Decisions

One entry per non-obvious choice: date, decision, why. Newest last.

## 2026-11-05: Project name is Kstate, package root `dev.kstate`
The spec used the working name "Statecast". The owner picked Kstate. `docs/SPEC.md` was exported
from the spec doc with every Statecast/statecast replaced. The open question about checking the
name on GitHub, Maven Central and as a domain still stands before M8.

## 2026-11-05: TDD, clean code and SOLID are hard rules
Owner's standing instruction, added to CLAUDE.md under "Engineering discipline". Every module
starts with a failing test.

## 2026-11-05: Toolchain versions (resolved, not from memory)
Kotlin 2.4.21, AGP 9.5.0, Compose Multiplatform 1.12.2, Ktor 3.6.1 and the rest of
`gradle/libs.versions.toml` were looked up on Maven Central, Google Maven and the Gradle Plugin
Portal on this date.

## 2026-11-05: Gradle 9.7.1 instead of 9.8.2
9.8.2 is the latest stable, but GitHub's release download returned HTTP 504 for every
distribution during setup. 9.7.1 was already cached locally. Bump the wrapper to 9.8.2 once the
download works (`./gradlew wrapper --gradle-version 9.8.2`).

## 2026-11-05: detekt 2.0.0-alpha.6 (pre-release)
The latest stable, 1.23.8, is built against Kotlin 2.0 and the old `io.gitlab.arturbosch` plugin;
it doesn't support Kotlin 2.4 sources or Gradle 9. detekt 2.0 alpha (`dev.detekt`) is the line
that does. Move to 2.0.0 stable when it ships.

## 2026-11-05: AGP 9 KMP library plugin, separate Android app module
AGP 9 doesn't allow `com.android.library`/`com.android.application` together with the Kotlin
Multiplatform plugin. KMP modules use `com.android.kotlin.multiplatform.library`; the sample's
Android app lives in `sample/androidApp`, which matches the spec's
`:sample:androidApp:installDebug` command. Android host tests are on for every KMP library, so
`commonTest` runs on JVM, Android host, iOS simulator and (where present) wasm.

## 2026-11-05: Convention plugins
`build-logic` has `kstate.lint` (detekt + ktlint), `kstate.kmp-library` (Android + iOS + JVM),
`kstate.kmp-android-library` (Android only: LiveData and Rx adapters), `kstate.kmp-web`
(JVM + wasmJs: viewer modules), `kstate.kmp-sdk` (explicit API + binary-compatibility-validator,
applied next to a target plugin), `kstate.compose`, `kstate.jvm-library` and `kstate.jvm-app`.
The spec's `publishing` convention plugin is deferred to M8, when there is something to publish.

## 2026-11-05: wasm library tests run on Node
Library modules declare the browser environment (so `viewer-web` can consume them) but run their
tests on Node, so `check` needs no Chrome.

## 2026-11-05: Orbit 12 API
Orbit 12 deprecates `ContainerHost<S, SE>` and `CoroutineScope.container()` in favour of
`OrbitContainerHost<INTERNAL, EXTERNAL, SE>` and `orbitContainer()`. The sample uses the new API.
The spec's `adapter-orbit` signature (`ContainerHost<S, SE>.inspect`) should target
`OrbitContainerHost` in M3.

## 2026-11-05: CI runs on macos-15, not macos-14
Kotlin 2.4's iOS targets need a newer Xcode than the macos-14 image ships. Not yet verified on
GitHub: the repo has no remote yet.

## 2026-11-05: Security contact is GitHub private vulnerability reporting
SECURITY.md points to the repository's private reporting instead of an email address, so no
personal address is published.

## 2026-11-05: ios-capture deferred
The `ios-capture/` Swift package is created when its milestone starts; an empty package would
only add a build to maintain.

## 2026-11-05: viewer-ui tests run on the JVM only
Compose refuses wasm UI tests in a module without an executable binary (CMP-4906), and Skiko
can't load under Node anyway. viewer-ui disables its wasm test tasks; its UI is tested on the
JVM. Revisit during the M6 viewer-web spike.

## 2026-11-05: Redaction matches whole words of a key
The default pattern (`token|password|...|pin|pan|...`) is matched against each word of a key,
split at camelCase, snake_case and kebab-case boundaries, ignoring case. A substring match would
redact `company` (pan), `spinner` and `shipping` (pin). `authToken`, `card_cvv` and `sessionId`
are redacted. Redaction is on from M1, not M3, because CLAUDE.md says it is on by default. The
`@Sensitive` annotation arrives with the reflection encoder in M3.

## 2026-11-05: The SDK runs on one confined dispatcher
All SDK state (source registry, outbound buffer, sequence numbers) lives on
`Dispatchers.Default.limitedParallelism(1)`. `track()` only launches on it, so the app's main
thread never encodes, redacts or touches the socket. Platform info is read lazily on that
dispatcher, because on Android it asks the package manager.

## 2026-11-05: Ktor reports a host-closed socket as CancellationException
Sending on a socket the host just closed throws `CancellationException("Channel was cancelled")`.
Rethrowing every CancellationException silently killed the reconnect loop (caught by
`keepsReconnectingWhenTheHostClosesWhileWeAreStillSending`). The transport now treats it as a
broken socket unless its own coroutine is cancelled (`ensureActive()`).

## 2026-11-05: The transport interface is internal
The spec shows a transport interface; nothing outside the SDK needs it yet, so it stays internal
until the desktop split-pane mode needs an in-memory transport.

## 2026-11-05: Spec API not added before its milestone
`KstateConfig.ringBufferSize`/`ringBufferMaxBytes`, `track(writeThrough =)` and `inspectable()`
arrive with M4, where they do something. Snapshot `seq` is assigned after the throttle, as in the
spec's pipeline; M4's ring buffer keeps every conflated value.

## 2026-11-05: sdk-noop ships from M1 with an API parity check
CLAUDE.md requires sdk-noop to keep sdk-core's exact public API. `:sdk:sdk-noop:verifyApiParity`
(part of `check`) compares both modules' API dumps and fails on any difference.

## 2026-11-05: Connection ids guard against late closes
Every app socket gets a connection id. A newer Hello on the same device replaces the old
connection; a late close or a stale message from the replaced socket is ignored. Without it an app
restart could show the app as disconnected when the old socket's close arrives after the new Hello.

## 2026-11-05: adb lookup falls back to Android Studio's default SDK
After ANDROID_HOME, ANDROID_SDK_ROOT and PATH, the host tries `~/Library/Android/sdk`. An app
started from Finder or the DMG doesn't inherit the shell's PATH.

## 2026-11-05: The sample uses sdk-core in every build type until M3
M1 wires `sdk-core` straight into the sample. M3 swaps release builds to `sdk-noop` and adds the
guard plugin and the runtime debuggable check. The sample's debug build turns on StrictMode
(detectAll, penaltyLog) for the M1 "no main-thread work" check.

## 2026-11-05: M1 acceptance, measured
On a Pixel 9a emulator (Android 16) with the desktop host running:
- Tap to host: 27-48 ms over 6 taps, measured from just before `adb shell input tap` to the
  host's arrival stamp (KSTATE_TRACE=1), so adb's own overhead is included. The UI recomposes on
  the next frame.
- `am force-stop` plus relaunch, and a reinstall, both reconnected to the same host process.
- StrictMode (detectAll) showed 4 DiskReadViolations from Kstate.start() building the Ktor
  engine on the main thread; fixed in 27e3122, then 0 violations.
The desktop window couldn't be screenshotted (no Screen Recording permission in this session), so
the tree was checked by rendering `KstateApp` offscreen with the same data.

## 2026-11-05: The macOS bundle version starts at 1.0.0
jpackage refuses a macOS app version whose first number is 0, so the bundle says 1.0.0 while the
project and protocol are 0.1.0. Decide the public numbering before M8.

## 2026-11-05: scrcpy pinned to v5.0.1; the spec's byte layout was for an older version
Checked against v5.0.1's `doc/develop.md`, `Streamer.java`, `DesktopConnection.java`,
`ControlMessageReader.java` and its tests, then against a stream recorded from the emulator
(`host-video/src/test/resources/fixtures/scrcpy-v5.0.1-h264-142x320.bin`). Differences from the spec:
- After the 4-byte codec id there is no width/height block. A 12-byte session packet (MSB set,
  bit 0 = client resized, then u32 width and u32 height) starts every capture session, so each
  rotation sends a new one. Media packets have the MSB clear, bit 62 = config, bit 61 = keyframe,
  then a u61 PTS and a u32 size.
- `video_bit_rate` takes a plain integer (4000000); `4M` is a feature of scrcpy's own client.
- `scid` is parsed as hex.
Kept as in the spec: forward tunnel to `localabstract:scrcpy_<scid 8 hex>`, video socket then
control socket, a dummy byte on the first one, and a 64-byte NUL-padded device name.
Server: `scrcpy-server-v5.0.1`, SHA-256 `764eb6f79811d5211fe9df341120882ba9994c7a61b897d7bf3fb662e53bc536`
(matches the release's SHA256SUMS.txt), bundled in host-video and checked before every push.

## 2026-11-05: FFmpeg comes from bytedeco ffmpeg 8.1.2-1.5.14, LGPL classifier
Only `org.bytedeco:ffmpeg` and `javacpp` with the `macosx-arm64` classifier, not
`javacv-platform` (which pulls every native library) and never the `-gpl` classifiers. A test
asserts `avutil_license()` reports LGPL.
bytedeco's LGPL build reports `avutil_license()` = "LGPL version 3 or later" (checked by
`theFfmpegBuildIsLgpl`), so NOTICE says LGPL v3+, not 2.1. FFmpeg stays in its own dylibs inside
the jar, so users can swap it, as the LGPL requires.

## 2026-11-05: M2 acceptance, measured (60 fps not shown: emulator-bound)
Pixel 9a AVD (Android 16, 2.4 GB RAM), cold-booted, on this Mac; host runtime driven in process:
- Input to state: 6-24 ms for taps sent through the device screen (scrcpy touch).
- Input to a decoded frame that shows the change: 77-128 ms on the host. Drawing happens on the
  next display frame, at most 16.7 ms later, so glass to glass is about 94-145 ms: under 150 ms.
  The display step itself was not measured.
- Scrubbing: paused renders of the real KstateApp at two state changes showed the video frame and
  the state tree agreeing (15 and 17). Frame and state are both looked up by host time, and the
  frame decoded for the newest time is byte-identical to the last live frame (DeviceVideoTest).
- 60 fps: not shown. The emulator only has software encoders (`c2.android.avc.encoder`), which
  deliver 11-36 fps during flings; the official scrcpy client gets the same. On the host, decode
  plus RGBA conversion runs at about 1,450 fps for 576x1280 H.264 (0.58 ms a frame). Retest on a
  physical device or a faster emulator.
- A worn-out emulator (hours of swapping) pushed even plain adb taps to 0.3-2 s. Cold-booting it
  restored 36-75 ms. Measure on a fresh emulator.

## 2026-11-05: The viewer sends input as fractions of the video
The tile letterboxes the video and sends touch and scroll in normalised [0, 1] coordinates, as the
spec requires for remote viewers. The host clamps to the frame and maps to pixels against the
current session size, so local and remote input share one path.

## 2026-11-05: M3 keeps one device
Owner's call: M3 does the "any architecture" work (encoders, adapters, @Sensitive, guard plugin,
debuggable check) but not the grid of up to 4 devices. The desktop keeps one device tile.

## 2026-11-05: Protocol 1.1 adds StateSnapshot.partial
An additive field (default false), so a minor bump. Golden files live per version
(`golden/1.0`, `golden/1.1`): the current version's must encode and decode exactly, older minor
versions' must still decode.

## 2026-11-05: Adapters compile against sdk-core; release builds swap in sdk-noop
Each adapter is one call to `Kstate.track` with its `ownerType` (now a public, defaulted
parameter). sdk-noop has a byte-identical API (`verifyApiParity`), so a release build can replace
sdk-core with sdk-noop underneath the adapters; the guard plugin does that swap and fails the build
if sdk-core is still there. Orbit reads `container.stateFlow`, not the ref-counted flow, so
inspecting is never a UI subscriber. adapter-rx also targets the JVM, where its test runs.

## 2026-11-05: sdk-testing records what the real SDK sends
A small unpublished JVM module (`:sdk:sdk-testing`) with a localhost WebSocket host. Adapter tests
start the real SDK against it and assert the registration and the state that arrive. LiveData has
no such test: it needs Android's main looper, so it is only compiled.

## 2026-11-05: The release guard covers Android; iOS relies on the runtime check
`dev.kstate.guard` fails any Android release variant whose runtime classpath has sdk-core, and
`kstateGuard { releaseUsesNoop = true }` substitutes sdk-noop on release compile and runtime
classpaths. Checked on the sample: without the swap, assembleRelease fails naming
`project :sdk:sdk-core`; with it, the APK holds the no-op Kstate and none of KstateClient,
WebSocketTransport, ReflectionStrategy, KstateInitProvider or Ktor. A KMP module's iOS frameworks
share one dependency set for Debug and Release, so there is no build-time swap for iOS; the SDK
refuses to start on a physical device unless `allowPhysicalDevice` is set.

## 2026-11-05: M3 acceptance, measured
- Android, no `@Serializable` in the sample: Counter (StateFlow), Signup (Orbit adapter) and List
  (Decompose adapter) all reached the host encoded by REFLECTION, with typed input ("Ada") and a
  ticked item showing up. A form leaving the screen ends its source, as its scope ends.
- iOS through toString: `IosEncodingTest` on the iOS Simulator target encodes an unannotated data
  class as TO_STRING with the right JSON. Not yet seen end to end: iOS apps reach the host only
  with the shared iOS gateway (M7).
- Release guard: assembleRelease fails with sdk-core in the classpath and passes with the swap; the
  release APK holds only the no-op Kstate.

## 2026-11-05: How restore and edit behave in the SDK
- Every conflated value gets a `seq` and a ring slot (200 values / 8 MB a source by default); the
  throttle only limits what is sent, so the host can restore values it never received.
- `inspectable()` returns `combine(real, override)`. While an override shows, real emissions are
  still sent, marked `suppressed`; Release (and `Freeze(false)`) brings the latest real value back.
  `Freeze(true)` holds the current real value as the override.
- Write-through calls the app's callback on the SDK's background dispatcher and clears any
  override. Commands that throw in app code (write-through, decoding) become a failed
  CommandResult; nothing escapes into the SDK.
- SetState and redaction: a `<redacted>` value left unchanged gets the app's real value back
  before decoding, so secrets neither leave the app nor get overwritten; a changed one is rejected
  with `errorPath`. Decoding uses the serializer if given, else kotlin-reflect on Android/JVM
  (`$class` for sealed types, defaults for missing optional parameters). iOS without a serializer
  advertises `decode = false`.
- The schema for the form editor comes from the serializer's descriptor, or kotlin-reflect, and
  is built on the SDK dispatcher because reflection is slow the first time.

## 2026-11-05: How the host and viewer drive restore and edit
- `CommandBus` keeps one connection a device (the newer one wins), matches CommandResult to its
  `cmdId` and gives up after 3 s. The session marks a source overridden only after an OK result,
  and a new registration clears it, since a restarted app shows its own state again.
- Suppressed snapshots are kept in the history but never shown: scrubbing and previous/next skip
  them, and the timeline draws them as their own (red) ticks.
- Paused on a past state, the detail pane offers "Show this state" (overlay) and "Write this
  state" (write-through); live, Freeze or Release. Only what the source advertises is offered.
- The Edit tab (⌘E) builds a form from the schema (text, numbers, booleans, enums; nested classes
  as their own fields; lists, maps and sealed values as JSON fields) and falls back to raw JSON
  without one. Redacted fields are read-only,
  input is validated before sending, and the app's refusal is shown with its path.

## 2026-11-05: M4 acceptance, measured
- Emulator, sample counter made `inspectable` with write-through and an `apiToken` field, read
  back from the device's own UI (uiautomator), not from the host's view of it:
  - Overlay restore of seq 1 at count 3: the app shows 1; a real tap during the overlay is sent
    with `suppressed = true` (count 4) while the app keeps showing 1; Release shows 4.
  - Write-through restore of seq 1: the app shows 1 with no override, and the next tap makes 2.
  - SetState changing `/apiToken` is refused (`errorPath = /apiToken`) and the app is unchanged;
    an edit of `count` with the placeholder left in place shows 42.

## 2026-11-05: A recording is the engine's inputs, replayed into a fresh engine
- Every change to the session goes through `SessionEngine.apply(SessionInput, hostTs)`: an app
  message, a disconnect, or an override mark. Observers are told under the engine's lock, so
  `timeline.jsonl` is exactly what was applied, in order, and a replay builds the same `Session`
  and the same `SourceHistories` with the same code as live. Nothing in the viewer knows the
  difference except `SessionSource.kind`.
- A recording starts with a baseline: the inputs that rebuild what was showing (Hello, each
  source's registration, its latest snapshot, overrides, nav, offline apps), stamped with the start
  time. Video starts at the key frame before the start, so the first moment can be decoded.
  `onSubscribed` / `onStart` run under the engine's and the timeline's locks, so a live input can't
  be written before the baseline.
- `video/<device>.idx` entries are u64 host time | u64 offset | u8 flags, and the byte is a set of
  flags (key frame, config) rather than the spec's keyframe-only byte, because config packets are
  kept in the stream too. A config packet takes the time of the picture before it, so the index
  never goes back in time. A device whose video restarts keeps writing into the same files.
- Device ids become file stems by keeping `[A-Za-z0-9._-]`, so `192.168.1.5:5555` is a safe name;
  the manifest maps devices to stems and the reader re-checks every stem.
- Recordings live in `~/Documents/Kstate/Recordings`; opened `.kstate` files are extracted into
  `~/Documents/Kstate/Imported`. Recording always captures the live session, even while a
  recording is shown.

## 2026-11-05: Opening someone else's .kstate
- Import extracts by name only: `manifest.json`, `timeline.jsonl`, `video/<stem>.h264|.idx`.
  Anything else (paths, hidden files, scripts) fails the whole import. Entries are capped (1,024)
  and real bytes are counted while copying (16 GB), whatever the zip headers claim. Files are
  created with CREATE_NEW, so a duplicated entry fails instead of overwriting.
- Extraction goes to a hidden temporary folder that is moved into place last, and removed on any
  failure; an existing folder is never replaced, a second import gets "name-2".
- Timeline lines and the manifest have their nesting checked (128) before the recursive JSON
  parser sees them, and lines are capped at 16 MB. The video index is checked for order and for
  offsets inside the stream before any seek.
- A manifest from a newer format version is refused with a message saying so.

## 2026-11-05: Replay in the viewer, and injecting into a live app
- A recording opens paused at its start. Space plays and pauses instead of going live; stepping
  past the last change stops at the end. While playing, the tile decodes one moment at a time and
  the newest request wins, because a GOP decode can't be interrupted.
- A recorded source maps to the live source with the same name that is still live; source and
  device ids differ between machines and runs, the name is what the app's code chose. The live
  counterpart also decides the capabilities shown, so a recording of an app that is not running
  offers nothing to inject.
- Restore from a recording sends the recorded state as SetState, since live seqs mean nothing to
  it. Redacted placeholders stay placeholders, so the SDK keeps the live app's own secrets.
  (Superseded on 2026-11-08, "Putting back a past state across a reopen or restart": a state with
  hidden values is no longer sent at all, and the UI says why.)
- Every command from a recording goes through `ConfirmingCommands`, which suspends on a dialog;
  "no" (or dismissing it) is `CommandOutcome.Cancelled`.

## 2026-11-05: M5 acceptance, measured
- Emulator, sample counter, 10 minutes recorded through the same `DesktopSessions` the menu uses,
  with 480 taps (+1, some -1, a reset every 25). The folder held 7.9 MB of H.264, a 295 KB index
  (17,381 packets), a 197 KB timeline; the exported `.kstate` was 5.1 MB.
- "Another Mac", approximated: the original folder was moved away and a separate JVM got only the
  `.kstate`, imported it into a different library and opened it (111 ms). Not run on a second
  machine: nothing in the files is machine-bound (relative names, the recording host's clock only
  used for differences), but that part is unverified on real other hardware.
- During recording, 480 live frames were hashed together with the state the host showed at each
  frame's time. In the replay, all 480 frames decoded to identical pixels (SHA-256 of the RGBA)
  and all 480 states (seq and JSON) matched; every snapshot recorded after the start was in the
  replayed history. A seek took 204 ms on average and 504 ms at most, because it decodes from the
  last key frame (the emulator's encoder sends one about every 10 s).
- Injection: with the live app at 0, a recorded state (count 7) was restored through
  `ConfirmingCommands`; saying no returned Cancelled and the app stayed at 0, saying yes made the
  app show 7.
- Found and fixed during the run: a replay opened at the video's key frame, about 9 s before the
  recording began, with no state to show; its timeline now starts at the recording's start.

## 2026-11-06: M6 spike: video in the Compose Wasm viewer takes the main approach
- Tested in the browser pane with 60 s of the M5 emulator recording, played at real speed into the
  shared `KstateApp` tile. WebCodecs decodes Annex-B H.264 (no `description`; each key frame
  carries the SPS/PPS), a 2D canvas turns each picture into RGBA, and the bytes go to the same
  Skia bitmap the desktop tile uses.
- Main thread load, measured as how often `requestAnimationFrame` still ran (119/s when idle):
  324x720 at 30 fps (the remote profile) decoded 29 fps with rAF at 119/s and ~4 ms to copy a
  picture into Kotlin; 570x1280 starved the page (rAF 3-9/s, 11-20 ms a copy). The DOM-canvas
  overlay fallback ran both sizes at 29 fps with rAF at 119/s.
- Decision: the main approach. It keeps one tile, one fit and one input path for desktop and web,
  and the web viewer only ever receives the remote profiles (720 and 540), where it has headroom.
  The overlay stays the fallback if a larger profile is ever sent to browsers.
- The browser never drops packets while it decodes: one missed delta freezes the picture until
  the next key frame (13 s apart on the emulator). Keeping up is the host's job, per viewer.

## 2026-11-06: The session model is shared with the browser
- `:session` (JVM + wasmJs) now holds the engine, its histories, the diff engine, the timeline
  line codec and the view mapper, moved out of host-core and host-desktop. A web viewer receives
  the same inputs a recording stores and applies them to its own engine, so scrubbing, diffs and
  the timeline work in the browser with the code the desktop runs, and the wire carries only
  appends.
- The lock is `expect`/`actual`: a reentrant lock on the JVM, nothing in the single-threaded
  browser. `HostClock.System` reads `performance.now()` there.
- Compose's Skia runtime can't load under Node, so plain logic the web viewer needs (such as the
  WebCodecs codec string) lives in `:session` and is tested on the JVM and Node; viewer-web keeps
  only the browser glue.

## 2026-11-06: How a shared session is protected
- The viewer server binds 127.0.0.1:47800; only the tunnel the Owner starts makes it reachable,
  and LAN mode adds the chosen interface's address. adb, scrcpy and the app gateways are never on
  it. A banner shows in the main window while shared; stopping revokes every invite.
- Invites carry 128 random bits in base64url in the link's fragment (`/#join=`), so tunnels and
  proxies never log them; the page removes it from the address bar after joining. `/api/join`
  trades it for a separate 128-bit session token in an HttpOnly, SameSite=Strict cookie, Secure
  when the browser came over https (X-Forwarded-Proto). Invites only ever make Viewers and last
  8 h; revoking one ends every session it opened and closes their sockets (4003).
- Every POST and WebSocket upgrade must carry an Origin naming this host (or the
  X-Forwarded-Host a tunnel sets, which a page can't), against cross-site WebSocket hijacking.
- Roles are checked on the host for every message. Viewers see, comment and show presence.
  The one Driver, chosen by the Owner from those who asked, may touch the device and, only if the
  Owner allows it, show states (overlay, freeze, release), never write them in. Owner decisions
  are plain calls on the desktop; no viewer message maps to them. Input outside the video, long
  text and unknown messages are dropped; viewer messages are size- and depth-checked first.
- The page is served with a strict CSP (self only, plus 'wasm-unsafe-eval' for Wasm), no
  framing, no referrer, nosniff and same-origin opener policy. Its stylesheet is a static file
  for the same reason.

## 2026-11-06: How the shared session and its video travel
- A viewer gets the session log on join (every applied input since the host started, or a
  baseline of what was showing when the log began), then batched appends. A viewer more than
  10,000 inputs behind is cut off (4008) and reconnects from a fresh copy instead of growing the
  host's memory. The log itself is kept for the host's lifetime.
- `/video/{deviceId}` comes from a second scrcpy instance at the remote profile (720, 1 Mbps,
  30 fps) with its own scid, started on the first lease and stopped 10 s after the last; the Mac
  doesn't decode it. A joiner gets the current GOP at once. Each viewer has a 120-packet queue;
  when it fills, packets are skipped until the next key frame instead of queueing late video.
- Browsers keep no video history: paused, the web tile shows the latest live picture while the
  state still scrubs exactly. Scrubbing video remotely would need the GOP history sent to them.
- Tunnels: ngrok (`--log stdout --log-format json`, URL from the "started tunnel" line, its own
  errors shown), Cloudflare quick tunnels (URL from cloudflared's output), Tailscale
  (`tailscale serve --bg --https=443`, URL from the tailnet name, `serve --https=443 off` to stop)
  and LAN (plain http on the first site-local IPv4). Binaries are also looked for in the Homebrew
  folders, since a Finder-launched app doesn't get the shell's PATH.

## 2026-11-06: M6 checked locally before the tunnel
- The real host (the app's own Koin wiring) against the emulator, shared on loopback, joined
  from the browser pane: the join screen took the name and removed the token from the URL; the
  page showed the live video and the state tree; presence reported the source the guest looked
  at; the guest's taps on +1 changed nothing (counter stayed 12), and a raw `/ws/view` socket
  from the page's console sending a touch and a write-through restore was refused on the host
  (touch dropped, `notAllowed`). After "Ask to drive" and the Owner's approval, two taps took the
  device to 14 (read from the device's own UI). A comment reached the Owner. The phone layout
  stacks video, sources and details; a reload kept the session and the role.
- Found and fixed: the page had no stylesheet, so Compose's canvas was 0 px high; and command
  outcomes went over the wire under their Kotlin class names, now short names.

## 2026-11-06: Kstate is dark only
- One theme, `KstateTheme`, for the desktop window, the share window and the web viewer: a
  near-black blue base, raised surfaces for panels, an indigo accent, and Kstate's own colours
  for what Material has no slot for (JSON value types, live/paused/suppressed, the phone frame).
  There is no light theme to keep in step. The macOS title bar is set to dark aqua, and the web
  page's background matches the theme so it never flashes white while loading.
- The device video sits in a drawn phone: a bezel that is a share of the phone's width, rounded
  screen corners, a punch-hole camera and side keys. The screen keeps the video's own shape (a
  20:9 phone until the first picture says otherwise), so touch mapping inside it is unchanged.
- The state tree is coloured like code (keys, strings, numbers, booleans, null, redacted) and
  marks a changed value with a green bar on the left and a light tint. Its chevrons are drawn,
  not ▾/▸ glyphs, which the web viewer's font doesn't have.

## 2026-11-07: Agent testing over MCP (M9)
- An agent tests screens by setting state, not by scanning the UI: Kstate has every source's state
  and schema, shows any state as an overlay, and has the live video, so no view tree or label
  detection is needed. Judging the pictures is the connected agent's job; Kstate holds no API key.
- MCP is the official Kotlin SDK (`io.modelcontextprotocol:kotlin-sdk-server` 0.16): its
  Streamable HTTP transport with JSON replies and its DNS-rebinding protection (Host and Origin
  must be this machine). Kstate adds only a bearer token in front of `/mcp`, compared in constant
  time, kept in `~/Library/Application Support/Kstate/agent-token` (owner-only, survives
  restarts, "New token" locks old agents out). Loopback only, port 47900, off until the Owner
  turns it on. The tools are plain `ToolSpec`s registered with `Server.addTool`, so their tests
  run on virtual time without a transport; one test drives them with the SDK's own client.
- "Settled" means no new picture for 300 ms: scrcpy only sends a frame when the screen changes.
  The first change may take 700 ms; an animation is cut at 4 s and marked still moving. The clock
  is injected, so the timing is tested on virtual time.
- Same screen or not is a 32×64 grid of average brightness: a cell changes past 6 levels, one
  stray cell (a caret) is allowed. A difference hash was tried first and missed real changes on
  flat UI areas.
- Variants come from the schema, most telling first: other sealed variants and enum values,
  null/present, empty/crowded lists, long/RTL/emoji text, 0/negative/huge numbers, flipped
  booleans. Redacted and sensitive values are never touched. Schemas now list a sealed type's
  leaves with the exact tag to write (`$type`/`$class` for reflection, `type` for kotlinx).
- The map pauses while exploring, so made-up overlays never become screens. A cause noted while a
  screen is still settling belongs to the next step, not to that screen.

## 2026-11-07: Who may connect as the app
- The app gateway refuses any request that carries an `Origin` header, and closes a connection on a
  frame over 16 MB (`JsonLimits.MAX_LINE_CHARS`). Apps connect with the SDK's Ktor client, which
  sends no Origin; browsers always send one. So a web page the user visits can no longer open
  `ws://127.0.0.1:<port>/ws/app`, pose as the app, inject states and read the commands.
- Still open: another app on the same device can reach the gateway through `adb reverse`, and so can
  another program on this Mac that sends no Origin. `KstateConfig.pairingToken` reaches the host in
  `Hello`, but the host has no token of its own to compare it with. Closing this needs a pairing step
  (the host hands the app a token through adb or simctl). That is a feature, recorded here so it is
  not mistaken for done.
  (Closed on 2026-12-06, "Pairing": the host now holds a key per app and checks it.)

## 2026-11-07: A recording survives a crash
- The manifest is written at the start and whenever a device's video joins, each time to a temp
  file moved over the old one, so the folder always opens. Files are flushed whenever the writer's
  queue drains (stream before index, so the index never points past the data): a crash loses at
  most what was still queued.
- Opening drops what a crash leaves (a half-written last timeline line, a partial last index entry,
  index entries past the end of the stream) and ends the recording at its last input or picture.
  A damaged line anywhere but last is still an error; reads stay bounds-checked.
- The first failed write stops further writing and makes `stop()` throw, instead of a "finished"
  recording that silently lacks its second half. Saving on quit is the shutdown work in Tier 3.

## 2026-11-07: A blinking caret vs a changed digit
- One comparison can't tell a blinking caret from a small piece of text that changed: both are a
  few grid cells in one or two columns. So "small motion" (at most 6 cells within 2 adjacent
  columns) only ever stops a screen from waiting to settle; it still counts as a change, so the
  state behind it is still waited for.
- "Same screen" stays strict (one stray cell) for the UNCHANGED and DUPLICATE flags: a caret may
  hide a hint there, but a real small text change is never called "unchanged". Only the check that
  the app came back after explore is lenient, where a caret's phase would raise a false warning.

## 2026-11-08: Source keys survive a screen being opened again
- A source id is `name-n` with n the lowest number no live source of that name holds, freed once
  the source's job completes (after `SourceCleared` is sent). A screen closed and opened again gets
  its old key back, so the host's history and an agent's key stay valid; before, one counter shared
  by every name made `Signup-5` come back as `Signup-6`.
- While two copies are live at once (a navigation animation keeps the old screen), the new one
  gets the next number. Keys are stable across reopen, not across overlap; names that must never
  collide should be distinct names.

## 2026-11-08: What the agent keeps
- Captures roll off after 600; a map node now points at the newest capture of its screen, so a
  screen still being visited keeps a picture. A screen not seen for a long time can lose its
  picture; the map still lists it, the contact sheet just leaves it out.
- Only the last 20 explore runs are kept, each with its pictures; asking for an older one says so
  and names the kept ones.
- Map nodes themselves are not capped: one per distinct route and states, small without pictures.
  An app whose state ticks on its own grows the map; cap it if that shows up in practice.

## 2026-11-08: Putting back a past state across a reopen or restart
- An app numbers a source's states from 0 each time it registers the source: when the screen is
  reopened (keys are now reused, see above) and when the app restarts (always was so). A past
  `seq` can then name a different state of the new instance, so restoring by seq is only offered
  for a state from the current registration (`SourceView.restorable`).
- Any other past state is sent as it is, with `setState`, which needs a decoder and no hidden
  values; otherwise the UI says why it can't be put back. Recordings use the same path, which also
  removes their own seq ambiguity.

## 2026-11-08: A video that drops while the agent reads the screen
- A dead stream keeps its last picture and sends no more, which looks exactly like a screen that
  settled at once. Every read the agent makes (tap, screenshot, explore variant, baseline, restore
  check) therefore checks the device's video is still the same stream before and after settling,
  and fails with `VideoLost` otherwise. Found live: an explore across a reconnect reported the
  "huge" variant as `ok` with the previous variant's frozen picture, flagged as a duplicate.
- An explore stops at the variant whose video dropped rather than waiting for the stream to come
  back: the new stream can take seconds, and the agent can explore again. The overlay is still
  released; `restored` is null because there is no picture to check it against.
- A tap, key or text whose video drops while the screen settles was already sent. Its error says
  so and asks the agent to look before sending it again: a blind retry could type or pay twice.
- The map does not check: its watcher is cancelled when the stream goes, and the last picture it
  recorded was real when it was shown.
- Limit: the check is only as fresh as the device's video list, which drops a stream when its
  reader sees it end. A stream that stalls without ending still looks settled.

## 2026-11-08: Modules and packages by layer
- Modules follow Now in Android's shape: `core` (protocol, model, data, session, designsystem,
  ui), `feature` (inspector, agent), `host` (adb, server, video, tunnel: the desktop's data
  sources), `app` (desktop, web). Old to new: `:protocol` -> `:core:protocol`,
  `:viewer:viewer-client` -> `:core:model` + `:core:data`, `:session` -> `:core:session`,
  `:viewer:viewer-ui` -> `:core:designsystem` + `:core:ui` + `:feature:inspector`,
  `:host:host-core` -> `:host:adb` + `:host:server`, `:host:host-video` -> `:host:video`,
  `:host:host-tunnel` -> `:host:tunnel`, `:host:host-agent` -> `:feature:agent`,
  `:host:host-desktop` -> `:app:desktop`, `:viewer:viewer-web` -> `:app:web`. Entries above
  this one use the old names.
- Packages match the module path (`dev.kstate.core.session`, `dev.kstate.feature.agent`), then
  the layer: `model`, `data`, `domain`, `ui` / `ui.component`, `di`. Host modules have no UI and
  are packaged by subsystem.
- The SDK's own packages (`dev.kstate.sdk.*`, `dev.kstate.adapter.*`) are unchanged: apps use
  them. Its public API changed only where it exposes protocol types, now in
  `dev.kstate.core.protocol`; nothing is published yet, so no migration is needed. The wire
  format is unchanged: every message type has an explicit `@SerialName`.
- Short module names are safe in the packaged app: Compose adds a content hash to every jar.
  The macOS bundle id stays `dev.kstate.host` so the system still sees the same app.

## 2026-11-08: Typing text that arrives whole
- Measured on the emulator: scrcpy types text as key presses through the device's key map and
  drops, with only a log line, every character it has no key for (emoji, CJK). Kstate now types
  text that is all printable ASCII, newline and tab as keys, and pastes any other text whole
  (scrcpy's SET_CLIPBOARD with paste, byte layout read from the bundled v5.0.1 server's
  bytecode: type, sequence 0 so no ack comes back, paste flag, text). jadx's default decompile
  inlines those reads into one call and shows the text before the flag; sent that way the flag
  eats a length byte and the server waits forever, swallowing all later input. Read side-effect
  order from `--decompilation-mode fallback`, not the default output. Whole, because the server presses Paste
  asynchronously: a second paste could replace the clipboard before the app read the first, so
  mixed text is never split into several pastes. Accented letters are pasted too rather than left
  to the key map's dead keys. A paste replaces the device's clipboard (the tool says so), and
  Kstate turns off scrcpy's clipboard echo since it never reads device messages. Android below 7
  has no Paste key, but the SDK needs Android 8 (minSdk 26), so a Kstate app never runs there.
- `type_text` takes `clear`: Ctrl+A, then the text, which replaces the selection; Delete only when
  there is no text, since in an empty field it deletes a chip or steps back to the previous PIN
  box. Between Ctrl+A and what follows, Kstate waits for the screen to settle: the keyboard hears
  of the selection only after the app draws it, and live, a Delete sent straight after removed
  one character instead (1 run in 3). A Ctrl+A that changes nothing on screen means nothing was
  selected, so no Delete is sent. Key presses carry a KeyEvent meta state end to end, including from the web viewer
  (`ViewerInput.Key.metaState`, left out when 0, so older viewers still parse); the host passes
  only Shift, Ctrl and Alt from viewers.
- The scrambled text in the field report came from the sample, not Kstate: its Orbit form applied
  each keystroke in an async `intent`, so fast typing (adb's `input text` too) lost characters and
  moved the cursor. Its text handlers use `blockingIntent`, which Orbit reserves for text input.

## 2026-11-08: What changes with each tick
- The inspector's root no longer reads the clock. The timeline (which reads every source's whole
  history) is rebuilt when the session or the devices' video change; a small `LiveTimelineBar`
  reads the clock and stretches the end to now, so a tick recomposes only the bar. Measured: 20
  rebuilds in 5 s of an idle session before, 0 after. Between state changes the start (the
  oldest video kept) can lag as old video rolls off; it catches up with the next change.
- The heartbeat dot reads its animation only while drawing: it recomposed 82 times a beat.
- A watch (which source and moment someone looks at) goes to the host and on to everyone, so it
  is sent once the moment holds still for 150 ms: a scrub sent one per frame. One still waiting
  when the screen goes away (opening a recording) is sent then, never twice.
- Held-back emissions (the app's real state behind an override) used to leave the session
  unchanged, so with the timeline rebuilt on session changes their red marks stopped appearing.
  A source now records its newest held-back emission (`SourceView.heldBackSeq`), which changes
  the view each time.

## 2026-11-08: A seek makes one picture
- Showing a moment decodes its GOP from the key frame, and every frame was converted to RGBA and
  copied, though only the last is shown: at 720x1600 about 4.6 MB a frame, so a 2 s GOP at 60 fps
  cost some 550 MB of conversion and copying per seek, on every drag step. The decoder now skims
  (decodes, keeping a reference to the newest frame) and converts only that one. Live video still
  converts each frame it shows.

## 2026-11-08: Joining a long session, and the timeline's cost
- A joining viewer got the whole history in one SessionState frame; the history only grows, so a
  long session became one huge string built on the host and parsed in the browser. It now comes
  in frames of at most 500 lines (SessionState with the first, then TimelineAppends), as live
  input already did. The viewer still replays all of it: scrubbing back needs every line. The
  SessionState says how many lines the history has (`historyLines`, left out by older hosts), and
  the viewer shows "Loading the session…" until all have arrived: half a history would show an
  old "latest" as current.
- Rebuilding the timeline reads each source's whole history, so it is quadratic over a session.
  Measured, not changed: 0.4 ms per rebuild with 36,000 states over 10 sources (an hour at 10
  states a second), about 0.4% of a core at that rate. Incremental lane lists would cost more in
  code than they save. Revisit if sessions grow by orders of magnitude.

## 2026-11-08: Archives that fail or are too big, and chords on the tile
- Export writes beside the target and moves over it whole: one that fails half way leaves no
  truncated .kstate and an earlier export at that name as it was. Import counts bytes against
  the smaller of its limit and what leaves 1 GiB free on the disk, so a small archive that
  unpacks to a lot stops before the disk is full.
- On a focused device tile, Command chords stay with Kstate (its shortcuts; Command+R typed an "r"
  on the phone). Ctrl with a letter or an editing key goes to the device with Ctrl, and Shift,
  held: select all, copy, paste, undo, redo (Ctrl+Shift+Z), delete a word. Ctrl+Alt types what it
  makes, since Windows browsers report AltGr that way. Only a real character is ever typed: a key
  without one reports U+FFFF on the desktop and its key code in the browser (F5 as "t"), and since
  text a key can't type is pasted, Shift alone used to paste U+FFFF over the phone's clipboard.
  Known limit: in the browser, Ctrl chords follow the physical key (AZERTY Ctrl+A arrives as
  Ctrl+Q), because Compose web maps keys by position.
- Exports keep ordinary permissions (rw-r--r--) although written through an owner-only temp file,
  whose name no longer grows with the target's, and fall back to a plain move where the file
  system has no atomic rename.

## 2026-11-08: The agent's field-report odds and ends
- Frames were decoded at the desktop tile's size, so the agent's screenshots changed with the
  window, a pixel at a time with the tile's layout. They are decoded at the tile's width but never
  under the agent's default 480, with the device's own shape: at the default width a screenshot is
  always the same size.
- get_state leaves the schema out unless asked (`schema: true`; `hasSchema` says there is one),
  and reads part of a state with `path`, a JSON pointer.
- An explore whose app did not come back (`restored: false`) says which source and suggests a
  screenshot (`notRestored`), as one that could not check already did.

## 2026-11-08: Fonts the web viewer brings along
- Compose's web build draws with its own small default font, so an app state holding emoji,
  Chinese, Japanese or Korean, and the hint's arrows and ⌘, showed empty boxes for guests. The
  viewer bundles Noto Color Emoji (vector COLRv1, 4.8 MB), Noto Sans CJK SC (15.7 MB, which covers
  Chinese, Japanese and Korean, arrows and ⌘) and Noto Sans Symbols 2 (0.6 MB), all OFL 1.1, and
  preloads them as fallbacks once it is on screen, so joining is not held up by them.
- Bundled rather than fetched from Google Fonts: guests' browsers contact no one but the host,
  and it works offline or on a LAN. The cost is about 21 MB in the app and in the repository.
  ViewerFontsTest reads the fonts from what the desktop serves and checks they draw the samples.

## 2026-11-08: A short, narrow window
- Stacked (narrow) panes shared the height out evenly, so a short window left the phone a sliver
  and its text one word per line. When the stack can't give the device pane 280 dp and the
  details 320 dp, it keeps those heights and scrolls instead. Checked by measuring the real
  layout at 700x450 and by rendering it offscreen.

## 2026-11-16: Three known defects
- A turned device was squashed: viewers asked the decoder for a width and a height, and the tile
  only asked again when the decoded size changed, which a fixed size never does. A viewer now asks
  for a width only (`DeviceScreen.setOutputWidth`) and the decoder takes the height from each
  frame's own shape. No request can stretch a picture, live, scrubbing across a turn or in a
  recording, and since the decoded shape now changes with the device, the tile asks again for its
  new width by itself. Live video on the host is still asked for at no less than the agent's 480
  wide; a recording being replayed is asked for at the tile's width. The decoder never makes a
  picture wider than the video: right after a turn the width asked for is still the other way's,
  and a wide tile's width on an upright video would be a picture several times the video's size.
  Tested on a stream recorded from the emulator while it was turned
  (`scrcpy-v5.0.1-h264-rotation.bin`, 12 pictures upright then 14 on its side), live and scrubbing
  back across the turn.
  Known and left: a paused picture stays at the width it was decoded at until the next frame or
  seek (drawn scaled, never stretched; fixed on 2026-12-06), and the tile and decoder may settle a pixel apart for some
  tile sizes, which a review modelled but nobody has seen.
- A command's send is inside its timeout. A socket whose peer stopped reading never finishes a
  send, and the caller (the UI, or the agent holding a tool call) waited on it without limit.
  The three seconds now cover the send and the answer together.
- The web viewer listens for `hashchange`. An invite opened in a tab that already has the viewer
  changes only the fragment, so the page was not loaded again and stayed on "Your access ended".
  The tab now shows what its address says, as a fresh load of that address would: a token starts
  the join over, whatever the tab showed, and Back away from an invite returns to the viewer with
  whatever access it still has. Opening an invite while watching does close the live view first;
  keeping it open until the new join succeeds needs the join screen drawn over a running viewer,
  and Back is the cheaper way out of a bad link. A join still on its way for the invite being left
  is cancelled. A join request that gets no answer says so instead of throwing: the exception used
  to cancel the scope every later join runs in. `app/web` has no test source set (wasm UI tests
  need a webpack bundle), so these were checked by hand in a browser: the reused tab and the
  unanswered request before and after, Back from an invite after only.

## 2026-11-17: The SDK gets Maven coordinates
- `kstate.kmp-sdk`, already the plugin of every public module, now also gives it coordinates
  `io.github.badranh:<module>` at the catalog's `kstate` version (`0.1.0-SNAPSHOT`) through the
  vanniktech plugin, so `publishToMavenLocal` works and an app outside this repository can use the
  SDK. The group is Maven Central's namespace for the owner's GitHub account: `dev.kstate` would
  need the `kstate.dev` domain, which the owner doesn't have. Only the group changed; the Kotlin
  packages stay `dev.kstate`, since Central checks the group alone. `KstateArtifacts.GROUP` is the
  one definition, used both to publish and by the release guard to spot a published `sdk-core`.
  No signing and no Maven Central upload yet. Checked with two apps outside the repository built against
  the published artifacts: a JVM one that runs, and an Android one whose debug build reported its
  state to Kstate on the emulator while its release build held no SDK classes but sdk-noop's.
- `sdk-koin` is no longer published or API-checked: it has no code yet, and an empty artifact
  would only mislead. It comes back when its helpers are built.
- Apps need Kotlin 2.3 or newer. The SDK is built with 2.4, whose metadata a 2.2 compiler can't
  read (AGP 9.5's built-in Kotlin defaults to 2.2 and fails); 2.3.0 works. Supporting 2.2 would
  mean building the SDK against older Kotlin, coroutines and serialization.
- The README tells apps to depend on `sdk-core` with `implementation` and swap it for `sdk-noop` on
  every release classpath, rather than `debugImplementation`/`releaseImplementation`: adapters and
  shared modules carry `sdk-core` through `api`, which the split can't take out (a review caught
  it). The swap uses the guard plugin's own pattern so flavored release builds are covered; checked
  with an outside app using adapter-orbit and a `prod` flavor.

## 2026-11-17: The first release is Android-only
- Owner's call: 0.1 ships for Android emulators; the iOS Simulator (M7) follows it. M7 is the
  largest piece left (discovery, a ScreenCaptureKit or idb video path, idb input), and nothing
  Android needs waits on it. The SDK keeps building and testing its iOS targets, so iOS apps can
  still adopt it once M7 lands.
- What 0.1 still needs is listed under M8 in docs/SPEC.md: release plumbing, the open acceptance
  runs, pairing and dependency verification, the known defects, and the docs.

## 2026-12-06: Pairing
- The host tells the app from anything else that claims its package name. On a `Hello` without
  the right key it runs `run-as <package>` through adb, which reads or creates
  `files/kstate-pairing` (16 random bytes as hex, mode 600) inside the app's private storage, and
  closes the socket with 4010. The SDK reads that file on every connect, so it reconnects at once
  with the key. Only adb, as the app's own user, and the app itself can read the file; another app
  on the device or a program on this Mac can't, and is sent away with 4010 every time. Nothing
  reaches the session before pairing. Checked live on an emulator: a first run with no key pairs
  by itself, and a socket from the Mac claiming `dev.kstate.sample` is closed with 4010 with a
  wrong key or none, while the same script with the real key is welcomed.
- The key is made on the device, never on a command line, and compared in constant time. The host
  caches it per device and app, and asks the device again only when a socket shows a different
  key (a reinstall clears the app's files and makes a new one).
- `run-as` works only for debuggable apps, which is all the SDK runs in. When it can't give a key
  (a release build, or an app id that isn't a package name, which never reaches the shell) the
  socket is closed with 4011 and the reason, and the SDK stops reconnecting, as on a version
  mismatch. A 4010 reconnects at once only once in a row; after that the usual backoff applies, so
  a key that keeps failing can't spin.
- The SDK now holds what it has buffered until the host's Welcome, and sends only Hello and the
  registrations before it. Before, it sent everything at once, and a socket closed for pairing
  would have swallowed the first states of the run.
- `KstateConfig.pairingToken` and `KstateConfig.appId` are gone. The key is read from the device,
  and the app id must be the package name the key was checked against, or what the host shows
  would no longer be proven. iOS apps send no key yet; pairing for the Simulator comes with M7.

## 2026-12-06: Sealed states can be written as any of their cases
- A state that is itself sealed (`ScreenState` with `Loading`, `Content`, `Error`) took its type
  from its first value, so the SDK decoded and described it as `Loading`: writing `Loading` worked,
  writing `Content` failed ("Content is not a Loading"), and the Edit form and the agent saw no
  other case. It now uses the outermost sealed type the first value belongs to.
- Through reflection a case is tagged with `$type` (the short name) and `$class` (the qualified
  one). The decoder read only `$class`, so editing `$type`, the readable one, changed nothing, and
  dropping `$class` failed. `$class` is now used while it agrees with `$type`; once `$type` is
  edited it decides, as `Done` (the case right inside the sealed type) or `Payment.Done` (a nested
  one), else a short name only one case has. A `$class` from outside the type is refused instead of
  ignored.
- States with a serializer named the case with kotlinx's default `type` key, which clashes with any
  case that has a `type` field of its own: such a state could be shown but never written back.
  The SDK's JSON now uses `$type` there too, the same key as reflection.

## 2026-12-06: Rough edges before 0.1
- Edit tab: after a send the editor takes the app's state as its new base only when the app
  accepted it; a refused or lost send keeps what was typed. It no longer warns that the app changed
  when the change was its own overlay.
- A participant whose note is their own name, or empty, is shown once ("Owner", not "Owner,
  owner").
- A paused picture is decoded again when its tile changes width.
- The guard plugin matches flavored release classpaths (`prodReleaseRuntimeClasspath`), and a
  version-less request for `sdk-core` (a dependency constraint or a platform) is swapped for
  `sdk-noop` at the guard's own version, read from a resource the build writes (the jar manifest's
  version is lost when Gradle repackages plugin jars). Found with an end-to-end consumer build.
- Sample checkout: the cart lines scroll, so the total and the pay buttons stay on screen.
- Gradle dependency verification: `gradle/verification-metadata.xml` pins every artifact's
  SHA-256. Checked that it is enforced, configuration cache on, by tampering an artifact the build
  uses.

## 2026-12-06: A Driver can't undo the Owner's overrides
- With showing allowed, a Driver could Release, Freeze or overlay any state, including one the
  Owner (or the agent) had overlaid or frozen: the role check looked at the command, not at whose
  override it would replace. Kstate now records who put on each override (`Overrides`, recorded
  only when the app applied the command), and a Driver may touch a state only while it has no
  override or one of their own. The Owner may always take over a Driver's.
- What a Driver showed stayed on screen after they stopped driving, with no one but the Owner able
  to remove it. `OverrideCleanup` releases it as soon as they can't show states any more: driving
  revoked, handed to someone else or given up, showing turned off, or their invite revoked. An
  expiry announces nothing, so it also checks every 30 seconds. A command that reaches the app just
  after its sender lost the role is released at once.
- Known and left: holders are kept by Kstate, not read from the app. If the app restarts while the
  Owner holds an override, the Driver is refused on that state until the Owner shows or releases
  it again.
