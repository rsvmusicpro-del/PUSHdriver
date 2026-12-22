"""Regression coverage for original Push 1 sequencer page colors."""
from pathlib import Path
import unittest


class SequencerPageRowColorContractTests(unittest.TestCase):
    def test_push1_assembly_does_not_override_original_page_palette(self):
        source = Path("scripts/prepare_push1.py").read_text()
        self.assertNotIn("Push 1 sequencer page row warm rose status colors", source)
        self.assertNotIn('("COLOR_PAGE", "PUSH1_COLOR2_RED_AMBER")', source)
        self.assertNotIn('("COLOR_ACTIVE_PAGE", "PUSH1_COLOR2_ROSE")', source)
        self.assertNotIn('("COLOR_SELECTED_PAGE", "PUSH1_COLOR2_MAGENTA_PINK")', source)

        upstream = Path(
            "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/controller/PushColorManager.java"
        ).read_text()
        self.assertIn(
            "this.registerColorIndex (AbstractSequencerView.COLOR_PAGE, isPush2 ? PUSH2_COLOR2_WHITE : PUSH1_COLOR2_WHITE);",
            upstream,
        )
        self.assertIn(
            "this.registerColorIndex (AbstractSequencerView.COLOR_ACTIVE_PAGE, isPush2 ? PUSH2_COLOR2_GREEN : PUSH1_COLOR2_GREEN);",
            upstream,
        )
        self.assertIn(
            "this.registerColorIndex (AbstractSequencerView.COLOR_SELECTED_PAGE, isPush2 ? PUSH2_COLOR2_OCEAN_HI : PUSH1_COLOR2_OCEAN_HI);",
            upstream,
        )

    def test_page_color_guard_checks_original_push1_and_push2_mappings(self):
        checker = Path("scripts/check_push1_sequencer_page_colors.py").read_text()
        for color in ("PUSH1_COLOR2_WHITE", "PUSH1_COLOR2_GREEN", "PUSH1_COLOR2_OCEAN_HI",
                      "PUSH2_COLOR2_WHITE", "PUSH2_COLOR2_GREEN", "PUSH2_COLOR2_OCEAN_HI"):
            self.assertIn(color, checker)

    def test_quality_gate_runs_generated_source_contract(self):
        runner = Path("scripts/run_virtual_push1.py").read_text()
        self.assertIn('scripts/check_push1_sequencer_page_colors.py', runner)


if __name__ == "__main__":
    unittest.main()
