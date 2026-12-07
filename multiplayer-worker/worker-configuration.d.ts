// Generated binding declarations for wrangler.jsonc.
// Run `npm run cf:types` after changing Worker bindings.
interface Env {
  ROOMS: DurableObjectNamespace<import("./src/room.js").RoomDO>;
  AUTH_LIMITER: DurableObjectNamespace<import("./src/guest-limiter.js").GuestAuthLimiter>;
  SESSION_SIGNING_SECRET: string;
}
