import { test, expect } from "./synthetic-browser";
import { mkdirSync } from "node:fs";
import { harness } from "./analytics-harness";
import { analyticsFixture } from "./analytics-fixture";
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
  const position = page.getByRole("slider", { name: "Pozycja w podróży" });
  const canvas = page.locator(".journey-map canvas");
  await expect(page.locator(".journey-map .maptiler-logo")).toBeVisible();
  const mapBox = (await canvas.boundingBox())!;
  const chartBox = (await slider.boundingBox())!;
  expect(chartBox.x).toBeGreaterThanOrEqual(mapBox.x + mapBox.width - 1);
  expect(chartBox.y).toBeLessThan(mapBox.y + mapBox.height);
  await canvas.click({
    position: { x: mapBox.width - 60, y: mapBox.height / 2 },
  });
  await expect(position).toHaveValue("5");
  await expect(slider).toHaveAttribute("aria-valuenow", "6");
  await expect(page.locator(".historical-label")).toContainText("10:01:40");
  await expect(page.locator(".chart-gap")).toHaveCount(1);
  await expect(page.locator(".speed-path")).toHaveCount(3);
  // Both sides of the gap snap to a real observation. The left one has
  // a rejected speed, so the cursor line remains but there is no speed dot.
  await slider.click({
    position: { x: chartBox.width * 0.4, y: chartBox.height / 2 },
  });
  await expect(position).toHaveValue("2");
  await expect(page.locator(".chart-point")).toHaveCount(0);
  await expect(page.locator(".cursor-readout")).toContainText("odrzucony");
  await slider.click({
    position: { x: chartBox.width * 0.6, y: chartBox.height / 2 },
  });
  await expect(position).toHaveValue("3");
  await expect(page.locator(".chart-point")).toHaveCount(1);
  await expect(slider).toHaveAttribute("aria-valuetext", /10:01:20.*72 km/);
  await slider.press("End");
  await expect(position).toHaveValue("5");
  await slider.press("Home");
  await expect(position).toHaveValue("0");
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
    .getByRole("group", { name: "Widok", exact: true })
    .getByRole("button", { name: "Dzień", exact: true })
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
  await harness(page, { rows: 2 });
  const rows = page.locator(".journey-row");
  const position = page.getByRole("slider", { name: "Pozycja w podróży" });
  let release!: () => void;
  const delayed = new Promise<void>((done) => {
    release = done;
  });
  let reads = 0,
    finished = 0;
  await page.route("**/v1/analytics/journey?**", async (route) => {
    const index = ++reads;
    if (index > 2) return route.fallback();
    const { detail } = analyticsFixture();
    detail.journey.journey_id = new URL(route.request().url()).searchParams.get(
      "journey_id",
    )!;
    detail.speed_samples[0].speed_mps = 1;
    await delayed;
    // The browser may have already cancelled the transport.
    await route.fulfill({ json: detail }).catch(() => {});
    finished++;
  });
  await rows.nth(1).click();
  await expect.poll(() => reads).toBe(1);
  await expect(position).toHaveCount(0);
  await rows.nth(0).click();
  await expect.poll(() => reads).toBe(2);
  await expect(position).toHaveCount(0);
  await rows.nth(1).click();
  await expect(position).toHaveValue("0");
  release();
  await expect.poll(() => finished).toBe(2);
  await expect(page.locator(".journey-detail > .section-title h2")).toHaveText(
    "Miejsce Alfa → Miejsce Gamma",
  );
  await expect(page.locator(".cursor-readout")).toContainText("72 km/h");
  await expect(rows.nth(1)).toHaveAttribute("aria-pressed", "true");
  await expect(rows.nth(1)).toBeFocused();
});

for (const motion of ["no-preference", "reduce"] as const) {
  test(`long list: deliberate focus round trip, SSE and resize (${motion})`, async ({
    page,
  }) => {
    await page.emulateMedia({ reducedMotion: motion });
    await page.setViewportSize({ width: 1360, height: 800 });
    const h = await harness(page, { rows: 24 });
    const table = page.getByRole("table", { name: "Wybór podróży" });
    await expect(table.getByRole("columnheader")).toHaveText([
      "Przejazd",
      "Czas",
      "Dystans GPS",
      "W ruchu",
      "Zapis",
    ]);
    const [columns, ...rows] = await table.locator("tr").evaluateAll((rows) =>
      rows.map((row) =>
        Array.from(row.querySelectorAll("th, td"), (cell) => {
          const { x, width } = cell.getBoundingClientRect();
          return [x, width];
        }),
      ),
    );
    expect(columns).toHaveLength(5);
    expect(rows).toHaveLength(24);
    for (const cells of rows) expect(cells).toEqual(columns);
    const selected = table.getByRole("button", {
      name: /Miejsce Gamma.*40 s.*niepełny zapis/,
    });
    await selected.evaluate((el) => el.scrollIntoView({ block: "end" }));
    await selected.press("Space");
    await expect(selected).toBeFocused();
    await expect(table.getByRole("button", { pressed: true })).toHaveCount(1);
    await expect(selected).toHaveAttribute("aria-pressed", "true");
    const animation = await selected
      .locator(".selection-mark")
      .evaluate((el) => getComputedStyle(el).animationDuration);
    expect(parseFloat(animation) > 0).toBe(motion === "no-preference");
    const title = page.locator("#journey-measurements");
    await expect(title).not.toBeInViewport();
    await page.keyboard.press("Tab");
    await expect(
      page.getByRole("button", { name: "Pokaż pomiary" }),
    ).toBeFocused();
    await page.keyboard.press("Enter");
    await expect(title).toBeFocused();
    await expect(title).toBeInViewport();
    const position = page.getByRole("slider", { name: "Pozycja w podróży" });
    await position.fill("3");
    await position.focus();
    await page.setViewportSize({ width: 390, height: 844 });
    await expect(position).toBeFocused();
    await expect(position).toHaveValue("3");
    await expect(table.locator(".journey-label").first()).toBeVisible();
    const map = (await page.locator(".journey-map").boundingBox())!;
    const chart = (await page.locator(".speed-chart").boundingBox())!;
    expect(chart.y).toBeGreaterThanOrEqual(map.y + map.height - 1);
    await page.getByRole("button", { name: "Wróć do podróży" }).press("Enter");
    await expect(selected).toBeFocused();
    await expect(selected).toBeInViewport();
    await h.update();
    await expect(position).toHaveValue("0");
    await expect(selected).toBeFocused();
    await expect(selected).toBeInViewport();
    await expect(selected).toHaveAttribute("aria-pressed", "true");
    await expect(page.locator(".journey-row[aria-pressed=true]")).toHaveCount(
      1,
    );
    await page.getByRole("button", { name: "Pokaż pomiary" }).click();
    await expect(title).toBeFocused();
    await expect(title).toBeInViewport();
    await page.getByRole("button", { name: "Wróć do podróży" }).click();
    await expect(selected).toBeFocused();
    await expect(selected).toBeInViewport();
    expect(h.writes).toHaveLength(0);
  });
}

test("journey response for another ID never enables replay", async ({
  page,
}) => {
  await harness(page, { rows: 2 });
  await page.route("**/v1/analytics/journey?**", (route) =>
    route.fulfill({ json: analyticsFixture().detail }),
  );
  await page.locator(".journey-row").nth(1).click();
  await expect(page.getByRole("alert")).toContainText("innej podróży");
  await expect(page.getByRole("slider")).toHaveCount(0);
  await expect(page.locator(".journey-map")).toHaveCount(0);
});

test("mismatched detail revisions stop after two refreshes, then allow explicit retry", async ({
  page,
}) => {
  await harness(page);
  let reads = 0;
  await page.route("**/v1/analytics/journey?**", (route) => {
    const { detail } = analyticsFixture();
    if (++reads > 3) return route.fallback();
    detail.metadata_revision++;
    return route.fulfill({ json: detail });
  });
  const refresh = page.getByRole("button", { name: "Odśwież analizy" });
  await refresh.click();
  await expect(page.getByRole("alert")).toContainText(
    "Historia została uzupełniona",
  );
  expect(reads).toBe(3);
  await expect(page.locator(".measurement-pair")).toHaveCount(0);
  await expect(refresh).toBeFocused();
  await refresh.click();
  await expect(
    page.getByRole("slider", { name: "Pozycja w podróży" }),
  ).toHaveValue("0");
  expect(reads).toBe(4);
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
  const h = await harness(page);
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
  await page.getByRole("button", { name: "Usuń Miejsce Alfa" }).click();
  await page.getByRole("button", { name: "Zachowaj", exact: true }).click();
  await expect(page.getByRole("alert")).toContainText(
    "Miejsca zmieniły się w innej karcie",
  );
  await expect(
    page.locator(".place-form").getByLabel("Nazwa", { exact: true }),
  ).toHaveValue("Zachowaj szkic");
  const release = h.holdSummary();
  const visit = page.getByRole("button", {
    name: "Nazwij miejsce",
    exact: true,
  });
  await page.getByRole("button", { name: "Odśwież analizy" }).click();
  await expect(visit).toBeDisabled();
  release();
  await expect(visit).toBeEnabled();
  const field = page
    .locator(".place-form")
    .getByLabel("Nazwa", { exact: true });
  await expect(field).toHaveValue("Zachowaj szkic");
  await field.press("Escape");
  await expect(field).toHaveCount(0);
  await expect(visit).toBeFocused();
  expect(writeRequests).toBe(1);
});

test("SSE invalidates an older draft without silently rebasing the write", async ({
  page,
}) => {
  const h = await harness(page);
  const button = (name: string) =>
    page.getByRole("button", { name, exact: true });
  const field = page.getByLabel("Nazwa", { exact: true });
  const save = button("Zapisz miejsce");
  await button("Edytuj Miejsce Beta").click();
  await field.fill("Mój szkic");
  const release = h.holdSummary();
  h.renameDestination("Aktualna nazwa");
  await h.update();
  await expect(page.getByText("Pobieranie obserwacji…")).toBeVisible();
  for (const action of [
    button("Edytuj Miejsce Beta"),
    button("Dodaj miejsce"),
    button("Nazwij miejsce"),
    button("Usuń Miejsce Beta"),
    save,
  ])
    await expect(action).toBeDisabled();
  await expect(field).toBeFocused();
  release();
  await expect(page.getByRole("alert")).toContainText("Aktualna nazwa");
  await expect(field).toHaveValue("Mój szkic");
  await expect(save).toBeDisabled();
  await field.press("Enter");
  await button("Zachowaj mój szkic").click();
  await expect(field).toBeFocused();
  await expect(save).toBeEnabled();
  expect(h.writes).toHaveLength(0);
  await save.click();
  await expect(button("Edytuj Mój szkic")).toBeVisible();
  expect(h.writes).toMatchObject([
    {
      method: "PUT",
      body: { expected_metadata_revision: 1, name: "Mój szkic" },
    },
  ]);
});

test("failed deletion stays visible beside the confirmation independently of a stale draft", async ({
  page,
}) => {
  const h = await harness(page);
  const button = (name: string) =>
    page.getByRole("button", { name, exact: true });
  const row = page
    .locator(".places-list li")
    .filter({ hasText: "Miejsce Alfa" });
  const deletionError = row.getByRole("alert");
  const draftWarning = page.locator(".place-form").getByRole("alert");
  const attempts: string[] = [];
  await page.route("**/v1/places/**", (route) => {
    attempts.push(route.request().method());
    return route.fulfill(
      attempts.length === 1
        ? { status: 503, json: { code: "unavailable" } }
        : { status: 409, json: { code: "metadata_conflict" } },
    );
  });
  await button("Edytuj Miejsce Beta").click();
  h.renameDestination("Nowa nazwa");
  await h.update();
  await expect(draftWarning).toContainText("Nowa nazwa");
  await button("Usuń Miejsce Alfa").click();
  await button("Potwierdź usunięcie").click();
  await expect(deletionError).toBeVisible();
  await expect(deletionError).toContainText("Brak potwierdzenia usunięcia");
  await expect(deletionError).toContainText("503");
  await expect(draftWarning).toContainText("Nowa nazwa");
  await button("Zachowaj mój szkic").click();
  await expect(draftWarning).toHaveCount(0);
  await expect(deletionError).toContainText("503");
  await button("Anuluj").click();
  await expect(deletionError).toContainText("503");
  expect(attempts).toEqual(["DELETE"]);
  await button("Potwierdź usunięcie").click();
  await expect(deletionError).toContainText(
    "Miejsca zmieniły się w innej karcie",
  );
  await button("Zachowaj").click();
  await expect(deletionError).toHaveCount(0);
  await expect(button("Usuń Miejsce Alfa")).toBeFocused();
  expect(attempts).toEqual(["DELETE", "DELETE"]);
  expect(h.writes).toHaveLength(0);
});

test("SSE keeps removal cancellable and requires a new confirmation after a rename", async ({
  page,
}) => {
  const h = await harness(page);
  const button = (name: string) =>
    page.getByRole("button", { name, exact: true });
  const remove = button("Usuń Miejsce Beta");
  const keep = button("Zachowaj");
  const confirm = button("Potwierdź usunięcie");
  await remove.press("Enter");
  const release = h.holdSummary();
  await h.update();
  await expect(confirm).toBeDisabled();
  await expect(keep).toBeFocused();
  await expect(keep).toBeEnabled();
  await page.keyboard.press("Escape");
  await expect(remove).toBeFocused();
  await expect(remove).toBeDisabled();
  release();
  await expect(remove).toBeEnabled();
  await remove.press("Enter");
  await confirm.focus();
  const releaseRename = h.holdSummary();
  h.renameDestination("Nowa nazwa");
  await h.update();
  await expect(confirm).toBeDisabled();
  await expect(confirm).toBeFocused();
  await page.keyboard.press("Enter");
  releaseRename();
  await expect(page.getByRole("alert")).toContainText(
    "ponownie sprawdź miejsce",
  );
  await expect(confirm).toBeDisabled();
  await keep.click();
  const renamed = button("Usuń Nowa nazwa");
  await expect(renamed).toBeFocused();
  expect(h.writes).toHaveLength(0);
  const renamedRow = page
    .locator(".places-list li")
    .filter({ hasText: "Nowa nazwa" });
  await renamed.click();
  await expect(renamedRow).toBeVisible();
  const releaseDelete = h.holdSummary();
  await confirm.click();
  await expect(page.getByText("Pobieranie obserwacji…")).toBeVisible();
  await expect(renamedRow).toBeVisible();
  releaseDelete();
  await expect(renamedRow).toHaveCount(0);
  await expect(button("Dodaj miejsce")).toBeEnabled();
  await expect(page.getByText("Pobieranie obserwacji…")).toHaveCount(0);
  await expect(renamed).toHaveCount(0);
  expect(h.writes).toMatchObject([
    { method: "DELETE", body: { expected_metadata_revision: 1 } },
  ]);
});

test("delayed SSE moves only disappearing measurement focus to the heading", async ({
  page,
}) => {
  const h = await harness(page);
  const title = page.locator("#journey-measurements");
  const refresh = page.getByRole("button", { name: "Odśwież analizy" });
  for (const control of [
    page.getByRole("slider", { name: "Kursor wykresu prędkości" }),
    page.getByRole("slider", { name: "Pozycja w podróży" }),
    page.getByRole("button", { name: "Odtwórz podróż" }),
  ]) {
    await control.focus();
    await expect(control).toBeFocused();
    const release = h.holdSummary();
    await h.update();
    await expect(control).toHaveCount(0);
    await expect(title).toBeFocused();
    await refresh.focus();
    release();
    await expect(control).toBeVisible();
    await expect(refresh).toBeFocused();
  }
});

test("returning from another analysis period preserves the chosen archive day", async ({
  page,
}) => {
  const day = "2026-10-04";
  const h = await harness(page, { day, empty: true });
  await expect(page.getByLabel("Data okresu")).toHaveValue(day);
  await expect.poll(() => h.dates.at(-1)).toEqual({ from: day, to: day });
  await page.getByLabel("Data okresu").fill("2026-10-05");
  await page.getByRole("button", { name: "Tydzień", exact: true }).click();
  await expect
    .poll(() => h.dates.at(-1))
    .toEqual({ from: "2026-10-05", to: "2026-10-11" });
  await page
    .getByRole("group", { name: "Widok", exact: true })
    .getByRole("button", { name: "Dzień", exact: true })
    .click();
  await expect(page.getByLabel("Wybrany dzień", { exact: true })).toHaveValue(
    day,
  );
});

test("connected unknown time is hatched without claiming a GPS gap or skipping replay", async ({
  page,
}) => {
  // One connected run, followed within that run by ten seconds at the
  // same coordinates with no speed evidence. No segment break is involved.
  const fixtures = analyticsFixture();
  const { detail, summary } = fixtures;
  detail.points = detail.points.slice(0, 3);
  const [start, middle, end] = detail.points;
  end.lon = middle.lon;
  middle.speed_mps = end.speed_mps = null;
  detail.speed_samples = detail.speed_samples
    .slice(0, 3)
    .map((sample, index) =>
      index === 0 ? sample : { ...sample, accepted: false, speed_mps: null },
    );
  detail.segments = [{ run_id: "one-run", points: detail.points }];
  detail.timeline = [
    {
      start_at: start.measured_at,
      end_at: middle.measured_at,
      state: "moving",
      meters: 200,
    },
    {
      start_at: middle.measured_at,
      end_at: end.measured_at,
      state: "unknown",
      meters: 0,
    },
  ];
  detail.journey = {
    ...detail.journey,
    meters: 200,
    moving_meters: 200,
    moving_seconds: 10,
    elapsed_seconds: 20,
    unknown_seconds: 10,
    point_count: 3,
    end_at: end.measured_at,
    end_boundary: "recording_boundary",
    end: { lat: end.lat, lon: end.lon, place: null },
  };
  summary.journeys = [detail.journey];
  summary.totals = detail.journey;
  await harness(page, { fixtures });
  const chart = page.locator(".speed-chart");
  await expect(chart.locator(".chart-gap")).toHaveCount(1);
  await expect(chart).toContainText(
    "Kreskowane pasma oznaczają przedziały bez rozstrzygnięcia.",
  );
  await expect(chart).not.toContainText("luki GPS");
  await page.getByLabel("Tempo", { exact: true }).selectOption("120");
  await page.getByRole("button", { name: "Odtwórz podróż" }).click();
  await expect(
    page.getByRole("slider", { name: "Pozycja w podróży" }),
  ).toHaveValue("2");
  await expect(page.locator(".replay-note")).not.toContainText(
    "Pominięto przerwę",
  );
});

test("remounting a retained draft leaves focus on the period or retry action", async ({
  page,
}) => {
  const h = await harness(page);
  const button = (name: string) =>
    page.getByRole("button", { name, exact: true });
  const field = page.getByLabel("Nazwa", { exact: true });
  const date = page.getByLabel("Data okresu");
  const refresh = button("Odśwież analizy");
  await button("Edytuj Miejsce Beta").press("Enter");
  await expect(field).toBeFocused();
  await field.fill("Szkic po zmianie okresu");
  const releaseDate = h.holdSummary();
  await date.fill("2026-10-04");
  await expect(field).toHaveCount(0);
  await date.focus();
  releaseDate();
  await expect(field).toHaveValue("Szkic po zmianie okresu");
  await expect(date).toBeFocused();

  await page.route(
    "**/v1/analytics?**",
    (route) => route.fulfill({ status: 503, json: { code: "unavailable" } }),
    { times: 1 },
  );
  await refresh.click();
  await expect(page.getByRole("alert")).toBeVisible();
  await expect(field).toHaveCount(0);
  const releaseRetry = h.holdSummary();
  await refresh.click();
  await expect(page.getByText("Pobieranie obserwacji…")).toBeVisible();
  await refresh.focus();
  releaseRetry();
  await expect(field).toHaveValue("Szkic po zmianie okresu");
  await expect(refresh).toBeFocused();

  await field.press("Escape");
  await button("Usuń Miejsce Beta").press("Enter");
  await expect(button("Zachowaj")).toBeFocused();
  const releaseRemoval = h.holdSummary();
  await date.fill("2026-10-05");
  await expect(button("Zachowaj")).toHaveCount(0);
  await date.focus();
  releaseRemoval();
  await expect(button("Zachowaj")).toBeVisible();
  await expect(date).toBeFocused();
  expect(h.writes).toHaveLength(0);
});

test("focused draft actions stay inert and keep focus throughout SSE reads", async ({
  page,
}) => {
  const h = await harness(page);
  const button = (name: string) =>
    page.getByRole("button", { name, exact: true });
  const field = page.getByLabel("Nazwa", { exact: true });
  const save = button("Zapisz miejsce");
  await button("Edytuj Miejsce Beta").click();
  await field.fill("Przed odświeżeniem");
  for (const control of [
    button("Dodaj miejsce"),
    button("Nazwij miejsce"),
    button("Edytuj Miejsce Alfa"),
    save,
  ]) {
    await control.focus();
    const release = h.holdSummary();
    await h.update();
    await expect(control).toBeDisabled();
    await expect(control).toBeFocused();
    await page.keyboard.press("Enter");
    await expect(field).toHaveValue("Przed odświeżeniem");
    await expect(control).toBeFocused();
    release();
    await expect(control).toBeEnabled();
    await expect(control).toBeFocused();
  }
  expect(h.writes).toHaveLength(0);
});
