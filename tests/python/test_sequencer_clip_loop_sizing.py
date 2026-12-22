"""Contract checks for the Push 1 classic sequencer's top-row loop gesture."""
from pathlib import Path
import unittest


class SequencerClipLoopSizingTests(unittest.TestCase):
    def test_classic_view_keeps_eight_page_pads_and_seven_note_rows(self):
        view = Path(
            "overrides/java/de/mossgrabers/controller/ableton/push/view/SequencerView.java"
        ).read_text()
        self.assertIn("super (Views.NAME_SEQUENCER, surface, model, true);", view)
        self.assertIn("protected void handleLoopArea (final int pad, final int velocity)", view)
        self.assertIn("this.engine.onPagePadEvent (pad, velocity)", view)

    def test_two_page_gesture_updates_loop_and_play_range(self):
        view = Path(
            "overrides/java/de/mossgrabers/controller/ableton/push/view/SequencerView.java"
        ).read_text()
        self.assertIn("ClassicSequencerEngine.loopRangeForPages", view)
        self.assertIn("clip.setLoopStart (loopRange.start ());", view)
        self.assertIn("clip.setLoopLength (loopRange.length ());", view)
        self.assertIn("clip.setPlayRange (loopRange.start (), loopRange.end ());", view)

    def test_classic_page_duration_preserves_fractional_triplet_beats(self):
        math_source = Path(
            "overrides/java/de/mossgrabers/controller/ableton/push/engine/sequencer/Push1RhythmicMath.java"
        ).read_text()
        engine = Path(
            "overrides/java/de/mossgrabers/controller/ableton/push/engine/sequencer/ClassicSequencerEngine.java"
        ).read_text()
        view = Path(
            "overrides/java/de/mossgrabers/controller/ableton/push/view/SequencerView.java"
        ).read_text()
        self.assertIn("pageLengthInBeats", math_source)
        self.assertIn("final double beatsPerPage", engine)
        self.assertIn("drawExactPageIndicators", view)
        self.assertIn("Push1RhythmicMath.pageLengthInBeats", view)
        self.assertNotIn("floorPageLength", view)

    def test_hybrid_drum_loop_sizing_preserves_fractional_page_beats(self):
        assembly = Path("scripts/prepare_push1.py").read_text()
        self.assertIn("Drum hybrid fractional loop sizing", assembly)
        self.assertIn("Push1RhythmicMath.pageLengthInBeats (this.sequencerSteps", assembly)
        self.assertIn("clip.setLoopStart (newStart);", assembly)
        self.assertIn("clip.setLoopLength ((end - start) * pageLength);", assembly)
        self.assertIn("clip.setPlayRange (newStart, (double) end * pageLength);", assembly)
        self.assertIn("Drum hybrid fractional page indicators", assembly)
        self.assertIn("firstPageIntersectingLoop", assembly)
        self.assertIn("exclusiveLoopEndPage", assembly)
        self.assertIn("clip.doesExist () ? clip.getCurrentStep () : -1", assembly)
        write_source = assembly.index("drum_view.write_text(source)")
        self.assertLess(write_source, assembly.index("Drum Accent transition clears interrupted loop gesture"))
        self.assertLess(write_source, assembly.index("Drum page indicator handles absent playhead"))


if __name__ == "__main__":
    unittest.main()
