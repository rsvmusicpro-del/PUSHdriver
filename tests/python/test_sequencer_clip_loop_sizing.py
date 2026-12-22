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

    def test_loop_sizing_matches_inclusive_drum_page_selection(self):
        drum = Path(
            "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/sequencer/AbstractDrumView.java"
        ).read_text()
        self.assertIn("clip.setLoopStart (newStart);", drum)
        self.assertIn("clip.setLoopLength ((end - start) * lengthOfOnePad);", drum)
        self.assertIn("clip.setPlayRange (newStart, (double) end * lengthOfOnePad);", drum)


if __name__ == "__main__":
    unittest.main()
