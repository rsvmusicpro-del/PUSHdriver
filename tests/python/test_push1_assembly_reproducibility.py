"""Regression tests for the deterministic Push 1 assembly snapshot."""
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest

from scripts.verify_push1_assembly_reproducible import snapshot_tree


class Push1AssemblySnapshotTests(unittest.TestCase):
    def test_snapshot_is_stable_for_unchanged_generated_inputs(self):
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            (root / "src/main/java").mkdir(parents=True)
            (root / "src/main/java/Controller.java").write_text("class Controller {}\n")
            (root / "pom.xml").write_text("<project/>\n")

            first = snapshot_tree(root)
            second = snapshot_tree(root)

            self.assertEqual(first, second)
            self.assertEqual(
                {"pom.xml", "src/main/java/Controller.java"},
                {path for path, _digest in first},
            )

    def test_snapshot_detects_content_and_inventory_changes(self):
        with TemporaryDirectory() as temporary:
            root = Path(temporary)
            generated = root / "src/main/resources"
            generated.mkdir(parents=True)
            resource = generated / "controller.txt"
            resource.write_text("before\n")

            before = snapshot_tree(root)
            resource.write_text("after\n")
            after_content_change = snapshot_tree(root)
            self.assertNotEqual(before, after_content_change)

            (generated / "new-resource.txt").write_text("new\n")
            after_inventory_change = snapshot_tree(root)
            self.assertNotEqual(after_content_change, after_inventory_change)


if __name__ == "__main__":
    unittest.main()
