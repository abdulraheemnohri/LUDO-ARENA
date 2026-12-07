# LUDO ARENA — Project Review

Review date: 2026-12-07  
Target: Android-first, offline-first board-game application  
Current release line: 0.1.x

## Executive summary

The repository is a valid early-stage Android application foundation with one playable game mode: Classic Ludo Pass & Play. It has a Kotlin rules engine, a Compose UI, a Room-backed local player profile, a WebSocket transport client foundation, and unit tests.

It is **not yet a complete multiplayer game platform**. There is no deployed multiplayer server, no Bluetooth/Wi-Fi Direct/LAN peer transport, no persistent match save/resume, no completed mini-games, no 3D renderer, and no release signing pipeline. These are roadmap items, not completed features.

## Implemented and present in source

| Area | Current state |
|---|---|
| Android app shell | Kotlin, Jetpack Compose, Material 3 |
| Navigation | Home, Games, Play, Profile, Settings bottom navigation |
| Theme | System dark/light theme |
| Local profile | Room database and editable display name |
| Classic Ludo engine | 2–4 players, four tokens each, dice, six-to-enter, captures, safe squares, exact finish, extra six, three-sixes penalty |
| Local gameplay | Pass & Play on one device |
| Board UI | Compose Canvas 15×15-style board and token display |
| WebSocket client | WSS-only configuration, OkHttp transport, connection StateFlow, incoming event SharedFlow, reconnect policy |
| Tests | JVM unit tests for core Ludo rules and WebSocket config |
| CI | GitHub Actions unit-test and debug-APK workflow |

## Review findings

### High priority

1. **Online transport is not connected to the app flow.** The WebSocket client exists as a reusable foundation, but no screen creates/owns it, no server endpoint is configured, and no server implementation exists. Do not advertise online matchmaking as available.
2. **No peer-to-peer offline multiplayer yet.** Bluetooth, Wi-Fi Direct, Nearby Connections and LAN host/join are not implemented. Pass & Play is the only verified offline multiplayer mode.
3. **Match state is not persisted.** The app stores a player profile only. Closing the app loses the current match.
4. **Build verification must remain green.** The CI setup was failing before compilation because the SDK setup attempted to install the retired `tools` package. The workflow now explicitly installs `platform-tools` and Android 35 packages; the new run must confirm compilation and tests.

### Medium priority

5. **Settings are locally persisted but not fully integrated.** Sound, haptics and reduced-motion preferences are saved on-device. Gameplay sound/haptic feedback and reduced-motion animation behavior are not yet wired to these values.
6. **Game library is a catalogue, not a suite.** Snakes & Ladders, Tic Tac Toe, Chess, Checkers, Dominoes and Carrom are labelled Coming Soon and have no game engines.
7. **Board rendering needs visual QA.** It is a functional early Canvas board, not final production artwork. Validate cell geometry, token stacking, safe-square markers, small-screen sizing, landscape layout and color contrast on real devices.
8. **Profile is minimal.** It saves a local display name, but avatar selection, statistics updates, achievements and match history are not implemented.
9. **No automated UI/device tests.** Current coverage is JVM unit tests. Compose navigation, rotation, accessibility, TalkBack and Android lifecycle behavior need instrumentation tests.

### Later release work

10. Production multiplayer backend, room lifecycle, authoritative server rules, authentication, rate limiting and abuse protection.
11. Bluetooth, Wi-Fi Direct and LAN adapters with discovery, pairing, reconnect and host migration.
12. Match save/resume, history, statistics, achievements and optional bot opponents.
13. Additional mini-games and optional 3D presentation.
14. Localization, accessibility pass, app icon/splash assets, privacy policy and store metadata.
15. Release build signing, versioning, crash diagnostics (opt-in), and a reproducible release workflow.
16. Donation support can be added without ads or subscriptions; payment integrations should be optional and never block offline play.

## Architecture guardrails

- Keep the rules engine pure Kotlin and independent of Android APIs.
- Treat any future online server as authoritative: clients submit actions, never trusted dice outcomes or canonical state.
- Keep offline play fully functional without accounts, API keys or network access.
- Use WSS for internet multiplayer. Never embed privileged server secrets in the APK.
- Use Android runtime permissions only for the local connectivity feature that needs them; explain why they are requested.
- Persist schema changes with Room migrations and add migration tests.
- Add tests for every new rules change before UI integration.

## Recommended next milestones

1. **Stabilize build:** CI must complete JVM tests and assemble a debug APK.
2. **Finish local gameplay UX:** board geometry and token selection polish, match reset/quit confirmation, accessibility and device-size QA.
3. **Persist matches and settings:** Room match snapshots plus durable preferences.
4. **Offline device multiplayer:** implement LAN host/join first, then Bluetooth and Wi-Fi Direct adapters behind a shared transport interface.
5. **Online backend:** deploy an authoritative room service only after protocol tests and abuse controls are ready.
6. **Mini-games and 3D:** add one game at a time with separate rules engines and tests.

## Verification policy

A feature is marked complete only when its implementation exists in the repository and the relevant automated or manual test has been run. A queued or running GitHub Actions job is not a passing build. A transport interface is not a working network connection, and a client library is not a deployed backend.
