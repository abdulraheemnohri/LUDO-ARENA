# LUDO ARENA — Online Multiplayer Transport

## Current implementation

The Android app now contains a WebSocket-first transport foundation in
`app/src/main/java/com/abdulraheem/ludoarena/network/`.

- Secure WSS endpoint validation.
- OkHttp WebSocket transport with a 25-second ping interval by default.
- Observable connection state via Kotlin StateFlow.
- Incoming text events via SharedFlow.
- JSON event envelope: `{ "type": "event.name", "payload": {} }`.
- Room join event: `room.join`.
- Bounded exponential reconnect with a configurable retry limit.
- Explicit disconnect/release lifecycle methods.
- No WebRTC, STUN or TURN dependency.

## Configure an endpoint

Do not hard-code a production endpoint into source control. Supply the deployed
Cloudflare Worker WebSocket URL from a build flavor, remote configuration, or
an app-level settings screen:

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

For this example, define `MULTIPLAYER_WS_URL` in the appropriate Gradle build
configuration after the backend has been deployed. Never put privileged API
keys or permanent TURN credentials in the APK.

Collect incoming events in a lifecycle-aware coroutine:

```kotlin
lifecycleScope.launch {
    repeatOnLifecycle(Lifecycle.State.STARTED) {
        client.messages.collect { rawJson ->
            // Decode the server event and update the UI/game state.
        }
    }
}
```

Call `disconnect()` when leaving an online room and `release()` when the
owning component is permanently destroyed.

## Protocol contract

Client-to-server events:

| Type | Payload |
|---|---|
| `room.join` | `roomCode`, `playerId`, `displayName` |
| `game.action` | `actionId`, `expectedVersion`, `action` |
| `room.leave` | `roomCode` |

Server-to-client events should include:

| Type | Purpose |
|---|---|
| `room.joined` | Confirms membership and returns current room snapshot |
| `room.player_joined` | Announces a new player |
| `room.player_left` | Announces departure |
| `game.state` | Canonical authoritative game state and monotonically increasing version |
| `game.rejected` | Rejects an invalid or out-of-turn action |
| `server.error` | Safe, user-displayable error code/message |
| `room.closed` | Room is no longer available |

Every game action must be validated by the server. In particular, dice values
must be generated on the server using a cryptographically secure random source;
the client must never submit a dice result as trusted input. The server owns
turn order, token movement, captures, win detection and state versioning.

## Security and operational requirements

- Use WSS only; this client rejects plain WS endpoints.
- Authenticate players using short-lived, server-issued session tokens before
  enabling public matchmaking. Do not treat a player ID or room code as proof
  of identity.
- Validate room membership and every action server-side.
- Apply payload size limits, per-player rate limits and room capacity limits.
- Do not broadcast private session tokens or internal error details.
- Persist only the minimum state required for recovery.
- Keep Classic Ludo at 2–4 players. The wider NEXORA multiplayer platform's
  proposed 2–100 capacity is not a Ludo room setting and requires load testing.
- WebRTC, STUN and TURN remain disabled. Revisit them only for a feature such
  as optional voice chat that benefits from peer-to-peer media.

## Important scope boundary

This commit provides the Android transport client and protocol contract. It
does **not** claim that online matchmaking, Cloudflare Worker/ Durable Object
backend, authoritative server-side Ludo rules, or a deployed endpoint already
exist. Those are the next backend milestone. Offline Pass & Play remains
independent of this networking layer.
