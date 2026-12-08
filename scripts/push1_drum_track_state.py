"""Push 1 per-track Drum and Drum64 source patches.

Kept separate from the main assembly script so the state-restoration changes
can be reviewed and tested as one focused unit.
"""


def apply(root, replace_once):
    # Preserve Drum and Drum64 view-local state per global track position.
    drum64_view = root / "src/main/java/de/mossgrabers/framework/view/AbstractDrum64View.java"
    replace_once(drum64_view,
        "import java.util.Optional;\n",
        "import java.util.HashMap;\nimport java.util.Map;\nimport java.util.Optional;\n",
        "Drum64 per-track state imports")
    replace_once(drum64_view,
        "    private final int          yblocks;\n",
        "    private final int          yblocks;\n    private final Map<Integer, Drum64TrackState> trackStates = new HashMap<> ();\n",
        "Drum64 per-track state storage")
    replace_once(drum64_view,
        "        tb.addSelectionObserver ( (final int index, final boolean isSelected) -> this.clearPressedKeys ());\n",
        "        tb.addSelectionObserver ((final int index, final boolean isSelected) -> {\n"
        "            this.clearPressedKeys ();\n"
        "            final int trackPosition = tb.getItem (index).getPosition ();\n"
        "            if (trackPosition < 0)\n"
        "                return;\n"
        "            if (!isSelected)\n"
        "            {\n"
        "                this.trackStates.put (Integer.valueOf (trackPosition), new Drum64TrackState (this.drumOctave, this.selectedPad));\n"
        "                return;\n"
        "            }\n"
        "            final Drum64TrackState state = this.trackStates.get (Integer.valueOf (trackPosition));\n"
        "            final int nextOctave = state == null ? 0 : state.drumOctave;\n"
        "            final int nextPad = state == null ? 0 : state.selectedPad;\n"
        "            this.drumOctave = nextOctave;\n"
        "            this.offsetY = DRUM_START_KEY + this.drumOctave * BLOCK_SIZE;\n"
        "            final IDrumPadBank pads = this.getDrumPadBank ();\n"
        "            // Reconcile against Bitwig's actual visible bank position. The bank may\n"
        "            // already have followed the newly selected device, so a delta from the\n"
        "            // previous track's octave would scroll it twice.\n"
        "            final int currentBankPosition = pads.getItem (0).getPosition ();\n"
        "            final int targetBankPosition = nextOctave * BLOCK_SIZE;\n"
        "            final int bankPositionDelta = targetBankPosition - currentBankPosition;\n"
        "            for (int i = 0; i < Math.abs (bankPositionDelta); i++)\n"
        "            {\n"
        "                if (bankPositionDelta > 0)\n"
        "                    pads.scrollForwards ();\n"
        "                else if (bankPositionDelta < 0)\n"
        "                    pads.scrollBackwards ();\n"
        "            }\n"
        "            this.selectedPad = Math.max (0, Math.min (63, nextPad));\n"
        "            this.updateNoteMapping ();\n"
        "        });\n",
        "Drum64 per-track state observer")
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
        "import java.util.HashMap;\nimport java.util.List;\nimport java.util.Map;\n",
        "Drum view per-track state imports")
    replace_once(drum_view,
        "    protected int              selectedPad;\n",
        "    protected int              selectedPad;\n    private final Map<Integer, Integer> trackSelectedPads = new HashMap<> ();\n",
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
        "                this.trackSelectedPads.put (Integer.valueOf (trackPosition), Integer.valueOf (this.selectedPad));\n"
        "                return;\n"
        "            }\n"
        "            final Integer savedPad = this.trackSelectedPads.get (Integer.valueOf (trackPosition));\n"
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
