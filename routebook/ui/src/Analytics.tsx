import { SymbolIcon } from "./icons";
import {
  Action,
  Choice,
  Dashboard,
  Disclosure,
  Editor,
  Feedback,
  Field,
  JourneyRow,
  Metrics as MetricGrid,
  Panel,
  PlaceRemoval,
  Quality,
} from "./material";
import {
  useCallback,
  useEffect,
  useLayoutEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import type { Metrics, NamedPlace, Visit } from "../../contract/analytics.js";
import type { RuntimeConfig } from "./types";
import { analyticsApi } from "./analytics-api";
import {
  duration,
  nearestObservation,
  periodBounds,
  replayStep,
  sameRevision,
  speed,
} from "./analytics-model";
import { km, localDate, time, type Geometry } from "./model";
import MapView from "./MapView";
import {
  recordedTime,
  type AnalyticsResponse,
  type Journey,
  type JourneyDetailResponse,
} from "./recorded-time";
import {
  InCarTime,
  InCarValue,
  CorrectionBreakdown,
  correctionLabel,
  validSeconds,
} from "./InCarTime";
import { useCorrectionRefresh } from "./use-correction-refresh";

const boundaries = {
  confirmed_stop: "potwierdzony postój",
  gps_gap: "luka GPS",
  recording_boundary: "granica zapisu",
  context_limit: "granica dostępnych obserwacji",
};
const endpoint = (value: Journey["start"]) =>
  value.place?.name ?? "Nienazwane miejsce";
function reveal(element: HTMLElement | null) {
  element?.focus({ preventScroll: true });
  element?.scrollIntoView({ block: "center", behavior: "instant" });
}
const datetime = (value: string) => `${localDate(value)} · ${time(value)}`;
function MetricsView({
  value,
  observed = true,
}: {
  value: Metrics;
  observed?: boolean;
}) {
  const entries = [
    ["Dystans GPS", observed ? `${km(value.meters)} km` : "Brak danych"],
    ["W ruchu", observed ? duration(value.moving_seconds) : "Brak danych"],
    [
      "Postoje w przejazdach",
      observed ? duration(value.stopped_seconds) : "Brak danych",
    ],
    [
      "Czas bez rozstrzygnięcia",
      observed ? duration(value.unknown_seconds) : "Brak danych",
    ],
    ["Średnia w ruchu", speed(observed ? value.moving_average_mps : null)],
    [
      "Średnia całej podróży",
      speed(observed ? value.overall_average_mps : null),
    ],
    ["Maksimum obserwowane", speed(observed ? value.observed_max_mps : null)],
  ];
  return (
    <MetricGrid
      metrics={entries.map(([label, value]) => ({
        label,
        value,
        description:
          label === "Średnia w ruchu"
            ? "Dystans w ruchu / obserwowany czas ruchu"
            : undefined,
      }))}
    />
  );
}
export default function Analytics({
  config,
  date,
  invalidation,
}: {
  config: RuntimeConfig;
  date: string;
  invalidation: string;
}) {
  const api = useMemo(() => analyticsApi(config.deviceId!), [config.deviceId]);
  const [period, setPeriod] = useState<"day" | "week" | "month">("day");
  const [anchor, setAnchor] = useState(date);
  const bounds = periodBounds(anchor, period);
  const [selected, setSelected] = useState("");
  const [refresh, setRefresh] = useState(0);
  const selectedRow = useRef<HTMLButtonElement>(null);
  const detailTitle = useRef<HTMLHeadingElement>(null);
  // React runs the ref cleanup before detaching the old measurements.
  // Never move focus again when the replacement request eventually resolves.
  const measurementRef = useCallback((node: HTMLDivElement | null) => {
    if (!node) return;
    return () => {
      if (node.contains(document.activeElement)) detailTitle.current?.focus();
    };
  }, []);
  // Keep the list mounted during a same-period refresh so a focused row
  // survives SSE. Only the current request may supply measurements or writes.
  const scope = useMemo(
    () => ({ api, from: bounds.from, to: bounds.to }),
    [api, bounds.from, bounds.to],
  );
  const request = useMemo(
    () => ({ scope, invalidation, refresh }),
    [scope, invalidation, refresh],
  );
  const [diary, setDiary] = useState<{
    request: typeof request;
    value?: AnalyticsResponse;
    error?: string;
  }>();
  const summary = diary?.request.scope === scope ? diary.value : undefined;
  const loading = config.mode !== "synthetic" && diary?.request !== request;
  const error = diary?.request === request ? diary.error : undefined;
  const selectedJourney = summary?.journeys.find(
    (j) => j.journey_id === selected,
  );
  // A second visit to the same ID still owns a different read (2 → 1 → 2).
  const read = useMemo(
    () => (!loading && summary && selected ? { summary, selected } : undefined),
    [loading, summary, selected],
  );
  const [result, setResult] = useState<{
    read: NonNullable<typeof read>;
    value?: JourneyDetailResponse;
    error?: string;
  }>();
  const detail = result?.read === read ? result?.value : undefined;
  const detailError = result?.read === read ? result?.error : undefined;
  const correctionRefresh = useCallback(() => setRefresh((n) => n + 1), []);
  useCorrectionRefresh(
    summary?.correction_next_refresh_at,
    summary?.correction_computed_at,
    correctionRefresh,
  );
  const [draft, setDraft] = useState<PlaceDraft & { revision: number }>();
  const draftName = useRef<HTMLInputElement>(null);
  const focusDraft = useRef(false);
  // A read can remount a retained draft. Only an explicit user action
  // should move focus from the date or refresh button into the editor.
  useLayoutEffect(() => {
    if (!focusDraft.current) return;
    focusDraft.current = false;
    draftName.current?.focus();
  }, [draft]);
  const placesTitle = useRef<HTMLHeadingElement>(null);
  const staleDraft = draft && draft.revision !== summary?.metadata_revision;
  const currentPlace = draft?.id
    ? summary?.places.find((p) => p.place_id === draft.id)
    : undefined;
  const draftTrigger = useRef<HTMLElement | null>(null);
  const [saving, setSaving] = useState(false);
  const [draftError, setDraftError] = useState("");
  const [removal, setRemoval] = useState<{
    id: string;
    revision: number;
    error?: string;
  }>();
  const writeAbort = useRef<AbortController | undefined>(undefined);
  const mismatchRetries = useRef(0);
  useEffect(() => {
    mismatchRetries.current = 0;
  }, [invalidation, bounds.from, bounds.to]);
  useEffect(() => () => writeAbort.current?.abort(), []);
  useEffect(() => {
    if (config.mode === "synthetic") return;
    const controller = new AbortController();
    const { api, from, to } = request.scope;
    void api
      .summary(from, to, controller.signal)
      .then((value) => {
        if (controller.signal.aborted) return;
        setDiary({ request, value });
        setSelected((id) =>
          value.journeys.some((j) => j.journey_id === id)
            ? id
            : (value.journeys[0]?.journey_id ?? ""),
        );
      })
      .catch((e: unknown) => {
        if (!controller.signal.aborted)
          setDiary({
            request,
            error: e instanceof Error ? e.message : "Błąd pobierania analiz.",
          });
      });
    return () => controller.abort();
  }, [request, config.mode]);
  useEffect(() => {
    setResult(undefined);
    if (!read) return;
    const controller = new AbortController();
    void api
      .journey(bounds.from, bounds.to, read.selected, controller.signal)
      .then((value) => {
        if (controller.signal.aborted) return;
        if (!sameRevision(value, read.summary)) {
          if (mismatchRetries.current++ < 2) {
            setRefresh((n) => n + 1);
            return;
          }
          throw Error(
            "Historia została uzupełniona. Odśwież analizy, aby zsynchronizować podróż.",
          );
        }
        if (value.journey.journey_id !== read.selected)
          throw Error("Odpowiedź dotyczy innej podróży. Odśwież analizy.");
        mismatchRetries.current = 0;
        setResult({ read, value });
      })
      .catch((e: unknown) => {
        if (!controller.signal.aborted)
          setResult({
            read,
            error: e instanceof Error ? e.message : "Błąd pobierania podróży.",
          });
      });
    return () => controller.abort();
  }, [api, bounds.from, bounds.to, read]);
  function openDraft(value: PlaceDraft) {
    if (!summary || loading || saving) return;
    draftTrigger.current =
      document.activeElement instanceof HTMLElement
        ? document.activeElement
        : null;
    focusDraft.current = true;
    setDraft({ ...value, revision: summary.metadata_revision });
    setDraftError("");
  }
  async function savePlace(event: React.FormEvent) {
    event.preventDefault();
    if (!summary || loading || !draft || staleDraft || saving) return;
    const controller = new AbortController();
    writeAbort.current = controller;
    setSaving(true);
    setDraftError("");
    try {
      await api.write(
        draft.id,
        {
          expected_metadata_revision: draft.revision,
          name: draft.name.trim(),
          lat: Number(draft.lat),
          lon: Number(draft.lon),
          radius_m: Number(draft.radius),
        },
        controller.signal,
      );
      if (!controller.signal.aborted) {
        setDraft(undefined);
        setRefresh((n) => n + 1);
      }
    } catch (e) {
      if (!controller.signal.aborted) setDraftError((e as Error).message);
    } finally {
      if (!controller.signal.aborted) setSaving(false);
    }
  }
  async function removePlace() {
    if (
      !summary ||
      loading ||
      saving ||
      !removal ||
      removal.revision !== summary.metadata_revision
    )
      return;
    const controller = new AbortController();
    writeAbort.current = controller;
    setSaving(true);
    setRemoval({ ...removal, error: undefined });
    try {
      await api.remove(removal.id, removal.revision, controller.signal);
      if (!controller.signal.aborted) {
        setRemoval(undefined);
        setRefresh((n) => n + 1);
      }
    } catch (e) {
      if (!controller.signal.aborted)
        setRemoval({ ...removal, error: (e as Error).message });
    } finally {
      if (!controller.signal.aborted) setSaving(false);
    }
  }
  return (
    <Dashboard
      title="Dziennik podróży"
      description="Przejazdy, miejsca i rytm dnia z zapisanych pomiarów GPS."
      periods={
        [
          ["day", "Dzień"],
          ["week", "Tydzień"],
          ["month", "Miesiąc"],
        ] as const
      }
      selected={period}
      onSelect={setPeriod}
      scope={
        <>
          <label>
            Data okresu
            <Field
              type="date"
              value={anchor}
              onChange={(e) => {
                if (e.target.value) setAnchor(e.target.value);
              }}
            />
          </label>
          <Action intent="refresh" onClick={() => setRefresh((n) => n + 1)}>
            Odśwież analizy
          </Action>
        </>
      }
      caption={`${bounds.from === bounds.to ? bounds.from : bounds.from + " – " + bounds.to} · Europe/Warsaw`}
    >
      {loading ? (
        <Feedback kind="status">Pobieranie obserwacji…</Feedback>
      ) : null}
      {import.meta.env.DEV && config.mode === "synthetic" ? (
        <Feedback kind="info">
          Analizy wymagają połączonego archiwum. Scenariusze demonstracyjne
          dotyczą widoków Dzień, Na żywo i Zakres.
        </Feedback>
      ) : null}
      {error ? <Feedback kind="error">{error}</Feedback> : null}
      {summary ? (
        <>
          <Panel section="period" label="Podsumowanie okresu">
            <div className="section-title">
              <h2>
                Wybrany{" "}
                {period === "day"
                  ? "dzień"
                  : period === "week"
                    ? "tydzień"
                    : "miesiąc"}
              </h2>
              <span>
                {summary.journeys.length} podróży ·{" "}
                {summary.journeys.filter((j) => j.complete).length} kompletnych
              </span>
            </div>
            <InCarTime
              value={summary.totals}
              observed={summary.totals.point_count !== 0}
            />
            <MetricsView
              value={summary.totals}
              observed={summary.journeys.length > 0}
            />
            <p className="muted">
              {validSeconds(summary.totals.in_car_seconds)
                ? "Czas w samochodzie pomija wykluczoną końcówkę postoju; szczegóły pokazują surowy zapis i podstawę korekty. "
                : "Korekta czasu jest niedostępna. Surowy czas GPS obejmuje także końcowy postój przy ciągłym zapisie. "}
              Pozostałe czasy i dystans dotyczą przejazdów w wybranym okresie.
              Parking między przejazdami (≥10 min) jest pominięty; pełne wizyty
              są poniżej. Podróż na granicy dat ma pełne dane w dzienniku.
              Średnia całej podróży jest dostępna wyłącznie przy kompletnym
              zapisie.
            </p>
            <RecordedPeriods summary={summary} />
          </Panel>
          <div className="journey-workspace">
            <Panel section="journeys">
              <div className="section-title">
                <h2>Podróże</h2>
                <span>{summary.journeys.length}</span>
              </div>
              {summary.journeys.length ? (
                <table className="journey-table" aria-label="Wybór podróży">
                  <thead>
                    <tr>
                      <th scope="col">Przejazd</th>
                      <th scope="col">Czas</th>
                      <th scope="col">Dystans GPS</th>
                      <th scope="col">W ruchu</th>
                      <th scope="col">Zapis</th>
                    </tr>
                  </thead>
                  <tbody>
                    {summary.journeys.map((j) => {
                      const recorded =
                        validSeconds(j.in_car_seconds) ||
                        validSeconds(j.recorded_seconds);
                      return (
                        <JourneyRow
                          key={j.journey_id}
                          selected={selected === j.journey_id}
                          selectedRef={selectedRow}
                          onSelect={() => setSelected(j.journey_id)}
                          onShow={() => reveal(detailTitle.current)}
                          route={`${endpoint(j.start)} → ${endpoint(j.end)}`}
                          start={datetime(j.start_at)}
                          end={
                            localDate(j.start_at) === localDate(j.end_at)
                              ? time(j.end_at)
                              : datetime(j.end_at)
                          }
                          distance={`${km(j.meters)} km`}
                          moving={duration(j.moving_seconds)}
                          complete={j.complete}
                        >
                          {recorded ? (
                            <InCarValue value={j} />
                          ) : (
                            duration(j.elapsed_seconds)
                          )}
                          {" · "}
                          {recorded
                            ? correctionLabel(j)
                            : "Czas podróży (z lukami) · korekta niedostępna"}
                        </JourneyRow>
                      );
                    })}
                  </tbody>
                </table>
              ) : (
                <p className="empty-note">
                  Brak podróży w tym okresie. Brak obserwacji nie oznacza
                  postoju.
                </p>
              )}
            </Panel>
            <Panel section="detail" label="Wybrana podróż">
              <div className="section-title">
                <h2 id="journey-measurements" tabIndex={-1} ref={detailTitle}>
                  {selectedJourney
                    ? `${endpoint(selectedJourney.start)} → ${endpoint(selectedJourney.end)}`
                    : "Wybrana podróż"}
                </h2>
                {selectedJourney && (
                  <>
                    <Quality complete={selectedJourney.complete} />
                    <Action
                      intent="utility"
                      onClick={() => reveal(selectedRow.current)}
                    >
                      Wróć do podróży
                    </Action>
                  </>
                )}
              </div>
              {detailError ? (
                <Feedback kind="error">{detailError}</Feedback>
              ) : detail ? (
                <div ref={measurementRef}>
                  <JourneyPanel
                    saving={saving}
                    detail={detail}
                    config={config}
                    onPlace={(lat, lon) => openDraft(placeDraft(lat, lon))}
                  />
                </div>
              ) : (
                <p className="empty-note" role="status">
                  {selected
                    ? "Pobieranie podróży…"
                    : "Wybierz podróż, aby zobaczyć trasę i prędkość."}
                </p>
              )}
            </Panel>
          </div>
          <Panel section="visits">
            <div className="section-title">
              <h2>Obserwowane wizyty</h2>
              <span>{summary.visits.length}</span>
            </div>
            <p className="muted">
              Wyłącznie obserwowane postoje ≥3 min. Luka GPS nie jest wizytą.
            </p>
            {summary.visits.length ? (
              <div className="visits">
                {summary.visits.map((v) => (
                  <VisitRow
                    saving={saving}
                    loading={loading}
                    key={v.visit_id}
                    visit={v}
                    onPlace={() =>
                      openDraft(
                        v.place ? fromPlace(v.place) : placeDraft(v.lat, v.lon),
                      )
                    }
                  />
                ))}
              </div>
            ) : (
              <p className="empty-note">
                Brak obserwowanych wizyt w tym okresie.
              </p>
            )}
          </Panel>
          <Panel section="comparisons">
            <div className="section-title">
              <h2>Powtarzające się kierunki</h2>
              <span>A → B</span>
            </div>
            <p className="muted">
              Te same nazwane miejsca początku i końca nie oznaczają tych samych
              dróg. Mediany obejmują zaobserwowane podróże; liczba kompletnych
              zapisów pokazuje jakość próbki.
            </p>
            {summary.comparisons.length ? (
              <div className="comparison-grid">
                {summary.comparisons.map((c) => (
                  <article
                    className="comparison"
                    key={`${c.from_place.place_id}:${c.to_place.place_id}`}
                  >
                    <h3>
                      {c.from_place.name} → {c.to_place.name}
                    </h3>
                    <p>
                      {c.count} podróży · {c.complete_count} kompletnych
                    </p>
                    <dl>
                      <div>
                        <dt>Mediana czasu w samochodzie</dt>
                        <dd>{recordedTime(c.median_in_car_seconds)}</dd>
                      </div>
                      <div>
                        <dt>Średni czas w samochodzie</dt>
                        <dd>{recordedTime(c.mean_in_car_seconds)}</dd>
                      </div>
                      <div>
                        <dt>Mediana wykluczonej końcówki</dt>
                        <dd>{recordedTime(c.median_excluded_tail_seconds)}</dd>
                      </div>
                      <div>
                        <dt>Mediana zapisu GPS (surowego)</dt>
                        <dd>{recordedTime(c.median_recorded_seconds)}</dd>
                      </div>
                      <div>
                        <dt>Średni zapis GPS (surowy)</dt>
                        <dd>{recordedTime(c.mean_recorded_seconds)}</dd>
                      </div>
                      <div>
                        <dt>Średnia wykluczona końcówka</dt>
                        <dd>{recordedTime(c.mean_excluded_tail_seconds)}</dd>
                      </div>
                      <div>
                        <dt>Mediana czasu podróży (z lukami)</dt>
                        <dd>{duration(c.median_seconds)}</dd>
                      </div>
                      <div>
                        <dt>Mediana dystansu</dt>
                        <dd>{km(c.median_meters)} km</dd>
                      </div>
                      <div>
                        <dt>Mediana postojów</dt>
                        <dd>
                          {new Intl.NumberFormat("pl-PL", {
                            maximumFractionDigits: 1,
                          }).format(c.median_stop_count)}
                        </dd>
                      </div>
                    </dl>
                    <p className="recorded-explanation">
                      {correctionLabel({
                        in_car_seconds: c.median_in_car_seconds,
                        excluded_tail_seconds: c.median_excluded_tail_seconds,
                        confirmed_excluded_seconds:
                          c.confirmed_excluded_seconds,
                        estimated_excluded_seconds:
                          c.estimated_excluded_seconds,
                        provisional_excluded_seconds:
                          c.provisional_excluded_seconds,
                      })}
                    </p>
                    <p className="muted">
                      Wykluczenie w próbce: potwierdzone sygnałem zasilania{" "}
                      {recordedTime(c.confirmed_excluded_seconds)} · szacowane
                      GPS {recordedTime(c.estimated_excluded_seconds)} · w tym
                      tymczasowe {recordedTime(c.provisional_excluded_seconds)}.
                      Czas podróży przed korektą obejmuje również luki
                      obserwacji.
                    </p>
                    <Disclosure
                      kind="departures"
                      label="Godzina wyjazdu · liczebność próbki"
                    >
                      <div
                        className="table-scroll"
                        role="region"
                        aria-label="Godziny wyjazdu"
                        tabIndex={0}
                      >
                        <table>
                          <thead>
                            <tr>
                              <th>Godzina</th>
                              <th>Podróże</th>
                              <th>Mediana czasu w samochodzie</th>
                              <th>Średni czas w samochodzie</th>
                              <th>Czas podróży przed korektą</th>
                              <th>Mediana km</th>
                            </tr>
                          </thead>
                          <tbody>
                            {c.departures.map((d) => (
                              <tr key={d.hour}>
                                <td>{String(d.hour).padStart(2, "0")}:00</td>
                                <td>{d.count}</td>
                                <td>{recordedTime(d.median_in_car_seconds)}</td>
                                <td>{recordedTime(d.mean_in_car_seconds)}</td>
                                <td>{duration(d.median_seconds)}</td>
                                <td>{km(d.median_meters)}</td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    </Disclosure>
                  </article>
                ))}
              </div>
            ) : (
              <p className="empty-note">
                Brak porównań. Nadaj nazwy miejscom początku i końca, aby
                grupować kierunki.
              </p>
            )}
          </Panel>
          <Panel section="places">
            <div className="section-title">
              <h2 ref={placesTitle} tabIndex={-1}>
                Twoje miejsca
              </h2>
              <Action
                intent="open"
                disabled={saving}
                aria-disabled={saving || loading}
                onClick={() => openDraft(placeDraft())}
              >
                Dodaj miejsce
              </Action>
            </div>
            <p className="muted">
              Nazwy i promienie są prywatne. Zmiana miejsca przelicza wizyty i
              kierunki, zachowując oryginalne pomiary.
            </p>
            {draftError && !staleDraft ? (
              <Feedback kind="error">{draftError}</Feedback>
            ) : null}
            {draft ? (
              <Editor
                title={draft.id ? "Edytuj miejsce" : "Nowe miejsce"}
                busy={saving}
                blocked={loading || !!staleDraft}
                valid={!!draft.name.trim()}
                onSubmit={savePlace}
                onCancel={() => {
                  setDraft(undefined);
                  setDraftError("");
                  const trigger = draftTrigger.current;
                  if (trigger?.isConnected && !trigger.matches(":disabled"))
                    trigger.focus();
                  else placesTitle.current?.focus();
                }}
              >
                {staleDraft && (
                  <Feedback kind="error">
                    <span>
                      Dane miejsc zmieniły się od otwarcia szkicu.{" "}
                      {draft.id && !currentPlace ? (
                        "To miejsce zostało usunięte. Anuluj edycję, aby wrócić do listy."
                      ) : (
                        <>
                          {currentPlace && (
                            <>
                              Aktualne miejsce to „{currentPlace.name}” (
                              {currentPlace.lat}, {currentPlace.lon}), promień{" "}
                              {currentPlace.radius_m} m.{" "}
                            </>
                          )}
                          Porównaj szkic z aktualnymi danymi przed zapisem.{" "}
                          <Action
                            intent="utility"
                            disabled={saving}
                            aria-disabled={saving || loading}
                            onClick={() => {
                              if (saving || loading) return;
                              focusDraft.current = true;
                              setDraft({
                                ...draft,
                                revision: summary.metadata_revision,
                              });
                              setDraftError("");
                            }}
                          >
                            Zachowaj mój szkic
                          </Action>
                        </>
                      )}
                    </span>
                  </Feedback>
                )}
                <label>
                  Nazwa
                  <Field
                    ref={draftName}
                    required
                    maxLength={80}
                    disabled={saving}
                    value={draft.name}
                    onChange={(e) =>
                      setDraft({ ...draft, name: e.target.value })
                    }
                  />
                </label>
                <label>
                  Szerokość geograficzna
                  <Field
                    required
                    type="number"
                    min={-90}
                    max={90}
                    step="any"
                    disabled={saving}
                    value={draft.lat}
                    onChange={(e) =>
                      setDraft({ ...draft, lat: e.target.value })
                    }
                  />
                </label>
                <label>
                  Długość geograficzna
                  <Field
                    required
                    type="number"
                    min={-180}
                    max={180}
                    step="any"
                    disabled={saving}
                    value={draft.lon}
                    onChange={(e) =>
                      setDraft({ ...draft, lon: e.target.value })
                    }
                  />
                </label>
                <label>
                  Promień (m)
                  <Field
                    required
                    type="number"
                    min={25}
                    max={1000}
                    disabled={saving}
                    value={draft.radius}
                    onChange={(e) =>
                      setDraft({ ...draft, radius: e.target.value })
                    }
                  />
                </label>
              </Editor>
            ) : null}
            {summary.places.length ? (
              <ul className="places-list">
                {summary.places.map((p) => (
                  <li key={p.place_id}>
                    <div>
                      <strong>{p.name}</strong>
                      <span>Promień {p.radius_m} m</span>
                    </div>
                    <div className="place-actions">
                      <Action
                        intent="edit"
                        disabled={saving}
                        aria-disabled={saving || loading}
                        onClick={() => openDraft(fromPlace(p))}
                      >
                        Edytuj<span className="sr-only"> {p.name}</span>
                      </Action>
                      <PlaceRemoval
                        name={p.name}
                        busy={saving}
                        loading={loading}
                        open={removal?.id === p.place_id}
                        stale={removal?.revision !== summary.metadata_revision}
                        onOpen={() => {
                          if (saving || loading) return;
                          setRemoval({
                            id: p.place_id,
                            revision: summary.metadata_revision,
                          });
                        }}
                        onCancel={() => setRemoval(undefined)}
                        onConfirm={() => void removePlace()}
                      />
                      {removal?.id === p.place_id && removal.error && (
                        <Feedback kind="error">
                          Brak potwierdzenia usunięcia. {removal.error}
                        </Feedback>
                      )}
                    </div>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="empty-note">
                Brak nazwanych miejsc. Możesz dodać je z wizyty albo
                zaznaczonego pomiaru.
              </p>
            )}
          </Panel>
          <p className="analytics-footnote">
            Historia odzwierciedla dostępne obserwacje. Późniejsze uzupełnienie
            zapisu może zmienić podróże i statystyki.
          </p>
        </>
      ) : null}
    </Dashboard>
  );
}
function RecordedPeriods({ summary }: { summary: AnalyticsResponse }) {
  return (
    <Disclosure
      kind="periods"
      label="Czas w samochodzie według dni, tygodni i miesięcy"
    >
      {(
        [
          ["Dni", summary.days],
          ["Tygodnie od poniedziałku", summary.weeks],
          ["Miesiące", summary.months],
        ] as const
      ).map(([label, rows]) => (
        <div
          className="table-scroll"
          key={label}
          role="region"
          aria-label={label}
          tabIndex={0}
        >
          <table>
            <caption>{label} · na podstawie zapisu GPS</caption>
            <thead>
              <tr>
                <th scope="col">Okres</th>
                <th scope="col">Czas w samochodzie</th>
              </tr>
            </thead>
            <tbody>
              {rows.length ? (
                rows.map((row) => (
                  <tr key={row.period}>
                    <th scope="row">{row.period}</th>
                    <td>
                      <InCarValue
                        value={row}
                        observed={row.point_count !== 0}
                      />
                      <small className="recorded-explanation">
                        {correctionLabel(row)}
                      </small>
                      <CorrectionBreakdown
                        value={row}
                        observed={row.point_count !== 0}
                      />
                    </td>
                  </tr>
                ))
              ) : (
                <tr>
                  <td colSpan={2}>Brak danych</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      ))}
    </Disclosure>
  );
}
type PlaceDraft = {
  id?: string;
  name: string;
  lat: string;
  lon: string;
  radius: string;
};
const placeDraft = (lat?: number, lon?: number): PlaceDraft => ({
  name: "",
  lat: lat == null ? "" : String(lat),
  lon: lon == null ? "" : String(lon),
  radius: "100",
});
const fromPlace = (p: NamedPlace): PlaceDraft => ({
  id: p.place_id,
  name: p.name,
  lat: String(p.lat),
  lon: String(p.lon),
  radius: String(p.radius_m),
});
function VisitRow({
  visit: v,
  onPlace,
  saving,
  loading,
}: {
  saving: boolean;
  loading: boolean;
  visit: Visit;
  onPlace: () => void;
}) {
  return (
    <article className="visit-row">
      <span className="visit-dot" aria-hidden="true" />
      <div>
        <strong>{v.place?.name ?? "Nienazwane miejsce"}</strong>
        <span>
          {datetime(v.start_at)} – {datetime(v.end_at)}
        </span>
      </div>
      <div>
        <strong>{duration(v.duration_seconds)}</strong>
        <span>{duration(v.overlap_seconds)} w okresie</span>
      </div>
      <Action
        intent={v.place ? "edit" : "open"}
        disabled={saving}
        aria-disabled={saving || loading}
        onClick={onPlace}
      >
        {v.place ? "Edytuj miejsce" : "Nazwij miejsce"}
      </Action>
    </article>
  );
}
function JourneyPanel({
  detail,
  config,
  onPlace,
  saving,
}: {
  saving: boolean;
  detail: JourneyDetailResponse;
  config: RuntimeConfig;
  onPlace: (lat: number, lon: number) => void;
}) {
  const [cursor, setCursor] = useState(0);
  const [playing, setPlaying] = useState(false);
  const [tempo, setTempo] = useState(20);
  const [skip, setSkip] = useState("");
  const playbackClock = useRef(0);
  const cursorRef = useRef(0);
  const j = detail.journey;
  const point = detail.points[cursor];
  const samplesById = useMemo(
    () => new Map(detail.speed_samples.map((s) => [s.event_id, s])),
    [detail],
  );
  const selectedSpeed = samplesById.get(point?.event_id);
  const measuredSpeed = selectedSpeed?.accepted
    ? selectedSpeed.speed_mps
    : null;
  const speedLabel =
    speed(measuredSpeed) +
    (selectedSpeed?.speed_mps != null && !selectedSpeed.accepted
      ? " · pomiar odrzucony jakościowo"
      : "");
  const cursorLabel = point
    ? `Pomiar ${cursor + 1} z ${detail.points.length}, ${datetime(point.measured_at)}, ${speedLabel}`
    : "Brak pomiaru";
  const parts = useMemo<Record<string, Geometry>>(
    () => ({
      journey: {
        segments: detail.segments.map((s) => ({
          ...s,
          source_segment_id: s.points[0]?.segment_id ?? s.run_id,
          edge_from: null,
        })),
        stops: detail.visits.map((v) => ({ ...v, stop_id: v.visit_id })),
        gaps: detail.timeline
          .filter((t) => t.state === "unknown")
          .map((t) => ({ from: t.start_at, to: t.end_at })),
        points: detail.points.length,
      },
    }),
    [detail],
  );
  const runs = useMemo(
    () =>
      new Map(
        detail.segments.flatMap((s) =>
          s.points.map((p) => [p.event_id, s.run_id] as const),
        ),
      ),
    [detail],
  );
  useEffect(() => {
    setCursor(0);
    cursorRef.current = 0;
    setPlaying(false);
    setSkip("");
    playbackClock.current = Date.parse(
      detail.points[0]?.measured_at ?? j.start_at,
    );
  }, [detail, j.start_at]);
  useEffect(() => {
    if (!playing || !detail.points.length) return;
    let previous = performance.now();
    const id = setInterval(() => {
      const now = performance.now();
      playbackClock.current += (now - previous) * tempo;
      previous = now;
      const next = replayStep(
        detail,
        cursorRef.current,
        playbackClock.current,
        runs,
      );
      playbackClock.current = next.clock;
      cursorRef.current = next.cursor;
      setCursor(next.cursor);
      if (next.skipped > 0)
        setSkip(
          `Pominięto przerwę obserwacji: ${duration(next.skipped)}. Bez odtwarzania brakującej trasy.`,
        );
      if (next.cursor >= detail.points.length - 1) setPlaying(false);
    }, 100);
    return () => clearInterval(id);
  }, [playing, tempo, detail, runs]);
  function choose(index: number) {
    const bounded = Math.max(0, Math.min(detail.points.length - 1, index));
    setCursor(bounded);
    cursorRef.current = bounded;
    setPlaying(false);
    setSkip("");
    playbackClock.current = Date.parse(
      detail.points[bounded]?.measured_at ?? j.start_at,
    );
  }
  function play() {
    if (cursor >= detail.points.length - 1) {
      setSkip("");
      setCursor(0);
      cursorRef.current = 0;
      playbackClock.current = Date.parse(detail.points[0].measured_at);
    }
    setPlaying((value) => !value);
  }
  return (
    <>
      <p className="journey-observations">
        Początek obserwacji: {datetime(j.start_at)}
        <br />
        Koniec obserwacji: {datetime(j.end_at)}
      </p>
      <div className="measurement-pair">
        <div className="journey-map">
          <MapView
            config={config}
            parts={parts}
            latest={null}
            historical={point ?? null}
            latestState="stale"
            selectionKey={j.journey_id}
            onObservation={(lon, lat) =>
              choose(nearestObservation(detail.points, lon, lat))
            }
          />
          <span className="historical-label">
            <i /> Pozycja historyczna ·{" "}
            {point ? time(point.measured_at) : "Brak pomiaru"}
          </span>
        </div>
        {detail.points.length ? (
          <SpeedChart
            detail={detail}
            cursor={cursor}
            onCursor={choose}
            speedMps={measuredSpeed}
            cursorLabel={cursorLabel}
          />
        ) : null}
      </div>
      {detail.points.length ? (
        <>
          <div className="replay-controls">
            <Action
              intent="play"
              onClick={play}
              aria-label={playing ? "Wstrzymaj odtwarzanie" : "Odtwórz podróż"}
            >
              <SymbolIcon name={playing ? "pause" : "play"} />
              {playing ? "Wstrzymaj" : "Odtwórz"}
            </Action>
            <label>
              Tempo
              <Choice
                aria-label="Tempo"
                value={tempo}
                onChange={(e) => setTempo(Number(e.target.value))}
              >
                {[1, 5, 20, 60, 120].map((t) => (
                  <option key={t} value={t}>
                    {t}×
                  </option>
                ))}
              </Choice>
            </label>
            <span>
              Pomiar {cursor + 1}/{detail.points.length}
            </span>
          </div>
          <label className="replay-slider">
            Pozycja w podróży
            <Field
              aria-label="Pozycja w podróży"
              aria-valuetext={cursorLabel}
              type="range"
              min={0}
              max={detail.points.length - 1}
              step={1}
              value={cursor}
              onChange={(e) => choose(Number(e.target.value))}
            />
          </label>
          <p className="cursor-readout">
            <strong>
              {point ? datetime(point.measured_at) : "Brak pomiaru"}
            </strong>
            <span>Prędkość pomiaru: {speedLabel}</span>
            <Action
              intent="open"
              disabled={saving}
              onClick={() => onPlace(point.lat, point.lon)}
            >
              Nazwij zaznaczone miejsce
            </Action>
          </p>
          <p className="replay-note" aria-live="polite">
            {skip ||
              "Odtwarzanie przechodzi po zapisanych pomiarach. Przerwy są pomijane, bez interpolacji. Suwak i strzałki klawiatury wybierają pomiar."}
          </p>
        </>
      ) : null}
      <p className="muted">
        Granice: {boundaries[j.start_boundary]} → {boundaries[j.end_boundary]}.{" "}
        {j.point_count} pomiarów · {j.stop_count} obserwowanych postojów.
      </p>
      <InCarTime value={j} observed={j.point_count !== 0} />
      <p className="muted">
        Pełny czas podróży przed korektą: {duration(j.elapsed_seconds)}. Luki
        obserwacji pozostają nierozstrzygnięte.
      </p>
      {detail.correction_intervals?.length ? (
        <Disclosure kind="correction" label="Przedziały wykluczenia">
          <ul>
            {detail.correction_intervals.map((interval, i) => (
              <li key={`${interval.start_at}:${i}`}>
                {datetime(interval.start_at)} – {datetime(interval.end_at)} ·{" "}
                {interval.reason === "confirmed_power_off"
                  ? "potwierdzone sygnałem zasilania"
                  : interval.reason === "provisional_archive_tail"
                    ? "szacowany postój końcowy · tymczasowy"
                    : "szacowany postój końcowy na podstawie GPS"}
              </li>
            ))}
          </ul>
        </Disclosure>
      ) : null}
      <MetricsView value={j} />
    </>
  );
}
function SpeedChart({
  detail,
  cursor,
  speedMps,
  cursorLabel,
  onCursor,
}: {
  detail: JourneyDetailResponse;
  cursor: number;
  speedMps: number | null;
  cursorLabel: string;
  onCursor: (value: number) => void;
}) {
  const svg = useRef<SVGSVGElement>(null);
  const { points, speed_samples: samples } = detail;
  const start = Date.parse(points[0].measured_at),
    end = Date.parse(points.at(-1)!.measured_at);
  const scaleX = (t: string) =>
    20 + ((Date.parse(t) - start) / Math.max(1, end - start)) * 960;
  const { max, paths, scaleY } = useMemo(() => {
    let max = 10;
    for (const sample of samples)
      if (sample.accepted && sample.speed_mps != null)
        max = Math.max(max, Math.ceil((sample.speed_mps * 3.6) / 10) * 10);
    const scaleY = (s: number) => 144 - ((s * 3.6) / max) * 128;
    const sampleMap = new Map(samples.map((s) => [s.event_id, s]));
    const paths: { line: string; area: string }[] = [];
    for (const segment of detail.segments) {
      let line = "",
        first = "",
        last = "";
      function finish() {
        if (!line) return;
        // A single accepted point still needs a visible round cap.
        paths.push({
          line: first === last ? line + "h0" : line,
          area: line + `L${last},144H${first}Z`,
        });
        line = "";
      }
      for (const p of segment.points) {
        const sample = sampleMap.get(p.event_id);
        if (!sample?.accepted || sample.speed_mps == null) {
          finish();
          continue;
        }
        last = scaleX(p.measured_at).toFixed(1);
        if (!line) first = last;
        line += `${line ? "L" : "M"}${last},${scaleY(sample.speed_mps).toFixed(1)} `;
      }
      finish();
    }
    return { max, paths, scaleY };
  }, [detail]);
  const x = scaleX(points[cursor].measured_at);
  function seek(clientX: number) {
    const rect = svg.current!.getBoundingClientRect();
    const clock =
      start +
      Math.max(
        0,
        Math.min(1, (((clientX - rect.left) / rect.width) * 1000 - 20) / 960),
      ) *
        (end - start);
    let nearest = 0,
      distance = Infinity;
    points.forEach((p, i) => {
      const d = Math.abs(Date.parse(p.measured_at) - clock);
      if (d < distance) {
        nearest = i;
        distance = d;
      }
    });
    onCursor(nearest);
  }
  return (
    <div className="speed-chart">
      <div className="section-title">
        <h3>Prędkość w czasie</h3>
        <span>km/h · pomiary po filtrze jakości</span>
      </div>
      <div className="chart-plot">
        <div className="chart-scale" aria-hidden="true">
          <span>{max}</span>
          <span>{max / 2}</span>
          <span>0</span>
        </div>
        <svg
          ref={svg}
          viewBox="0 0 1000 160"
          preserveAspectRatio="none"
          role="slider"
          aria-label="Kursor wykresu prędkości"
          aria-valuemin={1}
          aria-valuemax={points.length}
          aria-valuenow={cursor + 1}
          aria-valuetext={cursorLabel}
          tabIndex={0}
          onKeyDown={(e) => {
            if (
              [
                "ArrowLeft",
                "ArrowRight",
                "ArrowUp",
                "ArrowDown",
                "Home",
                "End",
              ].includes(e.key)
            ) {
              e.preventDefault();
              onCursor(
                e.key === "Home"
                  ? 0
                  : e.key === "End"
                    ? points.length - 1
                    : Math.max(
                        0,
                        Math.min(
                          points.length - 1,
                          cursor +
                            (e.key === "ArrowRight" || e.key === "ArrowUp"
                              ? 1
                              : -1),
                        ),
                      ),
              );
            }
          }}
          onPointerDown={(e) => {
            if (!e.isPrimary || e.button !== 0) return;
            e.currentTarget.setPointerCapture(e.pointerId);
            seek(e.clientX);
          }}
          onPointerMove={(e) => {
            if (e.currentTarget.hasPointerCapture(e.pointerId)) seek(e.clientX);
          }}
        >
          <defs>
            <pattern
              id="chart-gap-hatch"
              patternUnits="userSpaceOnUse"
              width="10"
              height="10"
              patternTransform="rotate(40)"
            >
              <rect width="10" height="10" className="chart-band" />
              <path className="chart-hatch" d="M0 0 V10" />
            </pattern>
          </defs>
          {[16, 80, 144].map((y) => (
            <line
              key={y}
              x1="20"
              x2="980"
              y1={y}
              y2={y}
              className="chart-grid"
            />
          ))}
          {detail.timeline
            .filter((t) => t.state === "unknown")
            .map((t, i) => (
              <rect
                key={i}
                x={scaleX(t.start_at)}
                y="16"
                width={Math.max(2, scaleX(t.end_at) - scaleX(t.start_at))}
                height="128"
                className="chart-gap"
              >
                <title>
                  Brak rozstrzygnięcia:{" "}
                  {duration(
                    (Date.parse(t.end_at) - Date.parse(t.start_at)) / 1000,
                  )}
                </title>
              </rect>
            ))}
          {paths.map(({ line, area }, i) => (
            <g key={i}>
              <path d={area} className="chart-area" />
              <path
                d={line}
                className="speed-path"
                vectorEffect="non-scaling-stroke"
                strokeLinecap="round"
              />
            </g>
          ))}
          <line
            x1={x}
            x2={x}
            y1="8"
            y2="152"
            className="chart-cursor"
            vectorEffect="non-scaling-stroke"
          />
          {speedMps != null && (
            <path
              d={`M${x},${scaleY(speedMps)}h0`}
              className="chart-point"
              vectorEffect="non-scaling-stroke"
              strokeLinecap="round"
            />
          )}
        </svg>
      </div>
      <div className="chart-axis">
        <span>{time(points[0].measured_at)}</span>
        <span>{time(points.at(-1)!.measured_at)}</span>
      </div>
      <p className="muted">
        {detail.timeline.some((t) => t.state === "unknown") &&
          "Kreskowane pasma oznaczają przedziały bez rozstrzygnięcia. "}
        Brak lub odrzucona prędkość przerywa linię. Wykres i mapa wskazują ten
        sam pomiar.
      </p>
    </div>
  );
}
