---
applyTo: "**"
---

# PUSHdriver repository-wide engineering instructions

These instructions apply to all current and future code, scripts, tests, docs, build files and workflows.

## Source of truth
- Read `docs/PROJECT-CONTEXT.md` and relevant architecture/quality docs before changes.
- Treat `UPSTREAM.md`, `.gitmodules`, pinned DrivenByMoss 19.2.2 source commit `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`, Bitwig Extension API 17 contracts, current callers, assembly scripts and tests as authoritative.
- Verify API symbols and behavior in the checked-out source. General model knowledge is secondary; do not invent APIs, MIDI semantics, physical measurements or undocumented host behavior.
- If project references conflict, cite exact files/symbols and stop before risky changes.

## Architecture and compatibility
- Target Push 1, Bitwig Studio 4.3.10, API 17 and Java 17.
- Preserve the upstream pin. Treat `scripts/prepare_push1.py` as source assembly authority; do not hand-edit generated files.
- Respect `docs/ARCHITECTURE-OWNERSHIP.md`, `docs/SOURCE-OWNERSHIP.md`, exact allowlists and architecture guards. Do not add duplicate Device/Chains/Browser modes, shadow classes, duplicate FQCNs, parallel DAW state or competing MIDI/LED/LCD owners.
- Preserve MIDI mappings, physical row semantics, Push 1 RGB palette, LCD SysEx, glyphs and 4x68 layout.
- Keep the virtual bench independent of physical Push hardware and live Bitwig. Explicitly distinguish virtual proxy evidence from physical qualification.

## Bug detection and repair
- Include targeted bug detection in every task; perform systematic audit when requested.
- Check MIDI/SysEx boundaries, LED/LCD geometry and payloads, navigation and sequencer behavior, lifecycle/callback races, stale references, source ownership/assembly reproducibility, build/package integrity and security.
- Verify findings against callers, project contracts and independent expected behavior. Report severity, confidence, location, trigger, impact and reproduction evidence. Add regression tests for confirmed fixes.
- Fix safe in-scope defects; separate unrelated, uncertain, destructive or contract-changing findings for owner review.

## Mathematical correctness
- Treat calculations as product behavior, not incidental implementation details. Derive formulas from Push 1 protocol documentation, pinned source, Bitwig API contracts or explicit requirements; do not guess undocumented musical/hardware semantics.
- For each affected formula, document input/output domains, units, ranges, signedness, precision, boundary behavior and rounding/truncation policy.
- Check dimensional consistency, endpoint and midpoint behavior, monotonicity where expected, overflow/underflow, divide-by-zero, NaN/infinity, integer division and floating-point precision.
- Test zero/min/max, midpoint, boundary-adjacent and invalid values. Test round trips/invariants when valid; explicitly test quantizer tie-breaking and error bounds.
- Use independent expected-value oracles. Exhaust finite MIDI domains (7-bit/14-bit) where practical; add property/invariant tests for broader spaces.
- Preserve musical units and conventions: MIDI note vs frequency, semitone vs scale degree, beats/bars/ticks vs milliseconds, normalized values vs physical units. Verify scales, intervals, chords, transposition, tempo, time signatures, note lengths and quantization against explicit requirements.
- For sequencer timing, state PPQ/tick resolution, BPM, time-signature assumptions and rounding policy; test long-run drift and page boundaries.
- Verify encoder/ribbon/parameter mappings, clamping/interpolation, coordinate transforms and LCD/LED geometry at boundaries and round trips.
- Prefer integer/long or explicit fixed-point/decimal arithmetic where appropriate; justify floating point and protect conversions from precision loss.
- Exercise production calculations through the virtual Push 1 bench when they affect MIDI, musical behavior, host state or device feedback.
- If a formula or musical convention is ambiguous, explain alternatives and ask the owner. Every PR records formulas/domains, independent oracle, boundary/invariant tests, numeric risks and unresolved assumptions.

## Virtual Push 1 bench is part of implementation
- Treat the virtual Push 1 device/MIDI bench/runtime simulator as the primary executable feedback loop for Push 1 production behavior, not only as a final CI gate.
- Before modifying covered behavior, read `docs/VIRTUAL-PUSH1-TEST-STRATEGY.md`, `docs/VIRTUAL-PUSH1-COVERAGE.md` and the relevant code in `tests/java/VirtualPush1Device.java`, `VirtualPush1MidiBench.java`, `VirtualPush1Simulator.java` and `VirtualPush1RuntimeTest.java`.
- Reproduce defects through virtual physical inputs and production PushControllerSetup MIDI bindings/views wherever possible. Assert resulting API-host state and relevant MIDI/LED/LCD feedback, not merely internal helper results.
- Keep protocol expectations independent from production constants and simulator logic. Extend the stateful API-17 collaborators/scenarios for new behavior without creating a parallel production implementation or pretending to emulate undocumented Bitwig internals.
- Run the focused regression, then `python3 scripts/run_virtual_push1.py` for production behavior changes. Use `--fuzz-actions=256 --fuzz-seeds=16` for broad interaction/lifecycle changes; replay failures by seed and promote fixed novel seeds with `scripts/promote_push1_regression.py`.
- Use `--gui` for useful visual/interactive diagnosis only; headless deterministic coverage remains the required baseline.
- Report exercised virtual inputs, production paths, host state, outputs, commands/results, seeds/traces and coverage gaps in the PR. Separate production defects from simulator defects and missing coverage.
- Virtual API-17 tests do not certify live Bitwig scheduling or physical USB, pressure, LED or LCD fidelity. Keep those claims and qualification steps separate.

## Autonomous workflow conflict repair
- Agents may resolve workflow-file merge conflicts and clear GitHub Actions definition/wiring defects on their own task branches.
- Inspect both conflict sides, related workflow contracts and actual Actions logs. Distinguish workflow defects from genuine build/test failures.
- Preserve Linux + Intel macOS jobs, all static guards, Python/Java/runtime/fuzz/package checks, artifacts and aggregate `quality-gate`. Never remove/disable checks or weaken assertions to obtain green CI.
- Preserve least-privilege permissions. No secret exposure, broad permission grants or suppression of failures.
- Changes to secrets, repository settings, branch protection, environment approvals, security permissions or release/deployment policy require owner approval.
- Validate YAML/Actions structure, run available local checks and verify with fresh CI. State clearly if unverified. PRs changing workflows must include a Workflow repair report.

## Idea-to-delivery and independent finalization
- Treat an informal user idea as authorization to shape and execute a scoped mission, not as a request to return only advice. Create observable acceptance criteria, make safe assumptions explicit, and ask only for a materially blocking decision.
- Own implementation, regression tests, virtual-bench coverage updates and proportionate validation through a reviewable PR.
- Use `docs/AI-AGENT-WORKFLOW.md` as the mandatory mission lifecycle and test-selection contract.
- The Builder must hand the original request, acceptance criteria, exact final commit, diff, test evidence and known risks to the separate `PUSHdriver Finalizer` profile.
- The Finalizer independently inspects the actual diff and reruns relevant tests; it may correct confirmed in-scope defects and add regressions on the task branch.
- Do not self-certify. If the platform cannot invoke/delegate to the Finalizer, mark the task as awaiting independent finalization and request that profile as the next step.
- A mission is complete only after a fresh Finalizer PASS on the final commit, proportionate checks pass, and the PR is ready for human review. Merge, release, secrets, repository security and physical/live-host qualification remain owner-controlled.

## Supervised delivery
- Work only on short-lived `agent/pushdriver-*` branches and open PRs targeting `custom`; never commit directly to `custom`.
- Agents may plan, implement, test, audit and prepare packages. They may not merge PRs, publish releases, change repository security settings or install/test on physical hardware without separate explicit authorization.
- PRs include source references, behavior/ownership rationale, bug review, tests, CI evidence and known limitations.
