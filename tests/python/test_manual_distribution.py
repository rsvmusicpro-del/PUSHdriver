import importlib.util
from pathlib import Path
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().parents[2] / "scripts/verify_push1_manual_distribution.py"
SPEC = importlib.util.spec_from_file_location("verify_push1_manual_distribution", SCRIPT)
MODULE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MODULE)


class ManualDistributionTests(unittest.TestCase):
    def test_exact_manual_is_preserved_outside_runtime_resources(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / MODULE.UPSTREAM_MANUAL
            distribution = root / MODULE.DISTRIBUTION_MANUAL
            source.parent.mkdir(parents=True)
            source.write_bytes(b"%PDF-1.7\nmanual")
            distribution.write_bytes(source.read_bytes())
            self.assertEqual(MODULE.validate_manual(root), [])

    def test_modified_distribution_manual_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / MODULE.UPSTREAM_MANUAL
            distribution = root / MODULE.DISTRIBUTION_MANUAL
            source.parent.mkdir(parents=True)
            source.write_bytes(b"%PDF-1.7\nmanual")
            distribution.write_bytes(b"%PDF-1.7\nchanged")
            errors = MODULE.validate_manual(root)
        self.assertTrue(any("differs from" in error for error in errors))

    def test_runtime_embedded_manual_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source = root / MODULE.UPSTREAM_MANUAL
            distribution = root / MODULE.DISTRIBUTION_MANUAL
            source.parent.mkdir(parents=True)
            source.write_bytes(b"%PDF-1.7\nmanual")
            distribution.write_bytes(source.read_bytes())
            runtime = root / MODULE.RUNTIME_MANUAL
            runtime.parent.mkdir(parents=True)
            runtime.write_bytes(source.read_bytes())
            errors = MODULE.validate_manual(root)
        self.assertTrue(any("must not be embedded" in error for error in errors))


if __name__ == "__main__":
    unittest.main()
