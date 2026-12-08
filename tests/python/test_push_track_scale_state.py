from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
HELPER = ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/controller/PushTrackScaleState.java"
ASSEMBLY = ROOT / "scripts/prepare_push1.py"


class PushTrackScaleStateContractTests(unittest.TestCase):
    def test_state_is_keyed_by_global_track_position_and_bank(self):
        source = HELPER.read_text(encoding="utf-8")
        self.assertIn("Map<String, Map<Integer, State>>", source)
        self.assertIn("private String activeBank", source)
        self.assertIn("private Integer activePosition", source)
        self.assertIn("position < 0", source)

    def test_note_grid_offsets_and_layout_are_snapshotted(self):
        source = HELPER.read_text(encoding="utf-8")
        for member in (
            "getScaleOffsetIndex", "getScaleLayout", "getOctave",
            "getPianoOctave", "getDrumOffset", "getScaleShift",
            "getSemitoneShift", "isChromatic",
        ):
            self.assertIn(member, source)
        for setter in (
            "setScaleOffsetByIndex", "setScaleLayout", "setOctave",
            "setPianoOctave", "setPlayShift",
        ):
            self.assertIn(setter, source)

    def test_drum_views_snapshot_and_restore_track_local_state(self):
        source = ASSEMBLY.read_text(encoding="utf-8")
        self.assertIn("Drum64 per-track state observer", source)
        self.assertIn("Drum view per-track selected pad observer", source)
        self.assertIn("new Drum64TrackState (this.drumOctave, this.selectedPad)", source)
        self.assertIn("trackSelectedPads.put", source)
        self.assertIn("if (!isSelected)", source)
        self.assertIn("if (bankPositionDelta > 0)", source)
        self.assertIn("pads.scrollForwards ()", source)
        self.assertIn("pads.scrollBackwards ()", source)
        self.assertIn("currentBankPosition = pads.getItem (0).getPosition ()", source)
        self.assertIn("targetBankPosition = nextOctave * BLOCK_SIZE", source)
        self.assertNotIn("Math.abs (octaveDelta) * BLOCK_SIZE", source)
        self.assertIn("getSelectedItem ()", source)

    def test_push_setup_routes_each_bank_selection_to_state_manager(self):
        source = ASSEMBLY.read_text(encoding="utf-8")
        self.assertIn(r'onTrackSelected (\"instrument\"', source)
        self.assertIn(r'onTrackSelected (\"effect\"', source)
        self.assertIn("getSelectedItem ().map (track -> track.getPosition ()).orElse (-1)", source)


if __name__ == "__main__":
    unittest.main()
