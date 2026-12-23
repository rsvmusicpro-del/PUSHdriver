from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
HELPER = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/controller/PushTrackScaleState.java"
ASSEMBLY = ROOT / "scripts/prepare_push1.py"
DRUM_PATCH = ROOT / "scripts/push1_drum_track_state.py"
DRUM_STATE_STORE = ROOT / "overrides/java/de/mossgrabers/framework/view/TrackStateStore.java"
RUNTIME_TEST = ROOT / "tests/java/VirtualPush1RuntimeTest.java"

class PushTrackScaleStateContractTests(unittest.TestCase):
    def test_state_is_keyed_by_global_track_position_and_bank(self):
        source = HELPER.read_text(encoding="utf-8")
        self.assertIn("Map<String, Map<Integer, State>>", source)
        self.assertIn("private String activeBank", source)
        self.assertIn("private Integer activePosition", source)
        self.assertIn("position < 0", source)

    def test_project_scale_is_shared_and_only_navigation_is_snapshotted(self):
        source = HELPER.read_text(encoding="utf-8")
        for member in (
            "getOctave", "getPianoOctave", "getDrumOffset", "getDrumDefaultOffset",
        ):
            self.assertIn(member, source)
        for setter in (
            "setOctave", "setPianoOctave", "setDrumDefaultOffset",
            "incDrumOffset", "decDrumOffset",
        ):
            self.assertIn(setter, source)

        # The scale/root/layout/chromatic fields belong to the shared project
        # Scales model and must never be copied into a per-track snapshot.
        for member in (
            "getScaleOffsetIndex", "getScaleLayout", "getScaleShift",
            "getSemitoneShift", "isChromatic", "setScaleOffsetByIndex",
            "setScaleLayout", "setPlayShift", "setChromatic",
        ):
            self.assertNotIn(member, source)
        self.assertNotIn("Scale scale;", source)
        self.assertNotIn("ScaleLayout layout;", source)

    def test_drum_views_use_shared_per_track_snapshot_store(self):
        source = DRUM_PATCH.read_text(encoding="utf-8")
        store = DRUM_STATE_STORE.read_text(encoding="utf-8")
        runtime = RUNTIME_TEST.read_text(encoding="utf-8")
        self.assertIn("Drum64 per-track state observer", source)
        self.assertEqual(source.count("private void scheduleTrackStateUpdate"), 2)
        self.assertEqual(source.count("this.surface.scheduleTask"), 2)
        self.assertIn("trackSelectionGeneration", source)
        self.assertIn("Push setup defers track-dependent view and mode restoration", source)
        self.assertIn("this.getSurface ().scheduleTask", source)
        self.assertIn("this.updateView ();", source)
        self.assertIn("this.updateMode ();", source)
        self.assertIn("selectTrackWithStaleSelection", runtime)
        self.assertIn("coalesce rapid A -> B -> C changes", runtime)
        self.assertIn("after that view has been deactivated", runtime)
        self.assertIn("if (isSelected && this.surface.getViewManager ().isActive (Views.DRUM64))", source)
        self.assertIn("this.updateTrackState ();", source)
        self.assertIn("getCurrentTrackBank ().getSelectedItem ()", source)
        self.assertIn("restoreTrackState (trackPosition)", source)
        self.assertIn("Drum64 active-track state restoration on activation", source)
        self.assertIn("Drum64 active-track state snapshot on deactivation", source)
        self.assertIn("activeTrackPosition", source)
        self.assertIn("Drum view per-track selected pad observer", source)
        self.assertIn("TrackStateStore<Drum64TrackState>", source)
        self.assertIn("TrackStateStore<Integer>", source)
        self.assertIn("trackStates.save", source)
        self.assertIn("trackStates.restore", source)
        self.assertIn("trackSelectedPads.save", source)
        self.assertIn("trackSelectedPads.restore", source)
        self.assertIn("public void save", store)
        self.assertIn("public T restore", store)
        self.assertIn("if (bankPositionDelta > 0)", source)
        self.assertIn("pads.scrollForwards ()", source)
        self.assertIn("pads.scrollBackwards ()", source)
        self.assertIn("currentBankPosition = pads.getItem (0).getPosition ()", source)
        self.assertIn("targetBankPosition = DRUM_START_KEY + this.drumOctave * BLOCK_SIZE", source)
        self.assertIn("new int [] { 1, 8, 24, 64, 128 }", source)
        self.assertIn("this.trackScaleState.restoreActiveTrack (this.scales)", source)
        self.assertIn("new int [] { 16, 50, 120, 250 }", source)
        self.assertIn("getSelectedItem ()", source)
        self.assertIn("Drum did not restore track A's selected pad", runtime)
        self.assertIn("Drum64 did not restore track 1 octave and selected pad", runtime)
        self.assertIn("Drum64 octave-down did not move the bank to the lowest supported block", runtime)
        self.assertIn("scrollPosition[0] == 4", runtime)

    def test_push_setup_routes_each_bank_selection_to_state_manager(self):
        source = ASSEMBLY.read_text(encoding="utf-8")

        self.assertIn("trackScaleState.onTrackSelected", source)
        self.assertIn("instrument", source)
        self.assertIn("effect", source)
        self.assertIn("getSelectedItem ().map (track -> track.getPosition ()).orElse (-1)", source)

if __name__ == "__main__":
    unittest.main()
