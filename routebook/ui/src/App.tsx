import { MapIcon, SymbolIcon } from "./icons";
import {
  Action,
  Choice,
  Segments,
  Disclosure,
  Field,
  Archive,
  ClockStatus,
  Feedback,
} from "./material";
import { lazy, Suspense, useState } from "react";
import type { Adapter, RuntimeConfig } from "./types";
import { FixtureAdapter } from "./fixtures";
import { dates, localDate, time } from "./model";
import { useRoutebook, type Selection } from "./use-routebook";
import MapView from "./MapView";
import { Summary } from "./Summary";
const Analytics = lazy(() => import("./Analytics"));
export default function App({
  adapter,
  config,
}: {
  adapter: Adapter;
  config: RuntimeConfig;
}) {
  const [analytics, setAnalytics] = useState(false);
  const [activeAdapter, setActiveAdapter] = useState(adapter);
  const demo =
    import.meta.env.DEV && activeAdapter instanceof FixtureAdapter
      ? activeAdapter
      : null;
  const [selection, setSelection] = useState<Selection>({
    mode: "day",
    date: demo ? "2026-10-05" : localDate(Date.now()),
    from: "2026-10-04",
    to: demo ? "2026-10-05" : localDate(Date.now()),
  });
  const [draft, setDraft] = useState({
    from: selection.from,
    to: selection.to,
  });
  const [validation, setValidation] = useState("");
  const [scenario, setScenario] = useState(
    import.meta.env.DEV ? "stop_exactly_180_seconds" : "",
  );
  const data = useRoutebook(activeAdapter, selection);
  function selectMode(mode: Selection["mode"]) {
    setAnalytics(false);
    setSelection((s) => ({
      ...s,
      mode,
      date:
        mode === "live"
          ? data.latest?.point
            ? localDate(data.latest.point.measured_at)
            : localDate(Date.now())
          : s.date,
    }));
  }
  function rangeSubmit(e: React.FormEvent) {
    e.preventDefault();
    try {
      dates(draft.from, draft.to);
      setValidation("");
      setSelection((s) => ({ ...s, ...draft }));
    } catch (e) {
      setValidation((e as Error).message);
    }
  }
  const progress = data.progress;
  return (
    <>
      <header className="header">
        <div className="brand">
          <strong>
            <MapIcon compact />
            Routebook
          </strong>
          <span className="privacy">
            {!demo && <SymbolIcon name="privacy" />}
            {demo ? "Dane syntetyczne" : "Prywatne archiwum DUDU7"}
          </span>
        </div>
        <nav className="toolbar" aria-label="Widok historii">
          <Segments
            label="Widok"
            periods={
              [
                ["day", "Dzień"],
                ["live", "Na żywo"],
                ["range", "Zakres"],
                ["analytics", "Analizy"],
              ] as const
            }
            selected={analytics ? "analytics" : selection.mode}
            onSelect={(mode) =>
              mode === "analytics" ? setAnalytics(true) : selectMode(mode)
            }
          />
          <div className="archive-controls">
            {analytics ? null : selection.mode === "range" ? (
              <form className="date-form" onSubmit={rangeSubmit}>
                <label>
                  Od
                  <Field
                    aria-label="Od"
                    type="date"
                    value={draft.from}
                    onChange={(e) =>
                      setDraft((d) => ({ ...d, from: e.target.value }))
                    }
                  />
                </label>
                <label>
                  Do
                  <Field
                    aria-label="Do"
                    type="date"
                    value={draft.to}
                    onChange={(e) =>
                      setDraft((d) => ({ ...d, to: e.target.value }))
                    }
                  />
                </label>
                <Action intent="apply">Pokaż zakres</Action>
              </form>
            ) : (
              <Field
                type="date"
                aria-label="Wybrany dzień"
                value={selection.date}
                onChange={(e) => {
                  if (e.target.value)
                    setSelection((s) => ({ ...s, date: e.target.value }));
                }}
              />
            )}
            <Action intent="refresh" onClick={data.refetch}>
              Odśwież
            </Action>
          </div>
        </nav>
      </header>
      {validation && !analytics ? (
        <Feedback kind="error">{validation}</Feedback>
      ) : null}
      {import.meta.env.DEV && demo ? (
        <Disclosure kind="demo" label="Scenariusze demonstracyjne">
          <div>
            <label>
              Scenariusz
              <Choice
                aria-label="Scenariusz"
                value={scenario}
                onChange={(e) => {
                  setScenario(e.target.value);
                  setActiveAdapter(
                    new FixtureAdapter(demo.file, e.target.value),
                  );
                }}
              >
                {demo.file.cases
                  .filter((c) => c.name !== "warsaw_dst_day_bounds")
                  .map((c) => (
                    <option key={c.name} value={c.name}>
                      {(
                        {
                          gps_gap_same_source_segment: "Luka GPS",
                          stop_exactly_180_seconds: "Postój: dokładnie 3 min",
                          latest_before_backfill_and_late_curve:
                            "Spóźniona historia",
                          commit_then_lost_ack_retry_and_conflict:
                            "Ponowienie i konflikt",
                          valid_and_invalid_mixed_batch:
                            "Częściowo odrzucona paczka",
                          warsaw_midnight_edge: "Trasa przez północ",
                          warsaw_midnight_stop: "Postój przez północ",
                          future_clock_not_live: "Pomiar w przyszłości",
                        } as Record<string, string>
                      )[c.name] ?? c.name}
                    </option>
                  ))}
              </Choice>
            </label>
            <Action intent="utility" onClick={() => demo.setClock("fresh")}>
              Świeży pomiar
            </Action>
            <Action intent="utility" onClick={() => demo.setClock("stale")}>
              Stary pomiar
            </Action>
            <Action
              intent="utility"
              onClick={() => demo.setClock("future_clock")}
            >
              Zegar w przyszłości
            </Action>
            <Action intent="utility" onClick={() => demo.update()}>
              Aktualizacja SSE
            </Action>
            <Action intent="utility" onClick={() => demo.reconnect()}>
              Offline / połącz ponownie
            </Action>
          </div>
        </Disclosure>
      ) : null}
      {data.error && !analytics ? (
        <Feedback kind="error">
          {data.error}{" "}
          <Action intent="retry" onClick={data.refetch}>
            Ponów pobranie
          </Action>
        </Feedback>
      ) : null}
      {analytics ? (
        <Suspense
          fallback={<Feedback kind="status">Ładowanie analiz…</Feedback>}
        >
          <Analytics
            config={config}
            date={selection.date}
            invalidation={`${data.latest?.revision ?? -1}:${data.refresh}`}
          />
        </Suspense>
      ) : (
        <Archive
          summary={
            <Summary
              day={data.day}
              range={data.range}
              parts={data.parts}
              loading={data.loading}
              error={data.error}
            />
          }
        >
          <div className="position-strip">
            <ClockStatus state={data.state} />
            {data.latest?.point ? (
              <span>
                Pomiar: {localDate(data.latest.point.measured_at)} ·{" "}
                {time(data.latest.point.measured_at)}
              </span>
            ) : null}
            <span className="connection">
              {data.connection === "connected"
                ? "Połączono"
                : data.connection === "offline"
                  ? "Offline · ponawianie połączenia"
                  : "Łączenie…"}
            </span>
          </div>
          {data.state === "future_clock" ? (
            <Feedback kind="error">
              Czas pomiaru jest w przyszłości. Pozycja nie jest jeszcze
              wiarygodnym pomiarem na żywo.
            </Feedback>
          ) : null}
          {selection.mode === "range" ? (
            <div className="range-progress" aria-live="polite">
              <span>
                Mapa uproszczona · {progress?.done ?? 0}/{progress?.total ?? 0}{" "}
                dni
                {progress?.cancelled
                  ? " · anulowano"
                  : progress?.complete
                    ? " · pobrano wszystkie dni"
                    : " · mapa częściowa"}
              </span>
              {data.loading ? (
                <Action intent="cancel" onClick={data.cancel}>
                  Anuluj pobieranie
                </Action>
              ) : null}
              {progress?.failed.length ? (
                <span className="warning">
                  Nie pobrano: {progress.failed.join(", ")}
                </span>
              ) : null}
            </div>
          ) : null}
          <MapView
            config={config}
            latestState={data.state}
            parts={data.parts}
            latest={
              (selection.mode === "live" ||
                (selection.mode === "day" &&
                  data.latest?.point &&
                  localDate(data.latest.point.measured_at) ===
                    selection.date)) &&
              data.state !== "future_clock"
                ? (data.latest?.point ?? null)
                : null
            }
            selectionKey={JSON.stringify(selection)}
          />
          <div className="map-footer">
            <div className="legend">
              <span>
                <i className="route-key" />
                Trasa
              </span>
              <span>
                <i className="stop-key" />
                Postój
              </span>
              <span>
                <i className="gap-key" />
                Przerwa GPS
              </span>
            </div>
            <span>Odległość szacowana z GPS · Europe/Warsaw</span>
          </div>
        </Archive>
      )}
    </>
  );
}
