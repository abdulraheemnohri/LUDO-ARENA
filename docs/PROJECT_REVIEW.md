# LUDO ARENA — Project Review

Review date: 2026-12-07  
Target: Android-first, offline-first board-game application  
Release line: 0.1.x

## Executive summary

The repository contains a playable Classic Ludo Pass & Play MVP, a Kotlin/Compose Android app, a Room-backed local profile/preferences foundation, an authenticated Android networking layer, and an initial Cloudflare multiplayer backend implementation.

The online backend is source code, not a deployed service. The Compose online lobby now includes a board renderer driven by canonical Worker game-state snapshots. End-to-end multi-device validation, visual QA and deployment remain pending. Bluetooth, Wi-Fi Direct, LAN, additional mini-games, final board artwork and release signing also remain roadmap work.

## Implemented in source

| Area | Current state |
|---|---|
| Android app shell | Kotlin, Jetpack Compose, Material 3 |
| Navigation | Home, Games, Play, Profile, Settings |
| Local profile/preferences | Room-backed local data |
| Classic Ludo engine | 2–4 players, dice, six-to-enter, captures, safe squares, exact finish, bonus six and three-sixes penalty |
| Tic Tac Toe | Playable offline 2-player game with pure Kotlin rules, win/draw detection and unit tests |
| Snakes & Ladders | Playable offline 2–4 player game; fixed ladder/snake transitions, exact 100 rule, Compose board and pure Kotlin tests |
| Local gameplay | Pass & Play on one device with automatic Room-backed save/restore |
| Match history | Last 20 local matches, resume and delete actions |
| Gameplay preferences | Sound and haptic preferences persisted and applied to dice/token actions; reduced-motion preference stored |
| Snapshot safety | Versioned JSON codec with bounds validation and round-trip tests |
| Board UI | Compose Canvas board and token display |
| Android online API | Guest session and room creation REST client |
| Android WebSocket | WSS-only URL, bearer token, join, start, actions, inbound events and bounded reconnect |
| Multiplayer settings | Saved Worker URL, default display name and room capacity are editable in Settings and loaded by Online Multiplayer |
| Online Compose UI | Guest session, room creation/join, player roster, host start, server-driven dice/token actions, canonical online board, manual reconnect and stale snapshot guard |
| Cloudflare Worker | Health, guest session, room create and room snapshot routes |
| Guest auth | Signed 24-hour HS256 token and per-IP Durable Object rate limit |
| Room coordination | SQLite-backed Durable Object per room and hibernatable WebSockets |
| Server rules | Secure dice, server-side turn/move validation, captures, state versioning and duplicate action IDs |
| Tests | Android JVM tests and Worker Vitest tests added |
| CI | Android tests/debug APK and Worker type-check/test jobs configured |

## Remaining findings

### High priority

1. Online UI is partially integrated. The Compose lobby supports guest sessions, create/join by room code, player roster, host start, server-driven dice/token controls, canonical snapshot board rendering, persisted connection defaults, manual reconnect and stale snapshot guard. Board visual QA, animation sync and polished recovery UX remain pending.
2. Backend is not deployed. A production Worker hostname and SESSION_SIGNING_SECRET must be configured by the account owner.
3. End-to-end validation remains pending. Run two or more Android clients against a deployed preview and verify join, host start, dice, moves, disconnect and resume.
4. Manual reconnect and snapshot restoration are wired into the lobby; stale lower-version snapshots are ignored. Animation reconciliation and polished reconnect/rejoin UX remain pending.
5. Public guest access needs stronger anti-abuse controls before launch, including edge-level rate limiting/bot challenge and a token revocation policy.

### Medium priority

6. Local Pass & Play history is implemented in Room (latest 20, resume/delete). Online room state persists in its Durable Object, but there is no player-facing online match history or durable recovery after the room's configured expiry.
7. Bluetooth, Wi-Fi Direct, Nearby Connections and LAN host/join are not implemented. Pass & Play is the only verified offline multiplayer mode.
8. Sound and haptic preferences are connected to dice/token actions. Multiplayer defaults (Worker URL, player name, room capacity) persist from Settings into the online lobby. Reduced-motion is stored but has no visible effect until gameplay animations exist; verify feedback on real devices.
9. Tic Tac Toe and Snakes & Ladders are now playable offline and have rules-engine tests. Remaining game library entries (Chess, Checkers, Dominoes, Carrom) remain placeholders without rules engines.
10. Board rendering needs visual QA for geometry, token stacking, safe-square markers, small-screen sizing, landscape layout, contrast and accessibility.
11. No Compose instrumentation/device tests yet. Add navigation, rotation, TalkBack and lifecycle tests.

### Later release work

12. LAN/Bluetooth/Wi-Fi Direct adapters behind a shared transport interface.
13. Achievements, profile statistics and optional bot opponents (local match history is implemented).
14. Additional mini-games, one rules engine and test suite at a time.
15. Final board artwork, app icon/splash assets, localization, privacy policy and store metadata.
16. Release signing, reproducible release workflow and opt-in crash diagnostics.
17. Optional donation support that does not block offline play.

## Architecture guardrails

- Keep the local rules engine pure Kotlin and independent of Android APIs.
- Keep the server authoritative for all online game outcomes.
- Keep offline play fully functional without accounts, API keys or network access.
- Use HTTPS/WSS in production and keep signing secrets in Worker secrets.
- Do not embed privileged server credentials or permanent TURN credentials in the APK.
- Persist schema changes with Room migrations and add migration tests.
- Add automated tests for every rules change before UI integration.
- Mark a feature complete only after implementation and relevant automated/manual validation.

## Recommended next milestones

1. CI passed for the implementation commit `bf78d36`: Android JVM tests, debug APK assembly/upload, Worker type-check and Worker tests. Re-run CI for any subsequent code changes.
2. Verify the new visual online Ludo board against canonical game.state snapshots on small and large devices; then synchronize token animations with state versions.
3. Polish reconnect/resume UX, duplicate-session handling and clear user-facing server errors.
4. Deploy a preview Worker under the account owner's Cloudflare account and run multi-device integration tests.
5. Extend online match recovery beyond room expiry and add player-facing online match history.
6. Complete settings integration, accessibility and board visual QA.
7. Add LAN/Bluetooth/Wi-Fi Direct and remaining mini-games in separate tested milestones.
