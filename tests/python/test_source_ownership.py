import importlib.util
from pathlib import Path
import tempfile
import unittest

SCRIPT = Path(__file__).resolve().parents[2] / "scripts/check_source_ownership.py"
SPEC = importlib.util.spec_from_file_location("check_source_ownership", SCRIPT)
MODULE = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(MODULE)


class SourceOwnershipTests(unittest.TestCase):
    def test_unreviewed_override_is_rejected(self):
        errors = MODULE.validate_override_inventory({"de/example/NewMode.java"})
        self.assertTrue(any("Unreviewed project override" in e for e in errors))

    def test_raindrops_push1_view_override_is_reviewed(self):
        path = "de/mossgrabers/controller/ableton/push/view/RaindropsView.java"
        self.assertEqual(MODULE.validate_override_inventory(MODULE.OVERRIDE_ALLOWLIST), [])
        self.assertIn(path, MODULE.OVERRIDE_ALLOWLIST)

    def test_mode_override_is_rejected(self):
        path = "de/example/mode/device/DeviceParamsMode.java"
        errors = MODULE.validate_override_inventory(MODULE.OVERRIDE_ALLOWLIST | {path})
        self.assertTrue(any("Project-owned mode implementation" in e for e in errors))

    def test_device_browser_override_is_rejected(self):
        path = "de/example/DeviceBrowserMode.java"
        errors = MODULE.validate_override_inventory(MODULE.OVERRIDE_ALLOWLIST | {path})
        self.assertTrue(any("Project-owned Device/Browser" in e for e in errors))

    def test_duplicate_fqcn_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            first = Path(directory) / "First.java"
            second = Path(directory) / "Second.java"
            first.write_text("package example;\npublic class Collision {}\n", encoding="utf-8")
            second.write_text("package example;\npublic class Collision {}\n", encoding="utf-8")
            errors = MODULE.validate_unique_types([first, second])
        self.assertTrue(any("Duplicate Java type example.Collision" in e for e in errors))

    def test_push1_display_name_fitting_targets_are_reviewed(self):
        expected = {
            "de/mossgrabers/controller/ableton/push/mode/NoteMode.java",
            "de/mossgrabers/controller/ableton/push/mode/track/AbstractTrackMode.java",
            "de/mossgrabers/framework/view/ColorView.java",
        }
        self.assertTrue(expected.issubset(MODULE.PATCH_TARGET_ALLOWLIST))

    def test_push1_ribbon_row_mapping_patch_is_reviewed(self):
        path = "de/mossgrabers/controller/ableton/push/mode/RibbonMode.java"
        self.assertIn(path, MODULE.PATCH_TARGET_ALLOWLIST)

    def test_accent_velocity_mode_patch_is_reviewed(self):
        path = "de/mossgrabers/controller/ableton/push/mode/AccentMode.java"
        self.assertIn(path, MODULE.PATCH_TARGET_ALLOWLIST)

    def test_quantize_mode_patch_is_reviewed(self):
        path = "de/mossgrabers/controller/ableton/push/mode/QuantizeMode.java"
        self.assertIn(path, MODULE.PATCH_TARGET_ALLOWLIST)

    def test_drum_lane_input_bounds_patch_is_reviewed(self):
        path = "de/mossgrabers/framework/view/sequencer/AbstractDrumLaneView.java"
        self.assertIn(path, MODULE.PATCH_TARGET_ALLOWLIST)

    def test_new_patch_target_is_detected(self):
        source = 'device_mode = root / "src/main/java/example/mode/DeviceMode.java"\nreplace_once(device_mode, "a", "b", "test")\n'
        self.assertEqual(MODULE.patch_targets(source), {"example/mode/DeviceMode.java"})

    def test_reassigned_patch_variable_tracks_both_targets(self):
        source = (
            'target = root / "src/main/java/example/First.java"\n'
            'replace_once(target, "a", "b", "first")\n'
            'target = root / "src/main/java/example/Second.java"\n'
            'replace_once(target, "c", "d", "second")\n'
        )
        self.assertEqual(
            MODULE.patch_targets(source),
            {"example/First.java", "example/Second.java"},
        )

    def test_direct_source_writes_are_inventoried(self):
        source = (
            'definition = root / "src/main/java/example/Definition.java"\n'
            'definition.write_text("source")\n'
            'obsolete = root / "src/main/java/example/Obsolete.java").unlink()\n'
        )
        self.assertEqual(
            MODULE.patch_targets(source),
            {"example/Definition.java", "example/Obsolete.java"},
        )

    def test_upstream_push_command_mode_and_view_sources_must_survive_assembly(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            upstream = root / "upstream"
            assembled = root / "assembled"
            package = "de/mossgrabers/controller/ableton/push"
            for area in MODULE.CONTROLLER_SOURCE_AREAS:
                (upstream / "src/main/java" / package / area).mkdir(parents=True)
                (assembled / package / area).mkdir(parents=True)
                (upstream / "src/main/java" / package / area / "Retained.java").write_text(
                    "package example; public class Retained {}\\n", encoding="utf-8"
                )
                (assembled / package / area / "Retained.java").write_text(
                    "package example; public class Retained {}\\n", encoding="utf-8"
                )
            self.assertEqual(MODULE.validate_upstream_controller_inventory(upstream, assembled), [])

    def test_missing_upstream_command_is_reported(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            upstream = root / "upstream"
            assembled = root / "assembled"
            package = "de/mossgrabers/controller/ableton/push"
            for area in MODULE.CONTROLLER_SOURCE_AREAS:
                (upstream / "src/main/java" / package / area).mkdir(parents=True)
                (assembled / package / area).mkdir(parents=True)
            (upstream / "src/main/java" / package / "command" / "ExistingCommand.java").write_text(
                "package example; public class ExistingCommand {}\\n", encoding="utf-8"
            )
            errors = MODULE.validate_upstream_controller_inventory(upstream, assembled)
            self.assertTrue(any("Upstream Push command source omitted" in error for error in errors))

    def test_documented_drum_view_replacements_are_explicit_exceptions(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            upstream = root / "upstream"
            assembled = root / "assembled"
            package = "de/mossgrabers/controller/ableton/push"
            for area in MODULE.CONTROLLER_SOURCE_AREAS:
                (upstream / "src/main/java" / package / area).mkdir(parents=True)
                (assembled / package / area).mkdir(parents=True)
            for name in ("Drum4View.java", "Drum8View.java"):
                (upstream / "src/main/java" / package / "view" / name).write_text(
                    "package example; public class ReplacedDrumView {}\\n", encoding="utf-8"
                )
            self.assertEqual(MODULE.validate_upstream_controller_inventory(upstream, assembled), [])

    def test_method_inventory_ignores_comments_and_literals(self):
        source = '''
            // public void fakeLine() {}
            /* protected void fakeBlock() {} */
            class Example {
                private String example = "public void fakeString() {}";
                private String text = """
                    public void fakeTextBlock() {}
                    """;
                public void realMethod() {}
                protected void anotherRealMethod() {}
            }
        '''
        self.assertEqual(
            MODULE.method_inventory(source),
            ["anotherRealMethod", "realMethod"],
        )

    def test_upstream_method_surface_drift_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            upstream = root / "upstream"
            assembled = root / "assembled"
            package = "de/mossgrabers/controller/ableton/push"
            source = upstream / "src/main/java" / package / "command" / "ExistingCommand.java"
            target = assembled / package / "command" / "ExistingCommand.java"
            source.parent.mkdir(parents=True)
            target.parent.mkdir(parents=True)
            source.write_text(
                "package example; public class ExistingCommand { public void run() {} }\\n",
                encoding="utf-8",
            )
            target.write_text(
                "package example; public class ExistingCommand { public void run() {} public void shadow() {} }\\n",
                encoding="utf-8",
            )
            errors = MODULE.validate_upstream_controller_method_inventory(upstream, assembled)
        self.assertTrue(any("Unreviewed upstream Push method-surface drift" in error for error in errors))

    def test_allowlisted_upstream_patches_may_change_method_surface(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            upstream = root / "upstream"
            assembled = root / "assembled"
            package = "de/mossgrabers/controller/ableton/push"
            source = upstream / "src/main/java" / package / "mode" / "NoteMode.java"
            target = assembled / package / "mode" / "NoteMode.java"
            source.parent.mkdir(parents=True)
            target.parent.mkdir(parents=True)
            source.write_text(
                "package example; public class NoteMode { public void run() {} }\\n",
                encoding="utf-8",
            )
            target.write_text(
                "package example; public class NoteMode { public void run() {} public void pushAdaptation() {} }\\n",
                encoding="utf-8",
            )
            self.assertEqual(
                MODULE.validate_upstream_controller_method_inventory(upstream, assembled),
                [],
            )

    def test_poly_note_observer_is_routed_only_to_active_view(self):
        source = """
            tb.addNoteObserver ((trackIndex, note, velocity) -> {
                if (this.surface.getViewManager ().getActive () == this)
                    this.keyManager.call (trackIndex, note, velocity);
            });
        """
        self.assertEqual(MODULE.validate_poly_note_observer_routing(source), [])

    def test_poly_note_observer_without_active_view_guard_is_rejected(self):
        source = "tb.addNoteObserver (this.keyManager::call);"
        errors = MODULE.validate_poly_note_observer_routing(source)
        self.assertTrue(any("currently active view" in error for error in errors))

    def test_duplicate_poly_note_observers_are_rejected(self):
        source = """
            tb.addNoteObserver ((trackIndex, note, velocity) -> {
                if (this.surface.getViewManager ().getActive () == this)
                    this.keyManager.call (trackIndex, note, velocity);
            });
            tb.addNoteObserver (this.keyManager::call);
        """
        errors = MODULE.validate_poly_note_observer_routing(source)
        self.assertTrue(any("exactly one persistent note observer" in error for error in errors))

    def test_device_chains_selection_rejects_negative_indices(self):
        source = "if (index < 0 || index >= slotChains.length)"
        self.assertEqual(MODULE.validate_device_chains_guard(source + " return index >= 0 && index < slotChains.length ? existsColor : offColor;"), [])

    def test_device_chains_unrelated_buttons_stay_unlit(self):
        source = "if (index < 0 || index >= slotChains.length)"
        errors = MODULE.validate_device_chains_guard(source + " return index < slotChains.length ? existsColor : offColor;")
        self.assertTrue(any("LED guard missing" in error for error in errors))

    def test_project_device_navigation_helpers_are_forbidden(self):
        source = "browser_mode.navigateFilterColumn(false)"
        self.assertTrue(MODULE.validate_forbidden_navigation(source))

    def test_native_upstream_navigation_is_allowed(self):
        source = "activeMode.selectPreviousItemPage()"
        self.assertEqual(MODULE.validate_forbidden_navigation(source), [])


    def test_duplicate_settings_identifier_is_detected(self):
        source = 'settings.getEnumSetting("Mode", CATEGORY_RIBBON, options, "X")\nsettings.getRangeSetting("Mode", CATEGORY_RIBBON, 0, 10, 1, "", 2)\n'
        self.assertEqual(MODULE.duplicate_setting_ids(source), ["CATEGORY_RIBBON::Mode"])

    def test_duplicate_push_button_midi_id_is_detected(self):
        source = "static final int PUSH_BUTTON_A = 0x10;\nstatic final int PUSH_BUTTON_B = 16;\n"
        self.assertEqual(MODULE.duplicate_button_ids(source), ["PUSH_BUTTON_A, PUSH_BUTTON_B"])


    def test_new_device_mode_method_is_rejected(self):
        upstream = "public void selectPreviousItemPage() {}\n"
        project = upstream + "public void navigateFilterColumn(boolean forward) {}\n"
        self.assertTrue(MODULE.validate_mode_method_inventory(project, upstream, "DeviceBrowserMode.java"))

    def test_unchanged_device_mode_method_inventory_is_allowed(self):
        source = "public void selectPreviousItemPage() {}\nprivate boolean hasNextItemPage() { return false; }\n"
        self.assertEqual(MODULE.validate_mode_method_inventory(source, source, "DeviceParamsMode.java"), [])


    def test_in_out_direction_contract_accepts_physical_mapping(self):
        errors = MODULE.validate_in_out_contract(
            'this.addButton (ButtonID.PAGE_LEFT, "In" this.addButton (ButtonID.PAGE_RIGHT, "Out"',
            "deviceParamsMode.selectNextItem () deviceParamsMode.selectNextItemPage () activeMode.selectNextItemPage ()",
            "deviceParamsMode.selectPreviousItem () deviceParamsMode.selectPreviousItemPage () activeMode.selectPreviousItemPage ()",
            "PUSH_BUTTON_DEVICE_LEFT = 62; PUSH_BUTTON_DEVICE_RIGHT = 63;",
            "public static final int IN = 62; public static final int OUT = 63;",
            "In (CC 62) selects the next device; Out (CC 63) selects the previous device",
            'requireAction ("device.selectNextItem", "In (CC 62)"); requireAction ("device.selectPreviousItem", "Out (CC 63)"); parameterBank.selectNextPage parameterBank.selectPreviousPage selectedColumnIndex () == inOutColumnBefore + 1 selectedColumnIndex () == inOutColumnBefore contentTypeIndex () == inOutContentBefore',
        )
        self.assertEqual(errors, [])

    def test_in_out_direction_contract_rejects_swapped_labels(self):
        errors = MODULE.validate_in_out_contract(
            'this.addButton (ButtonID.PAGE_LEFT, "Out"',
            "deviceParamsMode.selectPreviousItem ()",
            "deviceParamsMode.selectNextItem ()",
            "PUSH_BUTTON_DEVICE_LEFT = 62; PUSH_BUTTON_DEVICE_RIGHT = 63;",
            "public static final int IN = 62; public static final int OUT = 63;",
            "In (CC 62) selects the next device; Out (CC 63) selects the previous device",
            "",
        )
        self.assertTrue(errors)


    def test_override_must_preserve_upstream_public_and_protected_methods(self):
        upstream = """
            public class Adapter {
                public void retained() {}
                protected int newlyAdded(int value) { return value; }
                private void upstreamHelper() {}
            }
        """
        project = """
            public class Adapter {
                public void retained() {}
                public void projectFeature() {}
            }
        """
        errors = MODULE.validate_override_api_surface(
            project, upstream, "de/mossgrabers/example/Adapter.java"
        )
        self.assertEqual(len(errors), 1)
        self.assertIn("newlyAdded", errors[0])
        self.assertNotIn("upstreamHelper", errors[0])

    def test_override_api_guard_checks_implicit_public_interface_methods(self):
        upstream = """
            public interface Model {
                void retained();
                String upstreamContract(int index);
            }
        """
        project = """
            public interface Model {
                void retained();
                void arrangerExtension();
            }
        """
        errors = MODULE.validate_override_api_surface(
            project, upstream, "de/mossgrabers/framework/daw/IModel.java"
        )
        self.assertEqual(len(errors), 1)
        self.assertIn("upstreamContract", errors[0])

    def test_override_api_guard_allows_project_additions(self):
        upstream = "public class Adapter { public void retained() {} }"
        project = "public class Adapter { public void retained() {} public void added() {} }"
        self.assertEqual(
            MODULE.validate_override_api_surface(project, upstream, "Adapter.java"),
            [],
        )

    def test_project_overrides_are_applied_after_upstream_source_selection(self):
        """The PUSHdriver layer must win when it intentionally replaces an upstream FQCN."""
        assembly = (SCRIPT.parents[1] / "scripts" / "prepare_push1.py").read_text(encoding="utf-8")
        upstream_selection = assembly.index('copy_tree("src/main/java/de/mossgrabers/controller/ableton/push"')
        project_overrides = assembly.index('shutil.copytree(root / "overrides/java", root / "src/main/java", dirs_exist_ok=True)')
        self.assertLess(upstream_selection, project_overrides)


if __name__ == "__main__":
    unittest.main()
