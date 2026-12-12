from pathlib import Path
import unittest


ROOT = Path(__file__).resolve().parents[2]
PREPARE = ROOT / "scripts" / "prepare_push1.py"


class Push1MidiModeCoverageTests(unittest.TestCase):
    def test_poly_aftertouch_is_registered_for_every_live_note_view(self):
        source = PREPARE.read_text(encoding="utf-8")
        start = source.index("# Polyphonic aftertouch belongs to every live note-playing view.")
        end = source.index("# Use the Push-specific relative encoder codec", start)
        patch = source[start:end]

        live_note_views = (
            "PLAY",
            "CHORDS",
            "PIANO",
            "DRUM",
            "DRUM4",
            "DRUM8",
            "RAINDROPS",
            "CHORDS_2",
            "DRUM64",
        )
        for view in live_note_views:
            with self.subTest(view=view):
                self.assertRegex(patch, rf'"            Views\\.{view},?\\\\n"')

    def test_clip_edit_and_utility_views_do_not_receive_note_aftertouch(self):
        source = PREPARE.read_text(encoding="utf-8")
        start = source.index("# Polyphonic aftertouch belongs to every live note-playing view.")
        end = source.index("# Use the Push-specific relative encoder codec", start)
        patch = source[start:end]

        for view in ("SEQUENCER", "POLY_SEQUENCER", "PRG_CHANGE", "SESSION", "SCENE_PLAY"):
            with self.subTest(view=view):
                self.assertNotIn(f'"            Views.{view},\\n"', patch)

    def test_pad_input_subscribes_to_polyphonic_aftertouch(self):
        source = PREPARE.read_text(encoding="utf-8")
        self.assertIn('"A0????" /* Polyphonic aftertouch */', source)


if __name__ == "__main__":
    unittest.main()
