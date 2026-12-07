# LUDO ARENA — Online Multiplayer

## Implementation status

The repository now contains an initial backend implementation in multiplayer-worker/ and authenticated Android transport/API clients in app/src/main/java/com/abdulraheem/ludoarena/network/.

| Capability | Status |
|---|---|
| Android REST guest-session and room-create client | Implemented |
| Android bearer-authenticated WSS transport | Implemented |
| WSS endpoint validation and bounded reconnect | Implemented |
| Cloudflare Worker health/auth/room API | Implemented in source |
| Signed short-lived guest sessions | Implemented in source |
| Durable per-IP guest-session limiter | Implemented in source |
| One SQLite-backed Durable Object per room | Implemented in source |
| Hibernatable WebSocket room connections | Implemented in source |
| Classic Ludo server-authoritative game rules | Implemented in source |
| Server-generated dice and state versions | Implemented in source |
| Worker unit/API tests | Added; CI result must be checked |
| Production Worker deployment and secrets | Not deployed/configured |
| Compose online lobby, room create/join and player roster | Implemented |
| Basic server-driven game controls (roll and token action) | Implemented |
| Visual online Ludo board and animation sync | Pending |
| End-to-end multi-device validation | Pending |
| Match recovery/rejoin UX and long-term match persistence | Pending |

Offline Pass & Play is independent and remains usable without a network or account.

## Backend layout

- multiplayer-worker/src/index.ts: HTTP API, bearer authentication and room routing.
- multiplayer-worker/src/auth.ts: HS256 session issue/verification.
- multiplayer-worker/src/guest-limiter.ts: SQLite-backed per-IP guest-session rate limiter.
- multiplayer-worker/src/room.ts: one Durable Object per room, WebSocket Hibernation API, room lifecycle and action processing.
- multiplayer-worker/src/game.ts: pure TypeScript Classic Ludo authoritative rules.
- multiplayer-worker/test/: game, token and API tests.

The Worker routes each six-character room code to a deterministic Durable Object. The Durable Object persists room metadata, player membership, game state/version and processed action IDs in its SQLite storage. WebSocket connections use the Durable Object Hibernation API so idle sockets do not require the object to remain resident in memory.

## Local Worker setup

See [multiplayer-worker/README.md](../multiplayer-worker/README.md) for full Windows 10 instructions.

1. Install Node.js 22 LTS.
2. Open PowerShell in multiplayer-worker.
3. Run npm install.
4. Copy .dev.vars.example to .dev.vars.
5. Generate a random secret and set SESSION_SIGNING_SECRET in .dev.vars.
6. Run npm test and npm run typecheck.
7. Run npm run dev and check /health.

Never commit .dev.vars or production secrets.

## HTTP API

### Guest session

POST /v1/auth/guest

~~~json
{ "displayName": "Player One" }
~~~

Returns playerId, displayName, a signed sessionToken and expiresAt. Tokens expire after 24 hours. The guest endpoint allows at most 10 session requests per IP in each fixed 10-minute window.

### Create room

POST /v1/rooms with Authorization: Bearer SESSION_TOKEN.

~~~json
{ "maxPlayers": 4 }
~~~

Classic Ludo accepts room sizes from 2 to 4. The response contains the room snapshot and WebSocket path.

### Room snapshot

GET /v1/rooms/ROOM_CODE with Authorization: Bearer SESSION_TOKEN.

### WebSocket connection

Connect to /v1/rooms/ROOM_CODE/ws using WSS in production and send the bearer token in the Upgrade request's Authorization header. After the socket opens, send:

~~~json
{
  "type": "room.join",
  "payload": {
    "roomCode": "ABCD23",
    "playerId": "player-id-from-session",
    "displayName": "Player One"
  }
}
~~~

The server verifies that the playerId equals the authenticated token subject. The display name used for the room comes from the signed session, not from the client message.

### Room and game events

Client events:

| Event | Payload | Authorization |
|---|---|---|
| room.join | roomCode, playerId, displayName | Authenticated room member |
| room.start | empty object | Room host only; minimum two joined players |
| room.leave | empty object | Authenticated room member |
| game.action | actionId, expectedVersion, action | Current player whose turn it is |

Game action examples:

~~~json
{
  "type": "game.action",
  "payload": {
    "actionId": "unique-action-id-0001",
    "expectedVersion": 1,
    "action": { "type": "dice.roll" }
  }
}
~~~

~~~json
{
  "type": "game.action",
  "payload": {
    "actionId": "unique-action-id-0002",
    "expectedVersion": 2,
    "action": { "type": "token.move", "tokenId": "player-id_t0" }
  }
}
~~~

Server events include transport.ready, room.joined, room.player_joined, room.player_left, game.state, game.ack, game.rejected, server.error and room.closed.

## Authoritative rules and anti-cheat boundary

The client never submits a trusted dice result. The server generates dice using Web Crypto random bytes with rejection sampling. It validates:

- Authenticated player identity and room membership.
- Room capacity, host-only game start and current turn ownership.
- Six-to-enter, token movement bounds and exact home-lane finish.
- Safe squares, captures, bonus rolls and three consecutive sixes.
- Action IDs for duplicate submissions and expected state version for stale actions.

Every accepted action updates the persisted game state and increments its version. The server broadcasts the canonical state. Clients should render that state and never decide online match outcomes locally.

The game state model follows the Android MVP: token progress -1 for yard, 0–51 for the shared track and 52–57 for home lane/finish.

## Security and operational controls

- HS256 signing secret is a Worker secret, not a source-controlled variable.
- Session tokens expire after 24 hours.
- Guest session creation is rate-limited by a Durable Object using a hashed client IP key.
- Room capacity is hard-limited to 2–4 players.
- WebSocket messages are limited to 8 KiB.
- Player actions are limited to 30 per player per minute.
- Duplicate action IDs are idempotently acknowledged.
- Room state is stored in Durable Object SQLite storage.
- Rooms expire after 24 hours.
- Internal errors are returned as generic responses; structured errors are logged.
- CORS is enabled for the simple JSON API; production web clients should narrow allowed origins if a browser frontend is added.

These controls are an initial baseline, not a full anti-abuse or commercial launch security audit. Before public release, add edge-level rate limiting/bot controls, token revocation strategy, abuse monitoring, privacy review and penetration testing.

## Reconnect and recovery

The Android WebSocket client resends its last room.join event after reconnect. The Durable Object restores room state from SQLite and sends a fresh room.joined snapshot. The Compose lobby consumes room.joined and game.state events to refresh its player roster, current game state and version. Full visual board restoration, animation reconciliation and polished user-facing reconnect/rejoin states remain pending. End-to-end recovery still needs multi-device testing.

## Android integration example

After creating a guest session and room through MultiplayerApi, construct the client using the Worker hostname and room code:

~~~kotlin
val config = MultiplayerConfig(
    webSocketUrl = "wss://YOUR-WORKER.workers.dev/v1/rooms/{roomCode}/ws",
    sessionToken = guestSession.sessionToken,
    roomCode = room.roomCode
)
val client = LudoWebSocketClient(config)
client.connect()
~~~

Wait for ConnectionState.Connected before sending the initial room.join event. Keep the session token in memory where possible and never log it. The Compose lobby and basic server-driven controls are integrated through the Games screen. The online mode currently displays player/state information and token action buttons; a visual online board and animation synchronization remain pending.

## Deployment

Deployment is intentionally not performed by repository automation. The account owner must:

1. Review the current Cloudflare plan and Durable Objects limits/pricing.
2. Run npx wrangler login from multiplayer-worker.
3. Set SESSION_SIGNING_SECRET with npx wrangler secret put SESSION_SIGNING_SECRET.
4. Run npm run deploy.
5. Verify /health and exercise guest-session, room-create and multi-client WebSocket flows.
6. Configure the Android API and WSS endpoint without committing credentials.

A Cloudflare free plan is not unlimited capacity. Monitor Worker CPU, requests, Durable Object active duration, SQLite rows read/written and storage before public launch.

## WebRTC, STUN and TURN

WebRTC, STUN and TURN are intentionally excluded from Ludo game-state transport. WebSocket remains the primary authoritative channel. Consider WebRTC only for an optional media feature such as voice chat. If introduced, issue short-lived TURN credentials from the backend; never embed permanent TURN credentials in the APK.


## Android online board

The online multiplayer screen renders the current board using `OnlineLudoBoard`. It consumes the latest `game.state` snapshot from the Worker and projects each player's server-provided `startIndex` and token `progress` onto the board. It does not call the local `LudoEngine` and does not decide legal moves. Dice rolls and token moves remain server actions tagged with the current state version.

The existing offline `PlayScreen` and local rules engine are unchanged. Token movement interpolation, board accessibility semantics and deployed multi-device validation remain follow-up work.
