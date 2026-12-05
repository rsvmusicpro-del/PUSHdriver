# PUSHdriver exhaustive hardening mission contract

## Verbatim owner request

See `.github/mission/ORIGINAL_REQUEST.md`. It is the authoritative verbatim request and must not be rewritten by the Builder or Finalizer.

## Target and invariants

- Hardware target: Ableton Push 1 only.
- Host target: Bitwig Studio 4.3.10 and Extension API 17.
- Runtime/build target: Java 17.
- Upstream source: DrivenByMoss 19.2.2 pinned to commit `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`.
- `scripts/prepare_push1.py` is the sole source-assembly authority. Never edit generated `src/`, `pom.xml`, or Maven dependency output directly; edit upstream patch logic or project-owned overrides.
- Preserve all existing Push 1 controls, MIDI identities, settings, default behaviors, mode/view navigation, LCD/RGB feedback and existing workflows unless a verified defect requires a narrowly scoped correction.
- Keep project-owned mode/view behavior within the documented ownership boundaries; do not introduce a parallel device/browser state machine or duplicate upstream owners.
- Do not silently change the target hardware, Bitwig/API version, upstream pin, public interfaces or musical semantics.

## Acceptance criteria

1. Audit the complete task-branch diff and all project-owned overrides, source-assembly patch targets, scripts, tests and user-facing/hardware documentation for correctness, safety, maintainability and consistency.
2. Fix every confirmed in-scope correctness, bounds, null/empty-host-state, lifecycle, stale-callback, arithmetic, MIDI/SysEx, LED/LCD, navigation, packaging or workflow defect that can be corrected without changing the product contract.
3. Add a deterministic regression for each corrected defect. Tests must exercise production paths where practical, use independent expected values, include boundary/invalid cases and fail when the defect is reintroduced.
4. Review the virtual Push 1 model for false confidence: distinguish protocol facts, pinned framework contracts, modeled Bitwig API behavior and hardware-only behavior. Do not describe the virtual bench as a full Bitwig or physical-device emulator.
5. Keep source assembly deterministic and ownership allowlists synchronized. Do not weaken, skip, suppress or delete existing guards or assertions to obtain green CI.
6. Run the repository's complete automated quality path: Python guards, reproducible Push 1 assembly, Java 17 build, Push 1-only artifact verification, full virtual runtime and fuzz/delayed-callback suite, Linux and Intel macOS validation, and aggregate `quality-gate`.
7. The independent `PUSHdriver Finalizer` must inspect the exact final commit and complete diff, independently run the proportionate test suite, map every criterion to evidence and return `VERDICT: PASS`. Builder CI is not Finalizer evidence.
8. Keep the PR draft and unmerged. Do not release or claim hardware qualification.

## Completion rule

This request is open-ended, so no honest process can prove that every conceivable defect has been eliminated. Treat the software hardening campaign as ready for human review only when the full audit finds no unresolved confirmed in-scope high/critical defect, all changed behavior has adequate regression evidence, all automated gates pass, and the independent Finalizer returns PASS. Document lower-severity residual risks and every unverified area rather than hiding them.

## External qualification boundary

CI and the virtual bench cannot prove behavior in a running Bitwig Studio 4.3.10 process or on a physical Push 1. USB/MIDI discovery, actual host scheduling and clip playback, analog pad response, physical footswitch behavior, LED brightness and LCD appearance require owner/operator validation on the target hardware. Even a Finalizer PASS must not be described as physical qualification.
