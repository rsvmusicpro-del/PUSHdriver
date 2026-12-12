# Push 1 drum-view page navigation contract

## Preserved behavior

| View | In (CC 62) | Out (CC 63) |
|---|---|---|
| Drum | Next clip-step page | Previous clip-step page |
| Drum 4 | Next clip-step page | Previous clip-step page |
| Drum 8 | Next clip-step page | Previous clip-step page |
| Drum 64 | No clip-page change; pad-bank navigation remains in the view's octave controls | No clip-page change |

The three sequencer views inherit `AbstractSequencerView.onLeft/onRight`. The PUSHdriver page commands delegate to those methods only on button-down; the release half of a physical tap must not cause a second page movement. Drum 64 is a pad-playing view and is intentionally outside that sequencer-page route.

## Source basis

- Pinned DrivenByMoss 19.2.2:
  - `controller/ableton/push/view/DrumView.java`
  - `controller/ableton/push/view/Drum4View.java`
  - `controller/ableton/push/view/Drum8View.java`
  - `controller/ableton/push/view/Drum64View.java`
  - `framework/view/sequencer/AbstractSequencerView.java`
- PUSHdriver adapters:
  - `overrides/java/de/mossgrabers/controller/ableton/push/command/trigger/PageLeftCommand.java`
  - `overrides/java/de/mossgrabers/controller/ableton/push/command/trigger/PageRightCommand.java`
- DrivenByMoss Push documentation describes the Drum 4/Drum 8 Page buttons as moving through the clip.
  - https://github.com/git-moss/DrivenByMoss-Documentation/blob/master/Ableton/Ableton-Push.md
  - https://raw.githubusercontent.com/git-moss/DrivenByMoss/master/DrivenByMoss-Manual.pdf#page=187

## Regression coverage

`VirtualPush1RuntimeTest` injects the physical In/Out controls through the virtual MIDI endpoint while each production view is active. It asserts the clip page, exact one-page movement, and API call counters. Drum 64 is checked separately to ensure those controls do not accidentally change clip-step pages.

Run the repository quality gate:

```sh
python3 scripts/run_virtual_push1.py --fuzz-actions=256 --fuzz-seeds=16
```

The virtual API-17 bench verifies controller-side routing and page calls; it does not certify live Bitwig scheduler behavior or physical Push 1 hardware.
