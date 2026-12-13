"""Push 1 per-track Drum and Drum64 source patches.

Kept separate from the main assembly script so the state-restoration changes
can be reviewed and tested as one focused unit.
"""


def apply(root, replace_once):
    # Preserve Drum and Drum64 view-local state per global track position.
    drum64_view = root / "src/main/java/de/mossgrabers/framework/view/AbstractDrum64View.java"
    replace_once(drum64_view,
        "    private final int          yblocks;\n",
        "    private final int          yblocks;\n    private int              activeTrackPosition = -1;\n    private long             trackSelectionGeneration;\n    private final TrackStateStore<Drum64TrackState> trackStates = new TrackStateStore<> ();\n",
        "Drum64 per-track state storage")
    replace_once(drum64_view,
        "        tb.addSelectionObserver ( (final int index, final boolean isSelected) -> this.clearPressedKeys ());\n",
        "        tb.addSelectionObserver ((final int index, final boolean isSelected) -> {\n"
        "            this.clearPressedKeys ();\n"
        "            // Inactive views retain observers; they must not alter shared pad mapping.\n"
        "            if (isSelected && this.surface.getViewManager ().isActive (Views.DRUM64))\n"
        "                this.scheduleTrackStateUpdate ();\n"
        "        });\n",
        "Drum64 per-track state observer")
    replace_once(drum64_view,
        "    public void onActivate ()\n"
        "    {\n"
        "        super.onActivate ();\n"
        "\n"
        "        this.getDrumPadBank ().setIndication (true);\n"
        "    }",
        "    public void onActivate ()\n"
        "    {\n"
        "        super.onActivate ();\n"
        "        this.trackSelectionGeneration++;\n"
        "        this.updateTrackState ();\n"
        "        this.scheduleTrackStateUpdate ();\n"
        "        this.getDrumPadBank ().setIndication (true);\n"
        "    }",
        "Drum64 active-track state restoration on activation")
    replace_once(drum64_view,
        "    public void onDeactivate ()\n"
        "    {\n"
        "        super.onDeactivate ();\n"
        "\n"
        "        this.getDrumPadBank ().setIndication (false);\n"
        "    }",
        "    public void onDeactivate ()\n"
        "    {\n"
        "        this.trackSelectionGeneration++;\n"
        "        if (this.activeTrackPosition >= 0)\n"
        "            this.trackStates.save (this.activeTrackPosition, new Drum64TrackState (this.drumOctave, this.selectedPad));\n"
        "        this.activeTrackPosition = -1;\n"
        "        super.onDeactivate ();\n"
        "        this.getDrumPadBank ().setIndication (false);\n"
        "    }",
        "Drum64 active-track state snapshot on deactivation")
    replace_once(drum64_view,
        "    private String getDrumRangeText ()\n",
        "    private void scheduleTrackStateUpdate ()\n"
        "    {\n"
        "        final long generation = ++this.trackSelectionGeneration;\n"
        "        // Bitwig can publish the selected track before its Drum Pad Bank has\n"
        "        // rebound. Reconcile at increasing delays; the generation guard\n"
        "        // prevents stale A -> B callbacks from overwriting the final track.\n"
        "        for (final int delay: new int [] { 1, 8, 24, 64, 128 })\n"
        "            this.surface.scheduleTask (() -> {\n"
        "                if (generation == this.trackSelectionGeneration && this.surface.getViewManager ().isActive (Views.DRUM64))\n"
        "                    this.updateTrackState ();\n"
        "            }, delay);\n"
        "    }\n\n"

        "    private void updateTrackState ()\n"
        "    {\n"
        "        final int trackPosition = this.model.getCurrentTrackBank ().getSelectedItem ()\n"
        "            .map (ITrack::getPosition).orElse (-1);\n"
        "        if (trackPosition < 0)\n"
        "            return;\n"
        "        if (trackPosition == this.activeTrackPosition)\n"
        "        {\n"
        "            // A later pass may run after Bitwig has rebound the bank.\n"
        "            // Preserve local state and reconcile only the real bank.\n"
        "            this.reconcileBankPosition ();\n"
        "            return;\n"
        "        }\n"
        "        if (this.activeTrackPosition >= 0)\n"
        "            this.trackStates.save (this.activeTrackPosition, new Drum64TrackState (this.drumOctave, this.selectedPad));\n"
        "        this.activeTrackPosition = trackPosition;\n"
        "        this.restoreTrackState (trackPosition);\n"
        "        this.updateNoteMapping ();\n"
        "    }\n\n"
        "    private void restoreTrackState (final int trackPosition)\n"
        "    {\n"
        "        final Drum64TrackState state = this.trackStates.restore (trackPosition);\n"
        "        final int nextOctave = state == null ? 0 : state.drumOctave;\n"
        "        final int nextPad = state == null ? 0 : state.selectedPad;\n"
        "        this.drumOctave = nextOctave;\n"
        "        this.offsetY = DRUM_START_KEY + this.drumOctave * BLOCK_SIZE;\n"
        "        this.selectedPad = Math.max (0, Math.min (63, nextPad));\n"
        "        this.reconcileBankPosition ();\n"
        "    }\n\n"
        "    private void reconcileBankPosition ()\n"
        "    {\n"
        "        final IDrumPadBank pads = this.getDrumPadBank ();\n"
        "        final int currentBankPosition = pads.getItem (0).getPosition ();\n"
        "        final int targetBankPosition = DRUM_START_KEY + this.drumOctave * BLOCK_SIZE;\n"
        "        final int bankPositionDelta = targetBankPosition - currentBankPosition;\n"
        "        for (int i = 0; i < Math.abs (bankPositionDelta); i++)\n"
        "        {\n"
        "            if (bankPositionDelta > 0)\n"
        "                pads.scrollForwards ();\n"
        "            else if (bankPositionDelta < 0)\n"
        "                pads.scrollBackwards ();\n"
        "        }\n"
        "    }\n\n"
        "    private String getDrumRangeText ()\n",
        "Drum64 track-state restore helper")
    replace_once(drum64_view,
        "    private String getDrumRangeText ()\n",
        "    private static final class Drum64TrackState\n"
        "    {\n"
        "        private final int drumOctave;\n"
        "        private final int selectedPad;\n"
        "        Drum64TrackState (final int drumOctave, final int selectedPad)\n"
        "        {\n"
        "            this.drumOctave = drumOctave;\n"
        "            this.selectedPad = selectedPad;\n"
        "        }\n"
        "    }\n\n"
        "    private String getDrumRangeText ()\n",
        "Drum64 track state value")
    
    # Host note observers are an external callback boundary. MIDI notes are
    # 0..127; reject malformed values before indexing the 128-slot feedback array.
    replace_once(drum64_view,
        "    private void updateNote (final int trackIndex, final int note, final int velocity)\n"
        "    {\n"
        "        final Optional<ITrack> sel = this.model.getCurrentTrackBank ().getSelectedItem ();",
        "    private void updateNote (final int trackIndex, final int note, final int velocity)\n"
        "    {\n"
        "        if (note < 0 || note >= this.pressedKeys.length)\n"
        "            return;\n"
        "        final Optional<ITrack> sel = this.model.getCurrentTrackBank ().getSelectedItem ();",
        "Drum64 host note observer MIDI bounds")

    drum_view = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractDrumView.java"
    replace_once(drum_view,
        "import java.util.List;\n",
        "import de.mossgrabers.framework.view.TrackStateStore;\nimport de.mossgrabers.framework.view.Views;\nimport java.util.List;\n",
        "Drum view per-track state imports")
    replace_once(drum_view,
        "    protected int              selectedPad;\n",
        "    protected int              selectedPad;\n    private int              activeTrackPosition = -1;\n    private long             trackSelectionGeneration;\n    private final boolean            followSelection;\n    private final TrackStateStore<Integer> trackSelectedPads = new TrackStateStore<> ();\n",
        "Drum view per-track selected pad storage")
    replace_once(drum_view,
        "        super (name, surface, model, clipRows, clipCols, useDawColors);\n",
        "        super (name, surface, model, clipRows, clipCols, useDawColors);\n"
        "        this.followSelection = followSelection;\n",
        "Drum view retains follow-selection configuration")
    replace_once(drum_view,
        "        tb.addSelectionObserver ( (index, isSelected) -> this.keyManager.clearPressedKeys ());\n",
        "        tb.addSelectionObserver ((index, isSelected) -> {\n"
        "            this.keyManager.clearPressedKeys ();\n"
        "            if (isSelected && followSelection && this.surface.getViewManager ().isActive (Views.DRUM))\n"
        "                this.scheduleTrackStateUpdate ();\n"
        "        });\n",
        "Drum view per-track selected pad observer")
    replace_once(drum_view,
        "            model.getDrumDevice ().getDrumPadBank ().addSelectionObserver ( (index, isSelected) -> {\n"
        "                if (isSelected)\n"
        "                    this.selectedPad = index;\n"
        "            });\n",
        "            model.getDrumDevice ().getDrumPadBank ().addSelectionObserver ((index, isSelected) -> {\n"
        "                final int currentTrackPosition = this.model.getCurrentTrackBank ().getSelectedItem ()\n"
        "                    .map (ITrack::getPosition).orElse (-1);\n"
        "                final boolean isCurrentPad = this.getDrumDevice ().getDrumPadBank ().getSelectedItem ()\n"
        "                    .map (item -> item.getIndex () == index).orElse (false);\n"
        "                if (isSelected && this.surface.getViewManager ().isActive (Views.DRUM)\n"
        "                    && currentTrackPosition == this.activeTrackPosition && isCurrentPad)\n"
        "                    this.selectedPad = index;\n"
        "            });\n",
        "Drum pad observer active-view guard")
    replace_once(drum_view,
        "    public void onActivate ()\n"
        "    {\n"
        "        super.onActivate ();",
        "    public void onActivate ()\n"
        "    {\n"
        "        super.onActivate ();\n"
        "        if (followSelection)\n"
        "        {\n"
        "            this.trackSelectionGeneration++;\n"
        "            this.updateTrackState ();\n"
        "            this.scheduleTrackStateUpdate ();\n"
        "        }",
        "Drum view activation restores selected track")
    replace_once(drum_view,
        "    public void onDeactivate ()\n"
        "    {\n"
        "        super.onDeactivate ();",
        "    public void onDeactivate ()\n"
        "    {\n"
        "        this.trackSelectionGeneration++;\n"
        "        if (this.activeTrackPosition >= 0)\n"
        "            this.trackSelectedPads.save (this.activeTrackPosition, Integer.valueOf (this.selectedPad));\n"
        "        this.activeTrackPosition = -1;\n"
        "        super.onDeactivate ();",
        "Drum view deactivation saves selected track")
    replace_once(drum_view,
        "    private void updateNote (final int trackIndex, final int note, final int velocity)\n",
                "    private void scheduleTrackStateUpdate ()\n"
        "    {\n"
        "        final long generation = ++this.trackSelectionGeneration;\n"
        "        // The controller's track-change handler updates the view and\n"
        "        // DrivenByMoss resets the drum octave at 1 ms. Reapply the pad\n"
        "        // selection after that lifecycle step and retry after bank rebind.\n"
        "        for (final int delay: new int [] { 1, 8, 24, 64, 128 })\n"
        "            this.surface.scheduleTask (() -> {\n"
        "                if (generation == this.trackSelectionGeneration && followSelection\n"
        "                    && this.surface.getViewManager ().isActive (Views.DRUM))\n"
        "                    this.updateTrackState ();\n"
        "            }, delay);\n"
        "    }\n\n"
        "    private void updateTrackState ()\n"
        "    {\n"
        "        final int trackPosition = this.model.getCurrentTrackBank ().getSelectedItem ()\n"
        "            .map (ITrack::getPosition).orElse (-1);\n"
        "        if (trackPosition < 0)\n"
        "            return;\n"
        "        if (trackPosition != this.activeTrackPosition)\n"
        "        {\n"
        "            if (this.activeTrackPosition >= 0)\n"
        "                this.trackSelectedPads.save (this.activeTrackPosition, Integer.valueOf (this.selectedPad));\n"
        "            this.activeTrackPosition = trackPosition;\n"
        "            final Integer savedPad = this.trackSelectedPads.restore (trackPosition);\n"
        "            if (savedPad == null)\n"
        "                this.selectedPad = this.getDrumDevice ().getDrumPadBank ().getSelectedItem ()\n"
        "                    .map (item -> item.getIndex ()).orElse (Integer.valueOf (0)).intValue ();\n"
        "            else\n"
        "                this.selectedPad = Math.max (0, Math.min (127, savedPad.intValue ()));\n"
        "        }\n"
        "        // Re-select on every reconciliation pass: the first pass may run\n"
        "        // before Bitwig has rebound the bank to the newly selected track.\n"
        "        final IDrumPad selectedDrumPad = this.getDrumDevice ().getDrumPadBank ().getItem (this.selectedPad);\n"
        "        if (selectedDrumPad != null && selectedDrumPad.doesExist ())\n"
        "            selectedDrumPad.select ();\n"
        "    }\n\n"
        "    private void updateNote (final int trackIndex, final int note, final int velocity)\n",
        "Drum view resolves current selected track and saves the previous active track")

    replace_once(drum_view,
        "        if (selectedDrumPad != null && selectedDrumPad.doesExist ())\n"
        "            selectedDrumPad.select ();\n"
        "    }\n\n"
        "    private void updateNote (final int trackIndex, final int note, final int velocity)\n",
        "        if (selectedDrumPad != null && selectedDrumPad.doesExist ())\n"
        "            selectedDrumPad.select ();\n"
        "        // Bitwig can rebind the selected track's Drum Pad Bank after the\n"
        "        // track callback and after the controller's first offset restoration.\n"
        "        // Reconcile the host bank on every generation-guarded pass so a late\n"
        "        // bank reset cannot silently put the Push grid back at its default.\n"
        "        this.getDrumDevice ().getDrumPadBank ().scrollTo (this.scales.getDrumOffset (), true);\n"
        "    }\n\n"
        "    private void updateNote (final int trackIndex, final int note, final int velocity)\n",
        "Classic Drum reconciles host pad-bank offset after asynchronous track rebind")

    # The upstream controller handler recalls the preferred view/mode directly
    # inside the selection observer. Defer it until the selected-track cache has
    # settled, and coalesce rapid A -> B -> C notifications to the final track.
    push_setup = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
    replace_once(push_setup,
        "    private final PushTrackScaleState trackScaleState = new PushTrackScaleState ();\n",
        "    private final PushTrackScaleState trackScaleState = new PushTrackScaleState ();\n    private long trackChangeGeneration;\n",
        "Push setup track-change generation")
    replace_once(push_setup,
        "    @Override\n"
        "    protected void createSurface ()\n",
        "    @Override\n"
        "    protected void handleTrackChange (final boolean isSelected)\n"
        "    {\n"
        "        if (!isSelected)\n"
        "            return;\n"
        "        final long generation = ++this.trackChangeGeneration;\n"
        "        this.getSurface ().scheduleTask (() -> {\n"
        "            if (generation != this.trackChangeGeneration)\n"
        "                return;\n"
        "            this.updateView ();\n"
        "            this.updateMode ();\n"
        "            // updateView() calls resetDrumOctave(). Restore the selected\n"
        "            // track's scale offset after that reset, then synchronize\n"
        "            // Bitwig's actual Drum Pad Bank with the restored Scales value.\n"
        "            // updateView() has now completed its reset: restore the\n"
        "            // remembered scale state immediately, then keep the actual\n"
        "            // bank aligned if Bitwig rebinds it in a later host update.\n"
        "            this.trackScaleState.restoreActiveTrack (this.scales);\n"
        "            if (this.getSurface ().getViewManager ().isActive (Views.DRUM))\n"
        "                this.model.getDrumDevice ().getDrumPadBank ().scrollTo (this.scales.getDrumOffset (), true);\n"
        "            for (final int delay: new int [] { 16, 50, 120, 250 })\n"
        "                this.getSurface ().scheduleTask (() -> {\n"
        "                    if (generation == this.trackChangeGeneration\n"
        "                        && this.getSurface ().getViewManager ().isActive (Views.DRUM))\n"
        "                        this.model.getDrumDevice ().getDrumPadBank ().scrollTo (this.scales.getDrumOffset (), true);\n"
        "                }, delay);\n"
        "        }, 1);\n"
        "    }\n\n"
        "    @Override\n"
        "    protected void createSurface ()\n",
        "Push setup defers track-dependent view and mode restoration")


    # Add a contextual Touch Strip Drum mode to the existing Shift+Touch Strip
    # Ribbon menu. The mode delegates movement to AbstractDrumView.changeOctave,
    # the same production path used by Push octave buttons: this updates Scales,
    # the Bitwig DrumPadBank scrollPosition, the pad mapping and edit-note state.
    push_config = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushConfiguration.java"
    replace_once(push_config,
        "    public static final int         RIBBON_MODE_LAST_TOUCHED        = 5;\n",
        "    public static final int         RIBBON_MODE_LAST_TOUCHED        = 5;\n"
        "    /** Use ribbon to navigate the classic Drum pad bank. */\n"
        "    public static final int         RIBBON_MODE_DRUM                = 6;\n",
        "Touch Strip Drum mode configuration constant")
    replace_once(push_config,
        '        "Last Touched"\n'
        "    };",
        '        "Last Touched",\n'
        '        "Drum"\n'
        "    };",
        "Touch Strip Drum mode configuration value")

    ribbon_mode = root / "src/main/java/de/mossgrabers/controller/ableton/push/mode/RibbonMode.java"
    replace_once(ribbon_mode,
        "        PushConfiguration.RIBBON_MODE_LAST_TOUCHED\n"
        "    };",
        "        PushConfiguration.RIBBON_MODE_LAST_TOUCHED,\n"
        "        PushConfiguration.RIBBON_MODE_DRUM\n"
        "    };",
        "Ribbon menu Drum mode entry")
    replace_once(ribbon_mode,
        '        " Touched"\n'
        "    };",
        '        " Touched",\n'
        '        "  Drum  " \n'
        "    };",
        "Ribbon menu Drum mode label")
    replace_once(ribbon_mode,
        '        Push1Display.SELECT_ARROW + "Touched"\n'
        "    };",
        '        Push1Display.SELECT_ARROW + "Touched",\n'
        '        Push1Display.SELECT_ARROW + "Drum"\n'
        "    };",
        "Ribbon menu Drum selected label")
    replace_once(ribbon_mode,
        "        display.setCell (3, 5, ribbonMode == PushConfiguration.RIBBON_MODE_LAST_TOUCHED ? FUNCTION_NAMES_SELECTED[5] : FUNCTION_NAMES[5]);\n",
        "        display.setCell (3, 5, ribbonMode == PushConfiguration.RIBBON_MODE_LAST_TOUCHED ? FUNCTION_NAMES_SELECTED[5] : FUNCTION_NAMES[5]);\n"
        "        display.setCell (3, 6, ribbonMode == PushConfiguration.RIBBON_MODE_DRUM ? FUNCTION_NAMES_SELECTED[6] : FUNCTION_NAMES[6]);\n",
        "Ribbon LCD Drum mode selection feedback")
    replace_once(ribbon_mode,
        '        "Last Touched",\n'
        '        "",\n'
        '        ""',
        '        "Last Touched",\n'
        '        "Drum",\n'
        '        ""',
        "Ribbon graphic menu Drum mode label")

    replace_once(ribbon_mode,
        "    public void onFirstRow (final int index, final ButtonEvent event)\\n"
        "    {\\n"
        "        if (event != ButtonEvent.UP)\\n"
        "            return;\\n"
        "        if (index < RibbonMode.FUNCTION_IDS.length)\\n"
        "            this.configuration.setRibbonMode (index);\\n"
        "        else\\n"
        "            this.surface.getModeManager ().restore ();\\n"
        "    }",
        "    public void onFirstRow (final int index, final ButtonEvent event)\\n"
        "    {\\n"
        "        if (event != ButtonEvent.UP)\\n"
        "            return;\\n"
        "        if (index == 6)\\n"
        "            this.configuration.setRibbonMode (PushConfiguration.RIBBON_MODE_DRUM);\\n"
        "        else if (index < RibbonMode.FUNCTION_IDS.length)\\n"
        "            this.configuration.setRibbonMode (index);\\n"
        "        else\\n"
        "            this.surface.getModeManager ().restore ();\\n"
        "    }",
        "Ribbon menu explicitly selects Drum function")

    touchstrip = root / "src/main/java/de/mossgrabers/controller/ableton/push/command/pitchbend/TouchstripCommand.java"
    replace_once(touchstrip,
        "import de.mossgrabers.controller.ableton.push.PushConfiguration;\n",
        "import de.mossgrabers.controller.ableton.push.PushConfiguration;\n"
        "import de.mossgrabers.controller.ableton.push.view.DrumView;\n",
        "Touch Strip Drum view import")
    replace_once(touchstrip,
        "import de.mossgrabers.framework.view.Views;\n",
        "import de.mossgrabers.framework.utils.ButtonEvent;\n"
        "import de.mossgrabers.framework.view.Views;\n",
        "Touch Strip Drum navigation event import")
    replace_once(touchstrip,
        "    public void onPitchbend (final int data1, final int data2)\n"
        "    {\n"
        "        if (this.surface.getViewManager ().isActive (Views.SESSION))",
        "    public void onPitchbend (final int data1, final int data2)\n"
        "    {\n"
        "        // This mode owns the strip exclusively: it must never fall through\n"
        "        // to pitch bend, crossfade, Note Repeat or another view's control.\n"
        "        final PushConfiguration drumConfig = this.surface.getConfiguration ();\n"
        "        if (drumConfig.getRibbonMode () == PushConfiguration.RIBBON_MODE_DRUM)\n"
        "        {\n"
        "            if (!this.surface.getViewManager ().isActive (Views.DRUM) || !this.model.getDrumDevice ().hasDrumPads ())\n"
        "            {\n"
        "                this.surface.setRibbonValue (64);\n"
        "                return;\n"
        "            }\n"
        "            // Ableton's Push 1 moves by 16 pads normally and by one\n"
        "            // four-pad row while Shift is held. Bitwig's Scales model\n"
        "            // defines the supported range as offsets 4..100.\n"
        "            final int step = this.surface.isShiftPressed () ? 4 : 16;\n"
        "            final int targetOffset = 4 + (int) Math.round (data2 * (96.0 / step) / 127.0) * step;\n"
        "            final int currentOffset = this.model.getScales ().getDrumOffset ();\n"
        "            if (targetOffset != currentOffset)\n"
        "            {\n"
        "                final DrumView drumView = (DrumView) this.surface.getViewManager ().get (Views.DRUM);\n"
        "                drumView.changeOctave (ButtonEvent.DOWN, targetOffset > currentOffset, Math.abs (targetOffset - currentOffset), true, false);\n"
        "            }\n"
        "            this.surface.setRibbonValue ((int) Math.round ((this.model.getScales ().getDrumOffset () - 4) * 127.0 / 96.0));\n"
        "            return;\n"
        "        }\n\n"
        "        if (this.surface.getViewManager ().isActive (Views.SESSION))",
        "Touch Strip Drum mode isolated bank navigation")
    replace_once(touchstrip,
        "    public void updateValue ()\n"
        "    {\n"
        "        if (this.surface.getViewManager ().isActive (Views.SESSION))\n"
        "        {\n"
        "            this.surface.setRibbonValue (this.model.getValueChanger ().toMidiValue (this.model.getTransport ().getCrossfade ()));\n"
        "            return;\n"
        "        }\n\n"
        "        final PushConfiguration config = this.surface.getConfiguration ();\n\n"
        "        // Check if Note Repeat is active and its settings should be changed",
        "    public void updateValue ()\n"
        "    {\n"
        "        final PushConfiguration config = this.surface.getConfiguration ();\n"
        "        if (config.getRibbonMode () == PushConfiguration.RIBBON_MODE_DRUM)\n"
        "        {\n"
        "            final int offset = this.surface.getViewManager ().isActive (Views.DRUM) && this.model.getDrumDevice ().hasDrumPads () ? this.model.getScales ().getDrumOffset () : 52;\n"
        "            this.surface.setRibbonValue ((int) Math.round ((offset - 4) * 127.0 / 96.0));\n"
        "            return;\n"
        "        }\n\n"
        "        if (this.surface.getViewManager ().isActive (Views.SESSION))\n"
        "        {\n"
        "            this.surface.setRibbonValue (this.model.getValueChanger ().toMidiValue (this.model.getTransport ().getCrossfade ()));\n"
        "            return;\n"
        "        }\n\n"
        "        // Check if Note Repeat is active and its settings should be changed",
        "Touch Strip Drum mode position feedback")
    push_setup = root / "src/main/java/de/mossgrabers/controller/ableton/push/PushControllerSetup.java"
    replace_once(push_setup,
        "        // Update ribbon mode\n"
        "        if (surface.getViewManager ().isActive (Views.SESSION))\n"
        "            surface.setRibbonMode (PushControlSurface.PUSH_RIBBON_PAN);\n"
        "        else\n"
        "            this.updateRibbonMode ();",
        "        // Update ribbon mode\n"
        "        if (surface.getConfiguration ().getRibbonMode () == PushConfiguration.RIBBON_MODE_DRUM)\n"
        "            this.updateRibbonMode ();\n"
        "        else if (surface.getViewManager ().isActive (Views.SESSION))\n"
        "            surface.setRibbonMode (PushControlSurface.PUSH_RIBBON_PAN);\n"
        "        else\n"
        "            this.updateRibbonMode ();",
        "Touch Strip Drum mode view-change feedback")
    replace_once(push_setup,
        "        final int ribbonNoteRepeat = this.configuration.getRibbonNoteRepeat ();\n"
        "        if (this.configuration.isNoteRepeatActive () && ribbonNoteRepeat > PushConfiguration.NOTE_REPEAT_OFF)",
        "        if (this.configuration.getRibbonMode () == PushConfiguration.RIBBON_MODE_DRUM)\n"
        "        {\n"
        "            surface.setRibbonMode (PushControlSurface.PUSH_RIBBON_VOLUME);\n"
        "            return;\n"
        "        }\n\n"
        "        final int ribbonNoteRepeat = this.configuration.getRibbonNoteRepeat ();\n"
        "        if (this.configuration.isNoteRepeatActive () && ribbonNoteRepeat > PushConfiguration.NOTE_REPEAT_OFF)",
        "Touch Strip Drum mode hardware feedback priority")
