import sys
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "scripts"))

from push1_led_safety import find_forbidden_static_row_colors


class Push1LedSafetyPredicateTests(unittest.TestCase):
    def test_detects_each_forbidden_rgb_or_blink_identifier(self):
        samples = {
            "PUSH1_COLOR2_": "return PushColorManager.PUSH1_COLOR2_BLUE_HI;",
            "BUTTON_COLOR2_ON": "return PushColorManager.BUTTON_COLOR2_ON;",
            "BUTTON_COLOR2_OFF": "return PushColorManager.BUTTON_COLOR2_OFF;",
        }
        for expected, source in samples.items():
            with self.subTest(token=expected):
                self.assertIn(expected, find_forbidden_static_row_colors(source))

    def test_detects_multiple_forbidden_identifiers_in_one_section(self):
        source = "PUSH1_COLOR2_RED_HI; BUTTON_COLOR2_ON; BUTTON_COLOR2_OFF;"
        self.assertEqual(
            find_forbidden_static_row_colors(source),
            ("PUSH1_COLOR2_", "BUTTON_COLOR2_ON", "BUTTON_COLOR2_OFF"),
        )

    def test_allows_static_push1_palette_identifiers(self):
        source = "return PushColorManager.PUSH_YELLOW_HI; return PushColorManager.PUSH_GREEN_LO;"
        self.assertEqual(find_forbidden_static_row_colors(source), ())


if __name__ == "__main__":
    unittest.main()
