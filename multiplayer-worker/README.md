# LUDO ARENA Multiplayer Worker

Cloudflare Workers + SQLite-backed Durable Objects backend for Classic Ludo online rooms.

## Implemented

- Guest session issuance with short-lived HS256 tokens (24-hour expiry).
- Durable guest-session rate limiter: 10 requests per IP per 10-minute window.
- Authenticated room creation and room snapshots.
- One SQLite-backed Durable Object per six-character room code.
- Hibernatable WebSocket room connections.
- Room capacity enforcement (2–4 players).
- Host-only game start.
- Server-generated dice using Web Crypto random bytes with rejection sampling.
- Server-authoritative token movement, captures, safe squares, exact finish, extra rolls and three-sixes penalty.
- Monotonic game-state versions and duplicate action IDs.
- Per-player action rate limit (30 actions per minute).
- 24-hour room expiry alarm.
- Vitest tests for game rules, session tokens and HTTP API contracts.

## Local development on Windows 10

Requirements: Node.js 22 LTS and npm. A Cloudflare account is only required for deployment.

1. Open PowerShell in the multiplayer-worker folder.
2. Install dependencies:

~~~powershell
npm install
~~~

3. Copy the local secret template:

~~~powershell
Copy-Item .dev.vars.example .dev.vars
~~~

Generate a strong secret:

~~~powershell
node -e "console.log(require('node:crypto').randomBytes(48).toString('base64'))"
~~~

Put it in .dev.vars after SESSION_SIGNING_SECRET=. Never commit .dev.vars.

4. Run checks:

~~~powershell
npm test
npm run typecheck
~~~

5. Start the local Worker:

~~~powershell
npm run dev
~~~

Health endpoint: http://localhost:8787/health

## API

### Create a guest session

POST /v1/auth/guest

JSON body:

~~~json
{ "displayName": "Player One" }
~~~

Returns playerId, displayName, sessionToken and expiresAt.

### Create a room

POST /v1/rooms with Authorization: Bearer SESSION_TOKEN.

JSON body:

~~~json
{ "maxPlayers": 4 }
~~~

Returns a room snapshot and a WebSocket path, for example /v1/rooms/ABCD23/ws.

### Read a room

GET /v1/rooms/ROOM_CODE with the bearer token.

### Join the WebSocket

Connect to the returned path using WSS in production and include the bearer token in the HTTP Upgrade request's Authorization header. After the socket opens, send:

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

The server binds the socket to the authenticated identity and checks that the supplied playerId matches it.

### Start a game

Only the host can send:

~~~json
{ "type": "room.start", "payload": {} }
~~~

At least two players must have joined.

### Submit game actions

Dice roll:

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

Token move:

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

The client never submits a dice result. The server validates turn ownership and movement, then broadcasts game.state with the canonical state and next version.

## Manual deployment (not performed by this change)

1. Review current Cloudflare plan limits and Durable Objects pricing.
2. Authenticate Wrangler with npx wrangler login.
3. Set the production signing secret:

~~~powershell
npx wrangler secret put SESSION_SIGNING_SECRET
~~~

4. Deploy:

~~~powershell
npm run deploy
~~~

5. Verify /health and configure the Android API base URL and WSS URL template.

No Cloudflare account resource, production secret or deployed endpoint is included in this repository. Deployment must be performed by the account owner. A free plan is not unlimited capacity; monitor Durable Object requests, SQLite rows read/written, active connection duration and Worker CPU before public launch.
