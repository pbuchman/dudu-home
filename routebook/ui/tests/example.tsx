import { useState } from "react";
import { Dashboard } from "../src/material";

export default function Example() {
  const [period, setPeriod] = useState<"week" | "month">("week");
  return (
    <Dashboard
      title="Statystyki postojów"
      periods={
        [
          ["week", "Tydzień"],
          ["month", "Miesiąc"],
        ] as const
      }
      selected={period}
      onSelect={setPeriod}
      metrics={[
        { label: "Postoje", value: period === "week" ? 9 : 15 },
        { label: "Jakość", complete: period === "week" },
      ]}
    />
  );
}
