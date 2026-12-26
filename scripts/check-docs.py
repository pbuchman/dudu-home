#!/usr/bin/env python3
"""Check repository documentation offline and account for each area touched by a PR."""

import argparse
from fnmatch import fnmatchcase
from html import unescape
import json
from pathlib import Path
import posixpath
import re
import subprocess
import sys
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]
MATRIX = "docs/IMPACT.md"
TEMPLATE = ".github/pull_request_template.md"
NAVIGATION = {
    "README.md": {"docs/README.md", "CONTRIBUTING.md"},
    "docs/README.md": {MATRIX, "docs/DECISIONS.md", "docs/UI_GALLERY.md", "routebook/README.md"},
}
ILLUSTRATED = {"README.md", "docs/UI_GALLERY.md", "docs/ROUTEBOOK_GALLERY.md"}
REQUIRED = {
    *NAVIGATION, *set().union(*NAVIGATION.values()), *ILLUSTRATED, TEMPLATE, "AGENTS.md", "CHANGELOG.md",
    "docs/TECHNICAL_NOTES.md", "docs/OPERATIONS.md", "docs/FUNCTIONAL.md",
    "docs/VERIFICATION.md", "docs/LOCAL_DEVELOPMENT.md", "routebook/ui/README.md",
    ".github/workflows/documentation.yml", "scripts/test-docs.py",
}


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT).decode()


def visible(text):
    """Exclude fenced examples and HTML comments, including the unfilled PR template."""
    fence = None
    lines = []
    for line in text.splitlines():
        if fence:
            if re.fullmatch(r" {0,3}" + fence[0] + "{" + str(len(fence)) + r",}\s*", line):
                fence = None
        elif match := re.match(r" {0,3}(`{3,}|~{3,})", line):
            fence = match[1]
        else:
            lines.append(line)
    return re.sub(r"<!--.*?(?:-->|\Z)", "", "\n".join(lines), flags=re.S)


def anchors(text):
    ids = set()
    for title in re.findall(r"^ {0,3}#{1,6}\s+(.+)$", text, re.M):
        title = re.sub(r"\s+#+\s*$", "", title).strip()
        title = re.sub(r"\[([^]]+)\]\([^)]+\)", r"\1", title)
        stem = re.sub(r"[^\w -]", "", unescape(title).lower()).replace(" ", "-")
        slug, n = stem, 0
        while slug in ids:
            n += 1
            slug = f"{stem}-{n}"
        ids.add(slug)
    ids.update(re.findall(r"""<[^>]*\s(?:id|name)=["']([^"']+)["']""", text))
    return ids


def links(text):
    # Inline links, reference definitions and HTML used by repository guides.
    text = re.sub(r"`+[^\n`]+`+", "code", text)
    def normalized(label):
        return " ".join(label.casefold().split())

    definitions = re.compile(r"^ {0,3}\[([^\]\n]+)\]:[ \t]*<?([^\s>]+)>?.*$", re.M)
    references = {}
    for label, url in definitions.findall(text):
        references.setdefault(normalized(label), url)
    # Unused definitions do not create a route to a guide.
    text = definitions.sub("", text)
    # Resolve images first so the enclosing link in [![alt](image)](page) survives.
    for image, prefix in ((True, "!"), (False, "")):
        pattern = re.compile(prefix + r"\[([^\[\]]*)\](?:\(\s*(<[^>]*>|[^)\s]*)(?:[ \t]+[\"'][^\n]*?[\"'])?\s*\)|\[([^\]\n]*)\])?")
        for match in pattern.finditer(text):
            label, url, key = match.groups()
            if url is None:
                url = references.get(normalized(key or label))
                if key is None and url is None:
                    continue
            yield (url or "").strip("<>"), image, label.strip()
        if image:
            text = pattern.sub("image", text)
    for tag in re.findall(r"<(?:a|img)\s[^>]*>", text, re.I):
        attrs = dict(re.findall(r"""(\w+)\s*=\s*["']([^"']*)["']""", tag))
        image = tag.lower().startswith("<img")
        if image or "href" in attrs:
            yield attrs.get("src" if image else "href", ""), image, attrs.get("alt", "").strip()


def is_image(path):
    with path.open("rb") as stream:
        header = stream.read(512)
    if path.suffix.lower() == ".png":
        return (header.startswith(b"\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR") and len(header) >= 33
                and header[16:20] != bytes(4) and header[20:24] != bytes(4))
    if path.suffix.lower() == ".svg":
        return b"<svg" in header
    return (header.startswith((b"\xff\xd8\xff", b"GIF87a", b"GIF89a")) or
            (header.startswith(b"RIFF") and header[8:12] == b"WEBP"))


def check_tree():
    names = git("ls-files", "-co", "--exclude-standard", "-z").split("\0")
    files = {name for name in names if (ROOT / name).is_file() and not (ROOT / name).is_symlink()}
    dirs = {str(parent) for name in files for parent in Path(name).parents}
    errors = [f"Missing required file {name}" for name in sorted(REQUIRED - files)]
    pages = {name: visible((ROOT / name).read_text(encoding="utf-8"))
             for name in files if name.lower().endswith(".md")}
    ids = {name: anchors(page) for name, page in pages.items()}
    if "## Documentation impact" not in pages.get(TEMPLATE, "").splitlines():
        errors.append("PR template needs a Documentation impact section")
    edges = {}
    for name, page in sorted(pages.items()):
        targets = set()
        illustrated = False
        for url, image, alt in links(page):
            if image and not alt:
                errors.append(f"{name}: image needs alternative text")
            parsed = urlsplit(unescape(url))
            if parsed.scheme or parsed.netloc:
                continue
            path = unquote(parsed.path)
            target = posixpath.normpath(posixpath.join(posixpath.dirname(name), path)) if path else name
            if not url or (target not in files and target not in dirs):
                errors.append(f"{name}: broken link {url!r}")
                continue
            if image:
                if target not in files or not is_image(ROOT / target):
                    errors.append(f"{name}: invalid image {target}")
                else:
                    illustrated = True
            else:
                targets.add(target)
            if parsed.fragment and target in pages and unquote(parsed.fragment) not in ids[target]:
                errors.append(f"{name}: missing heading {url!r}")
        for missing in sorted(NAVIGATION.get(name, set()) - targets):
            errors.append(f"{name}: add a link to {missing}")
        if name in ILLUSTRATED and not illustrated:
            errors.append(f"{name}: missing local screenshot")
        edges[name] = targets & pages.keys()
    reachable, pending = set(), ["README.md"]
    while pending:
        name = pending.pop()
        reachable.add(name)
        pending.extend(edges.get(name, set()) - reachable)
    for name in sorted(pages.keys() - reachable):
        if name.startswith(("docs/", "routebook/")) and not name.startswith("docs/RELEASE_1_"):
            errors.append(f"{name}: no path from README.md")
    if errors:
        raise ValueError("\n".join(errors))
    print(f"Checked {len(pages)} Markdown files")


def read_matrix():
    rows = {}
    for line in (ROOT / MATRIX).read_text(encoding="utf-8").splitlines():
        if line.startswith("| `"):
            _, key, patterns, guide, evidence, _ = line.split("|")
            area = key.strip().strip("`")
            globs = re.findall(r"`([^`]+)`", patterns)
            if (not re.fullmatch("[a-z][a-z-]*", area) or area in rows or
                    not globs or not guide.strip() or not evidence.strip()):
                raise ValueError(f"Check area entry in {MATRIX}")
            rows[area] = globs
    if "maintenance" not in rows:
        raise ValueError(f"Missing maintenance row in {MATRIX}")
    return rows


def changed_files(base, head):
    # Never use the synthetic PR merge as the feature head. --no-renames gives both paths.
    common = git("merge-base", "--", base, head).strip()
    return set(git("diff", "--name-only", "--no-renames", "-z", common, head, "--").split("\0")) - {""}


def affected(files, matrix):
    areas = set()
    for path in files:
        match = {area for area, globs in matrix.items() if any(fnmatchcase(path, g) for g in globs)}
        areas.update(match or {"maintenance"})
    return areas


def check_body(body, required, files, known):
    parts = re.split(r"^## Documentation impact[ \t]*$", visible(body), flags=re.M)
    if len(parts) != 2:
        raise ValueError("Provide exactly one '## Documentation impact' heading")
    section = re.split(r"^#{1,2}\s", parts[1], maxsplit=1, flags=re.M)[0]
    seen = set()
    for line in section.splitlines():
        if not line.strip():
            continue
        row = re.fullmatch(r"- ([a-z-]+): (?:changed (\S+) - |unchanged because )(.+)", line)
        if not row:
            raise ValueError(f"Expected an area bullet as described in {MATRIX}")
        area, path, reason = row.groups()
        if area not in known or area in seen:
            raise ValueError("Unknown or duplicate area in Documentation impact")
        if path and (path not in files or not (
                path.endswith(".md") or path.startswith("docs/") or
                "example" in path or "fixture" in path or path.endswith("inventory.json"))):
            raise ValueError(f"{area}: name a changed documentation, screenshot or example path")
        if (len(reason.strip()) < 24 or len(set(re.findall(r"\w+", reason.lower()))) < 4 or
                re.match(r"(no impact|n/?a\b|todo\b|tbd\b|explain exactly|describe the specific)", reason, re.I)):
            raise ValueError(f"{area}: give a concrete change or reason")
        seen.add(area)
    if required - seen:
        raise ValueError("Missing Documentation impact for " + ", ".join(sorted(required - seen)))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    source = parser.add_mutually_exclusive_group()
    source.add_argument("--base", help="local target ref, e.g. origin/main")
    source.add_argument("--event", type=Path, help="GitHub pull_request event JSON")
    parser.add_argument("--pr-body", type=Path, help="Markdown PR description for --base")
    args = parser.parse_args()
    if args.pr_body and not args.base:
        parser.error("--pr-body requires --base")
    check_tree()
    matrix = read_matrix()
    if args.event:
        pr = json.loads(args.event.read_text(encoding="utf-8"))["pull_request"]
        base, head, body = pr["base"]["sha"], pr["head"]["sha"], pr["body"] or ""
        if not all(re.fullmatch("[a-f0-9]{40}", sha) for sha in (base, head)):
            raise ValueError("Invalid pull request SHA")
    elif args.base:
        base, head = args.base, "HEAD"
        body = args.pr_body.read_text(encoding="utf-8") if args.pr_body else None
    else:
        return
    files = changed_files(base, head)
    areas = affected(files, matrix)
    print("Documentation impact areas:", ", ".join(sorted(areas)))
    if body is not None:
        check_body(body, areas, files, matrix)
        print("Documentation impact covered")


if __name__ == "__main__":
    try:
        main()
    except (OSError, KeyError, ValueError, subprocess.CalledProcessError) as error:
        sys.exit(f"Documentation check: {error}")
