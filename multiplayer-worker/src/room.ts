import { DurableObject } from "cloudflare:workers";
import {
  applyGameAction,
  createInitialGameState,
  type GameState
} from "./game.js";

interface RoomPlayer {
  id: string;
  name: string;
}

interface SocketAttachment {
  playerId: string;
  displayName: string;
}

interface RoomMeta {
  [key: string]: string | number | null;
  code: string;
  hostId: string;
  maxPlayers: number;
  status: "waiting" | "playing" | "closed";
}

interface RoomPlayerRecord {
  [key: string]: string | number | null;
  player_id: string;
  display_name: string;
  connected: number;
  joined_at: number;
}

interface StoredGame {
  [key: string]: string | number | null;
  state_json: string;
  version: number;
}

export interface RoomSnapshot {
  code: string;
  status: "waiting" | "playing" | "closed";
  hostId: string;
  maxPlayers: number;
  players: Array<{ id: string; name: string; connected: boolean }>;
  state: GameState | null;
  version: number;
}

const MAX_MESSAGE_BYTES = 8 * 1024;
const MAX_ACTIONS_PER_MINUTE = 30;
const ROOM_TTL_MS = 24 * 60 * 60 * 1000;

function jsonEvent(type: string, payload: unknown): string {
  return JSON.stringify({ type, payload });
}

function secureDiceRoll(): number {
  const range = 0x1_0000_0000;
  const limit = range - (range % 6);
  const value = new Uint32Array(1);
  do {
    crypto.getRandomValues(value);
  } while (value[0]! >= limit);
  return (value[0]! % 6) + 1;
}

export class RoomDO extends DurableObject<Env> {
  constructor(ctx: DurableObjectState, env: Env) {
    super(ctx, env);
    this.ctx.blockConcurrencyWhile(async () => {
      this.ctx.storage.sql.exec(`
        CREATE TABLE IF NOT EXISTS room_meta (
          singleton INTEGER PRIMARY KEY CHECK (singleton = 1),
          code TEXT NOT NULL,
          host_id TEXT NOT NULL,
          max_players INTEGER NOT NULL,
          status TEXT NOT NULL,
          created_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS room_players (
          player_id TEXT PRIMARY KEY,
          display_name TEXT NOT NULL,
          connected INTEGER NOT NULL DEFAULT 0,
          joined_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS game_state (
          singleton INTEGER PRIMARY KEY CHECK (singleton = 1),
          state_json TEXT NOT NULL,
          version INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS processed_actions (
          action_id TEXT PRIMARY KEY,
          created_at INTEGER NOT NULL
        );
        CREATE TABLE IF NOT EXISTS player_rate (
          player_id TEXT PRIMARY KEY,
          window_start INTEGER NOT NULL,
          request_count INTEGER NOT NULL
        );
      `);
    });
  }

  async createRoom(code: string, host: RoomPlayer, maxPlayers: number): Promise<RoomSnapshot> {
    if (!/^[A-Z2-9]{6}$/.test(code)) throw new Error("Invalid room code");
    if (!Number.isInteger(maxPlayers) || maxPlayers < 2 || maxPlayers > 4) {
      throw new Error("Classic Ludo room capacity must be 2 to 4");
    }
    const exists = this.ctx.storage.sql.exec(
      "SELECT code FROM room_meta WHERE singleton = 1"
    ).toArray()[0];
    if (exists) throw new Error("Room already exists");

    const now = Date.now();
    this.ctx.storage.sql.exec(
      "INSERT INTO room_meta (singleton, code, host_id, max_players, status, created_at) VALUES (1, ?, ?, ?, 'waiting', ?)",
      code, host.id, maxPlayers, now
    );
    this.ctx.storage.sql.exec(
      "INSERT INTO room_players (player_id, display_name, connected, joined_at) VALUES (?, ?, 0, ?)",
      host.id, host.name, now
    );
    await this.ctx.storage.setAlarm(now + ROOM_TTL_MS);
    return this.getSnapshot();
  }

  getSnapshot(): RoomSnapshot {
    const meta = this.ctx.storage.sql.exec<RoomMeta>(
      "SELECT code, host_id AS hostId, max_players AS maxPlayers, status FROM room_meta WHERE singleton = 1"
    ).toArray()[0];
    if (!meta) throw new Error("Room not found");

    const connectedIds = new Set<string>();
    for (const socket of this.ctx.getWebSockets()) {
      const attachment = socket.deserializeAttachment() as SocketAttachment | null;
      if (attachment?.playerId) connectedIds.add(attachment.playerId);
    }
    const players = this.ctx.storage.sql.exec<RoomPlayerRecord>(
      "SELECT player_id, display_name, connected, joined_at FROM room_players ORDER BY joined_at ASC"
    ).toArray().map((player) => ({
      id: player.player_id,
      name: player.display_name,
      connected: connectedIds.has(player.player_id)
    }));
    const game = this.ctx.storage.sql.exec<StoredGame>(
      "SELECT state_json, version FROM game_state WHERE singleton = 1"
    ).toArray()[0];

    return {
      code: meta.code,
      status: meta.status,
      hostId: meta.hostId,
      maxPlayers: meta.maxPlayers,
      players,
      state: game ? JSON.parse(game.state_json) as GameState : null,
      version: game?.version ?? 0
    };
  }

  async fetch(request: Request): Promise<Response> {
    if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") {
      return Response.json({ error: "WebSocket upgrade required" }, { status: 426 });
    }
    const playerId = request.headers.get("X-Authenticated-Player");
    const displayName = request.headers.get("X-Authenticated-Name");
    if (!playerId || !displayName) {
      return Response.json({ error: "Authentication required" }, { status: 401 });
    }
    try {
      this.getSnapshot();
    } catch {
      return Response.json({ error: "Room not found" }, { status: 404 });
    }

    const pair = new WebSocketPair();
    const client = pair[0];
    const server = pair[1];
    this.ctx.acceptWebSocket(server);
    server.serializeAttachment({ playerId, displayName } satisfies SocketAttachment);
    server.send(jsonEvent("transport.ready", { roomCode: this.getSnapshot().code }));
    return new Response(null, { status: 101, webSocket: client });
  }

  async webSocketMessage(ws: WebSocket, message: string | ArrayBuffer): Promise<void> {
    const attachment = ws.deserializeAttachment() as SocketAttachment | null;
    if (!attachment?.playerId) {
      ws.close(1008, "Missing authenticated session");
      return;
    }
    if (typeof message !== "string" || new TextEncoder().encode(message).byteLength > MAX_MESSAGE_BYTES) {
      ws.close(1009, "Message too large or unsupported");
      return;
    }

    let envelope: { type?: unknown; payload?: unknown };
    try {
      envelope = JSON.parse(message) as { type?: unknown; payload?: unknown };
    } catch {
      this.sendError(ws, "INVALID_JSON", "Message must be valid JSON");
      return;
    }
    if (typeof envelope.type !== "string" || !envelope.type || !envelope.payload || typeof envelope.payload !== "object") {
      this.sendError(ws, "INVALID_ENVELOPE", "Expected type and object payload");
      return;
    }

    try {
      switch (envelope.type) {
        case "room.join":
          this.joinPlayer(ws, attachment, envelope.payload as Record<string, unknown>);
          return;
        case "room.leave":
          this.leavePlayer(ws, attachment);
          return;
        case "room.start":
          this.startGame(ws, attachment);
          return;
        case "game.action":
          this.handleGameAction(ws, attachment, envelope.payload as Record<string, unknown>);
          return;
        default:
          this.sendError(ws, "UNKNOWN_EVENT", "Unsupported event type");
      }
    } catch (error) {
      this.sendError(
        ws,
        "ACTION_REJECTED",
        error instanceof Error ? error.message : "Action rejected"
      );
    }
  }

  webSocketClose(ws: WebSocket, _code: number, _reason: string, _wasClean: boolean): void {
    const attachment = ws.deserializeAttachment() as SocketAttachment | null;
    if (!attachment?.playerId) return;
    this.ctx.storage.sql.exec(
      "UPDATE room_players SET connected = 0 WHERE player_id = ?",
      attachment.playerId
    );
    this.broadcast("room.player_left", { playerId: attachment.playerId });
  }

  webSocketError(ws: WebSocket, _error: unknown): void {
    const attachment = ws.deserializeAttachment() as SocketAttachment | null;
    if (attachment?.playerId) {
      this.ctx.storage.sql.exec(
        "UPDATE room_players SET connected = 0 WHERE player_id = ?",
        attachment.playerId
      );
    }
  }

  async alarm(): Promise<void> {
    this.broadcast("room.closed", { reason: "ROOM_EXPIRED" });
    for (const socket of this.ctx.getWebSockets()) {
      try { socket.close(1001, "Room expired"); } catch { /* already closed */ }
    }
    await this.ctx.storage.deleteAll();
  }

  private joinPlayer(
    ws: WebSocket,
    attachment: SocketAttachment,
    payload: Record<string, unknown>
  ): void {
    if (payload.playerId !== attachment.playerId) {
      throw new Error("Player identity does not match authenticated session");
    }
    const snapshot = this.getSnapshot();
    if (snapshot.status === "closed") throw new Error("Room is closed");

    if (payload.roomCode !== snapshot.code) throw new Error("Room code does not match this connection");
    const existing = snapshot.players.find((player) => player.id === attachment.playerId);
    if (!existing && snapshot.status === "playing") throw new Error("Game has already started");
    if (!existing && snapshot.players.length >= snapshot.maxPlayers) throw new Error("Room is full");

    if (existing) {
      this.ctx.storage.sql.exec(
        "UPDATE room_players SET connected = 1 WHERE player_id = ?",
        attachment.playerId
      );
    } else {
      this.ctx.storage.sql.exec(
        "INSERT INTO room_players (player_id, display_name, connected, joined_at) VALUES (?, ?, 1, ?)",
        attachment.playerId, attachment.displayName, Date.now()
      );
    }

    for (const peer of this.ctx.getWebSockets()) {
      if (peer === ws) continue;
      const peerAttachment = peer.deserializeAttachment() as SocketAttachment | null;
      if (peerAttachment?.playerId === attachment.playerId) {
        try { peer.close(4001, "Session reconnected elsewhere"); } catch { /* stale socket */ }
      }
    }
    const updated = this.getSnapshot();
    ws.send(jsonEvent("room.joined", updated));
    this.broadcast("room.player_joined", {
      player: { id: attachment.playerId, name: attachment.displayName },
      room: { code: updated.code, status: updated.status, players: updated.players }
    }, ws);
  }

  private leavePlayer(ws: WebSocket, attachment: SocketAttachment): void {
    const snapshot = this.getSnapshot();
    if (snapshot.status === "waiting") {
      this.ctx.storage.sql.exec("DELETE FROM room_players WHERE player_id = ?", attachment.playerId);
      if (snapshot.hostId === attachment.playerId) {
        const nextHost = this.ctx.storage.sql.exec<{ player_id: string }>(
          "SELECT player_id FROM room_players ORDER BY joined_at ASC LIMIT 1"
        ).toArray()[0];
        if (nextHost) {
          this.ctx.storage.sql.exec("UPDATE room_meta SET host_id = ? WHERE singleton = 1", nextHost.player_id);
        } else {
          this.ctx.storage.sql.exec("UPDATE room_meta SET status = 'closed' WHERE singleton = 1");
          this.broadcast("room.closed", { reason: "EMPTY_ROOM" });
        }
      }
    } else {
      this.ctx.storage.sql.exec("UPDATE room_players SET connected = 0 WHERE player_id = ?", attachment.playerId);
    }
    this.broadcast("room.player_left", { playerId: attachment.playerId });
    ws.close(1000, "Left room");
  }

  private startGame(ws: WebSocket, attachment: SocketAttachment): void {
    const snapshot = this.getSnapshot();
    if (snapshot.hostId !== attachment.playerId) throw new Error("Only the host can start the game");
    if (snapshot.status !== "waiting") throw new Error("Game has already started");
    if (snapshot.players.filter((player) => player.connected).length < 2) {
      throw new Error("At least two connected players are required");
    }

    const state = createInitialGameState(snapshot.players.map((player) => ({
      id: player.id,
      name: player.name
    })));
    this.ctx.storage.sql.exec(
      "INSERT OR REPLACE INTO game_state (singleton, state_json, version) VALUES (1, ?, 1)",
      JSON.stringify(state)
    );
    this.ctx.storage.sql.exec("UPDATE room_meta SET status = 'playing' WHERE singleton = 1");
    this.broadcast("game.state", { state, version: 1 });
  }

  private handleGameAction(
    ws: WebSocket,
    attachment: SocketAttachment,
    payload: Record<string, unknown>
  ): void {
    const actionId = payload.actionId;
    const expectedVersion = payload.expectedVersion;
    const action = payload.action as Record<string, unknown> | undefined;
    if (typeof actionId !== "string" || actionId.length < 8 || actionId.length > 80) {
      throw new Error("A valid actionId is required");
    }
    if (!Number.isInteger(expectedVersion) || !action || typeof action.type !== "string") {
      throw new Error("Invalid action payload");
    }

    const duplicate = this.ctx.storage.sql.exec(
      "SELECT action_id FROM processed_actions WHERE action_id = ?",
      actionId
    ).toArray()[0];
    if (duplicate) {
      const snapshot = this.getSnapshot();
      ws.send(jsonEvent("game.ack", { actionId, duplicate: true, version: snapshot.version }));
      return;
    }

    const now = Date.now();
    const rate = this.ctx.storage.sql.exec<{ window_start: number; request_count: number }>(
      "SELECT window_start, request_count FROM player_rate WHERE player_id = ?",
      attachment.playerId
    ).toArray()[0];
    const currentWindow = Math.floor(now / 60_000) * 60_000;
    if (rate && rate.window_start === currentWindow && rate.request_count >= MAX_ACTIONS_PER_MINUTE) {
      throw new Error("Action rate limit exceeded");
    }
    this.ctx.storage.sql.exec(
      `INSERT INTO player_rate (player_id, window_start, request_count)
       VALUES (?, ?, 1)
       ON CONFLICT(player_id) DO UPDATE SET
         window_start = excluded.window_start,
         request_count = CASE WHEN player_rate.window_start = excluded.window_start
           THEN player_rate.request_count + 1 ELSE 1 END`,
      attachment.playerId, currentWindow
    );

    const stored = this.ctx.storage.sql.exec<StoredGame>(
      "SELECT state_json, version FROM game_state WHERE singleton = 1"
    ).toArray()[0];
    if (!stored) throw new Error("Game has not started");
    if (stored.version !== expectedVersion) {
      ws.send(jsonEvent("game.rejected", {
        actionId,
        code: "STALE_STATE",
        message: "Game state changed; use the latest snapshot",
        version: stored.version
      }));
      return;
    }

    const state = JSON.parse(stored.state_json) as GameState;
    let updated: GameState;
    if (action.type === "dice.roll") {
      updated = applyGameAction(state, attachment.playerId, { type: "dice.roll" }, secureDiceRoll);
    } else if (action.type === "token.move" && typeof action.tokenId === "string") {
      updated = applyGameAction(
        state,
        attachment.playerId,
        { type: "token.move", tokenId: action.tokenId },
        secureDiceRoll
      );
    } else {
      throw new Error("Unsupported game action");
    }

    const nextVersion = stored.version + 1;
    this.ctx.storage.sql.exec(
      "UPDATE game_state SET state_json = ?, version = ? WHERE singleton = 1",
      JSON.stringify(updated), nextVersion
    );
    this.ctx.storage.sql.exec(
      "INSERT INTO processed_actions (action_id, created_at) VALUES (?, ?)",
      actionId, now
    );
    this.ctx.storage.sql.exec(
      "DELETE FROM processed_actions WHERE created_at < ?",
      now - 24 * 60 * 60 * 1000
    );
    this.broadcast("game.state", { state: updated, version: nextVersion, actionId });
  }

  private sendError(ws: WebSocket, code: string, message: string): void {
    try { ws.send(jsonEvent("server.error", { code, message })); } catch { /* socket closed */ }
  }

  private broadcast(type: string, payload: unknown, except?: WebSocket): void {
    const data = jsonEvent(type, payload);
    for (const socket of this.ctx.getWebSockets()) {
      if (socket === except) continue;
      try { socket.send(data); } catch { /* stale socket; close callback handles cleanup */ }
    }
  }
}
