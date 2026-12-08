from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class Chords2ViewTests(unittest.TestCase):
    def test_view_reuses_upstream_chords_and_applies_midi_safe_root_octave(self):
        source = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/Chords2View.java").read_text(encoding="utf-8")
        self.assertIn("extends ChordsView", source)
        self.assertIn("MAX_SHIFTABLE_ROOT = 127 - OCTAVE", source)
        self.assertIn("note >= 0 && note <= MAX_SHIFTABLE_ROOT", source)
        self.assertIn("matrix[i] = note + OCTAVE", source)

    def test_extensions_are_built_from_unshifted_scale_root(self):
        source = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/Chords2View.java").read_text(encoding="utf-8")
        assembly = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        self.assertIn("protected int getChordBaseNote", source)
        self.assertIn("super.getScaleMatrix ()", source)
        self.assertIn("getChordBaseNote (key, note)", assembly)
        self.assertIn("this.scales.getChord (this.getChordBaseNote (key, note), CHORD_INTERVALS[row])", assembly)

    def test_delete_uses_original_scale_mapping(self):
        source = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/Chords2View.java").read_text(encoding="utf-8")
        self.assertIn("final int [] originalMatrix = super.getScaleMatrix ();", source)
        self.assertIn("clearRow (", source)

    def test_view_is_registered_and_is_last_note_selector_entry(self):
        source = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        self.assertIn("Views.CHORDS_2, new Chords2View", source)
        self.assertIn("Views.CHORDS_2", source)
        self.assertIn("NOTE_VIEWS.add (CHORDS_2)", source)


if __name__ == "__main__":
    unittest.main()
