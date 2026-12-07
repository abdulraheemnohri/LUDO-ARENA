import { DurableObject } from "cloudflare:workers";

export class GuestAuthLimiter extends DurableObject<Env> {
  constructor(ctx: DurableObjectState, env: Env) {
    super(ctx, env);
    this.ctx.blockConcurrencyWhile(async () => {
      this.ctx.storage.sql.exec(`
        CREATE TABLE IF NOT EXISTS rate_windows (
          window_start INTEGER PRIMARY KEY,
          request_count INTEGER NOT NULL
        )
      `);
    });
  }

  consume(nowMs = Date.now()): { allowed: boolean; retryAfterSeconds: number } {
    const windowMs = 10 * 60 * 1000;
    const windowStart = Math.floor(nowMs / windowMs) * windowMs;
    const existing = this.ctx.storage.sql.exec<{ request_count: number }>(
      "SELECT request_count FROM rate_windows WHERE window_start = ?",
      windowStart
    ).toArray()[0];

    const count = existing?.request_count ?? 0;
    if (count >= 10) {
      return {
        allowed: false,
        retryAfterSeconds: Math.max(1, Math.ceil((windowStart + windowMs - nowMs) / 1000))
      };
    }

    this.ctx.storage.sql.exec(
      `INSERT INTO rate_windows (window_start, request_count)
       VALUES (?, 1)
       ON CONFLICT(window_start) DO UPDATE SET request_count = request_count + 1`,
      windowStart
    );
    this.ctx.storage.sql.exec("DELETE FROM rate_windows WHERE window_start < ?", windowStart - windowMs);
    return { allowed: true, retryAfterSeconds: 0 };
  }
}
