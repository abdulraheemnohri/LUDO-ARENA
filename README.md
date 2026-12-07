# LUDO ARENA — Android Offline Board Games

LUDO ARENA is an Android-first board-game app built with Kotlin and Jetpack Compose. Classic Ludo Pass & Play remains available offline. The app includes local Classic Ludo and playable offline Tic Tac Toe and Snakes & Ladders, plus an initial Cloudflare multiplayer backend and online Classic Ludo lobby/board source. The Worker is not deployed and online play still needs multi-device validation.

## Project master brief

See [Project Details & Master Implementation Prompt](docs/PROJECT_DETAILS_AND_MASTER_PROMPT.md) for the complete product requirements, architecture guardrails, acceptance criteria and remaining roadmap.

## Implemented

- [x] Android Gradle project using Kotlin 2.1.20, AGP 8.9.2 and Jetpack Compose
- [x] Android 8.0+ baseline (minSdk 26)
- [x] Material 3 dark/light theme following the system setting
- [x] Home, Games, Play, Profile and Settings navigation
- [x] Room-backed local player profile, saved match snapshots and persistent local preferences
- [x] Automatic Pass & Play save/restore after app restarts
- [x] Local match history (latest 20), resume and delete controls
- [x] Versioned match snapshot codec with validation and round-trip tests
- [x] Sound and haptic feedback for dice rolls and token moves
- [x] Persisted multiplayer defaults: Worker URL, player name and room capacity
- [x] Playable offline Tic Tac Toe with pure Kotlin rules, win/draw detection and unit tests
- [x] Playable offline Snakes & Ladders (2–4 players), fixed snakes/ladders, exact-100 win rule and unit tests
- [x] Transport-neutral multiplayer contract with versioned message envelopes, host-authority guard and protocol validation tests
- [x] Pure Kotlin Classic Ludo rules engine and 2–4 player Pass & Play with local match persistence
- [x] Dice, six-to-enter, safe squares, captures, exact finish, bonus six and three-sixes penalty
- [x] JVM unit tests for local game rules, multiplayer configuration and match snapshot serialization
- [x] Authenticated Android REST client for guest sessions and room creation
- [x] WSS client with bearer authentication, room join, host start, action submission and bounded reconnect
- [x] Compose online lobby with guest session, room creation/join, player roster and host start
- [x] Basic server-driven online match controls for dice rolls and legal token selection
- [x] Cloudflare Worker API source for guest sessions, room creation and room snapshots
- [x] SQLite-backed Durable Objects for per-room coordination and hibernatable WebSockets
- [x] Server-authoritative Classic Ludo rules, secure server dice, state versions and duplicate action handling
- [x] Worker tests for game rules, session tokens and API contracts
- [x] GitHub Actions workflows for Android and Worker validation

## Not complete / next work

- [ ] Deploy Worker and configure a production signing secret and WSS endpoint
- [x] Source-level online Ludo board renderer synchronized from canonical server snapshots
- [ ] Visual QA of online board across devices and player/color permutations
- [ ] End-to-end multi-device WebSocket tests against a deployed preview
- [ ] Polish reconnect/resume UX, player rejoin policy and match persistence across room expiry
- [ ] Stronger guest abuse controls (for example, edge-level rate limits / bot challenge) before public launch
- [ ] LAN socket/discovery adapter, Bluetooth and Wi-Fi Direct multiplayer (shared transport contract is now defined)
- [ ] Implement remaining game engines (Checkers, Chess, Dominoes, Carrom)
- [ ] Full production board artwork, accessibility/device QA and additional mini-games
- [ ] Release signing, privacy policy and store metadata

Snakes & Ladders is an offline local game; it does not require the online backend. The backend implementation is source code only. No Cloudflare account resources, production secrets or public multiplayer endpoint are committed or deployed. Do not advertise online multiplayer as available until deployment, Android UI integration and end-to-end tests are complete.

## Build Android app on Windows 10

1. Install Android Studio.
2. Install JDK 17 and Android SDK Platform 35 (including Build Tools 35.0.0).
3. Open the repository in Android Studio and allow Gradle sync to finish.
4. Run the app configuration on an Android 8.0+ device or emulator.

For command-line builds, generate the Gradle wrapper once if it is not already present:

~~~bat
gradle wrapper --gradle-version 8.11.1
~~~

Then run from the repository root:

~~~bat
gradlew.bat testDebugUnitTest
gradlew.bat assembleDebug
~~~

The debug APK is normally written to app/build/outputs/apk/debug/app-debug.apk.

Initial setup requires internet access to download Gradle and Maven dependencies. Once dependencies are cached, Gradle can use offline mode where possible.

## Run the multiplayer Worker locally

Requirements: Node.js 22 LTS and npm.

~~~powershell
cd multiplayer-worker
npm install
Copy-Item .dev.vars.example .dev.vars
# Set a strong SESSION_SIGNING_SECRET in .dev.vars
npm test
npm run typecheck
npm run dev
~~~

See [Multiplayer Worker setup](multiplayer-worker/README.md) and [Online Multiplayer architecture](docs/ONLINE_MULTIPLAYER.md).

## Classic Ludo rules

- 2–4 players, four tokens per player.
- A six is required to move a token out of the yard.
- Shared 52-square track plus six-square home lane.
- Exact roll required to finish; overshooting is illegal.
- Captures on non-safe squares send opposing tokens to their yard.
- Start squares and four star squares are safe.
- Six grants another roll; three consecutive sixes forfeit the turn.
- First player to finish all four tokens wins.

## Architecture

- app/engine: Android-independent local game rules.
- app/data: Room database, local profile, versioned match snapshots, match history and local preferences.
- app/network: REST API and authenticated WebSocket transport.
- app/ui: Compose screens, navigation and theme.
- multiplayer-worker/src: Cloudflare Worker API, authentication, guest limiter and room Durable Objects.
- multiplayer-worker/test: Worker-runtime and pure game-rule tests.

## CI

GitHub Actions runs Android unit tests/debug APK builds and Worker type-check/tests. A queued or running job is not a passing build. See [Android CI](.github/workflows/android-ci.yml).

## Project principles

- Offline gameplay remains usable without online services.
- The server is authoritative for online dice, turns, movement, captures and win outcomes.
- Use HTTPS/WSS for production transport.
- Never ship privileged API keys, signing secrets or permanent TURN credentials in the APK.
- Classic Ludo rooms are limited to 2–4 players. A wider multiplayer platform capacity target is separate and requires load testing.
- A Cloudflare free plan is not an unlimited capacity guarantee; monitor actual usage and current plan limits.
- Preserve the repository's existing LICENSE terms.
