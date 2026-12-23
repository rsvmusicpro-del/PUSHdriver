# PUSHdriver architecture ownership contract

Status: active architecture contract
Target: Push 1 / Bitwig Extension API 17 / Java 17
Upstream: DrivenByMoss 19.2.2, pinned by `UPSTREAM.md`

## Purpose

PUSHdriver is a self-contained, independently maintained Push 1 product built from a pinned LGPL-3.0 DrivenByMoss source baseline; it is not a clean-room rewrite or a second controller framework. PUSHdriver owns its product identity, Maven build, Bitwig packaging, Push-specific adaptations and regression gates. Inherited controller/framework behavior remains attributable to the vendored source. Every behavior has one authoritative owner. Independence is strengthened by isolating mutable state and lifecycle at meaningful feature boundaries, not by creating one class or engine per button, encoder, menu item or screen.

This contract is intended to prevent regressions caused by duplicated state, competing MIDI handlers, parallel DAW adapters and oversized overrides.

## Ownership map

| Responsibility | Authoritative owner | Project adaptation allowed | Must not be duplicated |
|---|---|---|---|
| Bitwig transport, tracks, devices, clips and musical event semantics | DrivenByMoss framework + Bitwig API | Thin Push-specific call-site adaptation | DAW model, clip cache, parallel MIDI/clip store |
| Physical MIDI input, output, button identities and hardware dispatch | PushControlSurface and existing DrivenByMoss hardware layer | Push 1 protocol constants, safety validation and routing corrections | Per-view MIDI listeners or competing button/encoder owners |
| Active controller mode and view selection | DrivenByMoss ModeManager / ViewManager and PushControllerSetup | Push 1 registration and focused binding changes | Project-owned duplicate modes or shadow registries |
| View-specific interaction and rendering | Active DrivenByMoss view | Narrow Push 1 view overrides | Inactive view LED writes or duplicate event dispatch |
| Classic Sequencer interaction policy | ClassicSequencerEngine + SequencerView | Push-specific page-follow, loop gestures and policy | Duplicate Bitwig clip state or a replacement sequencer framework |
| Poly Sequencer interaction policy | Project-owned Push 1 PolySequencerView overlay + pinned DrivenByMoss AbstractPolySequencerView | Focused persistent-selection/inspection policy only; preserve upstream scale, note observer, timing, repeat and clip APIs; no parallel engine or raw-MIDI router | A second Poly engine, modified vendor abstract view, duplicate note observer, or global raw-MIDI interception |
| Push 1 pad address geometry | Pinned upstream PadGridImpl (8×8, start note 36, controller translation) | Push1PadGrid mirrors the bottom-up physical coordinate contract and is cross-checked by virtual endpoint tests | Per-view note/index arithmetic or a competing production grid |
| LCD wire protocol and physical geometry | Push1DisplayProtocol / Push1DisplayLayout | Text, glyph and formatting helpers | A second LCD writer or parallel display protocol |
| Device/browser/session navigation | Existing DrivenByMoss modes and bank APIs | PushCursorCommand / PageLeftCommand / PageRightCommand adapters | Private navigation cursors or copied bank state |
| Source selection and upstream adaptation | prepare_push1.py + explicit allowlists | Small, reviewed upstream patches | Untracked source mutation or duplicate public Java types |
| Product identity and packaging | Project-owned pom.xml, build/assembly/dep.xml and stable extension UUID | Product name, artifact coordinates, dependencies and distribution format | Regenerating build metadata from the DrivenByMoss POM or reusing its extension identity |
| Regression validation | Existing virtual Push 1 bench and CI | Focused tests and static architecture guards | Tests that merely repeat implementation assumptions |

## Engine admission rule

A new engine is justified only when all of these are true:

1. The feature owns non-trivial mutable state or policy that can be isolated.
2. That state has a distinct lifecycle (activate, deactivate, reset or invalidate).
3. The feature has a stable boundary to the host framework and hardware adapter.
4. It can be tested without booting the complete Bitwig controller for every case.
5. It removes coupling or duplication rather than adding a forwarding wrapper.

Do not create engines for individual buttons, encoders, LCD cells, menu rows or simple commands. Those belong to the existing hardware, mode, view or display owners.

## Dependency direction

- Hardware and framework callbacks enter through the existing controller/view adapters.
- A view delegates only feature-local policy and calculations to its engine.
- Engines may depend on Java platform types and small PUSHdriver domain utilities; they must not depend on Bitwig, MIDI framework, Swing, hardware objects or concrete views.
- Engines never write LEDs, send MIDI, schedule host callbacks or mutate DAW state directly.
- The view translates engine decisions into the existing DrivenByMoss/Push APIs.
- Shared DAW state remains owned by Bitwig and accessed through the existing adapters.

## Lifecycle and concurrency rules

- An engine is active only while its owning view is active.
- Deactivation invalidates all activation tokens; a token from an earlier generation must never authorize later work.
- If activation initialization fails, the engine invalidates that generation and invokes its partial-initialization cleanup hook before propagating the original failure. Cleanup failures are attached as suppressed exceptions and must not mask the activation cause.
- Feature-local transient state is reset at deactivation, not carried accidentally into the next activation.
- Any future delayed callback must capture an ActivationToken and check `accepts(token)` immediately before touching view, model or hardware state.
- Do not retain hardware button objects, note-position objects or mutable host iterators across asynchronous boundaries.
- The upstream Poly base registers one controller-lifetime note observer and API 17 exposes no unregister operation. Preserve that single upstream registration unchanged; do not wrap it in another router or register additional observers.
- Only the active view may paint the shared pad grid or LCD.

## Push 1 coordinate contract

- Hardware pad notes: 36–99 inclusive.
- Hardware pad indices: 0–63 inclusive.
- Grid: 8 columns × 8 rows.
- Physical pad index order: left-to-right, bottom-to-top (row 0 is the bottom row; note 36 is bottom-left and note 99 is top-right).
- Invalid notes, indices and coordinates map to `-1` or fail closed; never pass them to ButtonID.get or a hardware API.

## Safe change procedure

1. Re-read the current branch, pinned upstream revision and relevant owner files.
2. Identify the current owner and data source before introducing a class.
3. Make one bounded change with a behavior-preservation statement.
4. Add pure unit tests for boundaries and lifecycle; add virtual MIDI/runtime tests for integration.
5. Run source ownership, assembly reproducibility, Java build, package verification and virtual runtime/fuzz tests.
6. Check Linux and Intel macOS CI, then qualify the explicitly physical-only cases on Bitwig/Push 1.
7. Update this matrix and the feature-specific contract when ownership changes.

## Override compatibility boundary

PUSHdriver does not use a Git submodule. It vendors a minimal, immutable DrivenByMoss
19.2.2 source snapshot under `vendor/DrivenByMoss/`, pinned by
`UPSTREAM.md` and protected by the SHA-256 inventory. Project-owned replacements
live under `overrides/java/` and are applied after upstream source selection.

Every override whose path corresponds to an upstream Java source is checked by
`scripts/check_source_ownership.py`:
- its Java type identity must remain the same;
- every public/protected method exposed by the pinned upstream class must remain
  present in the replacement;
- PUSHdriver may add methods, but it may not silently drop an upstream API method;
- the upstream vendor snapshot itself must still match its pinned commit and
  complete hash manifest.

This is a compatibility guard, not a proof of behavioral equivalence. The Java
compiler, focused regression tests and full virtual Push 1 quality gate remain
required. Any future upstream refresh must rerun the same checks against the
new immutable revision before the pin is changed.

## Current known limits

- The Classic Sequencer has a PUSHdriver-owned policy engine. The Poly Sequencer uses a narrow PUSHdriver view overlay over the pinned DrivenByMoss `AbstractPolySequencerView`; the overlay owns only persistent note selection, additive insertion, chord inspection, individual note removal and merge-copy.
- The upstream Poly Sequencer installs one controller-lifetime note observer and API 17 has no matching unregister operation. Its original direct KeyManager callback is retained unchanged; do not add another observer or project-specific event router.
- A green virtual bench does not prove live Bitwig scheduling, USB-MIDI behavior or physical Push 1 feel. See `VIRTUAL-PUSH1-COVERAGE.md`.
- No external sequencer library is approved as a production replacement for the existing Bitwig note-clip contract.


## Chords 2 view ownership

| Responsibility | Authoritative owner | Project adaptation allowed | Must not be duplicated |
|---|---|---|---|
| Chords 2 note voicing | DrivenByMoss AbstractChordView chord-tone calculation and Scales active-scale mapping | Chords2View shifts the mapped root by one octave where MIDI range permits; reuses upstream chord intervals, scene handling and velocity behavior | A second chord engine, alternate scale table, chromatic chord-tone generator or duplicate scene/DAW state |
