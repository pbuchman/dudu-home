import { parse } from "@babel/parser";
import { existsSync, readFileSync, readdirSync } from "node:fs";
import assert from "node:assert/strict";

const read = (file) => readFileSync(file, "utf8");
const inventory = JSON.parse(read("inventory.json"));
const owners = new Set(inventory.map(([file]) => file + ".tsx"));
const shared = new Set(["material.tsx", "icons.tsx"]);
const css = read("src/style.css");
const theme = read("src/theme.css");
function walk(node, visit) {
  if (!node || typeof node !== "object") return;
  if (node.type) visit(node);
  for (const item of Object.values(node)) walk(item, visit);
}
// Every captured page starts in the same isolated context, even when the
// application fails before a suite-specific mock or assertion can run.
function browserGuard(file, source) {
  const tree = parse(source, { sourceType: "module", plugins: ["typescript"] });
  let isolated = false;
  walk(tree, (node) => {
    if (
      node.type === "ImportDeclaration" &&
      node.source.value === "./synthetic-browser"
    )
      isolated ||= node.specifiers.some(
        (binding) => binding.imported?.name === "test",
      );
    if (node.type === "StringLiteral")
      assert(
        !["playwright", "playwright-core", "@playwright/test"].includes(
          node.value,
        ),
        file + ": import synthetic-browser",
      );
    if (node.type === "CallExpression")
      assert(
        !["newContext", "newPage"].includes(node.callee.property?.name),
        file + ": use isolated page",
      );
  });
  assert(isolated, file + ": missing isolated fixture");
}
for (const file of readdirSync("tests", { recursive: true }).filter((file) =>
  file.endsWith(".browser.test.ts"),
))
  browserGuard(file, read("tests/" + file));
assert.throws(
  () => browserGuard("test.ts", "import { test } from '@playwright/test'"),
  /synthetic-browser/,
);
assert.throws(
  () =>
    browserGuard(
      "test.ts",
      "import { test } from './synthetic-browser';browser.newPage()",
    ),
  /isolated page/,
);

function inspect(file, source) {
  const tree = parse(source, {
    sourceType: "module",
    plugins: ["typescript", "jsx"],
  });
  const imported = new Map(),
    used = new Set();
  const factories = new Set([
    "createElement",
    "jsx",
    "jsxs",
    "insertRule",
    "setProperty",
  ]);
  for (const item of tree.program.body) {
    if (item.type === "ImportDeclaration") {
      for (const binding of item.specifiers) {
        if (
          binding.type === "ImportSpecifier" &&
          factories.has(binding.imported.name)
        )
          factories.add(binding.local.name);
      }
    }
    if (
      item.type === "ImportDeclaration" &&
      ["./material", "../src/material"].includes(item.source.value)
    )
      for (const binding of item.specifiers)
        imported.set(binding.local.name, binding.imported.name);
  }
  walk(tree, (node) => {
    if (node.type === "StringLiteral") {
      const value = node.value;
      if (/\.s?css(?:$|\?)/.test(value))
        assert(
          file === "main.tsx" &&
            ["./style.css", "maplibre-gl/dist/maplibre-gl.css"].includes(value),
          file + ": stylesheet outside root",
        );
      if (file !== "icons.tsx")
        assert(
          !/(^#[0-9a-f]{3,8}$|(?:rgb|hsl)a?\(|var\(--)/i.test(value),
          file + ": literal presentation",
        );
    }
    if (shared.has(file)) return;
    if (node.type === "CallExpression") {
      const name = node.callee.property?.name ?? node.callee.name;
      assert(!factories.has(name), file + ": use shared components");
    }
    if (node.type === "MemberExpression")
      assert(
        !["style", "classList", "innerHTML"].includes(node.property.name),
        file + ": unmanaged HTML element",
      );
    if (
      node.type === "VariableDeclarator" &&
      node.init?.type === "StringLiteral"
    ) {
      assert(
        ![
          "button",
          "input",
          "select",
          "textarea",
          "details",
          "summary",
          "dialog",
          "style",
          "link",
          "main",
          "h1",
        ].includes(node.init.value),
        file + ": intrinsic element alias",
      );
    }
    if (node.type !== "JSXOpeningElement") return;
    assert(
      owners.has(file) || file === "example.tsx",
      file + ": unregistered view",
    );
    assert(node.name.type === "JSXIdentifier", file + ": indirect JSX");
    const name = node.name.name;
    if (name === "svg")
      assert(
        file === "Analytics.tsx" &&
          node.attributes.some(
            (attr) =>
              attr.name?.name === "role" && attr.value?.value === "slider",
          ),
        file + ": use shared icon",
      );
    if (name === "a")
      assert(file === "MapView.tsx", file + ": unreviewed external link");
    if (name === "form")
      assert(
        file === "App.tsx" &&
          node.attributes.some(
            (attr) =>
              attr.name?.name === "className" &&
              attr.value?.value === "date-form",
          ),
        file + ": use Editor",
      );
    assert(
      ![
        "button",
        "input",
        "select",
        "textarea",
        "details",
        "summary",
        "dialog",
        "style",
        "link",
        "main",
        "h1",
      ].includes(name),
      file + ": raw " + name,
    );
    for (const attr of node.attributes) {
      assert(attr.type === "JSXAttribute", file + ": spread");
      const key = attr.name.name;
      assert(
        ![
          "style",
          "dangerouslySetInnerHTML",
          "color",
          "bgcolor",
          "fill",
          "stroke",
          "data-action",
        ].includes(key),
        file + ": visual override",
      );
      if (key === "className") {
        assert(
          attr.value.type === "StringLiteral" && !imported.has(name),
          file + ": arbitrary class",
        );
        for (const token of attr.value.value.split(" "))
          assert(
            new RegExp("\\." + token + "(?![\\w-])").test(css),
            file + ": unknown class " + token,
          );
      }
    }
    if (imported.has(name)) {
      const owner = imported.get(name);
      const section = node.attributes.find(
        (attr) => attr.name.name === "section",
      )?.value.value;
      used.add(owner === "Panel" ? "Panel:" + section : owner);
    }
  });
  for (const [view, template, journey, suite, test] of inventory.filter(
    ([view]) => view + ".tsx" === file,
  )) {
    assert(used.has(template), view + ": missing " + template);
    assert(
      journey && read("tests/" + suite + ".browser.test.ts").includes(test),
      view + ": missing journey",
    );
  }
  return used;
}
const entries = readdirSync("src", { recursive: true });
assert.deepEqual(
  entries.filter((f) => f.endsWith(".tsx")).sort(),
  [...owners, ...shared].sort(),
);
assert.deepEqual(
  entries.filter((f) => /\.(?:css|scss|less|sass|styl)$/.test(f)).sort(),
  ["style.css", "theme.css"],
);
assert(
  !/#[a-f0-9]{3,8}\b|\b(?:rgb|hsl)a?\(|!important|font-size\s*:/i.test(css),
  "use theme roles",
);
for (const match of css.matchAll(/var\((--[\w-]+)/g))
  assert(theme.includes(match[1] + ":"), "unbound " + match[1]);
for (const file of entries.filter((f) => /\.[jt]sx?$/.test(f)))
  inspect(file, read("src/" + file));
assert(inspect("example.tsx", read("tests/example.tsx")).has("Dashboard"));
// Every pressed choice must share a non-color selection cue. Both the
// shape transition and the check motion use the reduced-motion duration.
function checkSelection(source, palette, composition) {
  const tree = parse(source, {
    sourceType: "module",
    plugins: ["typescript", "jsx"],
  });
  const choices = new Set();
  for (const statement of tree.program.body) {
    const component = statement.declaration;
    if (component?.type !== "FunctionDeclaration") continue;
    walk(component.body, (node) => {
      if (node.type !== "JSXElement") return;
      const { name, attributes } = node.openingElement;
      if (
        name.name !== "button" ||
        !attributes.some((attr) => attr.name?.name === "aria-pressed")
      )
        return;
      assert(
        node.children.some(
          (child) => child.openingElement?.name.name === "SelectionMark",
        ),
        component.id.name + ": missing selection mark",
      );
      choices.add(component.id.name);
    });
  }
  assert(choices.has("Segments") && choices.has("JourneyRow"));
  assert.match(palette, /--selection:\s*280ms;/);
  const reduced =
    palette.match(
      /@media\s*\(prefers-reduced-motion:\s*reduce\)\s*\{\s*:root\s*\{([^}]+)\}/,
    )?.[1] ?? "";
  for (const token of ["selection", "transition"])
    assert(
      reduced.includes("--" + token + ": 0ms;"),
      "missing reduced " + token,
    );
  assert.match(composition, /animation:\s*select-mark var\(--selection\)/);
  assert.match(composition, /border-radius var\(--selection\)/);
}
const sharedSource = read("src/material.tsx");
checkSelection(sharedSource, theme, css);
assert.throws(
  () =>
    checkSelection(sharedSource.replace("<SelectionMark />", ""), theme, css),
  /missing selection mark/,
);
assert.throws(
  () =>
    checkSelection(sharedSource, theme.replace("--selection: 0ms;", ""), css),
  /missing reduced selection/,
);
const app = read("src/App.tsx");
for (const violation of [
  "<button/>",
  "<svg/>",
  "<form/>",
  "<input/>",
  "<Action style={{padding:2}}/>",
  "<Action {...props}/>",
  "<Action className='notice'/>",
  "<select/>",
  "<div className='new-colors'/>",
  "<Action color='#abc'/>",
  "<style/>",
  "<Action data-action='open'/>",
])
  assert.throws(
    () => inspect("App.tsx", app + "\nconst test=()=>" + violation),
    assert.AssertionError,
  );
assert.throws(
  () =>
    inspect(
      "App.tsx",
      app.replace("<Archive", "<Bare").replace("</Archive>", "</Bare>"),
    ),
  /missing Archive/,
);
assert.throws(
  () => inspect("experiment.ts", "const view=()=> <div/>"),
  /unregistered/,
);
assert.throws(
  () => inspect("App.tsx", app + "\nimport './custom.css'"),
  /stylesheet/,
);
assert.throws(
  () =>
    inspect(
      "App.tsx",
      app +
        "\nimport {createElement as draw} from 'react'; const item=draw('button')",
    ),
  /shared components/,
);
assert.throws(
  () => inspect("App.tsx", app + "\nconst Bare='button';const item=<Bare/>"),
  /intrinsic element alias/,
);
assert(
  inspect(
    "App.tsx",
    app
      .replace("  Archive,", "  Archive as Workspace,")
      .replace("<Archive", "<Workspace")
      .replace("</Archive>", "</Workspace>"),
  ).has("Archive"),
);

if (existsSync("dist/assets")) {
  for (const file of readdirSync("dist/assets").filter((name) =>
    name.endsWith(".js"),
  )) {
    assert(
      !/(?:synthetic-fixtures\.json|Scenariusze demonstracyjne|stop_exactly_180_seconds|Statystyki postojów|tests\/example)/.test(
        read("dist/assets/" + file),
      ),
      "demo or example in production assets",
    );
  }
  assert(!existsSync("dist/tests"), "example path in build");
}

function luminance(color) {
  const values = (
    color.length === 4
      ? color
          .slice(1)
          .split("")
          .map((d) => d + d)
      : color.slice(1).match(/../g)
  )
    .map((byte) => parseInt(byte, 16) / 255)
    .map((v) => (v <= 0.04045 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4));
  return values[0] * 0.2126 + values[1] * 0.7152 + values[2] * 0.0722;
}
let schemes = [];
for (const block of theme.matchAll(/:root\s*\{([^}]+)\}/g)) {
  if (!block[1].includes("color-scheme")) continue;
  schemes.push(block[1].match(/color-scheme:\s*(\w+)/)[1]);
  const roles = Object.fromEntries(
    [...block[1].matchAll(/--([\w-]+):\s*(#[\da-f]{3,6})\s*;/gi)].map((m) => [
      m[1],
      luminance(m[2]),
    ]),
  );
  function check(text, bg, min = 4.5) {
    const ratio =
      (Math.max(roles[text], roles[bg]) + 0.05) /
      (Math.min(roles[text], roles[bg]) + 0.05);
    assert(
      ratio >= min,
      text + " on " + bg + " has " + ratio + ", minimum " + min,
    );
  }
  for (const bg of ["surface", "surface-container", "surface-high"]) {
    for (const text of ["on-surface", "muted", "primary"]) check(text, bg);
    for (const edge of ["outline", "stop", "historical"]) check(edge, bg, 3);
  }
  for (const bg of [
    "primary",
    "primary-container",
    "error",
    "error-container",
    "caution-container",
    "success-container",
  ])
    check("on-" + bg, bg);
  check("primary", "primary-container", 3);
  check("historical", "historical-container");
  check("historical", "surface-high");
}

assert.deepEqual(schemes, ["light", "dark"]);
console.log(
  "Material UI:",
  inventory.length,
  "journeys, source and negative checks passed",
);
