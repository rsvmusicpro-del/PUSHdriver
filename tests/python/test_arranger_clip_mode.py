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


    def test_arranger_cursor_clip_respects_note_track_and_clip_availability(self):
        cursor = (ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/CursorClipImpl.java").read_text(encoding="utf-8")
        guard = cursor.index("private boolean canEditNoteData ()")
        self.assertIn("this.canReadNoteData () && !this.editGestureInvalidated", cursor[guard:guard + 180])
        read_guard = cursor.index("private boolean canReadNoteData ()")
        self.assertIn("this.getClip ().exists ().get ()", cursor[read_guard:read_guard + 500])
        self.assertIn("this.hasCurrentClipIdentity ()", cursor[read_guard:read_guard + 500])
        self.assertIn("this.getClip ().getTrack ().canHoldNoteData ().get ()", cursor[read_guard:read_guard + 500])
        for method in ("toggleStep", "setStep (final NotePosition notePosition, final int velocity",
                       "clearStep", "clearAll", "clearRow", "moveStepY", "transpose", "duplicate", "duplicateContent", "quantize"):
            start = cursor.index("public void " + method)
            self.assertIn("canEditNoteData", cursor[start:start + 420])
        for method in ("updateStepMuteState", "updateStepDuration", "updateStepVelocity",
                       "updateStepVelocitySpread", "updateStepReleaseVelocity", "updateStepPressure",
                       "updateStepTimbre", "updateStepPan", "updateStepTranspose", "updateStepGain",
                       "updateStepIsChanceEnabled", "updateStepChance", "updateStepIsOccurrenceEnabled", "updateStepIsRecurrenceEnabled", "updateStepRecurrenceLength", "updateStepRecurrenceMask",
                       "updateStepIsRepeatEnabled", "updateStepRepeatCount", "updateStepRepeatCurve", "updateStepRepeatVelocityCurve",
                       "updateStepRepeatVelocityEnd", "setStepPrevNextOccurrence", "setStepOccurrence"):
            start = cursor.index("public void " + method)
            self.assertIn("if (!this.canEditNoteData ())", cursor[start:start + 180])
        send = cursor[cursor.index("private void sendClipData"):cursor.index("private void handleStepData")]
        self.assertIn("!this.canEditNoteData ()", send)
        self.assertLess(send.index("generation != this.editGeneration"), send.index("getNoteStep"))
        delayed = cursor[cursor.index("private void delayedUpdate"):cursor.index("private void sendClipData")]
        self.assertIn("this.editSteps.clear ()", delayed)
        self.assertIn("generation != this.editGeneration", delayed)
        self.assertLess(delayed.index("if (!this.canEditNoteData () || generation != this.editGeneration)"), delayed.index("this.sendClipData"))
        start_edit = cursor[cursor.index("public void startEdit"):cursor.index("public void stopEdit")]
        self.assertLess(start_edit.index("this.stopEdit ()"), start_edit.index("if (!this.canEditNoteData ())"))

    def test_mode_switch_finishes_or_cancels_pending_arranger_gestures(self):
        model = (ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/ModelImpl.java").read_text(encoding="utf-8")
        setter = model[model.index("public void setArrangerEditMode"):model.index("public void createNoteClip")]
        self.assertIn("this.cursorClips.values ()", setter)
        self.assertIn("this.arrangerCursorClips.values ()", setter)
        self.assertEqual(2, setter.count("clip.stopEdit ()"))
        self.assertLess(setter.index("clip.stopEdit ()"), setter.index("this.arrangerEditMode = enable"))
        self.assertIn("if (this.arrangerEditMode == enable)", setter)

    def test_arranger_deferred_edits_are_bound_to_a_pinned_clip_identity(self):
        cursor = (ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/CursorClipImpl.java").read_text(encoding="utf-8")
        model = (ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/ModelImpl.java").read_text(encoding="utf-8")

        self.assertIn("identityClip.selectClip (this.getClip ())", cursor)
        self.assertIn("this.identityTrack.isPinned ().set (true)", cursor)
        self.assertIn("this.identityClip.isPinned ().set (true)", cursor)
        self.assertIn("this.clip.createEqualsValue (this.identityClip)", cursor)
        self.assertIn("this.clipIdentityEquals.addValueObserver (this::handleClipIdentityChanged)", cursor)
        constructor = cursor[cursor.index("public CursorClipImpl (final IHost host, final Clip clip"):cursor.index("public void enableObservers")]
        self.assertIn("this.clip.createEqualsValue (this.identityClip)", constructor)
        bind_identity = cursor[cursor.index("private void bindIdentityToCurrentClip"):cursor.index("private void handleClipIdentityChanged")]
        self.assertNotIn("createEqualsValue", bind_identity)
        self.assertIn("this.editGeneration++", cursor)
        self.assertIn("this.editGestureActive = true", cursor)
        self.assertIn("this.editGestureInvalidated = false", cursor)
        self.assertIn("return this.canReadNoteData () && !this.editGestureInvalidated", cursor)
        self.assertIn("if (this.editGestureActive)", cursor)
        self.assertIn("this.editGestureInvalidated = true", cursor)
        self.assertIn("this.editSteps.clear ()", cursor)
        self.assertIn("this.clearStepCache ()", cursor)
        step_observer = cursor[cursor.index("private void handleStepData"):cursor.index("private StepInfoImpl getUpdateableStep")]
        self.assertIn("if (!this.canReadNoteData ())", step_observer)
        velocity_update = cursor[cursor.index("public void updateStepVelocity"):cursor.index("public void changeStepVelocitySpread")]
        self.assertIn("if (!this.canEditNoteData ())", velocity_update)
        pitch_update = cursor[cursor.index("public void moveStepY"):cursor.index("public void updateStepMuteState")]
        self.assertIn("if (!this.canEditNoteData ())", pitch_update)
        self.assertIn("Arrays.fill (channel, null)", cursor)
        step_cache = cursor[cursor.index("private IStepInfo [] [] [] getStepInfos"):cursor.rindex("}")]
        self.assertIn("else", step_cache)
        self.assertIn("this.editSteps.clear ()", step_cache)
        self.assertIn("this.clearStepCache ()", step_cache)
        self.assertIn("this.editPage = 0", step_cache)
        self.assertIn("generation != this.editGeneration", cursor)
        start_edit = cursor[cursor.index("public void startEdit"):cursor.index("public void stopEdit")]
        self.assertIn("new ArrayList<> (this.editSteps)", start_edit)
        self.assertIn("generation != this.editGeneration", start_edit)
        stop_edit = cursor[cursor.index("public void stopEdit"):cursor.index("private void delayedUpdate")]
        self.assertIn("new ArrayList<> (this.editSteps)", stop_edit)
        self.assertIn("generation != this.editGeneration", stop_edit)
        before_write = stop_edit.index("if (generation != this.editGeneration)")
        write = stop_edit.index("this.sendClipData")
        after_write = stop_edit.index("if (generation != this.editGeneration)", write)
        self.assertLess(before_write, write)
        self.assertLess(write, after_write)
        delayed = cursor[cursor.index("private void delayedUpdate"):cursor.index("private void sendClipData")]
        self.assertLess(delayed.index("generation != this.editGeneration"), delayed.index("this.sendClipData"))
        send = cursor[cursor.index("private void sendClipData"):cursor.index("private void handleStepData")]
        self.assertIn("generation != this.editGeneration || !this.canEditNoteData () || generation != this.editGeneration", send)
        note_step = send.index("final NoteStep noteInfo")
        step_info = send.index("final IStepInfo stepInfo")
        setters = send.index("noteInfo.setIsMuted")
        self.assertLess(send.index("generation != this.editGeneration", note_step), step_info)
        self.assertLess(send.index("generation != this.editGeneration", step_info), setters)
        self.assertIn("final CursorTrack identityTrack = controllerHost.createCursorTrack", model)
        self.assertIn("identityTrack.createLauncherCursorClip (columns, rows)", model)
        self.assertIn("columns, rows, identityTrack, identityClip", model)

    def test_arranger_clip_change_clears_cached_data_before_identity_rebind(self):
        cursor = (ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/CursorClipImpl.java").read_text(encoding="utf-8")
        changed = cursor[cursor.index("private void handleClipIdentityChanged"):cursor.index("private void clearStepCache")]
        self.assertLess(changed.index("this.editGeneration++"), changed.index("this.bindIdentityToCurrentClip ()"))
        self.assertLess(changed.index("this.editSteps.clear ()"), changed.index("this.bindIdentityToCurrentClip ()"))
        self.assertLess(changed.index("this.clearStepCache ()"), changed.index("this.bindIdentityToCurrentClip ()"))

    def test_arranger_page_navigation_uses_bitwig_capabilities(self):
        cursor = (ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/CursorClipImpl.java").read_text(encoding="utf-8")
        forward = cursor[cursor.index("public void scrollStepsPageForward"):cursor.index("public boolean canScrollStepsBackwards")]
        self.assertIn("if (!this.canScrollStepsForwards ())", forward)
        self.assertIn("this.getClip ().canScrollStepsForwards ().get ()", cursor)
        self.assertIn("this.getClip ().canScrollStepsBackwards ().get ()", cursor)
        backwards = cursor[cursor.index("public boolean canScrollStepsBackwards"):cursor.index("public boolean canScrollStepsForwards")]
        forwards = cursor[cursor.index("public boolean canScrollStepsForwards"):cursor.index("public void duplicate")]
        self.assertIn("this.canEditNoteData ()", backwards)
        self.assertIn("this.canEditNoteData ()", forwards)
        page = cursor[cursor.index("public int getEditPage"):cursor.index("public void scrollStepsPageBackwards")]
        self.assertIn("this.hasCurrentClipIdentity ()", page)
        self.assertIn("this.editPage = 0", page)
        scroll_to_page = cursor[cursor.index("public void scrollToPage"):cursor.index("public int getEditPage")]
        self.assertIn("!this.canEditNoteData ()", scroll_to_page)
        self.assertNotIn("return true;", cursor[cursor.index("public boolean canScrollStepsForwards"):cursor.index("public void duplicate")])

    def test_arranger_context_and_navigation_controls_are_exposed_on_push(self):
        assembly = (ROOT / "scripts/prepare_push1.py").read_text(encoding="utf-8")
        self.assertIn("Push 1 Arrangement LCD context", assembly)
        self.assertIn("display.setCell (3, 2,", assembly)
        self.assertIn("StringUtils.optimizeName (this.model.getCursorTrack ().getName (), 8)", assembly)
        self.assertIn("display.setCell (3, 3,", assembly)
        self.assertIn("ARR", assembly)
        self.assertIn("display.setCell (3, 4,", assembly)
        self.assertIn("this.noteEditor.getClip ().getEditPage ()", assembly)
        self.assertIn("Push 1 Arrangement Shift+ROW2 labels", assembly)
        for label in ("Follow", "Cues", "Timeline", "Launcher", "FX Tracks", "Track Ht"):
            self.assertIn(label, assembly)
        for action in ("togglePlaybackFollow", "toggleCueMarkerVisibility", "toggleTimeLine",
                       "toggleClipLauncher", "toggleIoSection", "toggleEffectTracks", "toggleTrackRowHeight"):
            self.assertIn("getArranger ()." + action, assembly)

    def test_arranger_note_duration_keeps_explicit_long_note_length(self):
        cursor = (ROOT / "overrides/java/de/mossgrabers/bitwig/framework/daw/CursorClipImpl.java").read_text(encoding="utf-8")
        setter = cursor[cursor.index("public void setStep (final NotePosition notePosition, final int velocity"):
                        cursor.index("public void setStep (final NotePosition notePosition, final IStepInfo")]
        self.assertIn("notePosition.getNote (), velocity, duration", setter)
        duration = cursor[cursor.index("public void updateStepDuration"):cursor.index("public void changeStepVelocity")]
        self.assertIn("Math.max (0, duration)", duration)



if __name__ == "__main__":
    unittest.main()
