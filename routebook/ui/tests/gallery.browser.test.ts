import { test, expect } from "./synthetic-browser";
import { harness } from "./analytics-harness";

const directory =
  process.env.ROUTEBOOK_UI_EVIDENCE_DIR ?? "/tmp/dudu-routebook-14-ui";
const capture = (name: string) => ({
  path: directory + "/routebook-" + name + ".png",
  animations: "disabled" as const,
});

test.use({
  locale: "pl-PL",
  timezoneId: "Europe/Warsaw",
  reducedMotion: "reduce",
});

for (const mobile of [false, true]) {
  test.describe(mobile ? "compact" : "desktop", () => {
    test.use({
      viewport: mobile
        ? { width: 390, height: 800 }
        : { width: 1360, height: 930 },
      colorScheme: mobile ? "dark" : "light",
      hasTouch: mobile,
    });
    test("gallery: day, journey and named places", async ({ page }) => {
      const issues: string[] = [];
      page.on("pageerror", (e) => issues.push(e.message));
      page.on("console", (m) => {
        // SwiftShader reports a performance warning when reading the WebGL framebuffer.
        if (
          m.type() === "warning" &&
          m.text().includes("GPU stall due to ReadPixels")
        )
          return;
        if (["error", "warning"].includes(m.type())) issues.push(m.text());
      });
      const check = async () => {
        await expect(page).toHaveTitle("Routebook · prywatna historia");
        await expect(page.locator("vite-error-overlay")).toHaveCount(0);
        await page.evaluate(() =>
          Promise.all(Array.from(document.images, (img) => img.decode())),
        );
        expect(
          await page.evaluate(() => document.documentElement.scrollWidth),
        ).toBeLessThanOrEqual(page.viewportSize()!.width);
        expect(issues).toEqual([]);
      };

      if (!mobile && process.env.ROUTEBOOK_TEST_BUILD !== "1") {
        await page.goto("/");
        await expect(
          page.getByText("Dane syntetyczne", { exact: true }),
        ).toBeVisible();
        await expect(page.locator(".timeline-row.stop")).toBeVisible();
        await check();
        await page.screenshot({ ...capture("day"), fullPage: true });
      }

      const session = await harness(page, { map: !mobile });
      await check();
      if (mobile) {
        await page.screenshot(capture("diary-mobile"));
        await page.getByRole("button", { name: "Usuń Miejsce Beta" }).tap();
        const keep = page.getByRole("button", { name: "Zachowaj" });
        await expect(keep).toBeFocused();
        await check();
        await page.locator(".places-card").screenshot(capture("places-mobile"));
        await keep.tap();
        await expect(keep).toHaveCount(0);
      } else {
        const panel = page.locator(".journey-detail");
        await expect(panel.locator(".maptiler-logo")).toBeVisible();
        await page
          .getByRole("slider", { name: "Kursor wykresu prędkości" })
          .press("ArrowRight");
        await expect(panel.locator(".historical-label")).toContainText(
          "10:00:10",
        );
        await expect(
          page.getByRole("slider", { name: "Pozycja w podróży" }),
        ).toHaveValue("1");
        await check();
        await panel.screenshot(capture("replay"));
      }
      expect(session.writes).toHaveLength(0);
      expect(issues).toEqual([]);
    });
  });
}
