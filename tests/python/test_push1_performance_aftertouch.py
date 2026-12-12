from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
ASSEMBLY = ROOT / "scripts/prepare_push1.py"
UPSTREAM_SETUP = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
AFTERTOUCH = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/command/aftertouch/AftertouchViewCommand.java"


class Push1PerformanceAftertouchTests(unittest.TestCase):
    def test_push_pad_input_subscribes_to_polyphonic_key_pressure(self):
        source = ASSEMBLY.read_text(encoding="utf-8")
        self.assertIn('"A0????" /* Polyphonic aftertouch */', source)
        self.assertIn('"80????" /* Note off */', source)
        self.assertIn('"90????" /* Note on */', source)
        self.assertIn('"B040??" /* Sustain pedal */', source)

    def test_every_live_note_playing_view_receives_aftertouch_command(self):
        assembly = ASSEMBLY.read_text(encoding="utf-8")
        start = assembly.index("Push 1 aftertouch registration for all live note-playing views")
        patch = assembly[start - 1100:start]
        for view in (
            "Views.PLAY", "Views.CHORDS", "Views.CHORDS_2", "Views.PIANO",
            "Views.DRUM", "Views.DRUM4", "Views.DRUM8", "Views.DRUM64",
        ):
            with self.subTest(view=view):
                self.assertIn(view, patch)
        self.assertIn("final Views [] views", patch)
        self.assertIn("view.registerAftertouchCommand", UPSTREAM_SETUP.read_text(encoding="utf-8"))
        self.assertNotIn("Views.SEQUENCER", patch)
        self.assertNotIn("Views.POLY_SEQUENCER", patch)
        self.assertNotIn("Views.RAINDROPS", patch)
        self.assertNotIn("Views.SESSION", patch)

    def test_pressure_conversion_preserves_per_pad_note_mapping(self):
        source = AFTERTOUCH.read_text(encoding="utf-8")
        self.assertIn("this.view.getKeyManager ().getMidiNoteFromGrid (note)", source)
        self.assertIn("if (n == -1)", source)
        self.assertIn("MidiConstants.CMD_POLY_AFTERTOUCH, n, value", source)
        self.assertIn("MidiConstants.CMD_CHANNEL_AFTERTOUCH, value, 0", source)
        self.assertIn("MidiConstants.CMD_CC, convertAftertouch, value", source)

    def test_channel_aftertouch_fallback_only_targets_pressed_pads_for_poly_mode(self):
        source = AFTERTOUCH.read_text(encoding="utf-8")
        self.assertIn("for (final Integer key: this.view.getKeyManager ().getPressedKeys ())", source)
        self.assertIn("this.onPolyAftertouch (key.intValue (), value)", source)


if __name__ == "__main__":
    unittest.main()
