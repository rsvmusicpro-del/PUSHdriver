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
                "import com.sun.jna.Native;\n"
                "import de.mossgrabers.nativefilechooser.NativeFileChooser;\n",
                encoding="utf-8",
            )
            failures = MODULE.find_forbidden_references(Path(directory))
        self.assertEqual(len(failures), 2)
        self.assertIn(":1:", failures[0])
        self.assertIn(":2:", failures[1])

    def test_clean_runtime_source_is_accepted(self):
        with tempfile.TemporaryDirectory() as directory:
            source = Path(directory) / "Example.java"
            source.write_text(
                "package example;\npublic final class Example {}\n",
                encoding="utf-8",
            )
            self.assertEqual(MODULE.find_forbidden_references(Path(directory)), [])

    def test_service_descriptors_are_scanned(self):
        with tempfile.TemporaryDirectory() as directory:
            source_root = Path(directory) / "java"
            source_root.mkdir()
            services = Path(directory) / "resources" / "META-INF" / "services"
            services.mkdir(parents=True)
            (services / "example.Service").write_text(
                "com.sun.jna.Native\\n",
                encoding="utf-8",
            )
            failures = MODULE.find_forbidden_references(source_root)
        self.assertEqual(len(failures), 1)
        self.assertIn("example.Service:1", failures[0])

    def test_missing_source_directory_fails_closed(self):
        with tempfile.TemporaryDirectory() as directory:
            missing = Path(directory) / "missing"
            self.assertTrue(MODULE.find_forbidden_references(missing))


if __name__ == "__main__":
    unittest.main()
