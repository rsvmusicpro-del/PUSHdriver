from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class NoArrangerNoteEditModeTests(unittest.TestCase):
    def test_arranger_note_editing_is_absent_from_production_assembly(self):
        assembly = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        new_command = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/command/trigger/PushNewCommand.java").read_text(encoding="utf-8")
        runtime = (ROOT / "tests/java/VirtualPush1RuntimeTest.java").read_text(encoding="utf-8")
        chords2 = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/view/Chords2View.java").read_text(encoding="utf-8")

        for source in (assembly, new_command, runtime, chords2):
            for symbol in (
                "createArrangerCursorClip",
                "getArrangerNoteClip",
                "isArrangerEditMode",
                "setArrangerEditMode",
                "PUSHdriverArrangerIdentity",
                "ARRANGER EDIT ON",
                "Shift+CLIP",
            ):
                self.assertNotIn(symbol, source)

        self.assertFalse((ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/ModelImpl.java").exists())
        self.assertFalse((ROOT / "overrides/java/de/mossgrabers/framework/daw/IModel.java").exists())
        self.assertFalse((ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/CursorClipImpl.java").exists())
        self.assertFalse((ROOT / "tests/python/test_arranger_clip_mode.py").exists())

    def test_arrangement_automation_is_preserved_as_a_separate_function(self):
        runtime = (ROOT / "tests/java/VirtualPush1RuntimeTest.java").read_text(encoding="utf-8")
        manual = (ROOT / "docs/PUSHdriver-USER-MANUAL.md").read_text(encoding="utf-8")

        self.assertIn("writingArrangerAutomation", runtime)
        self.assertIn("toggleWriteArrangerAutomation", runtime)
        self.assertIn("Automation** bascule l’écriture d’automation de l’Arrangement", manual)
        self.assertIn("Shift + Automation", manual)

    def test_launcher_note_editing_and_clip_mode_remain_in_the_project(self):
        manual = (ROOT / "docs/PUSHdriver-USER-MANUAL.md").read_text(encoding="utf-8")
        runtime = (ROOT / "tests/java/VirtualPush1RuntimeTest.java").read_text(encoding="utf-8")

        self.assertIn("### Mode Clip", manual)
        self.assertIn("Views.SEQUENCER", runtime)


if __name__ == "__main__":
    unittest.main()
