import { bearerToken, issueSessionToken, verifySessionToken } from "./auth.js";
import { GuestAuthLimiter } from "./guest-limiter.js";
import { RoomDO } from "./room.js";

export { GuestAuthLimiter, RoomDO };

const CORS_HEADERS = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET,POST,OPTIONS",
  "Access-Control-Allow-Headers": "Authorization,Content-Type",
  "Access-Control-Max-Age": "86400"
};

function json(data: unknown, status = 200, headers: HeadersInit = {}): Response {
  return Response.json(data, { status, headers: { ...CORS_HEADERS, ...headers } });
}
function randomRoomCode(): string {
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  const bytes = new Uint8Array(6);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, (byte) => alphabet[byte % alphabet.length]).join("");
}
function cleanDisplayName(value: unknown): string {
  if (typeof value !== "string") return "Guest";
  const cleaned = value.replace(/[\u0000-\u001f\u007f]/g, "").trim().slice(0, 20);
  return cleaned || "Guest";
}
async function authenticate(request: Request, env: Env) {
  const token = bearerToken(request);
  return token ? verifySessionToken(env.SESSION_SIGNING_SECRET, token) : null;
}
async function readJson(request: Request, maxBytes = 2048): Promise<Record<string, unknown> | null> {
  const length = Number(request.headers.get("Content-Length") ?? "0");
  if (length > maxBytes) return null;
  try {
    const raw = await request.text();
    if (new TextEncoder().encode(raw).byteLength > maxBytes) return null;
    const value: unknown = JSON.parse(raw);
    return value && typeof value === "object" && !Array.isArray(value) ? value as Record<string, unknown> : null;
  } catch {
    return null;
  }
}
async function handleRequest(request: Request, env: Env): Promise<Response> {
  const url = new URL(request.url);
  if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: CORS_HEADERS });
  if (request.method === "GET" && url.pathname === "/health") {
    return json({ service: "ludo-arena-multiplayer", status: "ok", protocol: 1 });
  }

  if (request.method === "POST" && url.pathname === "/v1/auth/guest") {
    if (!env.SESSION_SIGNING_SECRET || env.SESSION_SIGNING_SECRET.length < 32) {
      return json({ error: "Server authentication is not configured" }, 503);
    }
    const body = await readJson(request);
    if (!body) return json({ error: "Invalid JSON body" }, 400);
    const ip = request.headers.get("CF-Connecting-IP") ?? "unknown";
    const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", new TextEncoder().encode(ip)));
    const ipKey = Array.from(digest, (byte) => byte.toString(16).padStart(2, "0")).join("");
    const limiter = env.AUTH_LIMITER.getByName(ipKey);
    const limit = await limiter.consume();
    if (!limit.allowed) {
      return json({ error: "Too many guest sessions requested. Try again later." }, 429,
        { "Retry-After": String(limit.retryAfterSeconds) });
    }
    const playerId = crypto.randomUUID();
    const displayName = cleanDisplayName(body.displayName);
    const session = await issueSessionToken(env.SESSION_SIGNING_SECRET, playerId, displayName);
    return json({
      playerId, displayName, sessionToken: session.token,
      expiresAt: new Date(session.claims.exp * 1000).toISOString()
    }, 201);
  }

  const roomMatch = url.pathname.match(/^\/v1\/rooms\/([A-Z2-9]{6})(?:\/ws)?$/);
  if (roomMatch) {
    const claims = await authenticate(request, env);
    if (!claims) return json({ error: "Valid bearer session required" }, 401);
    const code = roomMatch[1]!;
    const room = env.ROOMS.getByName(code);
    if (url.pathname.endsWith("/ws")) {
      if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") {
        return json({ error: "WebSocket upgrade required" }, 426);
      }
      const headers = new Headers(request.headers);
      headers.set("X-Authenticated-Player", claims.sub);
      headers.set("X-Authenticated-Name", claims.name);
      const target = new URL(request.url);
      target.pathname = "/ws";
      return room.fetch(new Request(target, { method: "GET", headers }));
    }
    if (request.method === "GET") {
      try { return json(await room.getSnapshot()); }
      catch { return json({ error: "Room not found" }, 404); }
    }
  }

  if (request.method === "POST" && url.pathname === "/v1/rooms") {
    const claims = await authenticate(request, env);
    if (!claims) return json({ error: "Valid bearer session required" }, 401);
    const body = await readJson(request);
    if (!body) return json({ error: "Invalid JSON body" }, 400);
    const maxPlayers = body.maxPlayers === undefined ? 4 : Number(body.maxPlayers);
    if (!Number.isInteger(maxPlayers) || maxPlayers < 2 || maxPlayers > 4) {
      return json({ error: "Classic Ludo supports room sizes from 2 to 4" }, 400);
    }
    for (let attempt = 0; attempt < 5; attempt += 1) {
      const code = randomRoomCode();
      const room = env.ROOMS.getByName(code);
      try {
        const snapshot = await room.createRoom(code, { id: claims.sub, name: claims.name }, maxPlayers);
        return json({ room: snapshot, webSocketPath: "/v1/rooms/" + code + "/ws" }, 201);
      } catch (error) {
        if (!(error instanceof Error) || error.message !== "Room already exists") throw error;
      }
    }
    return json({ error: "Could not allocate a room. Try again." }, 503);
  }
  return json({ error: "Not found" }, 404);
}
export async function fetchHandler(request: Request, env: Env): Promise<Response> {
  try { return await handleRequest(request, env); }
  catch (error) {
    console.error(JSON.stringify({
      message: "request_failed",
      path: new URL(request.url).pathname,
      error: error instanceof Error ? error.message : "unknown"
    }));
    return json({ error: "Internal server error" }, 500);
  }
}

export default { fetch: fetchHandler } satisfies ExportedHandler<Env>;
