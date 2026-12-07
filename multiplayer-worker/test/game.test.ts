import { describe, expect, it } from "vitest";
import {
  applyGameAction,
  createInitialGameState,
  legalTokenIds,
  moveToken,
  rollDice
} from "../src/game.js";

describe("authoritative Classic Ludo rules", () => {
  it("accepts only 2 to 4 unique players", () => {
    expect(() => createInitialGameState([{ id: "a", name: "A" }])).toThrow();
    expect(() => createInitialGameState([
      { id: "a", name: "A" }, { id: "a", name: "B" }
    ])).toThrow();
    expect(createInitialGameState([
      { id: "a", name: "A" }, { id: "b", name: "B" }
    ]).players).toHaveLength(2);
  });

  it("requires a six to leave the yard", () => {
    const state = createInitialGameState([
      { id: "a", name: "A" }, { id: "b", name: "B" }
    ]);
    expect(legalTokenIds(rollDice(state, 5))).toHaveLength(0);
    const next = rollDice(state, 6);
    expect(legalTokenIds(next)).toHaveLength(4);
    expect(moveToken(next, "a_t0").players[0]!.tokens[0]!.progress).toBe(0);
  });

  it("forfeits the turn on three consecutive sixes", () => {
    const state = createInitialGameState([
      { id: "a", name: "A" }, { id: "b", name: "B" }
    ]);
    const first = rollDice(state, 6);
    const second = rollDice(moveToken(first, "a_t0"), 6);
    const third = rollDice(moveToken(second, "a_t0"), 6);
    expect(third.currentPlayerIndex).toBe(1);
    expect(third.diceValue).toBeNull();
    expect(third.message).toContain("Three consecutive sixes");
  });

  it("rejects actions from the wrong player", () => {
    const state = createInitialGameState([
      { id: "a", name: "A" }, { id: "b", name: "B" }
    ]);
    expect(() => applyGameAction(state, "b", { type: "dice.roll" }, () => 6)).toThrow("Not your turn");
  });

  it("requires exact count to finish", () => {
    const state = createInitialGameState([
      { id: "a", name: "A" }, { id: "b", name: "B" }
    ]);
    const custom = {
      ...state,
      diceValue: 2,
      players: state.players.map((player, index) => index === 0
        ? { ...player, tokens: player.tokens.map((token, tokenIndex) =>
            tokenIndex === 0 ? { ...token, progress: 56 } : token) }
        : player)
    };
    expect(legalTokenIds(custom)).not.toContain("a_t0");
  });
});
