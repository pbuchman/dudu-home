import { MapFrame, Action } from "./material";
import { MapIcon } from "./icons";
import { useEffect, useMemo, useRef, useState } from "react";
import type { Map as MapLibreMap, GeoJSONSource } from "maplibre-gl";
import type { RuntimeConfig, Point, ClockState } from "./types";
import type { Geometry } from "./model";
import { mapData } from "./map-data";
import workerUrl from "maplibre-gl/dist/maplibre-gl-worker.mjs?worker&url";
export default function MapView({
  config,
  parts,
  latest,
  selectionKey,
  latestState,
  historical = null,
  onObservation,
}: {
  config: RuntimeConfig;
  parts: Record<string, Geometry>;
  latest: Point | null;
  selectionKey: string;
  latestState: ClockState;
  historical?: Point | null;
  onObservation?: (longitude: number, latitude: number) => void;
}) {
  const container = useRef<HTMLDivElement>(null);
  const map = useRef<MapLibreMap | null>(null);
  const [state, setState] = useState<"missing" | "loading" | "ready" | "error">(
    config.mapTilerKey ? "loading" : "missing",
  );
  const [retry, setRetry] = useState(0);
  const baseData = useMemo(
    () => mapData(parts, latest, latestState),
    [parts, latest, latestState],
  );
  const data = useMemo(
    () =>
      historical
        ? {
            ...baseData,
            features: [
              ...baseData.features,
              ...mapData({}, null, "stale", historical).features,
            ],
          }
        : baseData,
    [baseData, historical],
  );
  const dataRef = useRef(data);
  dataRef.current = data;
  const observationRef = useRef(onObservation);
  observationRef.current = onObservation;
  useEffect(() => {
    if (!config.mapTilerKey) return;
    let cancelled = false;
    let timeout: ReturnType<typeof setTimeout>;
    setState("loading");
    void import("maplibre-gl")
      .then((lib) => {
        if (cancelled || !container.current) return;
        try {
          const style = config.mapTilerStyle ?? "streets-v4";
          if (!/^[a-zA-Z0-9-]+$/.test(style)) throw Error();
          lib.setWorkerUrl(workerUrl);
          const m = new lib.Map({
            container: container.current,
            style: `https://api.maptiler.com/maps/${style}/style.json?key=${encodeURIComponent(config.mapTilerKey!)}`,
            center: [0, 0],
            zoom: 12,
            attributionControl: {
              compact: false,
              customAttribution:
                '<a href="https://www.maptiler.com/copyright/" target="_blank" rel="noopener noreferrer">© MapTiler</a> <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">© OpenStreetMap contributors</a>',
            },
          });
          map.current = m;
          m.on("click", (event) =>
            observationRef.current?.(event.lngLat.lng, event.lngLat.lat),
          );
          m.addControl(new lib.NavigationControl(), "top-right");
          timeout = setTimeout(() => {
            if (!cancelled) setState("error");
          }, 15000);
          m.on("error", () => {
            if (!cancelled) setState("error");
          });
          m.on("load", () => {
            if (cancelled) return;
            clearTimeout(timeout);
            const palette = getComputedStyle(document.documentElement);
            const color = (
              key: "route" | "stop" | "history" | "halo" | "stale",
            ) => palette.getPropertyValue("--map-" + key).trim();
            m.addSource("track", { type: "geojson", data: dataRef.current });
            m.addLayer({
              id: "route",
              type: "line",
              source: "track",
              filter: [
                "in",
                ["get", "kind"],
                ["literal", ["route", "boundary"]],
              ],
              paint: { "line-color": color("route"), "line-width": 4 },
            });
            m.addLayer({
              id: "observations",
              type: "circle",
              source: "track",
              filter: ["==", ["get", "kind"], "observation"],
              paint: {
                "circle-radius": 4,
                "circle-color": color("route"),
                "circle-stroke-color": color("halo"),
                "circle-stroke-width": 2,
              },
            });
            m.addLayer({
              id: "stops",
              type: "circle",
              source: "track",
              filter: ["==", ["get", "kind"], "stop"],
              paint: {
                "circle-radius": 8,
                "circle-color": color("halo"),
                "circle-stroke-color": color("stop"),
                "circle-stroke-width": 3,
              },
            });
            m.addLayer({
              id: "latest",
              type: "circle",
              source: "track",
              filter: ["==", ["get", "kind"], "latest"],
              paint: {
                "circle-radius": 9,
                "circle-color": [
                  "case",
                  ["==", ["get", "state"], "fresh"],
                  color("route"),
                  color("stale"),
                ],
                "circle-stroke-color": color("halo"),
                "circle-stroke-width": 3,
              },
            });
            m.addLayer({
              id: "historical-cursor",
              type: "circle",
              source: "track",
              filter: ["==", ["get", "kind"], "historical"],
              paint: {
                "circle-radius": 11,
                "circle-color": color("history"),
                "circle-stroke-color": color("halo"),
                "circle-stroke-width": 4,
              },
            });
            setState("ready");
          });
        } catch {
          setState("error");
        }
      })
      .catch(() => setState("error"));
    return () => {
      cancelled = true;
      clearTimeout(timeout);
      map.current?.remove();
      map.current = null;
    };
  }, [config.mapTilerKey, config.mapTilerStyle, retry]);
  useEffect(() => {
    const m = map.current;
    if (!m || state !== "ready") return;
    (m.getSource("track") as GeoJSONSource)?.setData(data);
  }, [data, state]);
  useEffect(() => {
    const m = map.current;
    if (!m || state !== "ready") return;
    const points = data.features.flatMap((f) =>
      f.geometry.type === "Point"
        ? [f.geometry.coordinates]
        : f.geometry.type === "LineString"
          ? f.geometry.coordinates
          : [],
    );
    if (!points.length) return;
    let west = Infinity,
      south = Infinity,
      east = -Infinity,
      north = -Infinity;
    for (const p of points) {
      west = Math.min(west, p[0]);
      south = Math.min(south, p[1]);
      east = Math.max(east, p[0]);
      north = Math.max(north, p[1]);
    }
    function fit() {
      m?.fitBounds(
        [
          [west, south],
          [east, north],
        ],
        {
          padding: Math.min(60, m.getContainer().clientWidth / 5),
          maxZoom: 15,
          duration: 0,
        },
      );
    }
    fit();
    // MapLibre observes container size. Refit the entire historical route
    // when the pair stacks, without recentering on each cursor movement.
    if (!observationRef.current) return;
    m.on("resize", fit);
    return () => {
      m.off("resize", fit);
    };
  }, [state, selectionKey, Object.keys(parts).length]);
  return (
    <MapFrame>
      <div className="map-canvas" ref={container} />
      {state === "ready" ? (
        <a
          className="maptiler-logo"
          href="https://www.maptiler.com"
          target="_blank"
          rel="noopener noreferrer"
        >
          <img
            src="https://api.maptiler.com/resources/logo.svg"
            alt="MapTiler logo"
            width="100"
            height="26"
          />
        </a>
      ) : null}
      {state !== "ready" ? (
        <div className="map-state" role="status" tabIndex={0}>
          <MapIcon />
          <h2>{state === "loading" ? "Ładowanie mapy" : "Mapa niedostępna"}</h2>
          <p>
            {state === "missing"
              ? "Brak konfiguracji dostawcy."
              : state === "error"
                ? "Dostawca mapy jest niedostępny."
                : "Pobieranie podkładu mapy."}
            <br />
            Podsumowanie pozostaje dostępne.
          </p>
          {state === "error" ? (
            <Action intent="retry" onClick={() => setRetry((n) => n + 1)}>
              Spróbuj ponownie
            </Action>
          ) : null}
        </div>
      ) : null}
    </MapFrame>
  );
}
