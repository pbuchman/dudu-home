import compass from "./compass.png";

// Original 24-unit glyphs. Text supplies every command's accessible name.
const paths = {
  expand: "m6 9 6 6 6-6",
  info: "M12 3a9 9 0 1 1 0 18 9 9 0 0 1 0-18M12 11v5m0-9v.5",
  warning: "M10 5q2-3.5 4 0l7 12q1.5 3-2 3H5q-3.5 0-2-3ZM12 9v4m0 3v.5",
  track:
    "M4 17a3 3 0 1 1 6 0 3 3 0 1 1-6 0M14 7a3 3 0 1 1 6 0 3 3 0 1 1-6 0M10 17h7a2.5 2.5 0 1 0 0-5H7a2.5 2.5 0 1 1 0-5h7",
  clock: "M12 3a9 9 0 1 1 0 18 9 9 0 0 1 0-18M12 7v5l3 2",
  day: "M7 3v4m10-4v4M3 10h18M6 5h12q3 0 3 3v10q0 3-3 3H6q-3 0-3-3V8q0-3 3-3Z M8 14h2v2H8z",
  live: "M9 12a3 3 0 1 0 6 0 3 3 0 1 0-6 0 M7 7a7 7 0 0 0 0 10 M17 7a7 7 0 0 1 0 10M4 4a11 11 0 0 0 0 16 M20 4a11 11 0 0 1 0 16",
  range:
    "M7 3v4m10-4v4M3 10h18M6 5h12q3 0 3 3v10q0 3-3 3H6q-3 0-3-3V8q0-3 3-3Z M7 15h10m-9-1v2m8-2v2",
  analytics: "M4 4v14q0 2 2 2h15M8 16v-4m5 4V5m5 11V9",
  refresh: "M20 9a8.4 8.4 0 1 0 .1 6M20 4v5h-5",
  remove:
    "M3 6h18M9 6V3h6v3m-9 0 .9 13Q7 21 9 21h6q2 0 2.1-2L18 6m-8 4 .3 7m3.7-7-.3 7",
  save: "m4 12 5 5L20 6",
  edit: "m4 16 12-12q1-1 2 0l2 2q1 1 0 2L8 20l-5 1ZM14 6l4 4",
  add: "M12 4v16M4 12h16",
  privacy:
    "M6 10V8a6 6 0 0 1 12 0v2M5 10h14q2 0 2 2v7q0 2-2 2H5q-2 0-2-2v-7q0-2 2-2Zm7 4v3",
  play: "M7 4l13 8-13 8z",
  pause: "M7 5v14M17 5v14",
};
export type SymbolName = keyof typeof paths;
export function SymbolIcon({ name }: { name: SymbolName }) {
  return (
    <svg
      className="symbol"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.85"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      <path d={paths[name]} />
    </svg>
  );
}

export function MapIcon({ compact = false }: { compact?: boolean }) {
  return (
    <img
      src={compass}
      className={compact ? "route-mark" : "map-art"}
      alt=""
      width="320"
      height="320"
    />
  );
}
