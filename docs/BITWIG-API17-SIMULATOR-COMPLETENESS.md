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

The production-path virtual runtime now fails closed for unhandled methods on its three top-level API-17 collaborators: `IHost`, `ITransport` and `IModel`. The musical leaf collaborators used by the production Sequencer, Drum and Drum64 view scenarios (`INoteClip`, `IDrumPad`, `IDrumPadBank`, `IDrumDevice` and `IStepInfo`) now also fail closed when a scenario reaches an unmodeled method. An unhandled call on those proxies raises an assertion containing the method signature and arguments rather than returning a plausible Java default. This is a deliberately narrow first hardening boundary: other leaf collaborators and nested proxies still use `defaultValue(...)` where their current scenarios rely on modeled empty states or generic stand-ins. They remain a source of simulator blind spots and must be migrated incrementally to explicit contracts. The full contract registry and fail-on-unclassified-call gate described above are not yet implemented.

The musical leaf-boundary hardening is a targeted strictness change; it does not complete the API-17 contract registry or remove defaults from unrelated test collaborators. The virtual drum-pad bank now models `IBank` selection observers with the upstream 100 ms deferred callback, ordered deselection/selection events, observer removal, selected-item queries, positional selection with the upstream 75 ms deferred selection/page callback, and bounded scroll-position updates that preserve the requested drum-note offset (the `adjustPage` flag is not used by the DrivenByMoss Bitwig bank adapter). Page observers fire after positional selection rather than on raw scroll changes. Regression checks cover observer ordering/removal, delayed page callbacks and invalid scroll positions. This closes the concrete `IBank.addSelectionObserver` startup failure exposed by the stricter proxy; it remains a Push-focused bank model, not a complete implementation of every API-17 bank contract. The note-clip model also now exposes the eight-page, 16-step navigation contract (`canScrollStepsBackwards`/`canScrollStepsForwards`) and clamps requested pages to the valid 0–7 range, with endpoint regression checks. It also retains per-step repeat enablement and repeat-count state used by DrivenByMoss' Push note-repeat operator, instead of treating those mutations as unmodeled calls. Recurrence enablement and the bounded 1–8 recurrence-length parameter are stateful too. Note edit transactions now retain the active `startEdit` positions until `stopEdit`, matching the host's batched note-edit lifecycle. The default `INoteClip.updateStepRecurrenceMaskToggleBit` behavior is also modeled: it ignores empty steps and toggles only the requested recurrence bit. Note mute parameter changes follow Bitwig's direction contract (positive enables mute, negative disables it). Repeat curve, repeat-velocity curve and repeat-velocity-end controls now retain bounded per-step values. Note transposition updates retain per-step semitone offsets and clamp to the host's −24…+24 semitone range; relative controls use the DrivenByMoss two's-complement stepped-change convention. Drum-pad mute/solo toggles and bank-wide `hasMutedPads`/`hasSoloedPads`/clear operations now share state as well.

The tested Push 1 Device action row now models shared API-17 state for `isEnabled()`/`toggleEnabledState()`, `isExpanded()`/`toggleExpanded()`, `isParameterPageSectionVisible()`/`toggleParameterPageSectionVisible()`, `isPinned()`/`togglePinned()`, and `ISpecificDevice.isWindowOpen()`/`toggleWindowOpen()`. Each toggle is driven through the production MIDI binding, asserted against the state getter, and toggled back to its initial value. This closes a concrete simulator fidelity gap where toggle methods previously logged an action while getters continued returning a constant Java default or hard-coded value. It is still a targeted correction, not evidence that the broader default-value fallback has been eliminated.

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
