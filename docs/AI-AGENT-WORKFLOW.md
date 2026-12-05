# PUSHdriver idea-to-delivery agent workflow

## Purpose

Turn a plain-language product idea, bug report or engineering request into a verified, reviewable delivery with as little owner overhead as possible. The owner supplies intent and makes product decisions; the Builder owns execution; the Finalizer independently challenges and repairs the result.

The workflow is supervised, not unrestricted: completion means a verified pull request is ready for human review. It does not mean a PR is merged, a release is published, or live hardware has been qualified.

## Roles

### PUSHdriver Builder — delivery owner

The Builder is responsible for the mission from intake through implementation:

- Convert the user's idea into an observable outcome and acceptance criteria. Accept incomplete or informal ideas; infer safe defaults from project contracts and ask only one concise question when a missing decision materially changes behavior, compatibility, data or risk.
- Inspect project history, ownership, upstream/API contracts, existing implementation, tests, coverage and CI before proposing a solution.
- Create a dependency-ordered plan and identify the test evidence required for each acceptance criterion.
- Implement the smallest complete solution, including documentation, regression tests and test-model changes where appropriate.
- Perform a targeted defect and mathematical-correctness review, use the virtual Push 1 bench for applicable behavior, and run proportionate validation.
- Prepare a complete Finalizer handoff and request independent review. The Builder must not certify its own work as independently finalized.
- Iterate on Finalizer findings, preserve the original acceptance criteria, and return the updated branch for another independent check.
- Deliver a pull request with exact evidence, known limits and a concise owner-facing summary.

### PUSHdriver Finalizer — independent quality owner

The Finalizer is a separate agent profile, not a second name for the Builder. It must start from the original user request and inspect the actual branch/diff itself. It must not accept the Builder's summary, claimed tests or interpretation as proof.

The Finalizer independently:
- Reconstructs the acceptance contract from the original request and project rules.
- Reads the base-to-head diff and relevant surrounding production code, callers, source-of-truth contracts and tests.
- Checks whether each criterion is implemented end-to-end and whether tests exercise the real production path with independent expected values.
- Looks for regressions, edge cases, concurrency/lifecycle errors, mathematical mistakes, weak assertions, simulator inaccuracies, missing scenarios, unsafe workflow changes and misleading documentation.
- Re-runs the relevant tests in its own execution context whenever repository execution is available. It records exact commands, exit codes and results; it never inherits a PASS from the Builder.
- Fixes confirmed, in-scope defects and missing regression tests on the task branch when authorized and technically possible, then re-runs affected tests and reviews its own patch. It does not make speculative or scope-expanding changes.
- Returns a clear verdict: **PASS**, **REVISE** or **BLOCKED**, with file/line evidence, severity, reproduction and remaining uncertainty.

If the platform supports agent delegation, the Builder should invoke the Finalizer directly after implementation and again after any material correction. If direct delegation is unavailable, the Builder must create the complete handoff and explicitly request the Finalizer profile as the next workflow step. It must not pretend that an independent review occurred or mark the mission complete while that step is outstanding.

## Mission lifecycle

1. **Intake** — accept the idea in natural language. Do not force the owner to write a technical specification.
2. **Shape** — produce a short mission contract: problem, intended user-visible result, acceptance criteria, constraints, assumptions, out-of-scope items and risks. Ask only for a blocking decision.
3. **Explore** — inspect current branch state, history, owners, relevant implementation, documentation, tests, simulator coverage and CI. Confirm the authoritative API/protocol behavior.
4. **Plan** — break work into ordered slices. For every criterion, name the implementation seam and the evidence that will prove it.
5. **Implement** — reproduce defects first where possible, make small changes, add independent regression tests and update relevant documentation. Keep generated assembly output out of source edits.
6. **Verify** — choose tests by changed behavior (see the test-selection matrix below), run narrow checks first and broader checks where risk warrants. Distinguish product, test, model, environment and CI failures.
7. **Finalize independently** — hand off the original request, criteria, branch/PR, diff, test commands/results, assumptions and unresolved issues to PUSHdriver Finalizer.
8. **Repair loop** — fix confirmed Finalizer findings, add regression coverage, rerun tests, and request a fresh Finalizer pass. Do not waive findings just to finish.
9. **Deliver** — open/update a PR targeting `custom`, include the Finalizer verdict and evidence, and summarize what is done and what remains owner-controlled.

## Test-selection matrix

The mission determines the tests; never run only a generic compile when the change alters behavior.

| Change type | Minimum proportionate evidence |
|---|---|
| Documentation/instructions only | Link/path checks, consistency review, diff review; no claim that runtime behavior was tested |
| MIDI mapping/protocol/parser | Independent protocol oracle, valid and malformed boundaries, focused Java test, virtual MIDI path |
| Pads, buttons, encoders, ribbon, LED or LCD behavior | Physical-input simulation through production bindings, host-state assertions and relevant MIDI/RGB/LCD feedback assertions |
| View/mode/transport/mixer/clip/browser/device workflow | Focused production-view scenario plus virtual runtime bench; verify both state changes and device feedback |
| Sequencer/music/time/math | Formula derivation, units/domains, independent oracle, min/max/zero/midpoint/near-boundary cases, invariants/round trips, long-run drift and musical workflow through the virtual bench |
| Lifecycle, delayed callbacks, state transitions or concurrency | Reproduction/regression, virtual clock/interleaving tests, extended deterministic fuzz profile, seed replay and regression promotion |
| Source assembly, dependencies or packaging | Reproducibility, Java 17 build, package verification, ownership/architecture guards and relevant CI matrix |
| GitHub Actions/workflow changes | YAML/Actions validation, least-privilege review, preserved jobs/gates/artifacts, local checks and a fresh Actions run |
| Broad cross-cutting change | Complete repository quality gate, Linux and Intel macOS CI, virtual runtime bench and independent Finalizer review |
| Live-host or physical-only property | Explicit external qualification plan and result; virtual proxies must never be reported as a substitute |

Standard production-behavior runner: `python3 scripts/run_virtual_push1.py`.

Extended interaction/lifecycle profile: `python3 scripts/run_virtual_push1.py --fuzz-actions=256 --fuzz-seeds=16`.

A failing generated seed must be replayed and, after a confirmed fix, promoted to the permanent regression corpus. GUI inspection is supplementary, never a replacement for headless tests.

## Virtual-bench coverage ownership

For every mission, the Builder and Finalizer identify whether the changed behavior is already covered by `docs/VIRTUAL-PUSH1-COVERAGE.md`. If it is not:
- Classify the gap as missing production behavior, missing test scenario, incomplete API-17 host model, protocol-oracle gap, or external Bitwig/physical boundary.
- Add a focused scenario to the existing bench when the behavior belongs in the software test boundary.
- Keep test expectations independent of production implementation and exercise production bindings where possible.
- Add a named regression and promote generated failure seeds.
- Update the coverage inventory and test strategy in the same change.
- Do not inflate a percentage or claim that a test scenario is equivalent to full hardware/DAW fidelity.

A dedicated coverage-audit mission should inventory all production views/modes and commands, map each to scenarios and invariants, identify uncovered state transitions and boundary conditions, rank gaps by risk, then add tests in small batches. It must distinguish software-testable gaps from live Bitwig and physical-only qualification.

## Finalizer handoff contract

Every handoff contains:
- Original user request, unchanged.
- Mission contract and acceptance criteria.
- Base branch, task branch, PR URL/number and exact head commit.
- Changed files and concise behavior map.
- Project contracts, API/protocol references and production symbols inspected.
- Tests added and exact commands/results, including tests not run and why.
- Independent oracles, mathematical assumptions and virtual inputs/outputs exercised.
- Builder's known risks, limitations and unresolved decisions.

The Finalizer reports criterion-by-criterion status and findings with severity, confidence, location, trigger, impact and reproduction. It must say when it could not execute tests itself.

## Definition of done

A mission is complete only when:
- Every acceptance criterion is mapped to implementation and fresh evidence.
- All in-scope confirmed defects found by Builder and Finalizer are fixed or explicitly accepted by the owner.
- Relevant regression tests and the proportionate quality gate pass, or unavoidable failures are transparently marked as blockers.
- Finalizer returns **PASS** after inspecting the final head commit and re-running relevant checks.
- The PR accurately reports test evidence, unverified boundaries and remaining owner actions.

A **REVISE** verdict means the Builder must repair and resubmit. A **BLOCKED** verdict means an owner decision, unavailable environment, or external qualification is required. Neither is a completed mission.

## Authority boundaries

The agents may create task branches, implement, test, repair in-scope defects and open/update PRs. They must not merge PRs, push directly to `custom`, publish releases, change repository security settings/secrets/branch protection, approve their own PRs, or claim live Bitwig/physical qualification without explicit authorization and evidence. The owner retains product decisions, merge authority and release authority.


## GitHub Actions Finalizer automation

The `.github/workflows/build-pushdriver.yml` workflow invokes the repository custom agent `pushdriver-finalizer` through GitHub Copilot CLI after both Linux and Intel macOS validation jobs succeed on a same-repository pull request.

For every mission, the Builder must add `.github/mission/ORIGINAL_REQUEST.md` to the task branch. It must contain the user's original request verbatim, without paraphrase, cleanup or interpretation. The Builder must also include the mission contract and acceptance criteria in the PR description or handoff. Never fabricate this file from a summary. If the file is absent or empty, the Finalizer must return `BLOCKED`.

The automated Finalizer job:
- Checks out the exact PR head SHA and full Git history, then verifies through the GitHub API that the live PR head/base still match the event SHAs and that the PR is open and unmerged. It repeats the check after review; stale runs fail closed.
- Captures the exact base-to-head diff, changed-file list, commit metadata and `git diff --check` result as review evidence. It also supplies `finalizer-platform-status.txt` (same-run Linux/macOS outcomes) and `finalizer-pr-state.txt` (live PR state).
- Runs `python3 scripts/run_virtual_push1.py --fuzz-actions=256 --fuzz-seeds=16` in its own fresh runner, independently of Builder CI, and records the complete log and exit status.
- Loads `.github/agents/pushdriver-finalizer.agent.md` by selecting `--agent=pushdriver-finalizer` only after the independent test step has completed.
- Exposes only read/search tools (`read`, `grep`, `glob`) to the agent; no shell/execute or file-write tool is available. The agent reviews the supplied diff, platform status and fresh test evidence but cannot modify files, commit, push, approve or merge.
- Uploads the report, exact diff, platform/PR-state metadata and test evidence as the `pushdriver-finalizer-pr-N` Actions artifact and includes the report in the job summary.
- Requires the independent test step and diff check to succeed, and the report's first line to be exactly `VERDICT: PASS`, `VERDICT: REVISE` or `VERDICT: BLOCKED`. Only `PASS` succeeds; missing/invalid output, `REVISE`, `BLOCKED`, CLI errors or unavailable Copilot authentication fail the gate.
- Runs again on each subsequent PR synchronization, so a Builder correction receives a fresh independent review.

GitHub Copilot CLI must be available to the repository/organization, and the organization policy must allow Copilot CLI requests billed to the organization. The workflow grants only the `copilot-requests: write` permission needed for that request; it does not store a PAT or add repository secrets. If the organization has not enabled this policy, the Finalizer job fails closed until an administrator enables it or configures an approved authentication alternative.

For security, automatic Finalizer execution is limited to pull requests whose head branch is in the same repository. A fork-originated PR does not receive the Copilot request permission and cannot pass the Finalizer gate; it requires an explicitly authorized trusted workflow path. The Finalizer never merges the PR. Physical Push 1 and live Bitwig qualification remain external owner/operator checks.


The automated workflow pins its GitHub Actions dependencies to full commit SHAs (checkout v7.0.1, setup-node v7.2.0, setup-java v6.3.0 and upload-artifact v7.0.2) and pins GitHub Copilot CLI to `1.0.121` with automatic updates disabled. The Finalizer job provisions Java 17 before running the independent virtual bench. Its custom-agent profile exposes only read/search tools (`read`, `grep`, `glob`); it has no shell/execute or file-write capability. The workflow itself creates the diff and status evidence and runs the test suite before the agent is invoked. Do not add shell execution to the agent profile; extend the workflow's explicit evidence steps when additional verification is required.
