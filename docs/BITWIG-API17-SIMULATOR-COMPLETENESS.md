# Bitwig Extension API 17 simulator completeness plan

## Target

The simulator target is the complete public type and method surface shipped in
Bitwig's exact Maven dependency `com.bitwig:extension-api:17`, not only the
subset currently reached by PUSHdriver's production code.

"Complete" means more than making Java proxies for interfaces. Every public API
method must eventually have an explicit contract model for its inputs, return
value, state transitions, callbacks, capability requirements and lifecycle
rules. An unmodeled call must never silently become `null`, `false`, zero, an
empty collection or a no-op.

## Implemented first gate

`tests/java/BitwigApi17SurfaceInventoryTest.java` reads the exact API 17 JAR
resolved by Maven, inventories every public `com.bitwig.extension.*` type, public method
(including inherited methods), public field/constant and public constructor,
and verifies that every public interface can be represented by a strict
dynamic proxy. The inventory is written to `target/api17-surface.tsv`, published as the
`bitwig-api17-surface-inventory` workflow artifact, and its SHA-256 digest and
counts are printed in CI.

The strict proxy used by this inventory throws on every API invocation other
than the Java object methods. It is intentionally not presented as a behavior
simulator. It proves that the complete interface surface is discoverable and
proxyable, while making the absence of a behavioral contract explicit.

## Required completion gates

1. **Surface inventory:** enumerate all public types, interfaces, methods,
   overloads, inherited methods, fields/constants, constructors, enums and
   annotations from the exact API 17 artifact. Detect an API artifact/version mismatch.
2. **Contract registry:** assign every public method a stable signature ID and
   one explicit status: stateful model, deterministic pure behavior,
   capability-gated unsupported behavior, intentionally host-only behavior,
   or not yet modeled. CI must fail on an unclassified signature.
3. **Stateful host model:** implement shared object identity, observable state,
   banks/cursors, selection, transport, project lifecycle, asynchronous
   callbacks, cancellation, invalidation and error semantics for the full API.
4. **Capability model:** represent every API 17 capability and its supported,
   unsupported and dynamically changing states. Do not advertise a capability
   merely because it appears in the enum.
5. **Behavioral conformance tests:** exercise each modeled method, including
   boundary values, null/empty results, invalid indices, callback ordering,
   delayed delivery, re-entrancy, stale objects and lifecycle transitions.
6. **Cross-check:** compare the simulator contracts with the API 17 Javadocs
   and verify host-dependent semantics against Bitwig Studio 4.3.10 where
   documentation alone is insufficient.

## Current runtime-model gap

The API inventory above is strict, and the runtime is being migrated in risk-ranked slices. The first enforcement step now routes method-based proxy fallbacks through `defaultValue(Method)`: any unhandled method declared by `com.bitwig.extension.*` or the pinned DrivenByMoss DAW adapter package `de.mossgrabers.framework.daw.*` throws `AssertionError` with the full generic signature instead of inheriting `false`, zero, empty collections or `null`. Recursive generic proxies use the same method-level guard, so nested API-17/DAW-wrapper calls cannot silently fall back either. Permanent self-tests verify rejection for both a Bitwig `ControllerHost` API method and the historically problematic `ISpecificDevice.isWindowOpen()` adapter contract. Framework-only test doubles outside the DAW contract package may still use Java defaults while their own contracts are migrated; the generic type-based helper is retained for those non-DAW interfaces. This is a fail-fast boundary for the covered proxy paths, not yet a complete API-17 contract registry: explicit method coverage still needs to be expanded, and any separate fallback path that does not carry a `Method` must be inventoried.

The tested Push 1 Device action row now models shared API-17 state for `isEnabled()`/`toggleEnabledState()`, `isExpanded()`/`toggleExpanded()`, `isParameterPageSectionVisible()`/`toggleParameterPageSectionVisible()`, `isPinned()`/`togglePinned()`, and `ISpecificDevice.isWindowOpen()`/`toggleWindowOpen()`. Each toggle is driven through the production MIDI binding, asserted against the state getter, and toggled back to its initial value. This closes a concrete simulator fidelity gap where toggle methods previously logged an action while getters continued returning a constant Java default or hard-coded value. It is still a targeted correction, not evidence that the broader default-value fallback has been eliminated.

## Current migration slice: method-level fail-fast

- Bitwig API-17 and DrivenByMoss DAW-wrapper methods reaching a `defaultValue(Method)` path are rejected with their exact declaring type, name, parameters and return type.
- The guard is checked by a permanent regression assertion using a reflected `IHost` API method.
- The existing Device action state models remain explicit and stateful.
- The first runtime-discovered DAW-wrapper gap, `IChannelBank.setIndication(boolean)`, now stores the requested indication state and is asserted after the real `PushControllerSetup` startup path.
- The next startup dependency, `IModel.getMasterTrack()` / `IMasterTrack.addSelectionObserver(...)`, now returns a stable virtual master-track proxy, delegates shared track properties to the track model and records observer registration; startup asserts that registration.
- `IModel.getCurrentTrackBank()`, `getTrackBank()`, `getEffectTrackBank()`, `toggleCurrentTrackBank()`, `isEffectTrackBankActive()`, `addTrackBankObserver(...)` and `removeTrackBankObserver(...)` now share a stateful primary/effect-bank model. Observer callbacks are delivered on bank changes, and a regression toggles away and back while asserting identity, active-bank state and notification.
- `IModel.getProject()` now returns a stateful `IProject` model for master-mode cue volume/mix parameters, value changes, setters, resets, touch state, project metadata and solo/mute queries. Regressions verify cue-volume and cue-mix state/reset behavior.
- `IModel.getApplication()` now returns an explicit application model for zoom and track-height parameters, panel layout, undo/redo availability, engine-active state and the production master-volume mode's zoom parameter.
- `IModel.ensureClip()` now creates the missing virtual note clip through the same setup lifecycle call used by `AbstractControllerSetup.init`; a regression starts with no clip and verifies creation.
- `INoteClip` now reports backward/forward step-page scroll capability from its shared edit-page state; the first-page boundary is asserted during setup.
- `IModel.hasRecordingState()` now explicitly reports the virtual host's inactive recording state, matching the Play view's light-guide capability check.
- The isolated new-clip cursor-track model now explicitly declares note/audio content capabilities, so view restoration no longer receives Java-default capability values. It also exposes a stable track index/name for Push track-mode button-color resolution. Shift-swaps update the cursor's track position with first/last boundaries instead of silently accepting a no-op. Cursor-track activation getter/setter/toggle state is also explicit. Mute, solo, record-arm and group/monitor capability queries are explicitly modeled for track-details LED state. Track pin state now has an explicit getter/toggle contract for the Track Details view. Its slot model now handles duplicate, paste, remove, launch and recording lifecycle actions with shared slot/track state. Cursor-track color writes now update the same color returned by the getter.
- `ISpecificDevice.getLayerBank()` now returns one stable, explicit empty `ILayerBank` model with eight-slot paging, empty selection, observer registration, scroll boundaries and channel-bank indication behavior. The cursor-device model explicitly stores drum-pad observers and the no-drum-pad capability state.
- The cursor-device `IParameterBank` now has eight stable parameter objects and explicit page, selection-observer, disabled-item and observer-enable contracts; its items share `IParameter` state instead of being freshly synthesized generic proxies.
- The cursor-device `IParameterPageBank` now explicitly models selected-page identity, page/selection observers, scroll boundaries and disabled-item/observer controls.
- The cursor-device `IDeviceBank` now explicitly models its 16-item paging view, selection/page observers, scroll boundaries and disabled-item/observer controls.
- The shared `ISceneBank` model now exposes explicit 16-scene paging, scroll boundaries, scene item identity, selection/page observers and disabled-item/observer controls; page observers are notified when navigation crosses a page.
- `IModel.getGroove()` now returns a stateful `IGroove` with explicit `GrooveParameterID` parameters, indication/observer controls and shared `IParameter` state; the Groove mode regression changes and reads back shuffle amount.
- `ITransport` automation-write contracts now expose the supported `AutomationMode` values, current mode, next-mode cycling and arranger/clip-launcher write toggles as shared state; regressions exercise mode changes and toggle round trips. The metronome-volume `IParameter`, getter, formatter, setter and relative change are also modeled with shared state and reset coverage. The crossfader getter, setter, relative change and `IParameter` state are modeled and reset-tested too. Tempo now has explicit BPM bounds, fast/slow change steps, formatting/scaling, indication and shared parameter state. Playback/loop position now has beat/time text formatting, bounded seek/change operations, loop state and display regressions.
- The current `ITrackBank` proxy now explicitly stores/removes note, selection and page observers registered by the production Play view and track parameter providers, models disabled-item filtering/observer enablement and 16-track scroll/page boundaries, and reports item counts/selection consistently; startup asserts the note-observer registration path is reached. Track-level last-clip immediate launch now updates the selected track/slot playback state. Track activation getter/setter/toggle methods now share per-track state.
- Per-track `ISlotBank` and `ISendBank` proxies now explicitly model item selection/page observers, empty/available item metadata, paging boundaries and disabled-item/observer controls, rather than inheriting generic defaults.
- The virtual `IDrumPadBank` now models all 64 pads, 16-pad paging, selected-pad state, mute/solo state, scroll boundaries and selection/page observer registration. The real Drum view registration and selection round trip are asserted.
- `ICursorDevice.getDrumPadBank()` now returns that same musical-model drum-pad bank, so configuration observers and Drum view share one state owner instead of a generic detached bank proxy.
- Next migration steps: use the fresh CI failure signatures to add a documented contract for each production-reachable API-17 method, then convert remaining type-only or hand-written fallbacks to method-aware contracts. Framework test doubles outside the DAW wrapper package should receive their own explicit allowlists rather than being mistaken for Bitwig API behavior.
- Completion criterion remains a zero-unclassified-signature API-17 registry plus applicable behavioral conformance tests; this change does not claim that threshold has been met.

## Important boundary

The current inventory gate is the beginning of this work, not its completion.
A strict proxy that throws for an unimplemented call is safer than a silent
default, but it does not simulate that method's behavior. The existing
PUSHdriver-specific virtual host remains useful and must be preserved while
being migrated to explicit contract handlers. The project must not claim
"complete API 17 simulation" until the contract registry has zero unclassified
methods and all applicable behavioral tests pass.

The API includes host features unrelated to a Push controller. They still
belong in the public API inventory and contract registry; whether a behavior
can be represented deterministically without a live Bitwig process must be
stated per method, not silently omitted.
