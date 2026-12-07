# LUDO ARENA — Online Multiplayer

## Status and scope

The Android project contains a WebSocket-first transport foundation in:

`app/src/main/java/com/abdulraheem/ludoarena/network/`

The current code provides a client transport layer. It does **not** provide a deployed multiplayer service or a playable online match yet.

| Capability | Status |
|---|---|
| Android WebSocket transport | Implemented |
| WSS URL validation | Implemented |
| Observable connection state | Implemented |
| Incoming text-message stream | Implemented |
| Bounded reconnect attempts | Implemented |
| Backend room creation and room codes | Pending |
| Authentication and session tokens | Pending |
| Server-authoritative Ludo engine | Pending |
| Matchmaking and online game UI | Pending |
| Rejoin/resume after reconnect | Pending |
| Production WSS deployment | Pending |

Offline Pass & Play does not depend on this networking layer.

## Android transport

The transport uses OkHttp WebSocket and exposes:

- `ConnectionState` through Kotlin `StateFlow`.
- Incoming text events through Kotlin `SharedFlow<String>`.
- `connect()`, `send(type, payload)`, `joinRoom(...)`, `disconnect()` and `release()`.
- A configurable heartbeat interval (25 seconds by default).
- Bounded exponential reconnect with a configurable retry limit.

The JSON message envelope is:

```json
{
  "type": "event.name",
  "payload": {}
}
```

The transport deliberately does not implement Ludo rules. The server must validate every game action and publish the canonical game state.

### Configuration example

Do not hard-code a production endpoint in source control. After a backend has been deployed, provide its WSS URL through an appropriate build configuration or app settings:

```kotlin
val client = LudoWebSocketClient(
    MultiplayerConfig(
        webSocketUrl = BuildConfig.MULTIPLAYER_WS_URL
    )
)

client.connect()

client.joinRoom(
    roomCode = "AB12CD",
    playerId = localPlayerId,
    displayName = playerName
)
```

The example assumes that `MULTIPLAYER_WS_URL` has been declared in the app's Gradle configuration. It is not currently a ready-to-use production setting, and no public endpoint is bundled with the repository.

Collect messages in a lifecycle-aware coroutine:

```kotlin
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        client.messages.collect { rawJson ->
            // Parse the server event and update application state.
        }
    }
}
```

Call `disconnect()` when leaving an online room. Call `release()` when the component that owns the client is permanently destroyed. Do not call `release()` if the same client instance is expected to be reused.

## Event contract

The following is the proposed client/server contract. It is a protocol specification, not proof that a backend handler already exists.

### Client to server

| Event | Payload | Purpose |
|---|---|---|
| `room.join` | `roomCode`, `playerId`, `displayName` | Request room membership |
| `game.action` | `actionId`, `expectedVersion`, `action` | Submit a player action |
| `room.leave` | `roomCode` | Leave a room |

### Server to client

| Event | Purpose |
|---|---|
| `room.joined` | Confirms membership and returns the current room snapshot |
| `room.player_joined` | Announces a new player |
| `room.player_left` | Announces a departure |
| `game.state` | Publishes canonical game state and monotonically increasing version |
| `game.rejected` | Rejects an invalid, stale or out-of-turn action |
| `server.error` | Returns a safe, user-displayable error code |
| `room.closed` | Indicates that the room is no longer available |

The backend implementation must define and validate exact payload schemas, field lengths, allowed values and protocol versioning before public release.

## Authoritative game rules

The server must own all trusted game state and outcomes:

1. Generate dice values on the server using a cryptographically secure random source.
2. Validate whose turn it is and whether the submitted action is legal.
3. Validate token movement, safe-square rules, captures and exact home-lane completion.
4. Apply bonus-roll and three-consecutive-sixes rules.
5. Detect wins and publish a canonical state with a monotonically increasing version.
6. Reject duplicate or stale actions using action IDs and expected state versions.

The client must never submit a dice result as trusted input. It should render the server-confirmed state rather than independently deciding an online match outcome.

## Security requirements

- Use WSS in production. The current configuration rejects plain `ws://` endpoints.
- Authenticate players with short-lived, server-issued session tokens before enabling public rooms or matchmaking.
- A player ID, display name or room code is not authentication.
- Do not place privileged API keys, signing secrets, permanent credentials or TURN credentials in the APK.
- Validate room membership and every action on the server.
- Enforce message-size limits, schema validation, per-player rate limits and room capacity limits.
- Avoid returning internal stack traces or sensitive infrastructure details to clients.
- Store only the minimum state needed for match recovery.
- Use secure token refresh/revocation and define how expired sessions are handled.

## Reconnect and recovery

The Android transport can retry a dropped connection, but reconnecting the socket does not automatically restore room membership or game state.

The backend milestone must add a secure resume flow, for example:

1. Issue a short-lived room session/resume token after successful authentication and room join.
2. On reconnect, authenticate the resume request and verify that the player still belongs to the room.
3. Send the latest canonical room snapshot and state version.
4. Let the client discard stale local state and render the server snapshot.
5. Prevent a previous or revoked resume token from restoring access.

Do not treat automatic socket reconnection as completed match recovery.

## Backend deployment direction

The planned backend is Cloudflare Workers with Durable Objects for room coordination. Before deployment, implement and test:

- WebSocket upgrade and connection lifecycle.
- Room creation, joining, leaving and expiry.
- Room capacity enforcement (Classic Ludo: 2–4 players).
- Authentication and authorization.
- Authoritative Ludo state machine and dice generation.
- Versioned state broadcasts and idempotent action handling.
- Reconnect/resume and abandoned-room cleanup.
- Rate limits, payload limits, observability and abuse protection.

Keep Cloudflare usage within the selected account's current plan limits. A free tier is not an unlimited-capacity guarantee; measure request volume, Durable Object usage, storage and connection duration before opening public access.

## WebRTC, STUN and TURN

WebRTC, STUN and TURN are intentionally not part of the current Ludo game-state transport. Keep WebSocket as the primary authoritative channel. Reconsider WebRTC only if a separate feature such as optional voice/video chat genuinely benefits from peer-to-peer media. If that happens, use short-lived TURN credentials issued by a backend; never embed permanent TURN credentials in the APK.

## Testing checklist for the online milestone

- [ ] Unit-test event serialization and parsing.
- [ ] Test valid and invalid WSS configuration.
- [ ] Test connect, disconnect, server close and reconnect exhaustion.
- [ ] Test room authorization and capacity boundaries.
- [ ] Test invalid turn, illegal movement, stale version and duplicate action rejection.
- [ ] Test server-generated dice and deterministic rule-state transitions.
- [ ] Test reconnect/resume and expired/revoked tokens.
- [ ] Run multi-client integration tests and load tests before increasing room or player limits.
- [ ] Verify the Android UI recovers cleanly from network loss and server errors.

## Current limitations

This repository does not currently include a deployed Cloudflare Worker/Durable Object backend, matchmaking service, server-side authoritative Ludo rules, a production WSS endpoint, or a complete online game UI integration. Do not advertise online multiplayer as available until those components and end-to-end tests are complete.
