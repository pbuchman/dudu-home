#!/usr/bin/env python3
"""Check the native UI inventory against Java, resources and, in Gradle, the merged manifest.

Edit docs/android-views.json when adding a route, overlay, command or system handoff.
Class names are package-relative paths. Each view binds a Java source to a template
(layout#slot, component class or system boundary), source fragments and a literal
TestClass#journey. XML controls use reading order. Factories count Java construction
sites for shared controls, independent of how many rows the component renders.
Use bindTemplate to check the controls inside a separate Java-rendered component.

The standalone check is structural and SDK-free. Review Java call paths and run
the linked instrumentation for behavior, geometry and rendering.
"""
import argparse
from collections import Counter
from functools import lru_cache
import json
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
PACKAGE = "com.pbuchman.duduhome"
JAVA = "java/" + PACKAGE.replace(".", "/") + "/"
ANDROID = "{http://schemas.android.com/apk/res/android}"
# Keep string literals intact, including slashes in URLs. Ignore comments as evidence.
LEXEMES = re.compile(r'''("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*')|//[^\n]*|/\*.*?\*/|\s+''', re.S)
CONTROL = r"Button|EditText|ImageButton|Switch|CheckBox|RadioButton|ToggleButton|Spinner|SeekBar"
CONSTRUCTION = re.compile(rf"new(?:android\.(?:widget|app)\.)?({CONTROL}|TextView|Dialog)\(")


@lru_cache(maxsize=512)
def compact(text):
    return LEXEMES.sub(lambda m: m[1] or "", text)


def require(ok, message):
    if not ok:
        raise ValueError(message)


def check_manifest(xml, activities):
    application = ET.fromstring(xml).find("application")
    require(application is not None, "Missing application in manifest")
    require(application.get(ANDROID + "theme") == "@style/Theme.DuduGate", "Unexpected application theme")
    require(not application.findall("activity-alias"), "Register activity aliases before shipping")
    found = {}
    for activity in application.findall("activity"):
        owner = activity.attrib[ANDROID + "name"].removeprefix(PACKAGE + ".").replace(".", "/")
        theme = activity.get(ANDROID + "theme")
        launcher = activity.find(f"intent-filter/category[@{ANDROID}name='android.intent.category.LAUNCHER']")
        mode = "launcher" if launcher is not None else "internal"
        if theme == "@android:style/Theme.NoDisplay":
            mode = "headless"
        else:
            require(theme is None, f"{owner} overrides the shared theme")
        require(owner not in found, f"Duplicate activity {owner}")
        found[owner] = mode
    require(found == activities, f"Manifest and inventory disagree: {found}")


def check_colors(xml):
    values = {n.attrib["name"]: n.text.strip() for n in ET.fromstring(xml).findall("color")}

    def luminance(name):
        color = values[name]
        seen = set()
        while color.startswith("@color/"):
            require(color not in seen, f"Color cycle at {color}")
            seen.add(color)
            color = values[color[7:]]
        require(re.fullmatch(r"#[a-fA-F0-9]{6}", color), f"Expected opaque RGB for {name}")
        channels = [int(color[n:n + 2], 16) / 255 for n in (1, 3, 5)]
        linear = [c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4 for c in channels]
        return sum(x * y for x, y in zip(linear, (.2126, .7152, .0722)))

    def pair(background, foreground, minimum=4.5):
        low, high = sorted([luminance(background), luminance(foreground)])
        contrast = (high + .05) / (low + .05)
        require(contrast >= minimum, f"Insufficient contrast {foreground}/{background} {contrast:.2f}:1")

    # Worst case for light labels on the translucent on-map card is white underneath.
    glass = bytes.fromhex(values["md_card_glass"].removeprefix("#"))
    require(len(glass) == 4 and glass[0] == 191, "Keep the card at 75 percent opacity")
    values["glass_white"] = "#" + bytes(255 - glass[0] + (glass[0] * c + 254) // 255
                                          for c in glass[1:]).hex()
    pair("glass_white", "md_on_surface")
    pair("glass_white", "md_on_variant")
    for surface in ("md_surface", "background_bottom", "md_container", "md_high"):
        for foreground in ("md_on_surface", "md_on_variant", "md_primary", "md_error"):
            pair(surface, foreground)
        pair(surface, "md_outline", 3)
    for role in ("primary", "primary_container", "error", "error_container", "disabled"):
        pair("md_" + role, "md_on_" + role)
    for surface in ("menu_speed", "menu_idle", "md_progress_panel"):
        pair(surface, "md_on_surface")
        pair(surface, "md_on_variant")
        pair(surface, "md_primary", 3)
    pair("menu_badge", "cleaning_mint", 3)
    pair("md_cancel", "md_on_cancel")
    pair("md_primary_container", "md_on_surface")
    pair("md_primary_container", "md_primary", 3)
    for tile in ("gate_sand", "cleaning_mint", "mop_sky", "trip_leaf"):
        pair(tile, "tile_ink")


def check_styles(files, styles):
    def items(name):
        return {node.attrib["name"].removeprefix("android:"): node.text for node in styles[name].findall("item")}

    theme = "Theme.DuduGate"
    require(styles[theme].get("parent") == "android:style/Theme.Material.NoActionBar",
            "Review changes to the platform theme parent")
    require(items(theme)["buttonStyle"] == "@style/DuduButton" and
            items(theme)["alertDialogTheme"] == "@style/DuduDialog", "Unbound button or dialog theme")
    for name, parent in {"FormSave": "DuduButton.Filled", "FormReturn": "DuduButton.Text",
                         "FormCopy": "FormTitle", "DuduDialog": "android:style/Theme.Material.Dialog.Alert"}.items():
        require(styles[name].get("parent") == parent, f"Unexpected style parent for {name}")
    for name in styles:
        if name.startswith("DuduButton."):
            require(styles[name].get("parent") == "DuduButton", f"Detached command style {name}")
    field = items("SecureField")
    require(field["saveEnabled"] == "false" and field["importantForAutofill"] == "no",
            "Secure fields must not retain values")
    dimensions = ET.fromstring(files["res/values/dimens.xml"])
    for style, name, minimum, width in (("DuduButton", "target_command", 56, "@dimen/target_min"),
                                        ("DuduButton.Cancel", "target_cancel", 76, "@dimen/target_cancel"),
                                        ("DuduButton.Floating", "target_min", 48, "88dp")):
        size = dimensions.findtext(f"dimen[@name='{name}']", "")
        require(items(style)["minWidth"] == width and items(style)["minHeight"] == "@dimen/" + name and size.endswith("dp")
                and float(size[:-2]) >= minimum, f"Check target size {style}")
    for name in styles:
        if name.startswith("DuduButton") or name in {"FormSave", "FormReturn", "SecureField", "ActionTile"}:
            require(not {"width", "height", "maxWidth", "maxHeight"}.intersection(items(name)),
                    f"Forced control dimensions {name}")
            if name not in {"DuduButton", "DuduButton.Cancel", "DuduButton.Floating", "SecureField", "ActionTile"}:
                require(not {"minHeight", "minWidth"}.intersection(items(name)), f"Overridden command minimum {name}")
    require(items("ActionTile")["layout_weight"] == "1", "Action tiles require equal width")
    for name in ("ActionTile", "SecureField"):
        size = items(name)["minHeight"]
        if name == "ActionTile":
            require(size == "@dimen/tile_min", "Tile minimum must use its shared dimension")
            size = dimensions.findtext("dimen[@name='tile_min']", "")
            inline = dimensions.findtext("dimen[@name='tile_art_inline']", "")
            require(inline.endswith("dp") and float(inline[:-2]) >= 48, "Check inline target")
        require(size.endswith("dp") and float(size[:-2]) >= 48, f"Check target size {name}")
    for name, width in (("SecureField", "match_parent"), ("FormSave", "match_parent"),
                        ("FormReturn", "wrap_content"), ("ActionTile", "0dp")):
        require(items(name)["layout_width"] == width and items(name)["layout_height"] == "wrap_content",
                f"Unexpected template dimensions {name}")
    for style, role in (("DuduButton", "secondary"), ("DuduButton.Filled", "primary"), ("DuduButton.Text", "text"),
                        ("DuduButton.Cancel", "cancel"), ("DuduButton.Floating", "cancel"), ("DuduButton.Utility", "utility")):
        ink_role = "secondary" if role == "utility" else role
        colors = items(style).get("textColor", items("DuduButton")["textColor"] if role == "utility" else None)
        require(items(style)["background"] == "@drawable/button_" + role and
                colors == "@color/command_" + ink_role, f"Check command roles {style}")
        drawable = ET.fromstring(files[f"res/drawable/button_{role}.xml"])
        fill = {"primary": "primary", "secondary": "high", "text": "clear",
                "cancel": "cancel", "utility": "primary_container"}[role]
        palette = []
        for item in drawable.findall("item/selector/item"):
            solid = item.find("shape/solid")
            require(solid is not None, f"Missing command surface {style}")
            palette.append((item.get(ANDROID + "state_enabled"), item.get(ANDROID + "state_focused"),
                            solid.get(ANDROID + "color")))
        require(drawable.tag == "ripple" and palette == [("false", None, "@color/md_disabled"),
                (None, "true", "@color/md_" + fill), (None, None, "@color/md_" + fill)],
                f"Check pressed, focus and disabled roles for {style}")
        stroke = drawable.find(f"item/selector/item[@{ANDROID}state_focused='true']/shape/stroke")
        focus = "md_on_" + role if role in {"primary", "cancel"} else "md_primary"
        require(stroke is not None and stroke.get(ANDROID + "color") == "@color/" + focus
                and stroke.get(ANDROID + "width") == "3dp", f"Check focus ring {style}")
        ink = {"primary": "on_primary", "secondary": "on_surface", "text": "primary", "cancel": "on_cancel"}[ink_role]
        selector = ET.fromstring(files[f"res/color/command_{ink_role}.xml"])
        require([(item.get(ANDROID + "state_enabled"), item.get(ANDROID + "color")) for item in selector]
                == [("false", "@color/md_on_disabled"), (None, "@color/md_" + ink)],
                f"Check command ink {style}")


def check_menu(layout):
    def ids(parent):
        return [child.get(ANDROID + "id", "").split("/")[-1] for child in parent]

    require(len(layout) == 1 and layout[0].tag == PACKAGE + ".ui.MenuViewport", "One measured menu viewport required")
    menu = layout.find(f".//*[@{ANDROID}id='@+id/menu_content']")
    require(menu is not None and ids(menu) == ["menu_header", "menu_zones", "menu_footer"], "Check menu sections")
    zones, footer = menu[1], menu[2]
    require(ids(zones) == ["action_tiles", "navigation_tiles"] and len(zones[0]) == 2
            and ids(zones[0][0]) == ["open_gate_button", "full_cleaning_button"]
            and ids(zones[0][1]) == ["full_mop_button", "where_am_i_button"]
            and zones[1].get(ANDROID + "orientation") == "vertical", "Check two-zone geometry")
    require(ids(footer) == ["menu_idle", "automation_progress_host"] and
            footer.get(ANDROID + "minHeight") == "@dimen/menu_footer_height", "Reserve the status and cancel row")
    for row in zones[0]:
        for tile in row:
            caption = tile.find("TextView")
            require(caption is not None and caption.get(ANDROID + "text", "").startswith("@string/")
                    and caption.get(ANDROID + "visibility", "visible") == "visible", "Missing action caption")


def check_layout(name, layout, spec, slots, styles, owner):
    if name == "activity_main":
        check_menu(layout)
    require(layout.tag == spec["root"], f"Wrong root for {name}")
    require(f"setContentView(R.layout.{name})" in owner or f".inflate(R.layout.{name}," in owner,
            f"Missing inflation for {name}")
    controls = {}
    input_types = {}
    ids = set()
    for node in layout.iter():
        key = node.get(ANDROID + "id", "").split("/")[-1]
        if key:
            require(key not in ids, f"Duplicate ID {name}/{key}")
            ids.add(key)
        style = node.get("style", "").removeprefix("@style/")
        kind = node.tag.split(".")[-1]
        require(ANDROID + "onClick" not in node.attrib, f"Unmapped XML click handler {name}/{key or kind}")
        if kind == "TextView":
            appearance = node.get(ANDROID + "textAppearance", "").removeprefix("@style/")
            require((appearance or style) in styles and ANDROID + "textColor" not in node.attrib,
                    f"Unmanaged type {name}/{key}")
        if kind == "FormPanel" or style == "Form" or any(c.get("style") == "@style/SecureField" for c in node):
            roles = [child.get("style", "") for child in node]
            sequence = ["@style/FormTitle", "@style/FormCopy", "@style/SecureField", "@style/FormSave", "@style/FormReturn"]
            require(node.tag == PACKAGE + ".ui.FormPanel" and style == "Form"
                    and roles in (sequence, sequence[:3] + ["@style/FormCopy"] + sequence[3:]),
                    f"Form template or slot order changed {name}/{key}")
        if key.endswith("_content") or style == "Form":
            require(key in slots, f"Unmapped screen slot {name}/{key}")
        if style == "ActionTile":
            require(node.get(ANDROID + "contentDescription") and
                    [(child.tag, child.get("style")) for child in node] ==
                    [("ImageView", "@style/TileIllustration"), ("TextView", "@style/TileTitle")],
                    f"Missing tile name or template child {name}/{key}")
        if re.fullmatch(CONTROL, kind) or key in spec["controls"] or node.get(ANDROID + "clickable") == "true":
            require(key and key in spec["controls"], f"Unmapped control {name}/{key or kind}")
            require(style in styles, f"Missing style {name}/{key}")
            widget = {"ActionTile": "LinearLayout", "SecureField": "EditText"}.get(style, "Button")
            require(kind == widget, f"Unexpected control type {name}/{key}")
            require(f"findViewById(R.id.{key})" in owner, f"Missing owner binding {name}/{key}")
            if kind == "EditText":
                input_types[key] = node.get(ANDROID + "inputType")
                require(node.get(ANDROID + "importantForAutofill", "no") == "no",
                        f"Unexpected autofill setting {name}/{key}")
            # Forms and weighted tiles inherit dimensions. Other commands wrap for font scaling.
            expected = "wrap_content" if style.startswith("DuduButton") else None
            require(all(node.get(ANDROID + axis) == expected for axis in ("layout_width", "layout_height")),
                    f"Unexpected action dimensions {name}/{key}")
            for attr in node.attrib:
                local = attr.removeprefix(ANDROID)
                if local.startswith("padding") or local in {"minHeight", "minWidth", "textColor", "backgroundTint",
                                                          "height", "width", "maxHeight", "maxWidth", "layout_weight",
                                                          "textAppearance", "textAllCaps", "elevation", "theme",
                                                          "saveEnabled"}:
                    raise ValueError(f"Local override {name}/{key} {local}")
            require(kind == "LinearLayout" or ANDROID + "background" not in node.attrib,
                    f"Local override {name}/{key} background")
            controls[key] = style
    require(input_types == spec.get("inputTypes", {}) and all(input_types.values()), f"Check secure input types {name}")
    require(list(controls.items()) == list(spec["controls"].items()), f"Control order or role changed {name}: {controls}")
    require(slots and slots <= ids, f"Missing screen slot in {name}: {slots - ids}")


def check_token_owner(path, folder, xml):
    """Keep the one dark palette, targets and command states identical across qualifiers."""
    if folder == "values":
        for node in xml:
            name = node.get("name", "")
            kind = node.get("type", node.tag)
            if kind == "dimen" and name.startswith(("target_", "space_", "shape_", "tile_")):
                require(path == "res/values/dimens.xml", f"Override of protected dimension {name} in {path}")
            if kind == "dimen" and name.startswith("menu_"):
                require(path == "res/values/menu.xml", f"Override of protected menu dimension {name} in {path}")
            if kind == "color":
                require(path == "res/values/colors.xml", f"Override of protected color {name} in {path}")
            if kind == "drawable" and name.startswith("button_"):
                raise ValueError(f"Override of command drawable {name} in {path}")
        require(xml.find("style/item[@name='android:onClick']") is None, f"Unmapped XML click handler {path}")
    elif folder in {"color", "drawable"} and Path(path).stem.startswith(("button_", "command_")):
        require(path.startswith(f"res/{folder}/"), f"Override of command state {path}")


def check(inventory, files, tests, merged=None):
    activities = inventory["activities"]
    check_manifest(files["AndroidManifest.xml"], activities)
    if merged:
        check_manifest(merged, activities)
    owners = set(activities) | set(inventory["shared"])
    layouts = inventory["layouts"]
    slots = {name: set() for name in layouts}
    paths = {path[len(JAVA):-5]: compact(source) for path, source in files.items()
             if path.startswith(JAVA) and path.endswith(".java")}
    for owner, binding in inventory["shared"].items():
        require(compact(binding) in paths[owner], f"Missing shared component {owner}")
    ids = set()
    starts = Counter()
    for view in inventory["views"]:
        key, owner = view["id"], view["source"]
        require(key and key not in ids, f"Duplicate or empty view {key}")
        ids.add(key)
        require(view["entry"].strip() and view["recovery"].strip() and view["bind"], f"Incomplete view {key}")
        owners.add(owner)
        template = view["template"]
        starts[owner, template] += 1
        if "#" in template:
            name, slot = template.split("#")
            slots[name].add(slot)
        elif not template.startswith("system/"):
            owners.add(template)
            component = template.split("/")[-1]
            require(owner == template or component in paths[owner], f"Missing template {key} -> {component}")
        else:
            require(template in {"system/no-display", "system/document-picker", "system/hidden-webview",
                                 "system/notification"}, f"Unknown platform boundary {key}")
        for anchor in view["bind"]:
            require(anchor.strip() and compact(anchor) in paths[owner], f"Missing binding {key}: {anchor}")
        if template in inventory["factories"] and owner != template:
            require(view.get("bindTemplate"), f"Missing component checks for {key}")
        for anchor in view.get("bindTemplate", []):
            require(anchor.strip() and compact(anchor) in paths[template], f"Missing component binding {key}: {anchor}")
        test, journey = view["test"].split("#", 1)
        require(journey.strip() and json.dumps(journey, ensure_ascii=False) in tests[test],
                f"Missing journey {key} in {test}")
    require(set(activities) <= {v["source"] for v in inventory["views"]}, "Missing activity journey")
    pages = [path for path in files if path.endswith((".html", ".htm"))]
    require(pages == ["assets/speed/index.html"] and re.search(r"<body>\s*</body>", files[pages[0]]),
            "Register visible web content before adding it to the native client")

    viewport = paths["ui/MenuViewport"]
    require("shortcutsFit(right,available)" in viewport and "footer.getMinimumHeight()" in viewport
            and "zones.setOrientation(wide?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL)" in viewport,
            "Check measured menu switch")
    banner = paths["ui/AutomationBanner"]
    require("cancel.setEnabled(cancellable)" in banner and "ProgressBus.cancelAttempt(token)" in banner
            and "AttemptTokentoken=ProgressBus.token(state)" in banner, "Preserve current-attempt cancellation")
    motion = paths["ui/MaterialUi"]
    require("if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;" in motion
            and ".setDuration(160L)" in motion and "OvershootInterpolator" not in motion,
            "Respect disabled animators and confirmation timing")
    check_colors(files["res/values/colors.xml"])
    styles = {s.attrib["name"]: s for s in ET.fromstring(files["res/values/styles.xml"]).findall("style")}
    check_styles(files, styles)
    type_attrs = {ANDROID + name for name in ("textSize", "fontFamily", "typeface", "letterSpacing")}
    for name, spec in layouts.items():
        owners.add(spec["owner"])
        require(f"res/layout/{name}.xml" in files, f"Missing default layout {name}")
    for path, data in files.items():
        if not path.startswith("res/") or not path.endswith(".xml"):
            continue
        xml = ET.fromstring(data)
        folder = path.split("/")[1].split("-")[0]
        check_token_owner(path, folder, xml)
        if path != "res/values/colors.xml" and xml.tag != "vector":
            require(not re.search(r"#[a-fA-F0-9]{3,8}\b", data), f"Raw color in {path}")
        if path != "res/values/styles.xml":
            require(not any(type_attrs.intersection(node.attrib) for node in xml.iter())
                    and not xml.findall("style"), f"Local type or style in {path}")
        if folder == "layout":
            name = Path(path).stem
            require(name in layouts, f"Unmapped layout {path}")
            spec = layouts[name]
            check_layout(name, xml, spec, slots[name], styles, paths[spec["owner"]])

    require(owners <= paths.keys(), f"Missing owners {owners - paths.keys()}")
    factories = inventory["factories"]
    require(factories.keys() <= owners, "Unbound programmatic factory")
    for path, data in files.items():
        if not path.endswith((".java", ".kt")):
            continue
        owner = path[len(JAVA):-5] if path.startswith(JAVA) and path.endswith(".java") else path
        code = paths.get(owner) or compact(data)
        if owner not in owners:
            require(not CONSTRUCTION.search(code) and not re.search(
                                  r"android\.(?:widget|view)\.|extendsActivity\b|newNotification\.Builder\("
                                  r"|setContentView\(|ContentDialogs\.show\(|new(?:WebView|Dialog|AlertDialog\.Builder)\(",
                                  code), f"Unmapped UI owner {owner}")
            continue
        require(Counter(CONSTRUCTION.findall(code)) == factories.get(owner, {}),
                f"Unregistered programmatic control in {owner}")
        if owner == "ui/MaterialUi":
            # Framework TextAppearance rounds fractional sizes. Permit only the theme lookup.
            code = code.replace("row.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,"
                                "type.getDimension(0,row.getTextSize()));", "", 1)
        require(not re.search(r"0[xX](?:[a-fA-F0-9]_?){6,8}\b|Color\.(?:rgb|argb|parseColor|[A-Z_]{2,})"
                              r"|\.set(?:TextSize|Typeface)\(|Typeface\.create\(", code),
                f"Local color or type in {owner}")
        require(len(re.findall(r"new(?:android\.app\.)?AlertDialog\.Builder\(", code))
                == starts[owner, "ui/ContentDialogs"], f"Unregistered alert in {owner}")
        for marker, template in (("ContentDialogs.show(", "ui/ContentDialogs"),
                                 ("newNotification.Builder(", "system/notification"),
                                 ("newWebView(", "system/hidden-webview")):
            require(code.count(marker) == starts[owner, template], f"Unmapped {template} in {owner}")
        if owner in activities:
            require(code.count("setContentView(") == int(activities[owner] != "headless"),
                    f"Unexpected activity root count {owner}")
    return len(ids), len(layouts), len(owners)


def self_test(inventory, files, tests):
    """Use in-memory mutations so the checkout always remains untouched."""
    main = "res/layout/activity_main.xml"
    activity = JAVA + "ui/MainActivity.java"
    speed = JAVA + "ui/SpeedTestView.java"
    primary = "res/drawable/button_primary.xml"
    banner = JAVA + "ui/AutomationBanner.java"
    material = JAVA + "ui/MaterialUi.java"
    cases = [
        ({main: files[main].replace('android:text="@string/open_gate"', '')}, "Missing action caption"),
        ({main: re.sub(r'(@\+id/navigation_tiles"[^>]*android:orientation=")vertical', r'\1horizontal', files[main])},
         "Check two-zone geometry"),
        ({main: files[main].replace('@dimen/menu_footer_height', '1dp', 1)}, "Reserve the status and cancel row"),
        ({banner: files[banner].replace('ProgressBus.cancelAttempt(token)', 'cancel.setEnabled(false)')},
         "Preserve current-attempt cancellation"),
        ({material: files[material].replace('areAnimatorsEnabled()', 'alwaysAnimate()')}, "Respect disabled animators"),
        ({material: files[material].replace('setDuration(160L)', 'setDuration(450L)')}, "Respect disabled animators"),
        ({"res/values/dimens.xml": files["res/values/dimens.xml"].replace('tile_art_inline">64dp', 'tile_art_inline">1dp')},
         "Check inline target"),
        ({"res/values/colors.xml": files["res/values/colors.xml"].replace("#BF142133", "#BFFFFFFF")},
         "Insufficient contrast"),
        ({main: re.sub(r"<Button\s", '<Button android:padding="7dp" ', files[main], count=1)}, "Local override"),
        ({main: re.sub(r'(@\+id/cancel_attempt"\s+android:layout_width=")wrap_content', r'\g<1>1dp', files[main])},
         "Unexpected action dimensions"),
        ({main: files[main].replace('inputType="textPassword"', 'inputType="text"')}, "Check secure input types"),
        ({main: files[main].replace("<TextView ", '<TextView android:onClick="extra" ', 1)}, "Unmapped XML click"),
        ({"res/values-land/dimens.xml": '<resources><dimen name="target_cancel">10dp</dimen></resources>'},
         "Override of protected dimension"),
        ({"res/values-night/tokens.xml": '<resources><item name="md_primary" type="color">@color/md_high</item></resources>'},
         "Override of protected color"),
        ({"res/drawable-v30/button_primary.xml": files[primary]}, "Override of command state"),
        ({primary: files[primary].replace("@color/md_on_primary", "@color/md_primary")}, "Check focus ring"),
        ({primary: files[primary].replace('width="3dp"', 'width="1dp"')}, "Check focus ring"),
        ({"res/layout-land/activity_main.xml": files[main].replace("save_number_button", "unbound")},
         "Unmapped control"),
        ({main: files[main].replace("@style/FormSave", "@style/FormReturn", 1)}, "Form template"),
        ({main: files[main].replace("@style/TileTitle", "@style/FormTitle", 1)}, "Missing tile name"),
        ({"res/values/colors.xml": re.sub(r'(<color name="md_on_surface">)[^<]+', r'\1@color/md_surface',
                                         files["res/values/colors.xml"])}, "Insufficient contrast"),
        ({"res/drawable/unmanaged.xml": '<shape><solid color="#badbad"/></shape>'}, "Raw color"),
        ({"assets/more.html": "<body>Unknown UI</body>"}, "Register visible web content"),
        ({activity: files[activity].replace("R.layout.activity_main", "R.layout.wrong")}, "Missing inflation"),
        ({activity: files[activity].replace("R.id.save_number_button", "R.id.save_number_button_other")},
         "Missing owner binding"),
        ({speed: files[speed].replace("MaterialUi.command(", "customButton(")}, "Missing component binding"),
        ({activity: files[activity] + "\ntext.setTextSize(17);"}, "Local color or type"),
        ({activity: files[activity] + "\nnew android.widget.Button(this);"}, "Unregistered programmatic control"),
        ({activity: files[activity] + "\nnew AlertDialog.Builder(this).show();"}, "Unregistered alert"),
        ({JAVA + "example/Other.java": "import android.widget.Button; class Other { }"}, "Unmapped UI owner"),
        ({"res/layout/unmapped.xml": "<FrameLayout/>"}, "Unmapped layout"),
        ({"AndroidManifest.xml": files["AndroidManifest.xml"].replace(
            "</application>", '<activity android:name="other.Screen"/></application>')}, "Manifest and inventory"),
        ({}, "Missing journey")
    ]
    for mutation, expected in cases:
        try:
            check(inventory, {**files, **mutation}, tests if mutation else {key: "" for key in tests})
        except ValueError as failure:
            require(expected in str(failure), f"Expected {expected}, got {failure}")
        else:
            raise ValueError(f"Undetected negative case: {expected}")
    print(f"PASS: {len(cases)} negative checks")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--merged-manifest", type=Path)
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    src = ROOT / "app/src/main"
    test = ROOT / "app/src/androidTest" / JAVA
    inventory = json.loads((ROOT / "docs/android-views.json").read_text(encoding="utf-8"))
    files = {path.relative_to(src).as_posix(): path.read_text(encoding="utf-8")
             for path in src.rglob("*") if path.suffix in {".xml", ".java", ".kt", ".html", ".htm"}}
    tests = {path.relative_to(test).with_suffix("").as_posix(): compact(path.read_text(encoding="utf-8"))
             for path in test.rglob("*.java")}
    merged = args.merged_manifest.read_text(encoding="utf-8") if args.merged_manifest else None
    views, layouts, owners = check(inventory, files, tests, merged)
    print(f"PASS: {views} native surfaces and boundaries, {layouts} layouts, {owners} source owners")
    if args.self_test:
        self_test(inventory, files, tests)


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, KeyError, ET.ParseError) as error:
        sys.exit(f"Native design check: {error}")
