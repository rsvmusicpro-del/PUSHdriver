from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class Push1MidiApi17BoundaryTests(unittest.TestCase):
    def test_push1_build_removes_unused_expressive_midi_api_from_generated_framework(self):
        assembly = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        for signature in (
            "void configureMPE (int zone, int numberOfChannels)",
            "void sendMPEPitchbendRange (int zone, int range)",
            "void enableMPE (boolean enable)",
            "void setMPEPitchBendSensitivity (int pitchBendRange)",
            "public void enableMPE (final boolean enable)",
            "public void setMPEPitchBendSensitivity (final int pitchBendRange)",
            "protected boolean     isMPEEnabled",
            "protected int         mpePitchBendSensitivity",
            "protected static final int DATA_ENTRY_MPE",
        ):
            self.assertIn(signature, assembly)
        package_check = (ROOT / "scripts/test_push1_extension.py").read_text(encoding="utf-8")
        self.assertIn("forbidden_symbols", package_check)
        self.assertIn("setUseExpressiveMidi", package_check)
        message = (ROOT / "overrides/java/de/mossgrabers/framework/daw/midi/Push1MidiMessage.java").read_text(encoding="utf-8")
        self.assertNotIn("MPE", message)
        docs = (ROOT / "docs/MIDI-QUALITY-AND-ROADMAP.md").read_text(encoding="utf-8")
        self.assertNotIn("MPE", docs)

    def test_push1_pressure_is_standard_midi_polyphonic_key_pressure(self):
        assembly = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        aftertouch = (ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/command/aftertouch/AftertouchViewCommand.java").read_text(encoding="utf-8")
        self.assertIn('"A0????" /* Polyphonic aftertouch */', assembly)
        self.assertIn("MidiConstants.CMD_POLY_AFTERTOUCH", aftertouch)
        self.assertNotIn("MPE", aftertouch)

    def test_build_uses_exact_java_17_release_and_bitwig_api_17(self):
        pom = (ROOT / "pom.xml").read_text(encoding="utf-8")
        self.assertIn("<artifactId>extension-api</artifactId>\n\t\t\t<version>17</version>", pom)
        self.assertIn("<release>17</release>", pom)
        self.assertNotIn("<source>17</source>", pom)
        self.assertNotIn("<target>17</target>", pom)


if __name__ == "__main__":
    unittest.main()
