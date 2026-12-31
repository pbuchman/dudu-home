import { test, expect, type Page } from "./synthetic-browser";
import { createRequire } from "node:module";
import { mkdirSync, writeFileSync } from "node:fs";
import { harness } from "./analytics-harness";

const axe = createRequire(import.meta.url).resolve("axe-core/axe.min.js");
const evidence =
  process.env.ROUTEBOOK_UI_EVIDENCE_DIR ?? "/tmp/dudu-routebook-14-ui";
mkdirSync(evidence, { recursive: true });

async function measure(page: Page, name: string) {
  const file = evidence + "/" + name;
  await expect(page).toHaveTitle("Routebook · prywatna historia");
  await expect(page.locator("vite-error-overlay")).toHaveCount(0);
  await expect
    .poll(() =>
      page
        .locator("img")
        .evaluateAll((images) =>
          images.every(
            (image) =>
              image instanceof HTMLImageElement &&
              image.complete &&
              image.naturalWidth > 0,
          ),
        ),
    )
    .toBe(true);
  // SwiftShader can wrap full-page screenshots at 8192px. Capture the
  // long 200% analytics pages in contiguous strips at their original scale.
  const { width, height } = await page.evaluate(() => ({
    width: innerWidth,
    height: document.documentElement.scrollHeight,
  }));
  const strip = 7500;
  for (let y = 0; y < height; y += strip)
    await page.screenshot({
      path: file + (y ? "-part" + (1 + y / strip) : "") + ".png",
      fullPage: true,
      animations: "disabled",
      clip: { x: 0, y, width, height: Math.min(strip, height - y) },
    });
  writeFileSync(file + ".yml", await page.locator("body").ariaSnapshot());
  if (!(await page.evaluate(() => "axe" in window)))
    await page.addScriptTag({ path: axe });
  const result = await page.evaluate(async () => {
    const { violations } = await (window as any).axe.run(document);
    const controls = [
      ...document.querySelectorAll("button,input,select,summary,[role=slider]"),
    ]
      .map((el) => {
        const { width, height } = el.getBoundingClientRect();
        return {
          text:
            el.getAttribute("aria-label") ||
            el.textContent?.trim().slice(0, 40) ||
            el.tagName,
          width,
          height,
        };
      })
      .filter((el) => el.width && el.height);
    const visible = (selector: string) =>
      [...document.querySelectorAll(selector)].filter((el) => {
        const r = el.getBoundingClientRect();
        return (
          r.width > 0 &&
          r.height > 0 &&
          r.left >= 0 &&
          r.right <= innerWidth &&
          r.top >= 0 &&
          r.bottom <= innerHeight
        );
      });
    return {
      periodMetrics: visible(
        ".period-card .analytics-metrics:not(.recorded-metric) > div",
      ).length,
      stops: visible(".timeline-row.stop").length,
      violations: violations.map((v: any) => [
        v.id,
        v.impact,
        v.nodes.map((n: any) => [n.target, n.failureSummary]),
      ]),
      controls,
      width: innerWidth,
      overflow: document.documentElement.scrollWidth - innerWidth,
      visible: visible(
        ".analytics-metrics > div,.timeline-row,.journey-row,.places-list li",
      ).map((el) => el.textContent?.slice(0, 30)),
      font: [
        getComputedStyle(document.body).fontFamily,
        getComputedStyle(document.body).fontSize,
      ],
      engine: navigator.userAgent,
    };
  });
  writeFileSync(file + ".json", JSON.stringify(result, null, 2));
  if (result.width === 1586 && name.endsWith("-diary"))
    expect(result.periodMetrics).toBeGreaterThanOrEqual(7);
  if (result.width === 1586 && name.endsWith("-day"))
    expect(result.stops).toBeGreaterThanOrEqual(1);
  expect.soft(result.overflow, name).toBeLessThanOrEqual(1);
  expect
    .soft(
      result.controls.filter((c) => c.height < 44 || c.width < 44),
      name,
    )
    .toEqual([]);
  expect
    .soft(
      result.violations.filter((v: string[]) =>
        ["serious", "critical"].includes(v[1]),
      ),
      name,
    )
    .toEqual([]);
}
for (const scheme of ["light", "dark"] as const) {
  for (const [width, height] of [
    [1586, 992],
    [320, 640],
  ]) {
    test("material journeys " + scheme + " " + width, async ({ page }) => {
      test.setTimeout(180000);
      const issues: string[] = [];
      page.on("pageerror", (e) => issues.push(e.message));
      page.on("console", (m) => {
        if (
          ["error", "warning"].includes(m.type()) &&
          !m.text().includes("409")
        )
          issues.push(m.text());
      });
      await page.emulateMedia({ colorScheme: scheme, reducedMotion: "reduce" });
      await page.setViewportSize({ width, height });
      await page.addInitScript(() =>
        document.addEventListener("DOMContentLoaded", () => {
          if (innerWidth === 320)
            document.documentElement.style.fontSize = "200%";
        }),
      );
      const capture = (key: string) =>
        measure(page, [scheme, width, key].join("-"));
      await page.goto("/");
      await expect(page.locator(".timeline-row.stop")).toBeVisible();
      await capture("day");
      const button = (name: string) =>
        page.getByRole("button", { name, exact: true });
      await button("Na żywo").click();
      await expect(button("Na żywo")).toHaveAttribute("aria-pressed", "true");
      await capture("live");
      await button("Zakres").click();
      await page.getByText("Dane dzienne (2)").click();
      await capture("range");
      await page.getByLabel("Od", { exact: true }).fill("2026-10-06");
      await button("Pokaż zakres").click();
      await expect(page.getByRole("alert")).toBeVisible();
      await capture("invalid");
      const h = await harness(page, { rows: 2 });
      const plot = page.getByRole("slider", {
        name: "Kursor wykresu prędkości",
      });
      await page.keyboard.press("Tab");
      await plot.focus();
      await expect(plot).toBeFocused();
      const hatchContrast = await page
        .locator(".speed-chart")
        .evaluate((chart) => {
          const plot = chart.querySelector("svg[role=slider]")!;
          const rect = plot.getBoundingClientRect();
          const style = getComputedStyle(plot);
          if (
            !plot.matches(":focus-visible") ||
            parseFloat(style.outlineWidth) < 3
          )
            throw new Error("Missing keyboard focus ring on chart");
          const ring =
            parseFloat(style.outlineOffset) + parseFloat(style.outlineWidth);
          if (
            rect.left -
              chart.querySelector(".chart-scale")!.getBoundingClientRect()
                .right <
              ring ||
            chart.querySelector(".chart-axis")!.getBoundingClientRect().top -
              rect.bottom <
              ring
          )
            throw new Error("Chart focus overlaps the scale");
          const rgb = (paint: string) => paint.match(/[\d.]+/g)!.map(Number);
          const band = getComputedStyle(chart.querySelector(".chart-band")!);
          const hatch = getComputedStyle(chart.querySelector(".chart-hatch")!);
          const alpha = Number(band.fillOpacity);
          const fill = rgb(band.fill);
          const background = rgb(getComputedStyle(chart).backgroundColor).map(
            (channel, i) => (1 - alpha) * channel + alpha * fill[i],
          );
          function luminance(channels: number[]) {
            const [r, g, b] = channels.map((channel) => {
              const v = channel / 255;
              return v <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4;
            });
            return 0.2126 * r + 0.7152 * g + 0.0722 * b;
          }
          const a = luminance(background);
          const b = luminance(rgb(hatch.stroke));
          return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05);
        });
      expect(hatchContrast).toBeGreaterThanOrEqual(3);
      await plot.blur();
      await page.evaluate(() => scrollTo(0, 0));
      await capture("diary");
      await page.locator(".journey-row").nth(1).click();
      await expect(page.locator(".journey-detail h2").first()).toHaveText(
        "Miejsce Alfa → Miejsce Gamma",
      );
      await button("Edytuj Miejsce Beta").click();
      const name = page.getByLabel("Nazwa", { exact: true });
      await name.fill("G".repeat(80));
      await capture("form");
      await button("Anuluj").click();
      expect(h.writes).toHaveLength(0);
      await button("Usuń Miejsce Beta").click();
      await capture("remove");
      await button("Zachowaj").click();
      expect(h.writes).toHaveLength(0);
      await button("Nazwij miejsce").click();
      await name.fill("Szkic");
      let writes = 0;
      await page.route("**/v1/places?**", (r) => {
        writes++;
        return r.fulfill({ status: 409, json: { code: "metadata_conflict" } });
      });
      await button("Zapisz miejsce").click();
      await expect(page.getByRole("alert")).toContainText("Miejsca zmieniły");
      await expect(name).toHaveValue("Szkic");
      expect(writes).toBe(1);
      await capture("conflict");
      await button("Anuluj").click();
      await expect(plot).toBeVisible();
      const release = h.holdSummary();
      await button("Odśwież analizy").click();
      await expect(plot).toHaveCount(0);
      release();
      await expect(plot).toBeVisible();
      await expect(page.locator(".journey-row").nth(1)).toHaveAttribute(
        "aria-pressed",
        "true",
      );
      await button("Na żywo").click();
      await expect(
        page.getByRole("heading", { name: "Twój dzień" }),
      ).toBeVisible();
      await page.route("**/routebook-config.json", (r) =>
        r.fulfill({ json: {} }),
      );
      await page.reload();
      await expect(page.locator(".configuration")).toBeVisible();
      await capture("waiting");
      await page.route("**/routebook-config.json", (r) =>
        r.fulfill({ json: { deviceId: "invalid" } }),
      );
      await page.reload();
      await expect(page.locator(".configuration")).toBeVisible();
      await capture("config-error");
      expect(issues).toEqual([]);
    });
  }
}
