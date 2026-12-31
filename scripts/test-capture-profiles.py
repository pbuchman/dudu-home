#!/usr/bin/env python3
"""Exercise the release gallery guard without booting an emulator."""
from pathlib import Path
import re
import runpy
import unittest


ROOT = Path(__file__).resolve().parents[1]
capture = runpy.run_path(str(ROOT / "scripts/capture-readme.py"))


class GalleryProfiles(unittest.TestCase):
    def folder(self, name, code):
        version = capture["version_information"](f"versionName={name}\nversionCode={code} minSdk=26")
        return capture["release_folder"](version)

    def test_system_windows(self):
        check = capture["check_capture_windows"]
        check(lambda *args: b"Window{synthetic}")
        for text in ["", "Permission Denial", "Window{Application Error: Synthetic}",
                     "Window{Application Not Responding: system}"]:
            with self.subTest(text=text), self.assertRaises(RuntimeError):
                check(lambda *args: text)

    def test_separate_versions(self):
        self.assertEqual(self.folder("1.6.0", 40), "gallery-1.6.0")
        self.assertEqual(self.folder("1.7.0", 41), "gallery-1.7.0")

    def test_mismatch_and_unregistered_build(self):
        for name, code in [("1.6.0", 41), ("1.7.0", 40), ("unregistered", 41)]:
            with self.subTest(name=name, code=code), self.assertRaises(RuntimeError):
                self.folder(name, code)

    def test_current_version_registered(self):
        gradle = (ROOT / "app/build.gradle").read_text()
        name = re.search(r"""versionName\s+['"]([^'"]+)['"]""", gradle)[1]
        code = int(re.search(r"versionCode\s+(\d+)", gradle)[1])
        self.assertEqual(self.folder(name, code), f"gallery-{name}")


if __name__ == "__main__":
    unittest.main()
