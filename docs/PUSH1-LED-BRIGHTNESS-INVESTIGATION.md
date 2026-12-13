# Push 1 LED brightness investigation

## Findings for the Push 1 runtime

PUSHdriver targets the Ableton Push 1 only. Its runtime uses the Push 1 hardware LED protocol:
- upper static button row: discrete CC color/state values (red/orange/yellow/green families);
- lower RGB row and pads: fixed Push 1 palette indices.

The shared upstream source also contains a global LED-brightness path for a different hardware generation. That observer is isolated behind hardware detection and its SysEx command is not part of the Push 1 runtime. PUSHdriver does not register or send that command for Push 1, and this project does not define a global Push 1 brightness SysEx command.

The Push 1 palette contains dim and bright variants. The host can affect *per-control perceived brightness* by choosing the appropriate palette/state value, but this is not equivalent to a global hardware brightness control. The current policy therefore uses conservative palette states rather than inventing a global brightness command or increasing USB power.

## Why Live 10 can look brighter

Ableton's Live 10 release notes explicitly mention that the Push 1 clip color palette was updated to match Live 10. That is evidence of a host-side palette change, not evidence that Live 10 added a global Push 1 LED-brightness command. Different palette indices and different low/high state choices can change perceived brightness even with identical USB power.

A separate physical factor is the optional Push 1 power adapter: contemporary product support material reports brighter illuminated controls when the adapter is connected. That is not the explanation when comparing Live 10 and Bitwig with the same Push 1 powered only by USB.

References:
- [Ableton Live 10 release notes — Push 1 clip color palette update](https://www.ableton.com/en/release-notes/live-10/)
- [Sweetwater — Push 1 can run bus-powered; adapter increases light brightness](https://www.sweetwater.com/insync/is-a-power-supply-required-for-the-ableton-push/)
- [Push 1 MIDI output and LED palette reverse engineering](https://chor.ist/push/midi.html)

## Next measurement needed before changing runtime LED output

A reliable parity change needs a side-by-side MIDI output capture from the same physical Push 1, connected by USB only:
1. Live 10: capture representative pad Note On LED feedback, both button rows, and monochrome button states.
2. Bitwig 4.3.10 + PUSHdriver: capture the same states.
3. Compare MIDI status, channel, note/CC number and value; distinguish static CC state values from RGB palette indices.
4. Only then change the smallest set of Push 1 palette/state mappings and add exact expected-message regression tests.

The virtual Push 1 can validate message identity and value, but it cannot measure optical brightness. No physical Push 1 capture is available in this development environment, so this change documents the protocol boundary and prevents accidentally applying an unrelated hardware-generation brightness command to Push 1. It does not claim to have increased physical LED output.
