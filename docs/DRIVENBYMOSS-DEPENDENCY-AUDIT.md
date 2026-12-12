# DrivenByMoss dependency and ownership audit

Status: audited against the repository's `custom` branch and pinned upstream source.

> Historical architecture baseline. The submodule-based acquisition model described in this audit has since been superseded by the controlled, SHA-256-verified vendor snapshot documented in [UPSTREAM.md](../UPSTREAM.md). The source ownership conclusions remain in force; the migration changes source delivery, not runtime ownership or behavior.
Upstream: DrivenByMoss 19.2.2, commit `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`.
Target: Push 1 / Bitwig Extension API 17 / Java 17.

## Executive finding

PUSHdriver is a Push 1 adaptation assembled from DrivenByMoss, not an independent controller framework. The current architecture is sound when the ownership boundary is respected: PUSHdriver owns Push 1-specific interaction policy and physical contracts; DrivenByMoss owns the controller framework, Bitwig model adapters, shared mode/view managers, and common musical semantics.

The audit did **not** find a reason to remove the submodule or duplicate its MIDI, transport, clip, track, device, or browser models. The practical risk is narrower: upstream concrete views and modes remain behavior owners wherever PUSHdriver delegates to them, and assembly-time patches can silently stop applying if upstream source changes. The safest isolation strategy is to make these delegation points explicit and test their critical contracts.

## Dependency map

| Area | Current authoritative owner | PUSHdriver boundary | Risk |
|---|---|---|---|
| Bitwig host, transport, tracks, devices, note clips and musical event semantics | DrivenByMoss Bitwig adapter + Bitwig API | Existing `IModel`, `INoteClip`, bank and transport APIs | Low if state is not copied |
| MIDI input/output and hardware dispatch | DrivenByMoss Push surface / hardware framework | Push 1 MIDI filters, pad address validation, In/Out adapters and LCD protocol helpers | Medium: dispatch and button IDs are shared |
| Modes and mode lifecycle | DrivenByMoss `ModeManager` and upstream Push modes | Push 1 setup registration and narrow assembly patches | Medium-high: upstream modes own row semantics and transitions |
| Views and rendering | Active DrivenByMoss view | Exact-FQCN Push view overlays and Push 1 rendering adaptations | High for full-class overlays |
| Classic sequencer | PUSHdriver `SequencerView` + `ClassicSequencerEngine`; shared clip semantics remain upstream | Page/loop gesture, page-follow policy, Push 1 grid feedback and narrow event overrides | High: full concrete view overlay can drift |
| Poly sequencer | PUSHdriver `PolySequencerView` + `PolySequencerEngine`; generic note/step behavior remains upstream | Push-specific gestures, lifecycle reset, root feedback and active-view observer routing | Medium-high: upstream base still owns most event semantics |
| Drum / Raindrops / Chords | Upstream shared implementations | Drum behavior is patched in place; Raindrops validates physical pad input; Chords 2 extends upstream Chords | Medium |
| LCD | PUSHdriver Push 1 protocol/layout/text helpers; upstream controller still schedules display updates | One display path, no second writer | Low-medium |
| Assembly and source selection | PUSHdriver `prepare_push1.py` | Pinned submodule, explicit patch/override allowlists, fail-closed replacements | High: broad source transformation is a critical build boundary |

## Findings by source boundary

### 1. Upstream framework should remain infrastructure

Keep DrivenByMoss responsible for:
- Bitwig API 17 object creation and host callbacks;
- the shared track/device/scene banks and selected-item state;
- transport and note-clip adapters;
- MIDI device registration, event dispatch and hardware button lifecycle;
- mode/view manager lifecycle and common display scheduling.

Replacing these would create a second controller framework and duplicate mutable DAW state. It would increase coupling rather than isolate PUSHdriver.

### 2. PUSHdriver already owns several behavior boundaries

- `PushCursorCommand` routes arrow input through the active upstream mode or the shared session track/scene banks. It does not keep a private cursor.
- `PageLeftCommand` and `PageRightCommand` adapt Push 1 In/Out semantics by calling existing upstream item/page methods; they do not implement Device or Browser state machines.
- `PushNewCommand` changes the Push 1 clip-launcher action but delegates fallback behavior and clip-length policy to the upstream New command.
- `SequencerView` owns the Push 1 page/loop gesture and follow-playhead policy while continuing to edit the same upstream `INoteClip`.
- `PolySequencerView` owns Push-specific gesture adaptations and engine lifecycle; it deliberately delegates ordinary note/step behavior to `AbstractPolySequencerView`.
- `RaindropsView` and `Chords2View` are narrow adapters over upstream musical implementations.
- Push 1 LCD packet framing, geometry, glyphs and text fitting are isolated in project-owned helper types; the existing display remains the single hardware writer.

### 3. Persistent Poly observer is contained, not removed

The pinned `AbstractPolySequencerView` installs a note observer in its constructor. API 17 exposes no public `removeNoteObserver`. PUSHdriver's assembly patch routes that observer only when the ViewManager's active view is the Poly view itself. The observer remains registered for the controller lifetime and retains the one view instance registered by setup; it does not create one observer per activation. A static architecture check now protects the active-view condition in the assembled source.

This is a deliberate compatibility boundary, not a claim that the observer can be unregistered. Do not solve it by adding another observer or by registering observers from the feature engine.

### 4. Full-class overlays are the main upstream-drift exposure

The largest ongoing review burden is the concrete classic and Poly sequencer views. Their class names replace the upstream concrete classes at the same fully-qualified names, so there is no duplicate runtime registration. However, changes to their upstream abstract parents can alter inherited input, rendering or lifecycle behavior without changing the project-owned files.

Do not rewrite these classes wholesale. Reduce their overrides only when a stable upstream extension point exists and the production-path virtual tests can prove behavior preservation. Until then, keep the exact override allowlist and test the inherited contracts they rely on.

### 5. Assembly patches are a second source of behavioral change

`prepare_push1.py` applies reviewed transformations to upstream sources. The patch inventory is explicit and fail-closed, but a file-level allowlist alone cannot prove that each transformation still has the intended runtime effect. Critical transformations therefore need semantic checks in addition to the inventory:
- active-view routing for the Poly note observer;
- Push 1-only setup and MIDI input filters;
- page/loop and navigation ownership;
- menu-row registration and physical button direction;
- Push 1 color and display contracts.

The source-ownership gate already verifies several of these contracts. This audit adds a focused regression check for the Poly observer routing.

## Isolation plan

1. **Completed in this audit:** document the actual dependency boundaries; verify that the permanent Poly note observer is active-view-gated; add a static regression test for that assembly patch.
2. **Next:** add targeted semantic checks for each high-impact `prepare_push1.py` transformation, prioritizing setup registration, MIDI filters, sequencer page handling, and display ownership.
3. **Then:** split the large sequencer-view contracts into focused behavior tests around inherited callbacks and lifecycle. Keep the existing `INoteClip` adapter as the sole DAW edit boundary.
4. **Later:** reduce full-class view overrides only where upstream offers a stable protected hook or PUSHdriver can safely add a narrow adapter without duplicating event dispatch.
5. **Only if required:** consider a DrivenByMoss fork or replacement after a demonstrated API limitation cannot be contained by a narrow adapter. Do not remove the submodule as a first step.

## Validation boundary

Static source checks can verify ownership and required source patterns. Unit and virtual Push 1 tests can verify simulated event routing, view lifecycle, MIDI mapping and LED/LCD output. They cannot prove live Bitwig scheduling, USB-MIDI timing, or the physical feel of a Push 1. Those remain hardware qualification tasks.
