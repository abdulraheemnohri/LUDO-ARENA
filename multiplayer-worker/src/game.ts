export const TOKENS_PER_PLAYER = 4;
export const FINISH_PROGRESS = 57;
export const SAFE_SQUARES = new Set([0, 8, 13, 21, 26, 34, 39, 47]);

export type PlayerColor = "RED" | "GREEN" | "YELLOW" | "BLUE";

export interface GameToken {
  id: string;
  progress: number;
}

export interface GamePlayer {
  id: string;
  name: string;
  color: PlayerColor;
  startIndex: number;
  tokens: GameToken[];
}

export interface GameState {
  players: GamePlayer[];
  currentPlayerIndex: number;
  diceValue: number | null;
  consecutiveSixes: number;
  winnerId: string | null;
  message: string;
  turnNumber: number;
}

const COLORS: Array<{ color: PlayerColor; startIndex: number }> = [
  { color: "RED", startIndex: 0 },
  { color: "GREEN", startIndex: 13 },
  { color: "YELLOW", startIndex: 26 },
  { color: "BLUE", startIndex: 39 }
];

export function createInitialGameState(players: Array<{ id: string; name: string }>): GameState {
  if (players.length < 2 || players.length > 4) {
    throw new Error("Classic Ludo supports 2 to 4 players");
  }
  const ids = new Set(players.map((player) => player.id));
  if (ids.size !== players.length) throw new Error("Player IDs must be unique");

  return {
    players: players.map((player, index) => ({
      id: player.id,
      name: player.name,
      color: COLORS[index]!.color,
      startIndex: COLORS[index]!.startIndex,
      tokens: Array.from({ length: TOKENS_PER_PLAYER }, (_, tokenIndex) => ({
        id: `${player.id}_t${tokenIndex}`,
        progress: -1
      }))
    })),
    currentPlayerIndex: 0,
    diceValue: null,
    consecutiveSixes: 0,
    winnerId: null,
    message: "Roll the dice to begin",
    turnNumber: 1
  };
}

export function legalTokenIds(state: GameState): string[] {
  const dice = state.diceValue;
  if (dice === null || state.winnerId !== null) return [];
  return state.players[state.currentPlayerIndex]!.tokens
    .filter((token) => {
      if (token.progress === FINISH_PROGRESS) return false;
      if (token.progress === -1) return dice === 6;
      return token.progress + dice <= FINISH_PROGRESS;
    })
    .map((token) => token.id);
}

function advanceTurn(state: GameState, message: string): GameState {
  return {
    ...state,
    currentPlayerIndex: (state.currentPlayerIndex + 1) % state.players.length,
    diceValue: null,
    consecutiveSixes: 0,
    turnNumber: state.turnNumber + 1,
    message
  };
}

export function rollDice(state: GameState, dice: number): GameState {
  if (state.winnerId !== null) throw new Error("Game is already over");
  if (state.diceValue !== null) throw new Error("Choose a token before rolling again");
  if (!Number.isInteger(dice) || dice < 1 || dice > 6) throw new Error("Dice value must be 1 to 6");

  const player = state.players[state.currentPlayerIndex]!;
  const sixes = dice === 6 ? state.consecutiveSixes + 1 : 0;
  if (sixes === 3) {
    return advanceTurn(
      { ...state, consecutiveSixes: 0 },
      "Three consecutive sixes — turn forfeited"
    );
  }

  const rolled: GameState = {
    ...state,
    diceValue: dice,
    consecutiveSixes: sixes,
    message: `${player.name} rolled ${dice}`
  };

  if (legalTokenIds(rolled).length === 0) {
    return advanceTurn(rolled, "No legal move — turn passed");
  }
  return rolled;
}

function globalSquare(player: GamePlayer, progress: number): number {
  return (player.startIndex + progress) % 52;
}

export function moveToken(state: GameState, tokenId: string): GameState {
  if (state.winnerId !== null || state.diceValue === null) {
    throw new Error("No move is pending");
  }
  if (!legalTokenIds(state).includes(tokenId)) throw new Error("Illegal token move");

  const dice = state.diceValue;
  const current = state.players[state.currentPlayerIndex]!;
  const token = current.tokens.find((item) => item.id === tokenId)!;
  const newProgress = token.progress === -1 ? 0 : token.progress + dice;
  let captured = false;

  const players = state.players.map((player, playerIndex) => ({
    ...player,
    tokens: player.tokens.map((other) => {
      if (playerIndex === state.currentPlayerIndex && other.id === tokenId) {
        return { ...other, progress: newProgress };
      }
      if (playerIndex === state.currentPlayerIndex || newProgress >= 52) return other;
      if (other.progress < 0 || other.progress >= 52) return other;
      const landed = globalSquare(current, newProgress);
      if (SAFE_SQUARES.has(landed)) return other;
      if (globalSquare(player, other.progress) === landed) {
        captured = true;
        return { ...other, progress: -1 };
      }
      return other;
    })
  }));

  const updated: GameState = {
    ...state,
    players,
    diceValue: null,
    consecutiveSixes: dice === 6 ? state.consecutiveSixes : 0,
    message: captured
      ? `${current.name} captured an opponent`
      : `${current.name} moved a token`
  };

  const winner = players[state.currentPlayerIndex]!;
  if (winner.tokens.every((item) => item.progress === FINISH_PROGRESS)) {
    return { ...updated, winnerId: winner.id, message: `${winner.name} wins!` };
  }

  if (dice === 6 || captured || newProgress === FINISH_PROGRESS) {
    return { ...updated, message: updated.message + " — roll again" };
  }
  return advanceTurn(updated, updated.message);
}

export function applyGameAction(
  state: GameState,
  playerId: string,
  action: { type: "dice.roll" } | { type: "token.move"; tokenId: string },
  diceRoll: () => number
): GameState {
  const current = state.players[state.currentPlayerIndex]!;
  if (current.id !== playerId) throw new Error("Not your turn");
  if (action.type === "dice.roll") return rollDice(state, diceRoll());
  return moveToken(state, action.tokenId);
}
