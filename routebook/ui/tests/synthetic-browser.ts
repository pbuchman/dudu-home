import { test as base } from "@playwright/test";
import { readFileSync } from "node:fs";
import type { FixtureFile } from "../src/fixtures";
export { expect, type Page } from "@playwright/test";

export const fixtures: FixtureFile = JSON.parse(
  readFileSync(
    new URL("../../contract/fixtures.json", import.meta.url),
    "utf8",
  ),
);
if (fixtures.synthetic !== true)
  throw Error("Expected synthetic contract data");

// Installed before the first navigation, including failure screenshots.
// Page-specific API mocks take precedence over this context fallback.
export const test = base.extend({
  page: async ({ page, baseURL }, use) => {
    if (baseURL !== "http://127.0.0.1:5178")
      throw Error("Expected isolated test server");
    await page.context().route("**/*", (route) => {
      const url = new URL(route.request().url());
      if (url.origin !== baseURL || /^\/v1(?:\/|$)/.test(url.pathname))
        return route.abort();
      if (url.pathname === "/routebook-config.json")
        return route.fulfill({
          json: { mode: "synthetic", deviceId: fixtures.device_id },
        });
      if (url.pathname === "/synthetic-fixtures.json")
        return route.fulfill({ json: fixtures });
      return route.continue();
    });
    await use(page);
  },
});
