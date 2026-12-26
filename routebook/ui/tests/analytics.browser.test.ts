import { test, expect } from "./synthetic-browser";
import { mkdirSync } from "node:fs";
import { harness } from "./analytics-harness";
const evidence =
  process.env.ROUTEBOOK_UI_EVIDENCE_DIR ?? "/tmp/dudu-routebook-14-ui";
mkdirSync(evidence, { recursive: true });
test("analytics desktop: diary, historical marker, shared keyboard cursor and replay gap", async ({
  page,
}) => {
  const errors: string[] = [];
  page.on("pageerror", (e) => errors.push(e.message));
  page.on("console", (m) => {
    if (m.type() === "error") errors.push(m.text());
  });
  await harness(page, { map: true });
  await expect(page).toHaveTitle("Routebook · prywatna historia");
  await expect(page.locator(".journey-detail canvas")).toBeVisible();
  const slider = page.getByRole("slider", { name: "Kursor wykresu prędkości" });
  await slider.focus();
  await page.keyboard.press("ArrowRight");
  await expect(
    page.getByRole("slider", { name: "Pozycja w podróży" }),
  ).toHaveValue("1");
  await expect(page.locator(".historical-label")).toContainText("10:00:10");
  await page.getByLabel("Tempo", { exact: true }).selectOption("120");
  await page
    .getByRole("button", { name: "Odtwórz podróż", exact: true })
    .click();
  await expect(page.locator(".replay-note")).toContainText(
    "Pominięto przerwę obserwacji: 1 min",
  );
  await expect(
    page.getByRole("button", { name: "Odtwórz podróż", exact: true }),
  ).toBeVisible();
  await page.getByRole("slider", { name: "Pozycja w podróży" }).fill("4");
  await expect(page.locator(".cursor-readout")).toContainText("Brak danych");
  await expect(page.locator(".journey-detail")).toContainText("72 km/h");
  await expect(page.locator(".journey-detail")).not.toContainText("3600 km/h");
  await page.getByText("Godzina wyjazdu · liczebność próbki").click();
  await expect(page.locator(".comparison tbody")).toContainText("10:00");
  await page.screenshot({
    path: `${evidence}/analytics-desktop.png`,
    fullPage: true,
  });
  expect(errors).toEqual([]);
});
test("analytics mobile place CRUD survives reload; names render as text", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  const h = await harness(page);
  await page
    .getByRole("button", { name: "Nazwij miejsce", exact: true })
    .click();
  const form = page.locator(".place-form");
  await form
    .getByLabel("Nazwa", { exact: true })
    .fill('<img src=x onerror="window.xss=1">');
  await form
    .getByRole("button", { name: "Zapisz miejsce", exact: true })
    .click();
  await expect(page.locator(".places-list")).toContainText(
    '<img src=x onerror="window.xss=1">',
  );
  expect(await page.evaluate(() => (window as any).xss)).toBeUndefined();
  expect(h.writes[0]).toMatchObject({
    method: "POST",
    header: "1",
    body: { lat: 0, lon: 0.01, expected_metadata_revision: 0 },
  });
  await page
    .getByRole("button", {
      name: 'Edytuj <img src=x onerror="window.xss=1">',
      exact: true,
    })
    .click();
  await form.getByLabel("Nazwa", { exact: true }).fill("Miejsce Gamma");
  await form
    .getByRole("button", { name: "Zapisz miejsce", exact: true })
    .click();
  await expect(page.locator(".places-list")).toContainText("Miejsce Gamma");
  await page.reload();
  await page.getByRole("button", { name: "Analizy", exact: true }).click();
  await expect(page.locator(".places-list")).toContainText("Miejsce Gamma");
  expect(
    await page.evaluate(
      () => document.documentElement.scrollWidth <= innerWidth,
    ),
  ).toBe(true);
  await page.screenshot({
    path: `${evidence}/analytics-mobile.png`,
    fullPage: true,
  });
  await page
    .getByRole("button", { name: "Usuń Miejsce Gamma", exact: true })
    .click();
  await page.getByRole("button", { name: "Potwierdź usunięcie" }).click();
  await expect(page.locator(".places-list")).not.toContainText("Miejsce Gamma");
  expect(h.writes.map((w) => w.method)).toEqual(["POST", "PUT", "DELETE"]);
});
test("backfill refreshes analytics and stops replay; periods send exact boundaries", async ({
  page,
}) => {
  const h = await harness(page, { slow: 150 });
  await page
    .getByRole("button", { name: "Odtwórz podróż", exact: true })
    .click();
  const before = h.requests();
  await h.update();
  await expect.poll(h.requests).toBeGreaterThan(before);
  await expect(
    page.getByRole("button", { name: "Odtwórz podróż", exact: true }),
  ).toBeVisible();
  await expect(
    page.getByRole("slider", { name: "Pozycja w podróży" }),
  ).toHaveValue("0");
  await page.getByRole("button", { name: "Tydzień", exact: true }).click();
  await expect
    .poll(() => h.dates.at(-1))
    .toEqual({ from: "2026-10-05", to: "2026-10-11" });
  await page.getByRole("button", { name: "Miesiąc", exact: true }).click();
  await expect
    .poll(() => h.dates.at(-1))
    .toEqual({ from: "2026-10-01", to: "2026-10-31" });
  await page
    .getByRole("button", { name: "Dzień", exact: true })
    .first()
    .click();
  await expect(
    page.getByRole("heading", { name: "Twój dzień", exact: true }),
  ).toBeVisible();
});
test("empty period displays missing statistics and allows place creation", async ({
  page,
}) => {
  await harness(page, { empty: true });
  await expect(
    page.locator(".period-card .analytics-metrics:not(.recorded-metric)"),
  ).toContainText("Brak danych");
  await expect(
    page.locator(".period-card .analytics-metrics:not(.recorded-metric)"),
  ).not.toContainText("0,00");
  await expect(
    page.getByText("Brak podróży w tym okresie.", { exact: false }),
  ).toBeVisible();
  await page.getByRole("button", { name: "Dodaj miejsce" }).click();
  await expect(
    page.getByRole("heading", { name: "Nowe miejsce" }),
  ).toBeVisible();
});

test("changing journey aborts delayed detail and keeps the newly selected route", async ({
  page,
}) => {
  await harness(page, { multiple: true, slow: 300 });
  const rows = page.locator(".journey-row");
  await rows.nth(1).click();
  await rows.nth(0).click();
  await rows.nth(1).click();
  await expect(page.locator(".journey-detail > .section-title h2")).toHaveText(
    "Miejsce Alfa → Miejsce Gamma",
  );
  await expect(rows.nth(1)).toHaveAttribute("aria-pressed", "true");
  await page.waitForTimeout(400);
  await expect(page.locator(".journey-detail > .section-title h2")).toHaveText(
    "Miejsce Alfa → Miejsce Gamma",
  );
});

test.describe("touchscreen", () => {
  test.use({ viewport: { width: 390, height: 844 }, hasTouch: true });
  test("touch chart and slider select the shared historical observation", async ({
    page,
  }) => {
    await harness(page);
    const chart = page.getByRole("slider", {
      name: "Kursor wykresu prędkości",
    });
    await chart.tap({ position: { x: 260, y: 70 } });
    await expect(
      page.getByRole("slider", { name: "Pozycja w podróży" }),
    ).not.toHaveValue("0");
    await expect(page.locator(".historical-label")).toContainText("10:01:");
    await expect(
      page.getByRole("button", { name: "Odtwórz podróż", exact: true }),
    ).toBeVisible();
  });
});

test("analytics busy retries reads within bounds; metadata conflict retains the draft", async ({
  page,
}) => {
  await harness(page);
  let busyRequests = 0;
  await page.route("**/v1/analytics?**", (r) => {
    busyRequests++;
    return r.fulfill({
      status: 429,
      headers: { "Retry-After": "1" },
      json: { code: "analytics_busy" },
    });
  });
  await page
    .getByRole("button", { name: "Odśwież analizy", exact: true })
    .click();
  await expect(page.getByRole("alert")).toContainText("Analizy są zajęte", {
    timeout: 10000,
  });
  expect(busyRequests).toBe(3);
  await page.unroute("**/v1/analytics?**");
  await page
    .getByRole("button", { name: "Odśwież analizy", exact: true })
    .click();
  await page
    .getByRole("button", { name: "Nazwij miejsce", exact: true })
    .click();
  await page
    .locator(".place-form")
    .getByLabel("Nazwa", { exact: true })
    .fill("Zachowaj szkic");
  let writeRequests = 0;
  await page.route("**/v1/places?**", (r) => {
    writeRequests++;
    return r.fulfill({ status: 409, json: { code: "metadata_conflict" } });
  });
  await page
    .getByRole("button", { name: "Zapisz miejsce", exact: true })
    .click();
  await expect(page.getByRole("alert")).toContainText(
    "Miejsca zmieniły się w innej karcie",
  );
  await expect(
    page.locator(".place-form").getByLabel("Nazwa", { exact: true }),
  ).toHaveValue("Zachowaj szkic");
  expect(writeRequests).toBe(1);
});
