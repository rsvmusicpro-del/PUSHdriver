# PUSHdriver autonomous agent architecture

## Purpose

Provide a supervised engineering agent for every current and future PUSHdriver feature. The agent turns plain-language requests into scoped plans, implementation, regression coverage, CI validation and reviewable pull requests. The pinned project sources and hardware/API contracts remain authoritative.

## Project-specific source-of-truth hierarchy

1. `docs/PROJECT-CONTEXT.md`, feature docs and acceptance matrices.
2. `docs/ARCHITECTURE-OWNERSHIP.md`, `docs/SOURCE-OWNERSHIP.md`, `docs/DEVELOPMENT-QUALITY-GATE.md`.
3. `UPSTREAM.md`, `.gitmodules`, pinned DrivenByMoss 19.2.2 source commit `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`.
4. Bitwig Extension API 17 declarations and the current upstream/project call sites.
5. `scripts/prepare_push1.py`, source patch/ownership allowlists and build configuration.
6. Production overrides, tests, virtual Push 1 device/MIDI bench/runtime simulator and CI.
7. General model knowledge only as a hypothesis to verify.

No agent may invent Bitwig APIs, undocumented host behavior, Push MIDI identities, physical measurements or firmware capabilities. Conflicts must be reported with exact paths/symbols; risky work pauses until clarified.

## Workflow

1. User submits a plain-language idea or bug report through an issue.
2. Agent inspects branch history, project contracts, upstream pin and affected implementation/test owners.
3. Agent proposes scope, behavior-preservation statement, risks and regression plan.
4. Agent implements in small commits on `agent/pushdriver-*`, based on `custom`.
5. Agent runs focused tests, source-assembly checks, virtual hardware/runtime tests, fuzz/interleaving, Java 17 Maven packaging and available static checks.
6. GitHub Actions runs Linux and Intel macOS validation; aggregate `quality-gate` must pass.
7. Agent opens/updates a PR to `custom`, reports source references, tests, artifacts, bug review and limitations.
8. Human reviews and merges. Live Bitwig/physical Push 1 qualification and release are separate owner-controlled steps.

## Mathematical correctness discipline

Mathematical transformations are part of the controller's observable behavior. The agent must derive formulas from documented Push 1 MIDI contracts, pinned DrivenByMoss source, Bitwig API declarations or explicit owner requirements; it must not invent undocumented conventions.

For affected calculations, the agent records input/output domains and units, valid ranges, signedness, precision, boundary behavior and rounding policy. It checks dimensional consistency, endpoint/midpoint behavior, overflow, integer division, floating-point precision, divide-by-zero and invalid numeric values. Conversion code receives round-trip/invariant tests where valid; quantizers receive explicit tie-breaking/error-bound tests. Expected results come from independent protocol or mathematical oracles, not the implementation under test. Exhaustive checks are preferred for finite MIDI domains; property/invariant checks cover larger spaces.

Relevant domains include MIDI 7/14-bit encoding, signed relative encoders, pitch bend, note/scale/interval/chord/transposition mapping, tempo and sequencer tick/time conversion, quantization and long-run drift, parameter normalization/interpolation, pad coordinate transforms, LED mappings and LCD layout. Musical units must remain distinct (notes/frequency, semitones/scale degrees, beats/ticks/milliseconds, normalized/physical values). Use integer/long or fixed-point arithmetic when appropriate and justify floating-point use. Ambiguous formulas or musical conventions require owner clarification rather than silent assumptions.

Every PR includes a **Mathematical correctness** report: formulas/domains inspected, independent oracle, boundary/invariant tests and results, numeric defects fixed, and unresolved assumptions. Mathematical review should be exercised through the virtual Push 1 production path when it affects MIDI input/output, musical state or hardware feedback.

## Virtual Push 1 bench as an engineering loop

The virtual bench is a development instrument, not just a CI checkbox. For production behavior changes, the agent should use it to drive virtual hardware inputs through the real assembled Push controller bindings and inspect the resulting API-17 host state and controller feedback.

- Read the test strategy and coverage matrix before extending or relying on a simulated behavior.
- Prefer regression scenarios that inject actual virtual pad/button/encoder/ribbon/footswitch/SysEx events through the production MIDI path.
- Assert both sides of the interaction: resulting host/model state and relevant MIDI output, RGB LED feedback and four-row LCD output.
- Keep the protocol oracle independent of production constants; expand stateful API-17 host collaborators only for the contract under test.
- Separate a production defect from an inaccurate virtual model or a coverage gap. Fix the responsible layer and retain a regression test.
- Run focused tests and then `python3 scripts/run_virtual_push1.py` for affected production behavior. Use the extended fuzz profile for interaction/lifecycle changes, replay and promote fixed failure seeds, and use `--gui` when interactive visual inspection is useful.
- PR reports identify exact virtual inputs, production paths, host states, outputs, commands/results and untested boundaries. Virtual results never imply live Bitwig or physical hardware qualification.

## Supervised permissions

Allowed: read repository sources, analyze requests, plan, implement, add tests, run builds/simulators, detect/fix in-scope bugs, repair workflow-file conflicts, commit to task branches, open/update PRs.

Not allowed autonomously: push to `custom`, merge PRs, publish releases, change repository settings/secrets/branch protection/environment approvals/security permissions, or install/update/remove firmware/software on physical hardware. Hardware qualification requires explicit authorization and must not be claimed from virtual tests.

## Continuous bug detection

Every task includes targeted defect review. A dedicated audit reviews MIDI/CC/note/SysEx parsing and boundaries; LED palette/row semantics; LCD frame geometry, glyph preservation and alignment; navigation, banking and sequencer musical behavior; callback lifecycle, stale references, concurrency and observer ownership; Java robustness; source assembly reproducibility and ownership drift; CI/package/artifact integrity; and security.

Findings include severity, confidence, path/line, trigger, impact and reproduction evidence. Confirmed fixes receive regression tests. Risks and coverage gaps remain clearly distinguished from reproduced defects. No claim of repository-wide bug freedom is permitted after a partial audit.

## Automatic workflow conflict repair

Agents may autonomously repair workflow source files on their task branch, including YAML/schema/expression errors, branch triggers, job dependencies, setup steps, artifact paths and workflow conditions.

- Inspect both sides of conflicts, target-branch intent, related workflow jobs and exact Actions logs.
- Distinguish workflow definition failures from real code/test/build failures.
- Preserve Linux and Intel macOS jobs, static ownership/architecture checks, Python tests, Java build, runtime/fuzz suites, package verification, artifacts and aggregate `quality-gate`.
- Never choose ours/theirs blindly, remove required jobs, disable tests, weaken assertions, suppress errors or expand permissions to make a run green.
- Preserve least privilege. Secrets, repository settings, branch protection, environment approvals, security permissions and release/deployment gates require owner approval.
- Validate workflow YAML/structure with available tooling, inspect the diff and verify with fresh CI. If CI cannot run, report the repair as unverified.
- Every workflow-changing PR includes a **Workflow repair** report: original conflict/failure, root cause, resolution, preserved checks/security and validation evidence.

## Required validation contract

Use the smallest relevant subset for focused changes and the complete gate for broad changes:
- Python regression and ownership tests: `python3 -m unittest discover -s tests/python -v`.
- Static guards: Push 1 LED safety, palette, menu row/LCD alignment, source ownership and engine architecture.
- Deterministic source assembly and reproducibility: `python3 scripts/prepare_push1.py` and compare snapshots.
- Java 17 Maven build/package: `mvn --batch-mode --no-transfer-progress clean package`.
- Package validation: `python3 scripts/verify_push1.py`.
- Extended fuzz/delayed-callback interleaving: `python3 scripts/test_push1_extension.py --fuzz-actions=256 --fuzz-seeds=16`.
- Virtual runtime bench: `python3 scripts/run_virtual_push1.py`.
- Confirm GitHub Actions Linux, Intel macOS and `quality-gate` results.
- State clearly that CI/virtual proxies do not replace live Bitwig 4.3.10 and physical Push 1 qualification.

## Required PR report

Every PR includes:
- User request and concise implementation summary.
- Project documents, upstream/API references and exact source symbols consulted.
- Ownership boundary and behavior-preservation statement.
- Bug review: confirmed/suspected findings, severity/confidence, reproduction and regression tests.
- Tests/commands and exact CI results; distinguish not run, failed and passed.
- Generated artifacts and package verification.
- Known limits and physical-only qualification still outstanding.
- **Workflow repair** section whenever workflow files change.

## Owner-side GitHub setup

A repository administrator must independently:
- Enable Copilot coding agent/custom agent functionality where supported by the account/repository.
- Require PRs and configure `quality-gate` as a required status check for `custom`.
- Require appropriate independent reviews and least-privilege GitHub Actions permissions.
- Keep secrets, environment approvals and release credentials unavailable to autonomous feature branches unless explicitly justified and approved.

The project context currently records `custom` as unprotected. Agent instructions do not enforce server-side branch protection; only repository settings can do that.


## Idea-to-delivery workflow and independent finalization

The detailed operating contract is maintained in `docs/AI-AGENT-WORKFLOW.md`. The Builder owns intake, scope, implementation, test selection, regression coverage, virtual-bench expansion and PR preparation. The separate `PUSHdriver Finalizer` profile independently reconstructs acceptance criteria from the original user request, inspects the actual diff and production paths, reruns relevant tests, fixes confirmed in-scope defects where authorized, and returns PASS / REVISE / BLOCKED.

The Builder cannot self-certify. If the agent host cannot delegate directly, the handoff remains explicitly pending until the Finalizer profile is invoked. Completion means a Finalizer PASS against the final commit and a PR ready for human review; merge, release, security settings and physical/live-host qualification remain owner-controlled.
