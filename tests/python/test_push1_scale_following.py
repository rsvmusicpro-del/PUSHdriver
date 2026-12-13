from pathlib import Path
import unittest


ROOT = Path(__file__).resolve().parents[2]
JAVA = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers"


class Push1ScaleFollowingTests(unittest.TestCase):
    def read(self, relative):
        return (ROOT / relative).read_text(encoding="utf-8")

    def test_play_view_uses_selected_scale_matrix(self):
        source = self.read("vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/AbstractPlayView.java")
        self.assertIn("return this.scales.getNoteMatrix ();", source)

    def test_harmonic_views_derive_roots_and_extensions_from_selected_scale(self):
        chords = self.read("vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/AbstractChordView.java")
        chords2 = self.read("overrides/java/de/mossgrabers/controller/ableton/push/view/Chords2View.java")
        self.assertIn("this.scales.getNoteMatrix (this.scales.getActiveChordMatrix ())", chords)
        self.assertIn("this.scales.getChord (note, CHORD_INTERVALS[row])", chords)
        self.assertIn("this.scales.getChord (root, VOICING_INTERVALS[row])", chords2)

    def test_piano_mapping_filters_out_of_scale_keys_and_preserves_chromatic_override(self):
        assembly = self.read("scripts/prepare_push1.py")
        self.assertIn('piano_view = root / "src/main/java/de/mossgrabers/controller/ableton/push/view/PianoView.java"', assembly)
        self.assertIn("this.scales.getPianoMatrix (8, 8)", assembly)
        self.assertIn("if (!this.scales.isChromatic ())", assembly)
        self.assertIn("this.scales.getScaleIndex (mappedNote) < 0", assembly)
        self.assertIn("matrix[pad] = -1", assembly)

    def test_piano_renderer_turns_unmapped_scale_keys_off(self):
        assembly = self.read("scripts/prepare_push1.py")
        self.assertIn('"                if (keyManager.map (n) < 0)\\n"', assembly)
        self.assertIn('"                    color = offKeyColor;\\n"', assembly)

    def test_melodic_sequencers_use_scale_aware_matrices(self):
        note_seq = self.read("vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/sequencer/AbstractNoteSequencerView.java")
        poly_seq = self.read("vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/sequencer/AbstractPolySequencerView.java")
        raindrops = self.read("vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/sequencer/AbstractRaindropsView.java")
        self.assertIn("this.scales.getSequencerMatrix", note_seq)
        self.assertIn("this.scales.getNoteMatrix ()", poly_seq)
        self.assertIn("this.scales.getSequencerMatrix", raindrops)

    def test_virtual_runtime_exercises_every_piano_pad_and_both_scale_modes(self):
        runtime = self.read("tests/java/VirtualPush1RuntimeTest.java")
        self.assertIn("Piano layout did not disable C/F and retain D/C-sharp in D major", runtime)
        self.assertIn("Piano layout did not remove E from G minor pentatonic", runtime)
        self.assertIn("Piano Chromatic override did not restore the F semitone", runtime)
        self.assertIn("for (int pad = 36; pad < 100; pad++)", runtime)

    def test_rhythmic_drum_views_keep_the_dedicated_drum_mapping(self):
        drum = self.read("vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/sequencer/AbstractDrumView.java")
        self.assertIn("this.getDrumMatrix ()", drum)
        self.assertIn("return this.scales.getDrumMatrix ();", drum)
        self.assertNotIn("getSequencerMatrix", drum)
        self.assertNotIn("getNoteMatrix", drum)


if __name__ == "__main__":
    unittest.main()
