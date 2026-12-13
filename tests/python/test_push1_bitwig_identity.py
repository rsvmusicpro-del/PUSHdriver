"""Regression checks for the Bitwig extension's public controller identity."""

from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[2]


class Push1BitwigIdentityTests(unittest.TestCase):
    def test_controller_definition_does_not_register_duplicate_auto_discovery(self):
        script = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        match = re.search(
            r'definition\\.write_text\\("""(.*?)"""\\)',
            script,
            re.DOTALL,
        )
        self.assertIsNotNone(match, "generated Push 1 definition must be present")
        definition = match.group(1)

        # Bitwig's manual port selectors remain available through the declared
        # one-in/one-out contract; only automatic discovery is disabled.
        self.assertIn(
            'super (EXTENSION_ID_MK_I, "Push 1", "Ableton", 1, 1);',
            definition,
        )
        self.assertIn("public PushControllerDefinition ()", definition)
        self.assertNotIn("getMidiDiscoveryPairs", definition)
        self.assertNotIn("addDeviceDiscoveryPair", definition)
        self.assertNotIn("createWindowsDeviceDiscoveryPairs", definition)
        self.assertNotIn("createLinuxDeviceDiscoveryPairs", definition)
        self.assertIn("public UsbMatcher claimUSBDevice ()", definition)
        self.assertIn('(resources / "com.bitwig.extension.ExtensionDefinition").write_text(', script)
        self.assertEqual(
            script.count("Push1ControllerExtensionDefinition\\\\n"),
            1,
            "the assembly must register one PUSHdriver extension provider",
        )

    def test_default_definition_returns_no_auto_discovery_pairs(self):
        default_definition = (
            ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/controller/"
            "DefaultControllerDefinition.java"
        ).read_text(encoding="utf-8")
        method = re.search(
            r"public List<Pair<String \\[\\], String \\[\\]>> getMidiDiscoveryPairs "
            r"\\(final OperatingSystem os\\)\\s*\\{(.*?)\\n    \\}",
            default_definition,
            re.DOTALL,
        )
        self.assertIsNotNone(method, "upstream API adapter discovery contract must be present")
        self.assertIn("return new ArrayList<> ();", method.group(1))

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
