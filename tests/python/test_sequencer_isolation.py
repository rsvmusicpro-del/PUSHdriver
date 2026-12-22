from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
POLY_VIEW = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/PolySequencerView.java"
CLASSIC_VIEW = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/SequencerView.java"
CHORDS2_VIEW = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/Chords2View.java"
ASSEMBLY = ROOT / "scripts/prepare_push1.py"


class SequencerIsolationContractTests(unittest.TestCase):
    def test_classic_and_poly_keep_distinct_upstream_bases(self):
        classic = CLASSIC_VIEW.read_text(encoding="utf-8")
        poly = POLY_VIEW.read_text(encoding="utf-8")
        self.assertIn("extends AbstractNoteSequencerView", classic)
        self.assertIn("extends AbstractPolySequencerView", poly)

    def test_poly_keeps_upstream_step_handlers_and_owns_documented_note_selection(self):
        source = POLY_VIEW.read_text(encoding="utf-8")
        self.assertIn("void handleNoteArea", source)
        self.assertIn("void handleSequencerArea (", source)
        self.assertIn("onGridNoteLongPress", source)
        self.assertIn("handleSequencerAreaButtonCombinations", source)
        self.assertIn("this.surface.isSelectPressed ()", source)
        self.assertIn("this.surface.setKeyTranslationTable", source)
        self.assertIn("this.noteMemory.containsKey", source)
        self.assertNotIn("now - this.lastPressedNoteTime > 500", source)
        self.assertIn("clip.clearStep (editNote)", source)
        self.assertIn("clip.getStep (notePosition).getState () == StepState.OFF", source)
        self.assertIn("SelectCommand invokes this synchronously", source)
        self.assertIn("this.applyPolyNoteInputMapping (this.surface.isSelectPressed ())", source)

    def test_fundamental_track_color_precedes_upstream_key_feedback(self):
        source = POLY_VIEW.read_text(encoding="utf-8")
        fundamental = source.index("this.engine.isScaleFundamental (mappedNote, this.scales.getScaleOffset ())")
        upstream_fallback = source.index("return super.getGridColor")
        self.assertLess(fundamental, upstream_fallback)
        self.assertIn("this.getPadColor (note, this.useDawColors ? track : null)", source)

    def test_poly_note_observer_routes_only_to_active_view(self):
        source = ASSEMBLY.read_text(encoding="utf-8")
        self.assertIn("tb.addNoteObserver ((trackIndex, note, velocity) ->", source)
        self.assertIn("this.surface.getViewManager ().getActive () == this", source)
        self.assertIn("this.keyManager.call (trackIndex, note, velocity)", source)

    def test_chords2_rejects_non_push_pad_notes_before_upstream_row_indexing(self):
        source = CHORDS2_VIEW.read_text(encoding="utf-8")
        guard = source.index("Push1PadGrid.indexForNote (note) < 0")
        delete = source.index("this.isButtonCombination (ButtonID.DELETE)")
        inherited = source.index("super.onGridNote (note, velocity)")
        self.assertLess(guard, delete)
        self.assertLess(guard, inherited)

    def test_each_sequencer_has_a_distinct_feature_engine(self):
        classic = CLASSIC_VIEW.read_text(encoding="utf-8")
        poly = POLY_VIEW.read_text(encoding="utf-8")
        self.assertIn("ClassicSequencerEngine engine", classic)
        self.assertIn("PolySequencerEngine engine", poly)
        self.assertIn("this.engine.onManualPageNavigation ()", classic)
        self.assertIn("this.engine.isScaleFundamental", poly)

    def test_engine_lifecycle_invalidates_stale_work(self):
        root = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/engine/sequencer"
        lifecycle = (root / "AbstractSequencerEngine.java").read_text(encoding="utf-8")
        contract = (root / "SequencerEngine.java").read_text(encoding="utf-8")
        self.assertIn("Math.incrementExact", lifecycle)
        self.assertIn("token.generation () == this.generation", lifecycle)
        self.assertIn("this.onDeactivated ();", lifecycle)
        self.assertIn("record ActivationToken", contract)

    def test_drum_view_input_and_pressed_key_state_are_active_view_scoped(self):
        assembly = Path("scripts/prepare_push1.py").read_text(encoding="utf-8")
        self.assertIn("this.surface.getViewManager ().getActive () != this", assembly)
        self.assertIn("this.keyManager.clearPressedKeys ();", assembly)
        self.assertIn("Drum loop gesture cancellation API", assembly)
        self.assertIn("AccentCommand cancels interrupted Drum loop gesture", assembly)
        write_source = assembly.index("drum_view.write_text(source)")
        self.assertLess(write_source, assembly.index("Drum Accent transition clears interrupted loop gesture"))
        self.assertLess(write_source, assembly.index("Drum page indicator handles absent playhead"))

    def test_poly_engine_bounds_checks_hardware_and_coordinates(self):
        root = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/engine/sequencer"
        engine = (root / "PolySequencerEngine.java").read_text(encoding="utf-8")
        self.assertIn("Push1PadGrid.indexForNote (note) >= 0", engine)
        self.assertIn("Push1PadGrid.isValidIndex (index)", engine)
        self.assertIn("x >= columns", engine)
        self.assertIn("y >= rows", engine)


if __name__ == "__main__":
    unittest.main()
