# LUDO ARENA — Android Offline Board Games

Android-first offline board-game platform. Phase 1 delivers a Kotlin/Jetpack Compose foundation and a playable Classic Ludo Pass & Play MVP.

## Phase 1 status
- [x] Android Gradle project (Kotlin 2.1.20, AGP 8.9.2, Compose)
- [x] Android 8.0+ baseline (minSdk 26)
- [x] Material 3 dark/light theme (follows system)
- [x] Home, Games, Play, Profile and Settings navigation
- [x] Room-backed local player profile
- [x] Pure Kotlin Classic Ludo engine
- [x] Four-player Pass & Play MVP; 2–4 player engine support
- [x] Dice, six-to-enter, safe squares, captures, exact finish, bonus six and three-sixes penalty
- [x] Engine unit tests
- [x] WebSocket-first Android transport foundation (backend integration pending)
- [ ] Cloudflare Worker / Durable Object backend
- [ ] Server-authoritative online game rules and matchmaking
- [ ] Bluetooth / Wi-Fi Direct / LAN (later milestone)
- [ ] Full traditional board artwork and 3D renderer (later milestone)
- [ ] Remaining mini-games (later milestone)

## Build on Windows 10
1. Install Android Studio, Android SDK Platform 35 and JDK 17.
2. Open this repository in Android Studio and allow Gradle sync.
3. Run the `app` configuration on an Android 8.0+ device or emulator.
4. Build with **Build → Make Project**.

For command-line tasks, generate a wrapper once with Gradle 8.11.1: `gradle wrapper --gradle-version 8.11.1`. Then run `gradlew.bat testDebugUnitTest` and `gradlew.bat assembleDebug`.

Initial setup needs internet to download Gradle and Maven dependencies. Core gameplay has no runtime backend, account, API key or internet permission requirement beyond the app's optional online transport permission.

## Classic Ludo MVP rules
- 2–4 players, four tokens each.
- Six required to leave the yard.
- Shared 52-square track plus six-square home lane.
- Exact roll required to finish; overshooting is illegal.
- Captures on non-safe squares send opponents to their yard.
- Start squares and four star squares are safe.
- Six grants another roll; three consecutive sixes forfeit the turn.
- Win by finishing all four tokens.

## Architecture
- `engine/`: Android-independent rules and immutable state.
- `data/`: Room database and local player repository.
- `network/`: WebSocket-first online transport foundation; see [Online Multiplayer](docs/ONLINE_MULTIPLAYER.md).
- `ui/`: Compose screens, navigation and theme.
- `MainActivity.kt`: application entry point.

The online transport is not yet connected to a live Cloudflare backend. The app remains playable offline without an account, API key or server. Preserve the existing repository LICENSE terms.

See `docs/PHASE_1.md` for Phase 1 scope and rule-model notes.
