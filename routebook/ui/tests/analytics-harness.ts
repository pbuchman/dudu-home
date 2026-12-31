import { expect, type Page } from "@playwright/test";
import { analyticsFixture, device } from "./analytics-fixture";
export async function harness(
  page: Page,
  {
    map = false,
    empty = false,
    slow = 0,
    rows = 1,
    day = "",
    fixtures = analyticsFixture(),
  } = {},
) {
  for (let n = 2; n <= rows; n++)
    fixtures.summary.journeys.push({
      ...fixtures.summary.journeys[0],
      journey_id: `40000000-0000-4000-8000-${String(n).padStart(12, "0")}`,
      end: {
        ...fixtures.summary.journeys[0].end,
        place: {
          ...fixtures.summary.places[1],
          name: n === 2 ? "Miejsce Gamma" : `Miejsce ${n}`,
        },
      },
    });
  let summaryGate: Promise<void> | undefined;
  let sourceRevision = 1,
    metadataRevision = 0,
    summaryRequests = 0;
  const writes: { method: string; body: any; header: string | undefined }[] =
    [];
  const dates: { from: string | null; to: string | null }[] = [];
  await page.clock.setFixedTime(new Date("2026-10-05T12:00:00Z"));
  await page.addInitScript(() => {
    class Source extends EventTarget {
      onopen: (() => void) | null = null;
      constructor() {
        super();
        (window as any).analyticsSSE = this;
        setTimeout(() => this.onopen?.(), 0);
      }
      close() {}
    }
    (window as any).EventSource = Source;
  });
  await page.route("**/routebook-config.json", (route) =>
    route.fulfill({
      json: {
        mode: "api",
        deviceId: device,
        ...(map ? { mapTilerKey: "synthetic-ui-test" } : {}),
      },
    }),
  );
  if (map)
    await page.route("https://api.maptiler.com/**", (r) =>
      r.request().url().includes("logo.svg")
        ? r.fulfill({
            contentType: "image/svg+xml",
            body: '<svg xmlns="http://www.w3.org/2000/svg" width="100" height="26"><text x="0" y="18">MapTiler test</text></svg>',
          })
        : r.fulfill({
            json: {
              version: 8,
              sources: {},
              layers: [
                {
                  id: "background",
                  type: "background",
                  paint: { "background-color": "#edf2f4" },
                },
              ],
            },
          }),
    );
  const latest = () => ({
    version: 1,
    device_id: device,
    revision: sourceRevision,
    server_time: "2026-10-05T12:00:00Z",
    point: fixtures.detail.points.at(-1),
    fresh: false,
    clock_state: "stale",
  });
  await page.route("**/v1/**", async (route) => {
    const url = new URL(route.request().url());
    const method = route.request().method();
    if (url.pathname.startsWith("/v1/places")) {
      const body = route.request().postDataJSON();
      writes.push({
        method,
        body,
        header: route.request().headers()["x-routebook-write"],
      });
      if (body.expected_metadata_revision !== metadataRevision)
        return route.fulfill({
          status: 409,
          json: { code: "metadata_conflict" },
        });
      const id = url.pathname.split("/")[3];
      if (method === "DELETE")
        fixtures.summary.places = fixtures.summary.places.filter(
          (p) => p.place_id !== id,
        );
      else {
        const place = {
          place_id: id ?? "60000000-0000-4000-8000-000000000001",
          name: body.name,
          lat: body.lat,
          lon: body.lon,
          radius_m: body.radius_m,
        };
        fixtures.summary.places = [
          ...fixtures.summary.places.filter((p) => p.place_id !== id),
          place,
        ];
      }
      metadataRevision++;
      return route.fulfill({
        json: {
          version: 1,
          device_id: device,
          metadata_revision: metadataRevision,
          places: fixtures.summary.places,
        },
      });
    }
    if (url.pathname === "/v1/latest") return route.fulfill({ json: latest() });
    if (url.pathname === "/v1/day")
      return route.fulfill({
        json: {
          version: 1,
          device_id: device,
          revision: sourceRevision,
          date: url.searchParams.get("date"),
          timezone: "Europe/Warsaw",
          derivation: {},
          meters: 0,
          point_count: 0,
          segments: [],
          stops: [],
        },
      });
    if (url.pathname === "/v1/analytics") {
      summaryRequests++;
      if (summaryGate) await summaryGate;
      dates.push({
        from: url.searchParams.get("from"),
        to: url.searchParams.get("to"),
      });
      return route.fulfill({
        json: {
          ...fixtures.summary,
          source_revision: sourceRevision,
          metadata_revision: metadataRevision,
          ...(empty
            ? { journeys: [], visits: [], places: [], comparisons: [] }
            : {}),
        },
      });
    }
    if (url.pathname === "/v1/analytics/journey") {
      const captured = sourceRevision;
      if (slow) await new Promise((resolve) => setTimeout(resolve, slow));
      return route
        .fulfill({
          json: {
            ...fixtures.detail,
            journey: fixtures.summary.journeys.find(
              (j) => j.journey_id === url.searchParams.get("journey_id"),
            )!,
            source_revision: captured,
            metadata_revision: metadataRevision,
          },
        })
        .catch(() => {});
    }
    return route.fulfill({ status: 404, json: { code: "not_found" } });
  });
  await page.goto("/");
  if (day) await page.getByLabel("Wybrany dzień", { exact: true }).fill(day);
  await page.getByRole("button", { name: "Analizy", exact: true }).click();
  await expect(
    page.getByRole("heading", { name: "Dziennik podróży" }),
  ).toBeVisible();
  if (!empty)
    await expect(
      page.getByRole("slider", { name: "Kursor wykresu prędkości" }),
    ).toBeVisible();
  return {
    writes,
    dates,
    requests: () => summaryRequests,
    holdSummary: () => {
      let release!: () => void;
      summaryGate = new Promise<void>((done) => {
        release = done;
      });
      return release;
    },
    renameDestination: (name: string) => {
      fixtures.summary.places[1].name = name;
      metadataRevision++;
    },
    update: async () => {
      sourceRevision++;
      await page.evaluate(
        (value) =>
          (window as any).analyticsSSE.dispatchEvent(
            new MessageEvent("update", { data: JSON.stringify(value) }),
          ),
        {
          version: 1,
          device_id: device,
          revision: sourceRevision,
          latest: latest(),
          affected_dates: [],
        },
      );
    },
  };
}
