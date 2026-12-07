# LUDO ARENA — Android Offline Board Games

Android-first offline board-game platform. The current main branch contains the Phase 1 foundation and Phase 2 Classic Ludo board/setup improvements.

## Implemented
- [x] Android Gradle project (Kotlin 2.1.20, AGP 8.9.2, Compose)
- [x] Android 8.0+ baseline (minSdk 26)
- [x] Material 3 dark/light theme (follows system)
- [x] Home, Games, Play, Profile and Settings navigation
- [x] Room-backed local player profile
- [x] Pure Kotlin Classic Ludo engine and JUnit test sources
- [x] 2–4 player Pass & Play setup with editable names
- [x] Custom 15×15-style traditional board drawing in Compose Canvas
- [x] Dice, six-to-enter, safe squares, captures, exact finish and three-sixes penalty
- [x] GitHub Actions Android build/test workflow (validation currently running)
- [ ] Bluetooth / Wi-Fi Direct / LAN
- [ ] 3D renderer and advanced effects
- [ ] Remaining mini-games

## Build on Windows 10
1. Install Android Studio, Android SDK Platform 35 and JDK 17.
2. Open this repository in Android Studio and allow Gradle sync.
3. Run the `app` configuration on an Android 8.0+ device or emulator.
4. Build with **Build → Make Project**.

For command-line tasks, generate a wrapper once with Gradle 8.11.1: `gradle wrapper --gradle-version 8.11.1`. Then run `gradlew.bat testDebugUnitTest` and `gradlew.bat assembleDebug`.

Initial setup needs internet to download Gradle and Maven dependencies. Core gameplay has no runtime backend, account, API key or internet permission.

## Classic Ludo MVP rules
- 2–4 players, four tokens each.
- Six required to leave the yard.
- Shared 52-square track plus six progress steps to finish.
- Exact roll required to finish; overshooting is illegal.
- Captures on non-safe squares send opponents to their yard.
- Start squares and four star squares are safe.
- Six grants another roll; three consecutive sixes forfeit the turn.
- Win by finishing all four tokens.

## Architecture
- `engine/`: Android-independent rules and immutable state.
- `data/`: Room database and local player repository.
- `ui/`: Compose screens, navigation, theme, game setup and board renderer.
- `MainActivity.kt`: application entry point.

Phase 2 improves the local play flow with player-count selection, editable player names and a 15×15-style board renderer. Bluetooth/Wi-Fi multiplayer, a production-accurate board polish pass, 3D rendering and additional mini-games remain future work.

See `docs/PHASE_1.md` for initial architecture notes. Preserve the existing repository LICENSE terms.
