import { exports } from "cloudflare:workers";
import { describe, expect, it } from "vitest";

const worker = exports.default;

describe("LUDO ARENA multiplayer API", () => {
  it("exposes health without authentication", async () => {
    const response = await worker.fetch(new Request("https://ludo.test/health"));
    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({ status: "ok", protocol: 1 });
  });

  it("requires a session to create rooms", async () => {
    const response = await worker.fetch(new Request("https://ludo.test/v1/rooms", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ maxPlayers: 4 })
    }));
    expect(response.status).toBe(401);
  });

  it("creates a guest session and authenticated room", async () => {
    const guestResponse = await worker.fetch(new Request("https://ludo.test/v1/auth/guest", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "192.0.2.20" },
      body: JSON.stringify({ displayName: "Test Player" })
    }));
    expect(guestResponse.status).toBe(201);
    const guest = await guestResponse.json() as { playerId: string; sessionToken: string };

    const roomResponse = await worker.fetch(new Request("https://ludo.test/v1/rooms", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: "Bearer " + guest.sessionToken
      },
      body: JSON.stringify({ maxPlayers: 4 })
    }));
    expect(roomResponse.status).toBe(201);
    const created = await roomResponse.json() as {
      room: { code: string; status: string; maxPlayers: number; players: Array<{ id: string }> };
      webSocketPath: string;
    };
    expect(created.room.code).toMatch(/^[A-Z2-9]{6}$/);
    expect(created.room.status).toBe("waiting");
    expect(created.room.maxPlayers).toBe(4);
    expect(created.room.players[0]?.id).toBe(guest.playerId);
    expect(created.webSocketPath).toBe("/v1/rooms/" + created.room.code + "/ws");
  });

  it("rejects unsupported room capacities", async () => {
    const guestResponse = await worker.fetch(new Request("https://ludo.test/v1/auth/guest", {
      method: "POST",
      headers: { "Content-Type": "application/json", "CF-Connecting-IP": "192.0.2.21" },
      body: JSON.stringify({ displayName: "Capacity Test" })
    }));
    const guest = await guestResponse.json() as { sessionToken: string };
    const response = await worker.fetch(new Request("https://ludo.test/v1/rooms", {
      method: "POST",
      headers: { "Content-Type": "application/json", Authorization: "Bearer " + guest.sessionToken },
      body: JSON.stringify({ maxPlayers: 5 })
    }));
    expect(response.status).toBe(400);
  });
});
