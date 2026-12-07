# LUDO ARENA — Android Offline Board Games

LUDO ARENA is an Android-first board-game app built with Kotlin and Jetpack Compose. The current MVP focuses on traditional Classic Ludo with local Pass & Play. An optional WebSocket transport foundation is present for a future online mode.

## Project status

### Implemented
- [x] Android Gradle project using Kotlin 2.1.20, AGP 8.9.2 and Jetpack Compose
- [x] Android 8.0+ baseline (minSdk 26)
- [x] Material 3 dark/light theme following the system setting
- [x] Home, Games, Play, Profile and Settings navigation
- [x] Room-backed local player profile
- [x] Pure Kotlin Classic Ludo rules engine
- [x] Four-player Pass & Play MVP; engine supports 2–4 players
- [x] Dice, six-to-enter, safe squares, captures, exact finish, bonus six and three-sixes penalty
- [x] Engine unit tests for turn flow, captures, safe squares and finish conditions
- [x] WebSocket-first Android transport foundation with connection state, message stream and bounded reconnect

### Not implemented yet
- [ ] Cloudflare Worker and Durable Object room backend
- [ ] Online room creation, room codes and matchmaking
- [ ] Authentication and short-lived online session tokens
- [ ] Server-authoritative dice, turn, movement, capture and win validation
- [ ] Online game UI integration and reconnect/resume of an active room
- [ ] Deployed production WSS endpoint and backend integration tests
- [ ] Bluetooth / Wi-Fi Direct / LAN
- [ ] Full traditional board artwork, 3D renderer and additional mini-games

The transport foundation is not a complete online multiplayer service. Offline Pass & Play remains independent and does not require an account, API key or backend.

## Build on Windows 10

1. Install Android Studio.
2. Install JDK 17 and Android SDK Platform 35 (including Build Tools 35.0.0).
3. Open this repository in Android Studio and allow Gradle sync to finish.
4. Run the `app` configuration on an Android 8.0+ device or emulator.

For command-line builds, generate the Gradle wrapper once if it is not already present:

```bat
gradle wrapper --gradle-version 8.11.1
```

Then run from the repository root:

```bat
gradlew.bat testDebugUnitTest
gradlew.bat assembleDebug
```

The debug APK is normally written to:

```
app/build/outputs/apk/debug/app-debug.apk
```

Initial setup requires internet access to download Gradle and Maven dependencies. Once dependencies are cached, Gradle can use offline mode where possible.

## Classic Ludo MVP rules

- 2–4 players, four tokens per player.
- A six is required to move a token out of the yard.
- Shared 52-square track plus a six-square home lane.
- An exact roll is required to finish; overshooting is not allowed.
- Captures on non-safe squares send the captured token back to its yard.
- Start squares and four star squares are safe.
- Rolling a six grants another roll; three consecutive sixes forfeit the turn.
- The first player to finish all four tokens wins.

The rules above describe the current engine scope. Confirm any future rule variation in the engine and its tests before documenting it as supported.

## Architecture

- `engine/`: Android-independent rules and immutable game state.
- `data/`: Room database and local player repository.
- `network/`: WebSocket transport foundation; see [Online Multiplayer](docs/ONLINE_MULTIPLAYER.md).
- `ui/`: Compose screens, navigation and theme.
- `MainActivity.kt`: application entry point.

## CI

GitHub Actions workflow: [Android CI](.github/workflows/android-ci.yml).

The workflow runs unit tests and builds a debug APK. A workflow run must complete successfully before treating the tested commit as build-verified. A failed source-download/checkout step means Gradle tests and APK compilation were not reached.

## Project documentation

- [Online Multiplayer](docs/ONLINE_MULTIPLAYER.md) — transport usage, event contract, backend responsibilities and security.
- [Phase 1](docs/PHASE_1.md) — original MVP scope and rule-model notes.

## Project principles

- Offline gameplay remains usable without online services.
- The server—not the Android client—must be authoritative for online game outcomes.
- Use WSS for production transport.
- Never ship privileged API keys, permanent credentials or TURN secrets inside the APK.
- Keep Classic Ludo rooms at 2–4 players. A broader NEXORA multiplayer capacity target is separate and requires independent load testing.
- Preserve the repository's existing LICENSE terms.
