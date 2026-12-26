#!/usr/bin/env python3
"""Offline regression tests for the documentation check. No dependency installs."""

import base64
import importlib.util
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

spec = importlib.util.spec_from_file_location("docs", Path(__file__).with_name("check-docs.py"))
docs = importlib.util.module_from_spec(spec)
spec.loader.exec_module(docs)

WEB = "- web: changed routebook/ui/README.md - Documented the new date picker keyboard shortcut."
DOC = "- docs: unchanged because the date picker remains on the existing console page in the map."
HEADING = "## Documentation impact\n"


class ImpactTests(unittest.TestCase):
    def setUp(self):
        self.matrix = docs.read_matrix()
        self.files = {"routebook/ui/README.md", "routebook/ui/src/App.tsx"}
        self.areas = docs.affected(self.files, self.matrix)

    def verify(self, body):
        docs.check_body(body, self.areas, self.files, self.matrix)

    def test_multiple_areas_in_one_path(self):
        self.assertEqual(self.areas, {"docs", "web"})
        self.assertEqual(docs.affected({"app/src/main/java/com/pbuchman/duduhome/ui/TripActivity.java"},
                                       self.matrix), {"trip", "android-ui"})
        self.assertEqual(docs.affected({"new-module/first.file"}, self.matrix), {"maintenance"})
        self.verify(HEADING + WEB + "\r\n" + DOC + "\n## Tests\nOther text.")
        with self.assertRaisesRegex(ValueError, "Missing Documentation impact for docs"):
            self.verify(HEADING + WEB)

    def test_scope_and_placeholder_failures(self):
        for bad in ["", "## Summary\n" + WEB, HEADING + "- web: no impact",
                    HEADING + WEB + "\n## Tests\n" + DOC,
                    HEADING + WEB + "\n<!-- " + DOC + " -->",
                    HEADING + WEB + "\n```\n" + DOC + "\n```",
                    HEADING + WEB + "\n- docs: unchanged because no impact",
                    HEADING + WEB.replace("routebook/ui/README.md", "README.md") + "\n" + DOC,
                    HEADING + WEB + "\n" + DOC + "\n" + DOC,
                    (docs.ROOT / docs.TEMPLATE).read_text(encoding="utf-8")]:
            with self.subTest(bad=bad), self.assertRaises(ValueError):
                self.verify(bad)


class TreeTests(unittest.TestCase):
    def test_only_rendered_references_and_both_targets_of_linked_images(self):
        source = ("[Unused]: docs/README.md\n[manual]: guide.md\n[shot]: screen.png\n\n"
                  "[Read][MANUAL] [manual][] [Manual] [![Logo][SHOT]](missing.md)")
        self.assertCountEqual(list(docs.links(source)), [
            ("guide.md", False, "Read"), ("guide.md", False, "manual"),
            ("guide.md", False, "Manual"), ("screen.png", True, "Logo"),
            ("missing.md", False, "image")])

    def test_files_navigation_links_anchors_and_images(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(docs, "ROOT", Path(temp)):
            root = Path(temp)
            subprocess.run(["git", "init", "-q"], cwd=root, check=True)
            for name in docs.REQUIRED:
                path = root / name
                path.parent.mkdir(exist_ok=True, parents=True)
                path.write_text("# Start\n", encoding="utf-8")
            (root / docs.TEMPLATE).write_text(HEADING)
            for source, targets in docs.NAVIGATION.items():
                (root / source).write_text("\n".join(
                    f"[Guide]({docs.posixpath.relpath(target, Path(source).parent)})" for target in targets))
            with (root / "docs/README.md").open("a") as guide:
                for name in docs.REQUIRED:
                    guide.write(f"\n[Guide](../{name})")
            for name in docs.ILLUSTRATED:
                with (root / name).open("a") as guide:
                    guide.write("\n![Screen](" + docs.posixpath.relpath("screen.png", Path(name).parent) + ")")
            (root / "screen.png").write_bytes(base64.b64decode(
                "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="))
            page = root / "CONTRIBUTING.md"
            page.write_text("# Zażółć / 1.0\n# Zażółć / 1.0\n[Second](#zażółć--10-1)\n"
                            "![Preview][screen]\n[screen]: screen.png\n"
                            "```markdown\n[Example](missing.md)\n```\n", encoding="utf-8")
            docs.git("add", "-f", ".")
            docs.check_tree()
            for line, issue in [
                    ("[Link](docs/missing.md)", "broken link"),
                    ("[![Logo](screen.png)](missing.md)", "broken link"),
                    ("[Case](docs/readme.md)", "broken link"),
                    ("[Heading](docs/README.md#missing)", "missing heading"),
                    ("![Image](absent.png)", "broken link"),
                    ("![](screen.png)", "alternative text"),
                    ('<img src="absent.png" alt="Example">', "broken link"),
                    ("![Text](README.md)", "invalid image")]:
                page.write_text(line)
                with self.subTest(line=line), self.assertRaisesRegex(ValueError, issue):
                    docs.check_tree()
            page.write_text("# Guide")
            (root / "docs/lost.md").write_text("# Orphan")
            with self.assertRaisesRegex(ValueError, "no path from README"):
                docs.check_tree()
            (root / "README.md").write_text("[Contribute](CONTRIBUTING.md)\n\n[unused]: docs/README.md")
            with self.assertRaisesRegex(ValueError, "add a link"):
                docs.check_tree()
            (root / "AGENTS.md").unlink()
            with self.assertRaisesRegex(ValueError, "Missing required file AGENTS.md"):
                docs.check_tree()


class HistoryTests(unittest.TestCase):
    def test_diverged_target_rename_and_body_edit(self):
        with tempfile.TemporaryDirectory() as temp, patch.object(docs, "ROOT", Path(temp)):
            root = Path(temp)
            subprocess.run(["git", "init", "-q"], cwd=root, check=True)
            # Import an invented three-commit graph, independent of global Git author/signing settings.
            history = """commit refs/heads/base
mark :1
committer Fixture <fixture@example.invalid> 1 +0000
data 4
root
M 100644 inline routebook/ui/README.md
data 4
demo

commit refs/heads/base
committer Fixture <fixture@example.invalid> 2 +0000
data 4
base
from :1
M 100644 inline scripts/check-detector.sh
data 4
demo

commit refs/heads/feature
committer Fixture <fixture@example.invalid> 3 +0000
data 4
move
from :1
R routebook/ui/README.md routebook/backend/README.md

done
"""
            subprocess.run(["git", "fast-import", "--quiet"], cwd=root, check=True, input=history.encode())
            base, head = [docs.git("rev-parse", ref).strip() for ref in ("base", "feature")]
            self.assertEqual(docs.changed_files(base, head),
                             {"routebook/ui/README.md", "routebook/backend/README.md"})
            event = root / "event.json"
            pr = {"base": {"sha": base}, "head": {"sha": head},
                  "body": HEADING + WEB + "\n" + DOC}
            matrix = {"docs": ["*.md"], "web": ["routebook/ui/*"], "backend": ["routebook/backend/*"]}
            with patch.object(sys, "argv", ["check-docs.py", "--event", str(event)]), \
                    patch.object(docs, "check_tree"), patch.object(docs, "read_matrix", return_value=matrix):
                event.write_text(json.dumps({"pull_request": pr}))
                with self.assertRaisesRegex(ValueError, "Missing Documentation impact for backend"):
                    docs.main()
                pr["body"] += "\n- backend: changed routebook/backend/README.md - Moved the setup to the server guide."
                event.write_text(json.dumps({"action": "edited", "pull_request": pr}))
                docs.main()


if __name__ == "__main__":
    unittest.main()
