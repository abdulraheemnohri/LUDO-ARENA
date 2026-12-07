# LUDO ARENA — Project Details & Master Implementation Prompt

Updated: 2026-12-07  
Repository: https://github.com/abdulraheemnohri/LUDO-ARENA  
Target: Android-first, offline-first board-game platform

This document is the canonical project brief for future development sessions. Read it together with `README.md`, `docs/PROJECT_REVIEW.md`, and `docs/ONLINE_MULTIPLAYER.md` before changing code.

## Product vision

Build LUDO ARENA as a polished, reliable board-game arena. The first release is Android, with future Windows and other platform support kept possible through a platform-independent rules/domain layer. The app must remain useful without an account, internet connection, paid API, or subscription.

### Product goals

- Classic Ludo for 2–4 players with correct, deterministic rules.
- Local Pass & Play with persistent match save/restore.
- Online private rooms using server-authoritative game state.
- Future local network and nearby multiplayer: LAN/Wi-Fi, Wi-Fi Direct, Bluetooth, or Nearby Connections where supported.
- A catalog of additional board and party games, each backed by a real tested engine before it is advertised as playable.
- Responsive, modern Android UI, accessible controls, adaptive portrait/landscape layouts, animations, audio/haptics and customizable settings.
- Profiles, statistics, achievements, optional bot opponents and durable match history.
- Free-to-play, with optional voluntary donations; donations must never gate gameplay.
- Free/open-source development tools and cost-aware hosting. Cloudflare free-tier capacity must never be described as unlimited.

## Technical architecture

### Android client

- Kotlin, Jetpack Compose, Material 3.
- Min SDK 26, compile/target SDK per current project configuration.
- Room for local profiles, preferences and match snapshots; use explicit migrations and migration tests.
- Keep domain rules in pure Kotlin without Android imports.
- Use repositories between persistence/network sources and UI.
- Use lifecycle-aware state collection, structured coroutines and clear loading/error/empty states.
- UI must support small phones, large phones, tablets, portrait and landscape without clipping or hidden actions.
- Never place secrets, privileged server keys or permanent relay credentials in the APK.

### Online service

- Cloudflare Worker API with SQLite-backed Durable Objects, one room coordinator per room.
- HTTPS/WSS only in production.
- Server owns dice generation, turn validation, token movement, captures, wins and canonical state versions.
- Client submits intents/actions only; it must never submit a dice result or authoritative game state.
- Authenticate guest sessions with short-lived signed tokens; signing secret remains a Worker secret.
- Validate input, room capacity, action IDs, expected state version, action rate and reconnect identity.
- Add stronger anti-abuse protection before public launch, and document any service cost/limit.
- Cloudflare deployment is user/account-owner action; never claim deployed until health and multi-device tests pass.

### Shared game/domain layer

- Rules must be deterministic and unit tested.
- Add a versioned save/network schema with validation and backward-compatible migrations.
- Render board state from the domain/server snapshot; do not create a second competing game state in UI.
- Online board must render only canonical server snapshots and reconcile by monotonically increasing state version.

## Classic Ludo requirements

- 2–4 players, four tokens each.
- Six required to leave yard.
- 52-square shared loop and six-square home lane; finish progress is 57.
- Exact roll required to finish.
- Captures on non-safe squares send opponents to yard.
- Safe squares include start squares and designated star squares as defined in the engine.
- Rolling six grants another roll; three consecutive sixes forfeit the turn.
- Capture and reaching finish grant bonus roll according to the existing rules.
- First player to finish all four tokens wins.
- Rule changes require unit tests and consistency between local engine and Worker implementation.

## Feature acceptance criteria

A feature is complete only when:
1. Source code exists and is wired into the actual app/workflow.
2. Validation and error states are implemented.
3. Automated tests cover normal, edge and failure cases.
4. CI passes on the resulting application-code commit.
5. Manual/device-only checks are explicitly recorded as pending if not performed.
6. README and project review accurately describe the state.
7. No placeholder or simulated behavior is marketed as finished.

## Current verified/source status

### Implemented in source

- Android Compose app shell and Home/Games/Play/Profile/Settings screens.
- Local Classic Ludo engine and Pass & Play.
- Room-backed local profile and saved match snapshots.
- Latest 20 local matches with resume/delete.
- Versioned JSON snapshot codec with bounds validation and unit tests.
- Sound/haptic preference persistence and dice/token feedback.
- Guest session and authenticated REST/WebSocket transport source.
- Cloudflare Worker room API and authoritative rules source.
- Durable Object room coordination, guest token signing, action IDs, state versions and Worker tests.
- Online lobby, room create/join, roster, host start and server-driven dice/token actions.
- Persisted multiplayer defaults: Worker URL, display name and room capacity; loaded by the online screen.
- Manual room reconnect action and monotonic snapshot version guard.
- Online board renderer draws canonical server snapshots; CI and device visual QA are required for release confidence.
- Playable offline Tic Tac Toe with pure Kotlin rules, Compose UI, navigation, row/column/diagonal win and draw detection, and JVM tests.
- Playable offline Snakes & Ladders with 2–4 players, fixed snake/ladder map, exact-roll-to-100 rule, overshoot handling, scrollable board UI and JVM tests.
- Transport-neutral multiplayer contract with protocol-versioned envelopes, message bounds, host/client roles, monotonic authoritative snapshot guard and unit tests.
- CI workflow for Android JVM tests/debug APK and Worker checks.

### Not complete / must not be represented as complete

- Worker deployment and production secret configuration.
- End-to-end online play across multiple physical devices.
- Reconnect/rejoin edge cases, duplicate session handling and durable online history beyond room expiry.
- Concrete LAN host/join, Wi-Fi Direct, Bluetooth or Nearby Connections adapters (shared transport contract exists).
- Additional game engines for Checkers, Chess, Dominoes and Carrom (Tic Tac Toe and Snakes & Ladders are playable).
- AI/bot opponents.
- Achievements and comprehensive player statistics.
- Polished 2D board artwork, final icon/splash and 3D rendering.
- Full animations and reduced-motion behavior.
- Accessibility/TalkBack, screen rotation and device-size QA.
- Instrumentation/UI tests and Room migration tests.
- Localization, privacy policy, store listing and release signing.
- Production donation flow (optional, non-blocking).
- Security/abuse review and operational monitoring for public rooms.

## Remaining implementation roadmap

Work in small vertical slices. Do not attempt to claim every roadmap item is complete in one giant commit.

### P0 — Online board and reliability
- Verify the new online board compiles and draws correctly from Worker state.
- Test 2–4 players, color/start index mapping, yard, loop, home lane, finish and overlapping tokens.
- Make board and controls fit compact devices and landscape.
- Add snapshot version guards, stale-action handling, reconnect snapshot reconciliation and player rejoin policy.
- Add UI tests or a reproducible manual test checklist.

### P1 — Online launch readiness
- Add Worker preview deployment instructions and health-check workflow without storing secrets.
- Test guest token expiry, invalid token, full room, wrong host, stale version, duplicate action and disconnect.
- Add edge rate-limit/bot challenge guidance and abuse reporting/room closure.
- Extend match persistence/recovery and player-facing online history only after storage/expiry design is agreed.
- Verify real multi-device gameplay before enabling public launch claims.

### P2 — Local networking
- Shared `GameTransport` contract, protocol-versioned envelopes, peer/status flows and host-authority snapshot guard are implemented.
- Implement LAN host/join (discovery, pairing code, host authority, local-only networking) against this contract.
- Implement LAN host/join first (discovery, pairing code, host authority, local-only networking).
- Add Wi-Fi Direct/Bluetooth/Nearby adapters behind that interface, with capability checks and permission flows.
- Do not duplicate game rules; host runs authoritative engine and clients render snapshots.
- Add transport integration tests and permission-denied/offline fallback.

### P3 — Game library
- Tic Tac Toe and Snakes & Ladders are implemented as playable offline games.
- Select the next additional game one at a time.
- Implement pure rules engine, state model, save codec, tests, UI and catalog availability together.
- Keep unimplemented catalog cards clearly marked “Coming soon” or disabled.
- Candidate games: Tic-Tac-Toe, Checkers, Snakes & Ladders, Dominoes, Carrom, Chess. Prioritize by scope and testability.

### P4 — Profile, progression and bots
- Track completed games, wins, losses, draws, play time and per-game statistics from trusted local/server results.
- Add achievements with deterministic unlock rules and tests.
- Add optional difficulty-based bots for supported games; keep offline and non-paywalled.
- Make profile data export/delete behavior clear.

### P5 — UX, accessibility and release
- Add board/token animations with a reduced-motion setting that actually changes behavior.
- Improve responsive layout, typography, contrast, color-blind cues and TalkBack semantics.
- Add icon/splash, localization, privacy policy, app metadata and crash diagnostics opt-in.
- Create release signing instructions and reproducible release workflow; never commit signing keys.
- Add optional donation support with no gameplay restriction.

## Master prompt for future implementation

> You are the senior Android/Kotlin engineer and game-systems architect continuing the existing LUDO ARENA repository. First inspect the current source, README, project review, master prompt and CI. Do not recreate the project or replace working files blindly.
>
> Implement the next highest-priority unfinished vertical slice from the roadmap. Work directly in the existing repository structure and preserve current APIs, architecture, Room migrations, rules, user data and license. Use Kotlin/Compose/Material 3 for Android and pure Kotlin for game logic. Keep offline Pass & Play functional with no network requirement.
>
> For online play, treat the Cloudflare Worker as the only authority for dice, turns, moves, captures and wins. Render the canonical server state, handle version conflicts and reconnects, and never fake multiplayer or hardcode successful server responses. For local network transports, use the same message contract and host-authoritative model.
>
> Include every required production source file, imports, dependencies, navigation wiring, persistence, validation, error/loading/empty states, tests, and documentation. Do not leave TODO stubs, placeholder buttons, dead settings, or fake features. If a platform or account action cannot be completed from code, provide exact owner-run instructions and label it pending.
>
> Run the relevant tests and build/CI. Fix failures before reporting. Report exact files/commits changed, checks that actually passed, APK artifact only if one was generated, and remaining manual/device/deployment checks. Update README and `docs/PROJECT_REVIEW.md` to match reality. Never claim a feature, deployment, test or device validation that has not happened.
