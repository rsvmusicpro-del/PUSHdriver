from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
POLY_VIEW = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/view/PolySequencerView.java"
POLY_OVERRIDE = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/PolySequencerView.java"
CLASSIC_VIEW = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/SequencerView.java"
CHORDS2_VIEW = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/Chords2View.java"
ASSEMBLY = ROOT / "scripts/prepare_push1.py"


class SequencerIsolationContractTests(unittest.TestCase):
    def test_classic_and_poly_keep_distinct_upstream_bases(self):
        classic = CLASSIC_VIEW.read_text(encoding="utf-8")
        poly = POLY_VIEW.read_text(encoding="utf-8")
        self.assertIn("extends AbstractNoteSequencerView", classic)
        self.assertIn("extends AbstractPolySequencerView", poly)

    def test_poly_uses_reviewed_hybrid_overlay_without_modifying_vendor(self):
        source = POLY_VIEW.read_text(encoding="utf-8")
        override = POLY_OVERRIDE.read_text(encoding="utf-8")
        self.assertTrue(POLY_OVERRIDE.exists())
        self.assertIn("extends AbstractPolySequencerView", source)
        self.assertIn("onGridNoteLongPress", source)
        self.assertIn("handleSequencerAreaButtonCombinations", source)
        self.assertIn("selectedPitches", override)
        self.assertIn("setSelectModifierPressed", override)
        setup = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java").read_text(encoding="utf-8")
        self.assertIn("polySequencerView.setSelectModifierPressed (true)", setup)
        self.assertIn("polySequencerView.setSelectModifierPressed (false)", setup)
        self.assertIn("this.surface.isSelectPressed ()", override)
        self.assertIn("this.inspectionStep", override)
        self.assertIn("this.getClip ().clearStep (position)", override)
        self.assertIn("clip.toggleStep (position, noteVelocity)", override)
        self.assertIn("this.copyStep", override)
        self.assertNotIn("applyPolyNoteInputMapping", override)
        self.assertNotIn("PolySequencerEngine", override)

    def test_poly_hybrid_keeps_additive_insert_and_individual_note_removal(self):
        source = POLY_OVERRIDE.read_text(encoding="utf-8")
        self.assertIn("if (clip.getStep (position).getState () == StepState.OFF)", source)
        self.assertIn("this.selectedPitches.remove (Integer.valueOf (mappedNote))", source)
        self.assertIn("this.inspectionStep = this.numColumns * (this.numRows - 1 - y) + x", source)

    def test_poly_hybrid_preserves_upstream_shift_repeat_and_length_workflow(self):
        source = POLY_OVERRIDE.read_text(encoding="utf-8")
        self.assertIn("this.handleSequencerAreaRepeatOperator", source)
        self.assertIn("super.handleSequencerAreaButtonCombinations (clip, channel, step)", source)
        self.assertIn("this.noteMemory.put", source)

    def test_poly_note_observer_keeps_upstream_registration(self):
        upstream = (ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/view/sequencer/AbstractPolySequencerView.java").read_text(encoding="utf-8")
        assembly = ASSEMBLY.read_text(encoding="utf-8")
        self.assertIn("tb.addNoteObserver (this.keyManager::call);", upstream)
        self.assertNotIn("Poly sequencer active-view note observer routing", assembly)
        self.assertNotIn("AbstractPolySequencerView.java", assembly)

    def test_poly_does_not_intercept_raw_pad_midi(self):
        setup = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java").read_text(encoding="utf-8")
        self.assertNotIn("onRawMidiPadNote", setup)
        self.assertNotIn("input.setMidiCallback", setup)

    def test_chords2_rejects_non_push_pad_notes_before_upstream_row_indexing(self):
        source = CHORDS2_VIEW.read_text(encoding="utf-8")
        guard = source.index("Push1PadGrid.indexForNote (note) < 0")
        delete = source.index("this.isButtonCombination (ButtonID.DELETE)")
        inherited = source.index("super.onGridNote (note, velocity)")
        self.assertLess(guard, delete)
        self.assertLess(guard, inherited)

    def test_classic_sequencer_keeps_its_feature_engine_without_replacing_poly_upstream(self):
        classic = CLASSIC_VIEW.read_text(encoding="utf-8")
        poly = POLY_VIEW.read_text(encoding="utf-8")
        self.assertIn("ClassicSequencerEngine engine", classic)
        self.assertIn("this.engine.onManualPageNavigation ()", classic)
        self.assertNotIn("PolySequencerEngine", poly)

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



if __name__ == "__main__":
    unittest.main()
