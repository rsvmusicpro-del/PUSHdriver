from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[2]


class ArrangerClipModeTests(unittest.TestCase):
    def setUp(self):
        self.assembly = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        self.display = (ROOT / "vendor/DrivenByMoss/src/main/java/de/mossgrabers/framework/controller/display/AbstractTextDisplay.java").read_text(encoding="utf-8")

    def test_shift_clip_is_a_push1_only_arranger_mode_toggle(self):
        self.assertIn('if (!this.surface.getConfiguration ().isPush2 () && this.surface.isShiftPressed ())', self.assembly)
        self.assertIn('final boolean enableArrangerEdit = !this.model.isArrangerEditMode ();', self.assembly)
        self.assertIn('this.model.setArrangerEditMode (enableArrangerEdit);', self.assembly)
        self.assertIn('this.model.getArrangerNoteClip (16, 128).doesExist ()', self.assembly)
        self.assertIn('!this.model.canSelectedTrackHoldNotes ()', self.assembly)

    def test_each_successful_toggle_announces_the_new_mode(self):
        self.assertIn('enableArrangerEdit ? "ARRANGER EDIT ON" : "LAUNCHER EDIT ON"', self.assembly)
        self.assertIn('this.surface.getDisplay ().notify', self.assembly)
        self.assertIn('this.surface.getViewManager ().getActive ().updateControlSurface ();', self.assembly)

    def test_notification_is_temporary(self):
        self.assertIn('NOTIFICATION_TIME   = 1000', self.display)
        self.assertIn('this.notificationTimeout = AbstractTextDisplay.NOTIFICATION_TIME;', self.display)

    def test_new_refuses_arranger_context_before_stopping_launcher_track(self):
        command = (ROOT / "overrides/java/de/mossgrabers/controller/ableton/push/command/trigger/PushNewCommand.java").read_text(encoding="utf-8")
        guard = command.index("if (this.model.isArrangerEditMode ())")
        cursor_track = command.index("final ITrack cursorTrack = this.model.getCursorTrack ()")
        stop_track = command.index("cursorTrack.stop ()")
        create_clip = command.index("this.model.createNoteClip")
        self.assertLess(guard, cursor_track)
        self.assertLess(guard, stop_track)
        self.assertLess(guard, create_clip)
        self.assertIn("Exit Arranger edit to create a Launcher clip", command)

    def test_normal_clip_button_behavior_and_push2_action_are_preserved(self):
        self.assertIn('if (this.surface.getConfiguration ().isPush2 ())\n                ((ClipMode) modeManager.get (Modes.CLIP)).togglePianoRoll ();', self.assembly)
        self.assertIn('else\n                modeManager.restore ();', self.assembly)
        self.assertIn('else\n            modeManager.setActive (Modes.CLIP);', self.assembly)

    def test_failed_activation_does_not_change_the_mode(self):
        self.assertIn('this.surface.getDisplay ().notify ("Select a MIDI note clip in the Arranger first");', self.assembly)
        self.assertIn('return;\n            }\n\n            this.model.setArrangerEditMode (enableArrangerEdit);', self.assembly)


    def test_model_blocks_launcher_record_and_clip_setup_in_arranger_mode(self):
        model = (ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/ModelImpl.java").read_text(encoding="utf-8")

        create = model[model.index("public void createNoteClip ("):model.index("public void recordNoteClip (")]
        create_guard = create.index("if (this.arrangerEditMode)")
        self.assertLess(create_guard, create.index("track.createClip ("))
        self.assertLess(create_guard, create.index("slot.select ()"))
        self.assertLess(create_guard, create.index("slot.launch ()"))
        self.assertLess(create_guard, create.index("setLauncherOverdub ("))

        record = model[model.index("public void recordNoteClip ("):model.index("public INoteClip getCursorClip ()")]
        record_guard = record.index("if (this.arrangerEditMode)")
        self.assertLess(record_guard, record.index("slot.isRecording ()"))
        self.assertLess(record_guard, record.index("slot.startRecording ()"))
        self.assertLess(record_guard, record.index("slot.launch ()"))

        ensure = model[model.index("public void ensureClip ()"):]
        self.assertLess(ensure.index("if (this.arrangerEditMode)"), ensure.index("this.getNoteClip (0, 0)"))


if __name__ == "__main__":
    unittest.main()
