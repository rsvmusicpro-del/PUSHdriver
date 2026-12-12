from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]
SOURCE = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
ASSEMBLY = ROOT / "scripts/prepare_push1.py"
KNOB_DISPATCH = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/command/continuous/KnobRowModeCommand.java"
FADER = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/command/continuous/FaderAbsoluteCommand.java"
DEVICE_PARAMETER = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/command/trigger/device/DeviceParamsKnobRowCommand.java"
TRACK_MODE = ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/mode/track/AbstractTrackMode.java"


class Push1MixEditMidiSemanticsTests(unittest.TestCase):
    def test_push_setup_uses_signed_twos_complement_relative_encoder(self):
        source = SOURCE.read_text(encoding="utf-8")
        assembly = ASSEMBLY.read_text(encoding="utf-8")
        self.assertIn("new TwosComplementValueChanger (1024, 10)", source)
        self.assertIn("new Push1RelativeValueChanger (1024, 10)", assembly)

    def test_every_relative_knob_event_is_dispatched_to_the_active_mode(self):
        source = KNOB_DISPATCH.read_text(encoding="utf-8")
        self.assertIn("m.onKnobValue (this.index, value)", source)
        self.assertNotIn("lastValue", source)
        self.assertNotIn("lastTimestamp", source)

    def test_track_mixer_encoder_touch_is_forwarded_to_host_parameter(self):
        source = TRACK_MODE.read_text(encoding="utf-8")
        self.assertIn("parameter.touchValue (isTouched)", source)
        self.assertIn("parameter.resetValue ()", source)

    def test_absolute_fader_path_sets_absolute_target_not_relative_delta(self):
        source = FADER.read_text(encoding="utf-8")
        self.assertIn("track.setVolume (value)", source)
        self.assertNotIn("calcKnobChange", source)

    def test_absolute_device_parameter_path_sets_target_and_tracks_motion(self):
        source = DEVICE_PARAMETER.read_text(encoding="utf-8")
        self.assertIn("getItem (this.index).setValue (value)", source)
        self.assertIn("this.moveStartTime = new Date ().getTime ()", source)
        self.assertIn("if (this.isKnobMoving)", source)


if __name__ == "__main__":
    unittest.main()
