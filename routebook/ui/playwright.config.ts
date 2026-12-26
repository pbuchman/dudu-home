import { defineConfig } from "@playwright/test";
if (process.env.ROUTEBOOK_TEST_URL || process.env.ROUTEBOOK_RUNTIME_CONFIG)
  throw Error(
    "Browser tests require an isolated local server without runtime configuration",
  );
const built = process.env.ROUTEBOOK_TEST_BUILD === "1";
const evidence =
  process.env.ROUTEBOOK_UI_EVIDENCE_DIR ?? "/tmp/dudu-routebook-14-ui";
export default defineConfig({
  testDir: "tests",
  testMatch: "**/*.browser.test.ts",
  fullyParallel: false,
  workers: 1,
  timeout: 30000,
  reporter: [
    ["list"],
    [
      "json",
      {
        outputFile: built
          ? `${evidence}/browser-production-results.json`
          : `${evidence}/browser-results.json`,
      },
    ],
  ],
  outputDir: `${evidence}/playwright`,
  use: {
    channel: process.env.ROUTEBOOK_CHROME === "1" ? "chrome" : undefined,
    serviceWorkers: "block",
    baseURL: "http://127.0.0.1:5178",
    viewport: { width: 1586, height: 992 },
    screenshot: "only-on-failure",
    launchOptions: {
      args: [
        "--enable-webgl",
        "--use-gl=angle",
        "--use-angle=swiftshader",
        "--enable-unsafe-swiftshader",
      ],
    },
  },
  webServer: {
    command: built
      ? "vite preview --host 127.0.0.1 --port 5178 --strictPort"
      : "npm run dev --workspaces=false",
    env: {
      ROUTEBOOK_DEMO: "1",
      ROUTEBOOK_RUNTIME_CONFIG: "",
      ROUTEBOOK_FIXTURES_PATH: "../contract/fixtures.json",
    },
    url: "http://127.0.0.1:5178",
    reuseExistingServer: false,
  },
});
