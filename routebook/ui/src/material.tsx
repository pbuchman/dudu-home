import { MapIcon, SymbolIcon, type SymbolName } from "./icons";
import {
  useLayoutEffect,
  useRef,
  type ComponentProps,
  type ReactNode,
} from "react";
import { clockLabel } from "./model";
import type { ClockState } from "./types";

type Intent =
  | "save"
  | "apply"
  | "retry"
  | "refresh"
  | "edit"
  | "open"
  | "cancel"
  | "remove"
  | "confirmRemoval"
  | "play"
  | "utility";
type Command = Pick<
  ComponentProps<"button">,
  | "children"
  | "disabled"
  | "onClick"
  | "aria-label"
  | "aria-controls"
  | "aria-disabled"
  | "autoFocus"
  | "ref"
> & { intent: Intent };
const icons: Partial<Record<Intent, SymbolName>> = {
  edit: "edit",
  open: "add",
  remove: "remove",
  save: "save",
  retry: "refresh",
  refresh: "refresh",
};
export function Action({ intent, children, ...button }: Command) {
  const icon = icons[intent];
  // aria-disabled preserves focus during reads. Block both the handler
  // and native activation (including the form's default submit button).
  const blocked =
    button["aria-disabled"] === true || button["aria-disabled"] === "true";
  return (
    <button
      type={intent === "save" || intent === "apply" ? "submit" : "button"}
      data-action={intent}
      {...button}
      onClick={blocked ? (event) => event.preventDefault() : button.onClick}
    >
      {icon && <SymbolIcon name={icon} />}
      {children}
    </button>
  );
}

type FieldProps = Pick<
  ComponentProps<"input">,
  | "type"
  | "ref"
  | "min"
  | "max"
  | "step"
  | "value"
  | "required"
  | "disabled"
  | "onChange"
  | "autoFocus"
  | "maxLength"
  | "aria-label"
  | "aria-valuetext"
>;
export function Field(props: FieldProps) {
  return <input {...props} />;
}
export function Choice(
  props: Pick<
    ComponentProps<"select">,
    "value" | "onChange" | "aria-label" | "children"
  >,
) {
  return <select {...props} />;
}

type Periods<T extends string> = {
  periods: readonly (readonly [T, string])[];
  selected: T;
  onSelect: (period: T) => void;
};
const destinations: Record<string, SymbolName> = {
  day: "day",
  live: "live",
  range: "range",
  analytics: "analytics",
};
export function SelectionMark({ icon }: { icon?: SymbolName }) {
  return (
    <span className="selection-mark" aria-hidden="true">
      {icon && <SymbolIcon name={icon} />}
      <SymbolIcon name="save" />
    </span>
  );
}
export function Segments<T extends string>({
  label,
  periods,
  selected,
  onSelect,
}: Periods<T> & { label: string }) {
  return (
    <div className="tabs" role="group" aria-label={label}>
      {periods.map(([id, text]) => (
        <button
          type="button"
          key={id}
          aria-pressed={selected === id}
          onClick={() => onSelect(id)}
        >
          <SelectionMark
            icon={label === "Widok" ? destinations[id] : undefined}
          />
          {text}
        </button>
      ))}
    </div>
  );
}

export function Disclosure({
  label,
  kind,
  children,
}: {
  label: string;
  kind: "correction" | "periods" | "demo" | "departures" | "days";
  children: ReactNode;
}) {
  return (
    <details
      className={
        {
          correction: "correction-detail",
          periods: "recorded-periods",
          demo: "demo-controls",
          departures: "departures",
          days: "daily",
        }[kind]
      }
      onKeyDown={(event) => {
        if (event.key !== "Escape" || !event.currentTarget.open) return;
        event.stopPropagation();
        event.currentTarget.open = false;
        event.currentTarget.querySelector("summary")?.focus();
      }}
    >
      <summary>
        <SymbolIcon name="expand" />
        {label}
      </summary>
      {children}
    </details>
  );
}
export function Feedback({
  kind,
  children,
}: {
  kind: "error" | "status" | "info";
  children: ReactNode;
}) {
  return (
    <p
      className="notice"
      role={
        kind === "error" ? "alert" : kind === "status" ? "status" : undefined
      }
    >
      <SymbolIcon name={kind === "error" ? "warning" : "info"} />
      {children}
    </p>
  );
}
export function ClockStatus({ state }: { state: ClockState }) {
  return (
    <strong role="status">
      <span aria-hidden="true" className={`status-dot ${state}`} />
      {clockLabel[state] ?? clockLabel.empty}
    </strong>
  );
}
export function Quality({ complete }: { complete: boolean | null }) {
  if (typeof complete !== "boolean") return <>Niedostępne</>;
  return (
    <span className={`quality-badge ${complete ? "complete" : "partial"}`}>
      {complete ? "Kompletny zapis" : "Niepełny zapis"}
    </span>
  );
}
export type Metric = { label: string; description?: string } & (
  | { value: string | number; complete?: never }
  | { complete: boolean | null; value?: never }
);
export function Metrics({ metrics }: { metrics: readonly Metric[] }) {
  return (
    <dl className="analytics-metrics">
      {metrics.map((metric) => (
        <div key={metric.label}>
          <dt title={metric.description}>{metric.label}</dt>
          <dd>
            {"complete" in metric ? (
              <Quality complete={metric.complete ?? null} />
            ) : (
              metric.value
            )}
          </dd>
        </div>
      ))}
    </dl>
  );
}

type DashboardProps<T extends string> = Periods<T> & {
  title: string;
  description?: string;
  scope?: ReactNode;
  caption?: string;
} & (
    | { metrics: readonly Metric[]; children?: never }
    | { metrics?: never; children: ReactNode }
  );
export function Dashboard<T extends string>({
  title,
  description,
  scope,
  caption,
  metrics,
  children,
  ...periods
}: DashboardProps<T>) {
  return (
    <main className="analytics">
      <div className="analytics-heading">
        <div>
          <h1>{title}</h1>
          {description && <p>{description}</p>}
        </div>
        <div className="analytics-period">
          <Segments label="Okres analiz" {...periods} />
          {scope}
        </div>
      </div>
      {caption && <p className="period-caption">{caption}</p>}
      {metrics ? (
        <Panel section="metrics">
          <Metrics metrics={metrics} />
        </Panel>
      ) : (
        children
      )}
    </main>
  );
}
const sections = {
  period: "period-card",
  journeys: "journey-list",
  detail: "journey-detail",
  visits: "visits-card",
  comparisons: "comparisons-card",
  places: "places-card",
  metrics: "metrics-card",
};
export function Panel({
  section,
  children,
  label,
}: {
  section: keyof typeof sections;
  children: ReactNode;
  label?: string;
}) {
  return (
    <section
      className={`analytics-card ${sections[section]}`}
      id={section === "places" ? "named-places" : undefined}
      aria-label={label}
    >
      {children}
    </section>
  );
}
export function JourneyRow({
  selected,
  selectedRef,
  onSelect,
  onShow,
  route,
  start,
  end,
  distance,
  moving,
  complete,
  children,
}: {
  selected: boolean;
  selectedRef: ComponentProps<"button">["ref"];
  onSelect: () => void;
  onShow: () => void;
  route: string;
  start: string;
  end: string;
  distance: string;
  moving: string;
  complete: boolean;
  children: ReactNode;
}) {
  return (
    <tr data-selected={selected}>
      <th scope="row">
        <button
          type="button"
          className="journey-row"
          ref={selected ? selectedRef : undefined}
          aria-pressed={selected}
          aria-label={`${route}, start ${start}, ${distance}, w ruchu ${moving}, ${complete ? "kompletny" : "niepełny"} zapis`}
          onClick={onSelect}
        >
          <SelectionMark />
          <strong>{route}</strong>
        </button>
        {selected && (
          <Action
            intent="utility"
            aria-controls="journey-measurements"
            onClick={onShow}
          >
            Pokaż pomiary
          </Action>
        )}
      </th>
      <td className="journey-time">
        <span className="journey-label" aria-hidden="true">
          Czas{" "}
        </span>
        {start} – {end}
        <small className="recorded-explanation">{children}</small>
      </td>
      <td>
        <span className="journey-label" aria-hidden="true">
          Dystans GPS{" "}
        </span>
        {distance}
      </td>
      <td>
        <span className="journey-label" aria-hidden="true">
          W ruchu{" "}
        </span>
        {moving}
      </td>
      <td>
        <span className="journey-label" aria-hidden="true">
          Zapis{" "}
        </span>
        <Quality complete={complete} />
      </td>
    </tr>
  );
}
export function Editor({
  title,
  busy,
  blocked,
  valid,
  onSubmit,
  onCancel,
  children,
}: {
  title: string;
  busy: boolean;
  blocked: boolean;
  valid: boolean;
  onSubmit: React.FormEventHandler<HTMLFormElement>;
  onCancel: () => void;
  children: ReactNode;
}) {
  return (
    <form
      className="place-form"
      aria-label={title}
      onSubmit={onSubmit}
      onKeyDown={(e) => {
        if (e.key === "Escape" && !busy && !e.nativeEvent.isComposing)
          onCancel();
      }}
    >
      <h3>{title}</h3>
      {children}
      <div className="form-actions">
        <Action intent="cancel" disabled={busy} onClick={onCancel}>
          Anuluj
        </Action>
        <Action
          intent="save"
          disabled={busy || !valid}
          aria-disabled={busy || blocked || !valid}
        >
          {busy ? "Zapisywanie…" : "Zapisz miejsce"}
        </Action>
      </div>
    </form>
  );
}
export function PlaceRemoval({
  name,
  busy,
  loading,
  stale,
  open,
  onOpen,
  onCancel,
  onConfirm,
}: {
  name: string;
  busy: boolean;
  loading: boolean;
  stale: boolean;
  open: boolean;
  onOpen: () => void;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const trigger = useRef<HTMLButtonElement>(null);
  const keep = useRef<HTMLButtonElement>(null);
  const focusKeep = useRef(false);
  useLayoutEffect(() => {
    if (!open || !focusKeep.current) return;
    focusKeep.current = false;
    keep.current?.focus();
  }, [open]);
  function close() {
    if (busy) return;
    onCancel();
    requestAnimationFrame(() => {
      if (document.activeElement === document.body) trigger.current?.focus();
    });
  }
  return open ? (
    <div
      className="removal"
      role="group"
      aria-label={`Usunąć miejsce ${name}?`}
      onKeyDown={(event) => {
        if (event.key === "Escape") close();
      }}
    >
      {stale ? (
        <p role="alert">
          Dane miejsc zmieniły się. Wybierz „Zachowaj” i ponownie sprawdź
          miejsce przed usunięciem.
        </p>
      ) : (
        <p>Usunąć miejsce „{name}”? Pomiary GPS pozostaną w archiwum.</p>
      )}
      <Action ref={keep} intent="cancel" disabled={busy} onClick={close}>
        Zachowaj
      </Action>
      <Action
        intent="confirmRemoval"
        disabled={busy}
        aria-disabled={busy || loading || stale}
        onClick={loading || stale ? undefined : onConfirm}
      >
        Potwierdź usunięcie
      </Action>
    </div>
  ) : (
    <Action
      ref={trigger}
      intent="remove"
      disabled={busy}
      aria-disabled={busy || loading}
      onClick={() => {
        if (busy || loading) return;
        focusKeep.current = true;
        onOpen();
      }}
    >
      Usuń<span className="sr-only"> {name}</span>
    </Action>
  );
}

export function Recovery({
  waiting = false,
  message,
}: {
  waiting?: boolean;
  message: string;
}) {
  return (
    <main className="configuration">
      <h1>
        <MapIcon />
        Routebook
      </h1>
      <h2>
        {waiting
          ? "Oczekiwanie na połączenie radia"
          : "Konfiguracja wymaga uzupełnienia"}
      </h2>
      <Feedback kind={waiting ? "status" : "error"}>{message}</Feedback>
      <Action intent="retry" onClick={() => location.reload()}>
        {waiting ? "Odśwież" : "Spróbuj ponownie"}
      </Action>
    </main>
  );
}
export function Archive({
  summary,
  children,
}: {
  summary: ReactNode;
  children: ReactNode;
}) {
  return (
    <main className="workspace">
      {summary}
      <section className="map-column">{children}</section>
    </main>
  );
}
export function History({
  range,
  children,
}: {
  range: boolean;
  children: ReactNode;
}) {
  return (
    <aside className="summary" aria-label="Podsumowanie historii">
      <h1>{range ? "Wybrany zakres" : "Twój dzień"}</h1>
      {children}
    </aside>
  );
}
export function MonthBar({ fraction }: { fraction: number }) {
  return (
    <div className="bar-track" aria-hidden="true">
      <div className="bar" style={{ width: `${100 * fraction}%` }} />
    </div>
  );
}
export function TimeMetric({
  children,
  description,
}: {
  children: ReactNode;
  description?: string;
}) {
  return (
    <dl className="recorded-metric">
      <dt>
        <SymbolIcon name="clock" />
        Czas w samochodzie
      </dt>
      <dd>{children}</dd>
      {description && <dd className="recorded-explanation">{description}</dd>}
    </dl>
  );
}
export function MapFrame({ children }: { children: ReactNode }) {
  return (
    <section className="map-frame" aria-label="Mapa obserwacji GPS">
      {children}
    </section>
  );
}
