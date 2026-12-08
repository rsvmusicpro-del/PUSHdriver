"""Push 1 per-track Drum and Drum64 source patches.

Kept separate from the main assembly script so the state-restoration changes
can be reviewed and tested as one focused unit.
"""


def apply(root, replace_once):
    # Preserve Drum and Drum64 view-local state per global track position.
    drum64_view = root / "src/main/java/de/mossgrabers/framework/view/AbstractDrum64View.java"
    replace_once(drum64_view,
        "    private final int          yblocks;\n    private int              activeTrackPosition = -1;\n",
        "    private final int          yblocks;\n    private int              activeTrackPosition = -1;\n    private final TrackStateStore<Drum64TrackState> trackStates = new TrackStateStore<> ();\n",
        "Drum64 per-track state storage")
    replace_once(drum64_view,
        "        tb.addSelectionObserver ( (final int index, final boolean isSelected) -> this.clearPressedKeys ());\n",
        "        tb.addSelectionObserver ((final int index, final boolean isSelected) -> {\n"
        "            this.clearPressedKeys ();\n"
        "            // Inactive views retain observers; they must not alter shared pad mapping.\n"
        "            if (!this.surface.getViewManager ().isActive (Views.DRUM64))\n"
        "                return;\n"
        "            final int trackPosition = tb.getItem (index).getPosition ();\n"
        "            if (trackPosition < 0)\n"
        "                return;\n"
        "            if (!isSelected)\n"
        "            {\n"
        "                this.trackStates.save (trackPosition, new Drum64TrackState (this.drumOctave, this.selectedPad));\n"
        "                return;\n"
        "            }\n"
        "            this.restoreTrackState (trackPosition);\n"
        "            this.activeTrackPosition = trackPosition;\n"
        "            this.updateNoteMapping ();\n"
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
        "        final int trackPosition = this.model.getCurrentTrackBank ().getSelectedItem ()\n"
        "            .map (ITrack::getPosition).orElse (-1);\n"
        "        this.activeTrackPosition = trackPosition;\n"
        "        if (trackPosition >= 0)\n"
        "            this.restoreTrackState (trackPosition);\n"
        "        super.onActivate ();\n"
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
        "        if (this.activeTrackPosition >= 0)\n"
        "            this.trackStates.save (this.activeTrackPosition, new Drum64TrackState (this.drumOctave, this.selectedPad));\n"
        "        this.activeTrackPosition = -1;\n"
        "        super.onDeactivate ();\n"
        "        this.getDrumPadBank ().setIndication (false);\n"
        "    }",
        "Drum64 active-track state snapshot on deactivation")
    replace_once(drum64_view,
        "    private String getDrumRangeText ()\n",
        "    private void restoreTrackState (final int trackPosition)\n"
        "    {\n"
        "        final Drum64TrackState state = this.trackStates.restore (trackPosition);\n"
        "        final int nextOctave = state == null ? 0 : state.drumOctave;\n"
        "        final int nextPad = state == null ? 0 : state.selectedPad;\n"
        "        this.drumOctave = nextOctave;\n"
        "        this.offsetY = DRUM_START_KEY + this.drumOctave * BLOCK_SIZE;\n"
        "        final IDrumPadBank pads = this.getDrumPadBank ();\n"
        "        final int currentBankPosition = pads.getItem (0).getPosition ();\n"
        "        final int targetBankPosition = nextOctave * BLOCK_SIZE;\n"
        "        final int bankPositionDelta = targetBankPosition - currentBankPosition;\n"
        "        for (int i = 0; i < Math.abs (bankPositionDelta); i++)\n"
        "        {\n"
        "            if (bankPositionDelta > 0)\n"
        "                pads.scrollForwards ();\n"
        "            else if (bankPositionDelta < 0)\n"
        "                pads.scrollBackwards ();\n"
        "        }\n"
        "        this.selectedPad = Math.max (0, Math.min (63, nextPad));\n"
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
    
    drum_view = root / "src/main/java/de/mossgrabers/framework/view/sequencer/AbstractDrumView.java"
    replace_once(drum_view,
        "import java.util.List;\n",
        "import de.mossgrabers.framework.view.TrackStateStore;\nimport java.util.List;\n",
        "Drum view per-track state imports")
    replace_once(drum_view,
        "    protected int              selectedPad;\n",
        "    protected int              selectedPad;\n    private final TrackStateStore<Integer> trackSelectedPads = new TrackStateStore<> ();\n",
        "Drum view per-track selected pad storage")
    replace_once(drum_view,
        "        tb.addSelectionObserver ( (index, isSelected) -> this.keyManager.clearPressedKeys ());\n",
        "        tb.addSelectionObserver ((index, isSelected) -> {\n"
        "            this.keyManager.clearPressedKeys ();\n"
        "            if (!followSelection)\n"
        "                return;\n"
        "            final int trackPosition = tb.getItem (index).getPosition ();\n"
        "            if (trackPosition < 0)\n"
        "                return;\n"
        "            if (!isSelected)\n"
        "            {\n"
        "                this.trackSelectedPads.save (trackPosition, Integer.valueOf (this.selectedPad));\n"
        "                return;\n"
        "            }\n"
        "            final Integer savedPad = this.trackSelectedPads.restore (trackPosition);\n"
        "            if (savedPad == null)\n"
        "            {\n"
        "                // First visit: adopt the pad already selected on this track. Do not\n"
        "                // force pad 0 and overwrite the device's existing selection.\n"
        "                this.selectedPad = this.getDrumDevice ().getDrumPadBank ().getSelectedItem ()\n"
        "                    .map (item -> item.getPosition ()).orElse (Integer.valueOf (0)).intValue ();\n"
        "            }\n"
        "            else\n"
        "            {\n"
        "                this.selectedPad = Math.max (0, Math.min (127, savedPad.intValue ()));\n"
        "                final IDrumPad selectedDrumPad = this.getDrumDevice ().getDrumPadBank ().getItem (this.selectedPad);\n"
        "                if (selectedDrumPad != null && selectedDrumPad.doesExist ())\n"
        "                    selectedDrumPad.select ();\n"
        "            }\n"
        "        });\n",
        "Drum view per-track selected pad observer")
