"""Regression checks for the Bitwig extension's public controller identity."""

from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[2]


class Push1BitwigIdentityTests(unittest.TestCase):
    def test_controller_definition_uses_real_push_hardware_identity(self):
        script = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        match = re.search(
            r'definition\.write_text\("""(.*?)"""\)',
            script,
            re.DOTALL,
        )
        self.assertIsNotNone(match, "generated Push 1 definition must be present")
        definition = match.group(1)

        # Bitwig's metadata constructor order is UUID, hardware model,
        # hardware vendor, MIDI input count, MIDI output count.
        self.assertIn(
            'super (EXTENSION_ID_MK_I, "Push 1", "Ableton", 1, 1);',
            definition,
        )
        self.assertNotIn('"PUSHdriver", "PUSHdriver"', definition)
        self.assertIn('"MIDIIN (%sAbleton Push)", "MIDIOUT (%sAbleton Push)"', definition)
        self.assertIn("case MAC, MAC_ARM:", definition)
        self.assertIn('"Ableton Push Live Port"', definition)
        self.assertIn('createLinuxDeviceDiscoveryPairs ("Push", "Push")', definition)
        self.assertNotIn("case MAC:", definition)
        self.assertIn('createLinuxDeviceDiscoveryPairs ("Push", "Push")', definition)
        self.assertIn("public PushControllerDefinition ()", script)
        self.assertNotIn('"Ableton Push User Port"', definition)
        self.assertNotIn('createLinuxDeviceDiscoveryPairs ("Push", "Push", 1)', definition)

    def test_bitwig_displays_pushdriver_not_the_upstream_controller_name(self):
        definition = (
            ROOT / "overrides/java/de/mossgrabers/bitwig/controller/ableton/push/"
            "Push1ControllerExtensionDefinition.java"
        ).read_text(encoding="utf-8")
        self.assertIn('public String getName ()', definition)
        self.assertIn('return "PUSHdriver";', definition)
        self.assertIn('super (new PushControllerDefinition ());', definition)

    def test_runtime_log_states_the_selected_live_port(self):
        extension = (
            ROOT / "overrides/java/io/pushdriver/bitwig/Push1ControllerExtension.java"
        ).read_text(encoding="utf-8")
        self.assertIn("Ableton Push Live Port", extension)
        self.assertIn("User Port is not used", extension)

    def test_extension_keeps_its_own_stable_uuid_and_spi_registration(self):
        script = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        uuid_match = re.search(
            r'EXTENSION_ID_MK_I = UUID\.fromString \("([0-9A-F-]+)"\)',
            script,
        )
        self.assertIsNotNone(uuid_match)
        self.assertEqual(uuid_match.group(1), "DB830BE9-77B3-46F5-8F97-744901A94B56")
        self.assertNotEqual(
            uuid_match.group(1),
            "DBED9610-C474-11E6-9598-0800200C9A66",
            "PUSHdriver must not reuse DrivenByMoss' extension UUID",
        )
        self.assertIn(
            '(resources / "com.bitwig.extension.ExtensionDefinition").write_text(',
            script,
        )
        self.assertIn(
            "de.mossgrabers.bitwig.controller.ableton.push.Push1ControllerExtensionDefinition",
            script,
        )


if __name__ == "__main__":
    unittest.main()
