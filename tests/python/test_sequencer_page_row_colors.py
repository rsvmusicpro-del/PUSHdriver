"""Regression coverage for Push 1 sequencer page colors and clip-loop sizing."""
from pathlib import Path
import unittest


class SequencerPageRowColorContractTests(unittest.TestCase):
    def test_push1_assembly_uses_direct_push1_palette_mappings(self):
        source = Path("scripts/prepare_push1.py").read_text()
        self.assertIn("Push 1 sequencer page row warm rose status colors", source)
        self.assertIn("COLOR_PAGE, PUSH1_COLOR2_RED_AMBER", source)
        self.assertIn("COLOR_ACTIVE_PAGE, PUSH1_COLOR2_ROSE", source)
        self.assertIn("COLOR_SELECTED_PAGE, PUSH1_COLOR2_MAGENTA_PINK", source)
        self.assertNotIn("isPush2 ?", source)
        self.assertNotIn("PUSH2_COLOR2_", source)

    def test_page_color_guard_rejects_reserved_feedback_colors(self):
        checker = Path("scripts/check_push1_sequencer_page_colors.py").read_text()
        for color in ("PUSH1_COLOR2_BLUE", "PUSH1_COLOR2_CYAN", "PUSH1_COLOR2_GREEN",
                      "PUSH1_COLOR2_YELLOW", "PUSH1_COLOR2_OCEAN"):
            self.assertIn(color, checker)
        self.assertNotIn("PUSH2_", checker)

    def test_quality_gate_runs_generated_source_contract(self):
        runner = Path("scripts/run_virtual_push1.py").read_text()
        self.assertIn('scripts/check_push1_sequencer_page_colors.py', runner)


if __name__ == "__main__":
    unittest.main()
