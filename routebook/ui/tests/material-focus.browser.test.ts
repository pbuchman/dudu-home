import { test, expect } from "./synthetic-browser";
import { harness } from "./analytics-harness";

test("keyboard dismissal restores place trigger and repeated submit produces one write", async ({
  page,
}) => {
  const h = await harness(page);
  const button = (name: string) =>
    page.getByRole("button", { name, exact: true });
  const remove = button("Usuń Miejsce Beta");
  await remove.press("Enter");
  await expect(button("Zachowaj")).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(remove).toBeFocused();
  const edit = button("Edytuj Miejsce Beta");
  await edit.press("Enter");
  await expect(page.getByLabel("Nazwa", { exact: true })).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(edit).toBeFocused();
  expect(h.writes).toHaveLength(0);
  await edit.press("Enter");
  const field = page.getByLabel("Nazwa", { exact: true });
  await field.fill("Miejsce testowe");
  let release!: () => void;
  const response = new Promise<void>((done) => {
    release = done;
  });
  let attempts = 0;
  await page.route("**/v1/places/**", async (route) => {
    attempts++;
    await response;
    await route.fallback();
  });
  const save = button("Zapisz miejsce");
  await save.press("Enter");
  await expect(button("Zapisywanie…")).toBeDisabled();
  for (const trigger of [
    button("Dodaj miejsce"),
    button("Nazwij miejsce"),
    button("Nazwij zaznaczone miejsce"),
    edit,
    remove,
    button("Anuluj"),
  ])
    await expect(trigger).toBeDisabled();
  const inputs = page.locator(".place-form input");
  await expect(inputs).toHaveCount(4);
  for (const input of await inputs.all()) await expect(input).toBeDisabled();
  await page.keyboard.press("Escape");
  await page.keyboard.press("Enter");
  await expect(field).toHaveValue("Miejsce testowe");
  release();
  await expect(button("Edytuj Miejsce testowe")).toBeVisible();
  expect(attempts).toBe(1);
  expect(h.writes.map((w) => w.method)).toEqual(["PUT"]);
});

test("segmented keyboard selection, native disclosure and demo reset", async ({
  page,
}) => {
  await page.goto("/tests/example.html");
  const buttons = page.getByRole("button");
  await page.keyboard.press("Tab");
  await expect(buttons.first()).toBeFocused();
  expect(
    await buttons.first().evaluate((el) => getComputedStyle(el).outlineStyle),
  ).toBe("solid");
  await page.keyboard.press("Tab");
  await page.keyboard.press("Space");
  await expect(buttons.last()).toHaveAttribute("aria-pressed", "true");
  await page.reload();
  await expect(buttons.first()).toHaveAttribute("aria-pressed", "true");
  await page.goto("/");
  const summary = page.locator(".demo-controls summary");
  await summary.press("Space");
  await expect(page.locator(".demo-controls")).toHaveJSProperty("open", true);
  await summary.press("Escape");
  await expect(page.locator(".demo-controls")).toHaveJSProperty("open", false);
  await expect(summary).toBeFocused();
});
