import { cloudflareTest } from "@cloudflare/vitest-plugin";
import { defineConfig } from "vitest/config";

export default defineConfig({
  plugins: [
    cloudflareTest({
      wrangler: { configPath: "./wrangler.jsonc" },
      miniflare: {
        bindings: {
          SESSION_SIGNING_SECRET: "local-test-secret-only-do-not-use-in-production-000000000000"
        }
      }
    })
  ],
  test: {
    include: ["test/**/*.test.ts"],
    testTimeout: 15_000
  }
});
