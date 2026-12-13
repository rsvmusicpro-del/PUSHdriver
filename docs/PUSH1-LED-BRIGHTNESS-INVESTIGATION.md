# Push 1 LED brightness investigation

## Findings from the current PUSHdriver source

The current DrivenByMoss 19.2.2 integration exposes a global **LED Brightness** setting only when the controller is detected as Push 2. In `PushControllerSetup.createObservers()`, `PushConfiguration.LED_BRIGHTNESS` is registered inside the `isPush2()` branch. The corresponding `PushControlSurface.sendLEDBrightness()` sends SysEx command ID `0x06` with the Push 2 manufacturer header `F0 00 21 1D 01 01`.

That command must not be sent to Push 1. The Push 1 path instead uses its hardware-defined LED protocol:
- upper static button row: discrete CC color/state values (red/orange/yellow/green families);
- lower RGB row and pads: fixed Push 1 palette indices.

The Push 1 palette contains both dim and bright variants. Therefore the host can affect *per-control perceived brightness* by choosing the appropriate palette/state value, but this is not equivalent to a global hardware brightness control. The current implementation deliberately does not invent a Push 1 global-brightness SysEx command.

## Why Live 10 can look brighter

Ableton's Live 10 release notes explicitly mention that the Push 1 clip color palette was updated to match Live 10. That is evidence of a host-side palette change, not evidence that Live 10 added a global Push 1 LED-brightness command. Different palette indices and different low/high state choices can change perceived brightness even with identical USB power.

A separate physical factor is the optional Push 1 power adapter: contemporary product support material reports brighter illuminated controls when the adapter is connected. That is not the explanation when comparing Live 10 and Bitwig with the same Push 1 powered only by USB.

References:
- [Ableton Live 10 release notes — Push 1 clip color palette update](https://www.ableton.com/en/release-notes/live-10/)
- [Sweetwater — Push 1 can run bus-powered; adapter increases light brightness](https://www.sweetwater.com/insync/is-a-power-supply-required-for-the-ableton-push/)
- [Push 1 MIDI output and LED palette reverse engineering](https://chor.ist/push/midi.html)
- [Ableton Push 2 MIDI interface specification](https://github.com/Ableton/push-interface/blob/main/doc/AbletonPush2MIDIDisplayInterface.asc) — cited only to identify the Push 2 SysEx brightness command, not as a Push 1 protocol reference.

## Next measurement needed before changing runtime LED output

A reliable parity change needs a side-by-side MIDI output capture from the same physical Push 1, connected by USB only:
1. Live 10: capture representative pad Note On LED feedback, both button rows, and monochrome button states.
2. Bitwig 4.3.10 + PUSHdriver: capture the same states.
3. Compare MIDI status, channel, note/CC number and value; distinguish static CC state values from RGB palette indices.
4. Only then change the smallest set of Push 1 palette/state mappings and add exact expected-message regression tests.

The virtual Push 1 can validate message identity and value, but it cannot measure optical brightness. No physical Push 1 capture is available in this development environment, so this first change records the protocol boundary and prevents accidentally applying the Push 2 brightness command to Push 1. It does not claim to have increased physical LED output.
