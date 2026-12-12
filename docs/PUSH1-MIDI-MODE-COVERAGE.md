# Push 1 MIDI mode coverage

PUSHdriver receives pad note-on, note-off, polyphonic aftertouch and sustain-pedal
messages through the same Push 1 MIDI input. Pad velocity remains the hardware
velocity value (1–127); note release is normalized to velocity zero.

## Live note views

Polyphonic aftertouch is routed through each active view's own key mapping so
the physical pad pressure addresses the MIDI note played by that pad.

| View | Note input | Polyphonic aftertouch |
|---|---:|---:|
| Play | Yes | Yes |
| Chords | Yes | Yes |
| Chords 2 | Yes | Yes |
| Piano | Yes | Yes |
| Drum | Yes | Yes |
| Drum 4 | Yes | Yes |
| Drum 8 | Yes | Yes |
| Drum 64 | Yes | Yes |
| Raindrops | Yes | Yes |

Clip-editing sequencers (Sequencer and Poly Sequencer) and non-note utility
views are intentionally excluded: their pads edit steps or trigger actions
rather than playing the mapped instrument note.

## Validation

- The virtual Push 1 runtime exercises the production MIDI input bindings,
  all 127 pad-velocity values, note-off delivery and the complete 0–127
  polyphonic-aftertouch input range.
- Python regression tests ensure every live note view is registered for
  aftertouch and that clip-editing/utility views are not accidentally included.
- The MIDI output boundary validates channel-voice data bytes and SysEx frames.

The virtual bench verifies controller routing against the API-17 test host. It
does not replace a final check on a physical Push 1 with Bitwig Studio 4.3.10.
