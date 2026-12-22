"""Regression coverage for the Push 1 sequencer page-row color contract."""
from pathlib import Path
import unittest


class SequencerPageRowColorContractTests(unittest.TestCase):
    def test_assembly_patch_preserves_push2_and_uses_warm_push1_family(self):
        source = Path("scripts/prepare_push1.py").read_text()
        self.assertIn("Push 1 sequencer page row warm rose status colors", source)
        self.assertIn("PUSH1_COLOR2_RED_AMBER", source)
        self.assertIn("PUSH1_COLOR2_ROSE", source)
        self.assertIn("PUSH1_COLOR2_MAGENTA_PINK", source)
        self.assertIn("PUSH2_COLOR2_WHITE", source)
        self.assertIn("PUSH2_COLOR2_GREEN", source)
        self.assertIn("PUSH2_COLOR2_OCEAN_HI", source)

    def test_quality_gate_runs_generated_source_contract(self):
        runner = Path("scripts/run_virtual_push1.py").read_text()
        self.assertIn('scripts/check_push1_sequencer_page_colors.py', runner)


if __name__ == "__main__":
    unittest.main()
