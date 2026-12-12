import importlib.util
from pathlib import Path
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().parents[2] / "scripts/check_runtime_dependency_minimality.py"
SPEC = importlib.util.spec_from_file_location("check_runtime_dependency_minimality", SCRIPT)
MODULE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MODULE)


class RuntimeDependencyMinimalityTests(unittest.TestCase):
    def test_removed_jna_and_native_file_chooser_symbols_are_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / "Example.java"
            source.write_text(
                "import com.sun.jna.Native;\\n"
                "import de.mossgrabers.nativefilechooser.NativeFileChooser;\\n",
                encoding="utf-8",
            )
            failures = MODULE.find_forbidden_references(Path(directory))
        self.assertEqual(len(failures), 2)
        self.assertTrue(any("com.sun.jna" in item or "removed dependency" in item for item in failures))

    def test_clean_runtime_source_is_accepted(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / "Example.java"
            source.write_text(
                "package example;\\npublic final class Example {}\\n",
                encoding="utf-8",
            )
            self.assertEqual(MODULE.find_forbidden_references(Path(directory)), [])

    def test_missing_source_directory_fails_closed(self):
        with tempfile.TemporaryDirectory() as directory:
            missing = Path(directory) / "missing"
            self.assertTrue(MODULE.find_forbidden_references(missing))


if __name__ == "__main__":
    unittest.main()
