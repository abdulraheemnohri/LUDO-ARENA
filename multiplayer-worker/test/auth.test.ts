import { describe, expect, it } from "vitest";
import { issueSessionToken, verifySessionToken } from "../src/auth.js";

const secret = "local-test-secret-only-do-not-use-in-production-000000000000";

describe("guest session tokens", () => {
  it("issues and verifies a signed short-lived token", async () => {
    const session = await issueSessionToken(secret, "player-1", "Player One");
    const claims = await verifySessionToken(secret, session.token);
    expect(claims?.sub).toBe("player-1");
    expect(claims?.name).toBe("Player One");
  });

  it("rejects tampered or expired tokens", async () => {
    const session = await issueSessionToken(secret, "player-1", "Player One", -1);
    expect(await verifySessionToken(secret, session.token)).toBeNull();
    expect(await verifySessionToken(secret, "not.a.token")).toBeNull();
  });
});
