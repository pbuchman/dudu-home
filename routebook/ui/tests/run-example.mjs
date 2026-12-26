import { chromium } from "@playwright/test";
import { createServer } from "vite";
import { resolve } from "node:path";
import { mkdirSync, writeFileSync } from "node:fs";
import assert from "node:assert/strict";
const out = process.env.ROUTEBOOK_UI_EVIDENCE_DIR;
assert(
  out && out.startsWith("/") && !out.startsWith(process.cwd()),
  "Set ROUTEBOOK_UI_EVIDENCE_DIR outside the tree",
);
mkdirSync(out, { recursive: true });
const app = await createServer({
  configFile: false,
  server: { host: "127.0.0.1", port: 0, strictPort: false },
});
await app.listen();
let browser;
try {
  browser = await chromium.launch({
    channel: process.env.ROUTEBOOK_CHROME === "1" ? "chrome" : undefined,
  });
  for (const scheme of ["light", "dark"])
    for (const [width, height] of [
      [1280, 720],
      [320, 640],
    ]) {
      const page = await browser.newPage({
        viewport: { width, height },
        colorScheme: scheme,
        reducedMotion: "reduce",
        locale: "pl-PL",
      });
      const errors = [];
      page.on("pageerror", (error) => errors.push(error.message));
      const url = app.resolvedUrls.local[0];
      await page.route("**/*", (route) =>
        route.request().url().startsWith(url)
          ? route.continue()
          : route.abort(),
      );
      await page.goto(url + "tests/example.html");
      const buttons = page.getByRole("button");
      await buttons.first().waitFor({ timeout: 30000 });
      assert.equal(await buttons.count(), 2);
      if (width === 320)
        await page.addStyleTag({ content: ":root{font-size:200%}" });
      const capture = async (name, selected) => {
        assert.equal(
          await buttons.nth(selected).getAttribute("aria-pressed"),
          "true",
        );
        const path = resolve(out, [scheme, width, name].join("-"));
        await page.screenshot({
          path: path + ".png",
          fullPage: true,
          animations: "disabled",
        });
        writeFileSync(path + ".yml", await page.locator("body").ariaSnapshot());
        assert.equal(
          await page.evaluate(
            () => document.documentElement.scrollWidth <= innerWidth,
          ),
          true,
        );
      };
      await capture("initial", 0);
      await page.keyboard.press("Tab");
      await page.keyboard.press("Tab");
      await page.keyboard.press("Space");
      await capture("switch", 1);
      await buttons.first().click();
      await capture("return", 0);
      await buttons.nth(1).click();
      await page.reload();
      await buttons.first().waitFor();
      assert.equal(await buttons.first().getAttribute("aria-pressed"), "true");
      assert.deepEqual(errors, []);
      await page.close();
    }
  console.log("PASS 12 image/tree pairs plus reload in", browser.version());
} finally {
  await browser?.close();
  await app.close();
}
