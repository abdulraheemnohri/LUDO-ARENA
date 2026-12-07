export interface SessionClaims {
  sub: string;
  name: string;
  iat: number;
  exp: number;
}
const encoder = new TextEncoder();
function encodeBase64Url(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}
function decodeBase64Url(value: string): Uint8Array {
  const normalized = value.replace(/-/g, "+").replace(/_/g, "/");
  const padded = normalized + "=".repeat((4 - (normalized.length % 4)) % 4);
  const binary = atob(padded);
  return Uint8Array.from(binary, (char) => char.charCodeAt(0));
}
async function signingKey(secret: string, usage: KeyUsage[]): Promise<CryptoKey> {
  if (secret.length < 32) throw new Error("SESSION_SIGNING_SECRET must contain at least 32 characters");
  return crypto.subtle.importKey("raw", encoder.encode(secret), { name: "HMAC", hash: "SHA-256" }, false, usage);
}
export async function issueSessionToken(secret: string, subject: string, name: string, lifetimeSeconds = 86_400): Promise<{ token: string; claims: SessionClaims }> {
  const now = Math.floor(Date.now() / 1000);
  const claims: SessionClaims = { sub: subject, name, iat: now, exp: now + lifetimeSeconds };
  const header = encodeBase64Url(encoder.encode(JSON.stringify({ alg: "HS256", typ: "JWT" })));
  const payload = encodeBase64Url(encoder.encode(JSON.stringify(claims)));
  const unsigned = header + "." + payload;
  const key = await signingKey(secret, ["sign"]);
  const signature = new Uint8Array(await crypto.subtle.sign("HMAC", key, encoder.encode(unsigned)));
  return { token: unsigned + "." + encodeBase64Url(signature), claims };
}
export async function verifySessionToken(secret: string, token: string): Promise<SessionClaims | null> {
  try {
    const parts = token.split(".");
    if (parts.length !== 3) return null;
    const [headerPart, payloadPart, signaturePart] = parts;
    const header = JSON.parse(new TextDecoder().decode(decodeBase64Url(headerPart!))) as { alg?: string };
    if (header.alg !== "HS256") return null;
    const claims = JSON.parse(new TextDecoder().decode(decodeBase64Url(payloadPart!))) as SessionClaims;
    if (typeof claims.sub !== "string" || typeof claims.name !== "string" ||
        typeof claims.exp !== "number" || claims.exp <= Math.floor(Date.now() / 1000)) return null;
    const key = await signingKey(secret, ["verify"]);
    const signatureBytes = decodeBase64Url(signaturePart!);
    const signatureBuffer = signatureBytes.buffer as ArrayBuffer;
    const signedData = encoder.encode(headerPart + "." + payloadPart);
    const signedDataBuffer = signedData.buffer as ArrayBuffer;
    const valid = await crypto.subtle.verify("HMAC", key, signatureBuffer, signedDataBuffer);
    return valid ? claims : null;
  } catch {
    return null;
  }
}
export function bearerToken(request: Request): string | null {
  const value = request.headers.get("Authorization");
  if (!value?.startsWith("Bearer ")) return null;
  return value.slice(7).trim() || null;
}
