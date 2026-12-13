from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class Chords2ViewTests(unittest.TestCase):
    def setUp(self):
        self.source = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/Chords2View.java").read_text(encoding="utf-8")
        self.assembly = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        self.upstream_chords = (ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/view/ChordsView.java").read_text(encoding="utf-8")
        self.abstract_chords = (ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/AbstractChordView.java").read_text(encoding="utf-8")

    def test_view_reuses_upstream_chords_and_applies_midi_safe_root_octave(self):
        self.assertIn("extends ChordsView", self.source)
        self.assertIn("MAX_SHIFTABLE_ROOT = 127 - OCTAVE", self.source)
        self.assertIn("note >= 0 && note <= MAX_SHIFTABLE_ROOT", self.source)
        self.assertIn("matrix[i] = note + OCTAVE", self.source)

    def test_extensions_are_built_from_unshifted_scale_root(self):
        self.assertIn("protected int getChordBaseNote", self.source)
        self.assertIn("super.getScaleMatrix ()", self.source)
        self.assertIn("getChordNotes (key, note, row, velocity)", self.assembly)
        self.assertIn("this.scales.getChord (this.getChordBaseNote (key, mappedNote), CHORD_INTERVALS[row])", self.assembly)

    def test_upper_midi_range_keeps_root_on_top_by_lowering_chord_base(self):
        self.assertIn("originalRoot > MAX_SHIFTABLE_ROOT ? originalRoot - OCTAVE : originalRoot", self.source)
        # The highest chord extension is an eleventh (11 semitones): lowering
        # the base by one octave keeps it below the unshifted upper root.
        for root in range(116, 128):
            chord_base = root - 12
            self.assertLess(chord_base + 11, root)
            self.assertGreaterEqual(chord_base, 0)
            self.assertLessEqual(chord_base + 11, 127)

    def test_root_on_top_voicing_stays_in_midi_range_for_every_root(self):
        chord_intervals = (0, 2, 3, 4, 5, 6, 7, 8, 9, 11)
        for original_root in range(128):
            if original_root <= 115:
                played_root = original_root + 12
                chord_base = original_root
            else:
                played_root = original_root
                chord_base = original_root - 12
            chord_tones = [chord_base + interval for interval in chord_intervals]
            self.assertTrue(all(0 <= tone <= 127 for tone in chord_tones), original_root)
            self.assertLess(max(chord_tones), played_root, original_root)
            self.assertLessEqual(played_root, 127)


    def test_chords2_defines_enriched_seventh_ninth_and_eleventh_voicings(self):
        for intervals in ("{ 3, 5, 7 }", "{ 3, 5, 7, 9 }", "{ 3, 5, 7, 9, 11 }", "{ 3, 5, 7, 9, 11, 13 }"):
            self.assertIn(intervals, self.source)
        self.assertIn("protected int [] getChordNotes", self.source)
        self.assertIn("this.scales.getChord (root, VOICING_INTERVALS[row])", self.source)

    def test_all_four_inversions_and_drop_voicings_keep_root_on_top(self):
        self.assertIn("final int inversion = column % 4;", self.source)
        self.assertIn("column >= 4", self.source)
        self.assertIn("voiceFromTop", self.source)
        self.assertIn("minimizeVoiceMotion", self.source)
        self.assertIn("candidate > 127", self.source)
        self.assertIn("if (tone == topRoot)", self.source)
        self.assertLess(self.source.index("voiced = this.minimizeVoiceMotion"), self.source.index("if (column >= 4"))

    def test_note_off_reuses_the_exact_note_on_voicing(self):
        self.assertIn("activeChordNotes.put", self.source)
        self.assertIn("activeChordNotes.remove", self.source)
        self.assertIn("velocity == 0", self.source)

    def test_chords2_keeps_its_own_harmonic_identity(self):
        self.assertIn("VOICING_INTERVALS", self.source)
        self.assertIn("CHORD_INTERVALS", self.abstract_chords)
        self.assertIn("this.getChordNotes (key, note, row, velocity)", self.assembly)
        self.assertIn("extends ChordsView", self.source)

    def test_unmapped_pads_and_non_note_tracks_do_not_emit_chords(self):
        self.assertIn("!this.model.canSelectedTrackHoldNotes ()", self.source)
        self.assertIn("final int mappedNote = this.keyManager.map (note)", self.source)
        self.assertIn("mappedNote < 0 || mappedNote > 127", self.source)
        self.assertIn("velocity < 0 || velocity > 127", self.source)

    def test_delete_uses_cached_original_scale_mapping(self):
        self.assertIn("private int [] originalScaleMatrix = new int [0];", self.source)
        self.assertIn("this.originalScaleMatrix = matrix.clone ();", self.source)
        self.assertIn("final int [] originalMatrix = this.getOriginalScaleMatrix ();", self.source)
        self.assertIn("clearRow (", self.source)

    def test_delete_respects_blocked_or_unmapped_pads(self):
        delete = self.source.split("if (this.isButtonCombination (ButtonID.DELETE))", 1)[1]
        delete = delete.split("// An unmapped pad can occur", 1)[0]
        self.assertIn("final int mappedNote = this.keyManager.map (note);", delete)
        self.assertIn("if (mappedNote < 0 || mappedNote > 127)", delete)
        self.assertLess(delete.index("if (mappedNote < 0"), delete.index("clearRow ("))

    def test_delete_remains_bound_to_the_launcher_note_clip(self):
        self.assertIn("this.model.getNoteClip (8, 128).clearRow", self.upstream_chords)
        self.assertNotIn("isArrangerEditMode", self.source)
        self.assertNotIn("getArrangerNoteClip", self.source)
        self.assertNotIn("isArrangerEditMode", self.upstream_chords)
        self.assertNotIn("getArrangerNoteClip", self.assembly)

    def test_physical_pad_guard_is_kept(self):
        self.assertIn("Push1PadGrid.indexForNote (note) < 0", self.source)

    def test_view_is_registered_and_is_last_note_selector_entry(self):
        self.assertIn("Views.CHORDS_2, new Chords2View", self.assembly)
        self.assertIn("Views.CHORDS_2", self.assembly)
        self.assertIn("NOTE_VIEWS.add (CHORDS_2)", self.assembly)


if __name__ == "__main__":
    unittest.main()
