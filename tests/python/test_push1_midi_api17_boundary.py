from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class Push1MidiApi17BoundaryTests(unittest.TestCase):
    def test_push1_setup_does_not_enable_mpe_or_configure_mpe_zones(self):
        setup = (ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java").read_text(encoding="utf-8")
        self.assertNotIn("enableMPE (true)", setup)
        self.assertNotIn("configureMPE (", setup)
        self.assertNotIn("sendMPEPitchbendRange (", setup)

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
