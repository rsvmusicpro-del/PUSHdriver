import importlib.util
import json
from pathlib import Path
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().parents[2] / "scripts/vendor_drivenbymoss.py"
SPEC = importlib.util.spec_from_file_location("vendor_drivenbymoss", SCRIPT)
MODULE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MODULE)


class DrivenByMossVendorTests(unittest.TestCase):
    def make_snapshot(self, root: Path) -> None:
        (root / "LICENSE").write_text("GNU LESSER GENERAL PUBLIC LICENSE\n", encoding="utf-8")
        (root / MODULE.COMMIT_NAME).write_text(MODULE.UPSTREAM_COMMIT + "\n", encoding="utf-8")
        manifest = {
            "repository": MODULE.UPSTREAM_REPOSITORY,
            "version": MODULE.UPSTREAM_VERSION,
            "commit": MODULE.UPSTREAM_COMMIT,
            "license": "LGPL-3.0",
            "files": [{
                "path": "LICENSE",
                "sha256": MODULE.sha256(root / "LICENSE"),
            }],
        }
        (root / MODULE.MANIFEST_NAME).write_text(
            json.dumps(manifest), encoding="utf-8"
        )

    def test_valid_snapshot_passes_integrity_check(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.make_snapshot(root)
            self.assertEqual(MODULE.verify_vendor(root), [])

    def test_modified_upstream_file_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.make_snapshot(root)
            (root / "LICENSE").write_text("changed\n", encoding="utf-8")
            self.assertTrue(any("hash mismatch" in error for error in MODULE.verify_vendor(root)))

    def test_untracked_upstream_file_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.make_snapshot(root)
            (root / "unexpected.java").write_text("class Unexpected {}\n", encoding="utf-8")
            self.assertTrue(any("inventory differs" in error for error in MODULE.verify_vendor(root)))

    def test_wrong_upstream_pin_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.make_snapshot(root)
            (root / MODULE.COMMIT_NAME).write_text("wrong-commit\n", encoding="utf-8")
            self.assertTrue(any("revision is not" in error for error in MODULE.verify_vendor(root)))


    def test_non_lgpl_license_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            self.make_snapshot(root)
            (root / "LICENSE").write_text("Not the upstream license\\n", encoding="utf-8")
            manifest = json.loads((root / MODULE.MANIFEST_NAME).read_text(encoding="utf-8"))
            manifest["files"][0]["sha256"] = MODULE.sha256(root / "LICENSE")
            (root / MODULE.MANIFEST_NAME).write_text(json.dumps(manifest), encoding="utf-8")
            self.assertTrue(any("not the upstream LGPL-3.0" in error for error in MODULE.verify_vendor(root)))


if __name__ == "__main__":
    unittest.main()
